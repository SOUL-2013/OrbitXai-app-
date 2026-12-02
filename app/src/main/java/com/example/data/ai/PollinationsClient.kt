package com.example.data.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.example.data.model.AiModelInfo
import com.example.data.model.ModelCategory
import com.example.data.model.ModelSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private const val TAG = "PollinationsClient"
private const val POLLINATIONS_BASE_URL = "https://gen.pollinations.ai"

data class PollinationsCatalogResult(
    val models: List<AiModelInfo>,
    val latencyMs: Long,
    val online: Boolean,
    val statusMessage: String
)

class PollinationsClient {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun fetchLiveModels(): PollinationsCatalogResult = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        try {
            val request = Request.Builder()
                .url("$POLLINATIONS_BASE_URL/v1/models")
                .get()
                .header("Accept", "application/json")
                .build()

            httpClient.newCall(request).execute().use { response ->
                val elapsed = System.currentTimeMillis() - startMs
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext PollinationsCatalogResult(
                        models = emptyList(),
                        latencyMs = elapsed,
                        online = false,
                        statusMessage = "Pollinations catalog returned HTTP ${response.code}"
                    )
                }

                val parsed = parseModelsPayload(rawBody)
                PollinationsCatalogResult(
                    models = parsed,
                    latencyMs = elapsed,
                    online = true,
                    statusMessage = "Connected • ${parsed.size} live models (${elapsed}ms)"
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val elapsed = System.currentTimeMillis() - startMs
            Log.w(TAG, "Failed to fetch live Pollinations models: ${e.message}")
            PollinationsCatalogResult(
                models = emptyList(),
                latencyMs = elapsed,
                online = false,
                statusMessage = e.localizedMessage ?: "Pollinations unreachable"
            )
        }
    }

    private fun parseModelsPayload(rawBody: String): List<AiModelInfo> {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) return emptyList()

        val itemsArray: JSONArray = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val root = JSONObject(trimmed)
                root.optJSONArray("data")
                    ?: root.optJSONArray("models")
                    ?: JSONArray()
            }
            else -> JSONArray()
        }

        val models = mutableListOf<AiModelInfo>()
        for (i in 0 until itemsArray.length()) {
            val obj = itemsArray.optJSONObject(i) ?: continue
            val id = obj.optString("id").ifBlank { obj.optString("name") }
            if (id.isBlank()) continue

            val rawName = obj.optString("title").ifBlank { obj.optString("name").ifBlank { id } }
            val publisher = obj.optString("publisher")
                .ifBlank { obj.optString("brand") }
                .ifBlank { obj.optString("owned_by") }
                .ifBlank { id.substringBefore("/", "Pollinations") }
            val description = obj.optString("description")
                .ifBlank { "Live model discovered from gen.pollinations.ai" }

            val rawCategory = obj.optString("category").lowercase()
            val inputModalities = jsonArrayToList(obj.optJSONArray("input_modalities"))
            val outputModalities = jsonArrayToList(obj.optJSONArray("output_modalities"))
            val caps = mutableListOf<String>()
            if (obj.optBoolean("vision", false) || inputModalities.contains("image")) caps.add("Vision")
            if (obj.optBoolean("reasoning", false) || id.contains("reason", true) || id.contains("r1", true)) caps.add("Reasoning")
            if (obj.optBoolean("tools", false)) caps.add("Tools")
            if (obj.optBoolean("audio", false) || inputModalities.contains("audio") || outputModalities.contains("audio")) caps.add("Audio")
            if (rawCategory == "image" || outputModalities.contains("image") || id.contains("flux", true) || id.contains("seedream", true) || id.contains("gptimage", true)) {
                caps.add("Image Gen")
            }
            if (caps.isEmpty()) caps.add(rawCategory.replaceFirstChar { it.uppercase() }.ifBlank { "Text" })

            val pricingObj = obj.optJSONObject("pricing")
            val pricingInfo = when {
                pricingObj != null -> {
                    val inputPrice = pricingObj.optString("input").ifBlank { pricingObj.optDouble("promptTextTokens", Double.NaN).takeIf { !it.isNaN() }?.toString().orEmpty() }
                    val outputPrice = pricingObj.optString("output").ifBlank { pricingObj.optDouble("completionTextTokens", Double.NaN).takeIf { !it.isNaN() }?.toString().orEmpty() }
                    val currency = pricingObj.optString("currency").ifBlank { "Pollen" }
                    if (inputPrice.isNotBlank() || outputPrice.isNotBlank()) {
                        "In: ${inputPrice.ifBlank { "—" }} / Out: ${outputPrice.ifBlank { "—" }} ($currency)"
                    } else {
                        "Pollen metered (see gen.pollinations.ai)"
                    }
                }
                obj.has("paid_only") && obj.optBoolean("paid_only") -> "Paid Pollen balance required"
                else -> "Pollinations Key / Pollen metered"
            }

            val isImage = caps.contains("Image Gen") || rawCategory == "image"
            val isVision = caps.contains("Vision")
            val inferredCategory = when {
                isImage -> ModelCategory.IMAGE
                caps.contains("Reasoning") -> ModelCategory.REASONING
                id.contains("coder", true) || id.contains("code", true) -> ModelCategory.CODING
                id.contains("search", true) || id.contains("perplexity", true) -> ModelCategory.RESEARCH
                isVision -> ModelCategory.VISION
                id.contains("mini", true) || id.contains("nano", true) || id.contains("lite", true) -> ModelCategory.LIGHTWEIGHT
                id.contains("flash", true) || id.contains("fast", true) -> ModelCategory.FAST
                else -> ModelCategory.GENERAL
            }

            models.add(
                AiModelInfo(
                    id = id,
                    name = rawName,
                    publisher = publisher,
                    description = description,
                    category = inferredCategory,
                    capabilities = caps.distinct(),
                    pricingInfo = pricingInfo,
                    available = !obj.optBoolean("deprecated", false),
                    requiresApiKey = true,
                    source = ModelSource.POLLINATIONS_LIVE,
                    supportsVision = isVision,
                    supportsImageGen = isImage
                )
            )
        }
        return models
    }

    private fun jsonArrayToList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optString(it).lowercase().takeIf { s -> s.isNotBlank() } }
    }

    fun streamChatCompletion(
        modelId: String,
        systemInstruction: String?,
        history: List<TurnHistoryItem>,
        userPrompt: String,
        apiKey: String
    ): Flow<String> = flow {
        val messagesArray = JSONArray()
        if (!systemInstruction.isNullOrBlank()) {
            messagesArray.put(JSONObject().put("role", "system").put("content", systemInstruction))
        }
        history.takeLast(12).forEach { turn ->
            messagesArray.put(JSONObject().put("role", turn.role).put("content", turn.text))
        }
        messagesArray.put(JSONObject().put("role", "user").put("content", userPrompt))

        val payload = JSONObject()
            .put("model", modelId)
            .put("messages", messagesArray)
            .put("stream", true)

        val requestBuilder = Request.Builder()
            .url("$POLLINATIONS_BASE_URL/v1/chat/completions")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Accept", "text/event-stream")

        if (apiKey.isNotBlank()) {
            requestBuilder.header("Authorization", "Bearer ${apiKey.trim()}")
        }

        httpClient.newCall(requestBuilder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                val errBody = response.body?.string().orEmpty().take(300)
                val friendly = when (response.code) {
                    401, 403 -> "Pollinations requires a valid API key or Pollinations Pay token for this model (HTTP ${response.code}). Switch to an ORBITX Built-In model for zero-key replies, or connect your token in Settings."
                    402 -> "Insufficient Pollen balance for $modelId (HTTP 402). Top up at enter.pollinations.ai or use ORBITX Built-In."
                    404 -> "Model '$modelId' is currently unavailable on Pollinations (HTTP 404)."
                    429 -> "Pollinations rate limit reached (HTTP 429). Please wait or switch models."
                    else -> "Pollinations error HTTP ${response.code}: $errBody"
                }
                throw IllegalStateException(friendly)
            }

            val body = response.body ?: throw IllegalStateException("Empty response stream from Pollinations.")
            val reader = BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8))
            var emittedAny = false
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                val trimmed = line?.trim().orEmpty()
                if (trimmed.isEmpty() || trimmed.startsWith(":")) continue
                if (trimmed == "data: [DONE]") break
                if (trimmed.startsWith("data:")) {
                    val jsonPart = trimmed.removePrefix("data:").trim()
                    try {
                        val obj = JSONObject(jsonPart)
                        val choices = obj.optJSONArray("choices") ?: continue
                        val first = choices.optJSONObject(0) ?: continue
                        val delta = first.optJSONObject("delta")
                        val content = delta?.optString("content").orEmpty()
                        if (content.isNotEmpty()) {
                            emittedAny = true
                            emit(content)
                        }
                    } catch (_: Exception) {
                        // Ignore malformed partial SSE keepalive
                    }
                } else if (trimmed.startsWith("{")) {
                    // Non-streaming JSON fallback
                    val obj = JSONObject(trimmed)
                    val choices = obj.optJSONArray("choices")
                    val msg = choices?.optJSONObject(0)?.optJSONObject("message")?.optString("content").orEmpty()
                    if (msg.isNotEmpty()) {
                        emittedAny = true
                        emit(msg)
                    }
                }
            }
            if (!emittedAny) {
                throw IllegalStateException("Pollinations stream completed with empty content.")
            }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun generateImage(
        prompt: String,
        modelId: String,
        width: Int,
        height: Int,
        apiKey: String
    ): Bitmap = withContext(Dispatchers.IO) {
        val encodedPrompt = URLEncoder.encode(prompt, "UTF-8").replace("+", "%20")
        val url = "$POLLINATIONS_BASE_URL/image/$encodedPrompt?model=${URLEncoder.encode(modelId, "UTF-8")}&width=$width&height=$height&nologo=true"
        val reqBuilder = Request.Builder().url(url).get()
        if (apiKey.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer ${apiKey.trim()}")
        }
        httpClient.newCall(reqBuilder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                val msg = when (response.code) {
                    401, 403 -> "Pollinations image generation requires an API key/Pay token (HTTP ${response.code}). Switch to ORBITX Studio (Nano Banana 2.1) or add a key in Settings."
                    else -> "Pollinations image request failed with HTTP ${response.code}"
                }
                throw IllegalStateException(msg)
            }
            val bytes = response.body?.bytes() ?: throw IllegalStateException("Empty image payload.")
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw IllegalStateException("Failed to decode generated image bytes.")
        }
    }
}
