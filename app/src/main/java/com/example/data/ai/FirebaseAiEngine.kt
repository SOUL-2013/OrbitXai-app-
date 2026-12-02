package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AiModelInfo
import com.example.data.model.ModelCategory
import com.example.data.model.ModelSource
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "FirebaseAiEngine"

data class TurnHistoryItem(
    val role: String, // "user" or "assistant"
    val text: String
)

class FirebaseAiEngine {

    val builtInModels: List<AiModelInfo> = listOf(
        AiModelInfo(
            id = "gemini-3.8-flash",
            name = "ORBITX Core (Gemini 3.8 Flash)",
            publisher = "ORBITX Built-In • Google",
            description = "Frontier-class default intelligence with fast streaming, vision Q&A, coding, and multilingual support. Zero API key needed.",
            category = ModelCategory.GENERAL,
            capabilities = listOf("Streaming", "Vision", "Multilingual", "Coding", "RAG", "No Key"),
            pricingInfo = "Included • Free tier ready",
            available = true,
            requiresApiKey = false,
            source = ModelSource.BUILT_IN_ZERO_KEY,
            supportsVision = true
        ),
        AiModelInfo(
            id = "gemini-3.5-flash-lite",
            name = "ORBITX Swift (Gemini 3.5 Flash-Lite)",
            publisher = "ORBITX Built-In • Google",
            description = "Ultra-low latency lightweight model ideal for rapid brainstorming, quick translations, and high-speed chats.",
            category = ModelCategory.FAST,
            capabilities = listOf("Ultra-Fast", "Lightweight", "Vision", "No Key"),
            pricingInfo = "Included • Free tier ready",
            available = true,
            requiresApiKey = false,
            source = ModelSource.BUILT_IN_ZERO_KEY,
            supportsVision = true
        ),
        AiModelInfo(
            id = "gemini-4-argon",
            name = "ORBITX Deep Think (Gemini 4 Argon)",
            publisher = "ORBITX Built-In • Google",
            description = "High-capacity reasoning model built for complex STEM, multi-step proofs, and deep architectural synthesis.",
            category = ModelCategory.REASONING,
            capabilities = listOf("Advanced Reasoning", "Coding", "Math", "Research"),
            pricingInfo = "Firebase Blaze plan required",
            available = true,
            requiresApiKey = false,
            source = ModelSource.BUILT_IN_ZERO_KEY,
            supportsVision = true
        ),
        AiModelInfo(
            id = "gemini-nano-banana-2.1",
            name = "ORBITX Studio (Nano Banana 2.1)",
            publisher = "ORBITX Built-In • Google",
            description = "Native AI image generation and visual editing model for Image Studio.",
            category = ModelCategory.IMAGE,
            capabilities = listOf("Image Generation", "Image Editing", "1K Output"),
            pricingInfo = "Firebase Blaze plan required",
            available = true,
            requiresApiKey = false,
            source = ModelSource.BUILT_IN_ZERO_KEY,
            supportsVision = true,
            supportsImageGen = true
        )
    )

    private val defaultModel by lazy {
        Firebase.ai.generativeModel("gemini-3.8-flash")
    }

    private fun resolveTextModel(modelId: String, systemInstruction: String?) =
        if (modelId == "gemini-3.8-flash" && systemInstruction.isNullOrBlank()) {
            defaultModel
        } else {
            Firebase.ai.generativeModel(
                modelName = when (modelId) {
                    "gemini-3.5-flash-lite", "gemini-4-argon", "gemini-3.8-flash" -> modelId
                    else -> "gemini-3.8-flash"
                },
                systemInstruction = systemInstruction?.takeIf { it.isNotBlank() }?.let {
                    content { text(it) }
                }
            )
        }

    fun streamChat(
        modelId: String,
        systemInstruction: String?,
        history: List<TurnHistoryItem>,
        userPrompt: String,
        attachedBitmap: Bitmap? = null
    ): Flow<String> = flow {
        try {
            val model = resolveTextModel(modelId, systemInstruction)
            val pastContents: List<Content> = history.takeLast(12).map { turn ->
                val mappedRole = if (turn.role == "assistant") "model" else "user"
                content(role = mappedRole) { text(turn.text) }
            }

            val currentContent = content(role = "user") {
                if (attachedBitmap != null) {
                    val safeBitmap = downscaleIfNeeded(attachedBitmap)
                    image(safeBitmap)
                }
                text(userPrompt)
            }

            val allContents = pastContents + currentContent
            withTimeout(60_000L) {
                model.generateContentStream(allContents).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        emit(piece)
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Firebase AI stream timed out", e)
            throw IllegalStateException("Response timed out after 60 seconds. Please retry.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI stream failed", e)
            throw IllegalStateException(e.localizedMessage ?: "Firebase AI generation failed.", e)
        }
    }

    suspend fun generateSingleText(
        modelId: String = "gemini-3.8-flash",
        systemInstruction: String? = null,
        prompt: String
    ): String {
        return try {
            val model = resolveTextModel(modelId, systemInstruction)
            val response = withTimeout(60_000L) {
                model.generateContent(prompt)
            }
            response.text?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Model returned an empty response.")
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Firebase AI single generation timed out", e)
            throw IllegalStateException("Request timed out after 60 seconds.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI single generation failed", e)
            throw IllegalStateException(e.localizedMessage ?: "AI request failed.", e)
        }
    }

    suspend fun generateImage(
        prompt: String,
        aspectRatioLabel: String = "1:1",
        referenceBitmap: Bitmap? = null
    ): Bitmap {
        return try {
            val ratio = when (aspectRatioLabel) {
                "16:9" -> AspectRatio.LANDSCAPE_16x9
                "9:16" -> AspectRatio.PORTRAIT_9x16
                "4:3" -> AspectRatio.LANDSCAPE_4x3
                "3:4" -> AspectRatio.PORTRAIT_3x4
                else -> AspectRatio.SQUARE_1x1
            }
            val config = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(ratio)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
            val imageModel = Firebase.ai.generativeModel(
                modelName = "gemini-nano-banana-2.1",
                generationConfig = config
            )
            val response = withTimeout(60_000L) {
                if (referenceBitmap != null) {
                    imageModel.generateContent(
                        content {
                            image(downscaleIfNeeded(referenceBitmap))
                            text(prompt)
                        }
                    )
                } else {
                    imageModel.generateContent(prompt)
                }
            }
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: throw IllegalStateException("No image was returned by Nano Banana 2.1.")
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Image generation timed out", e)
            throw IllegalStateException("Image generation timed out after 60 seconds.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Image generation failed", e)
            throw IllegalStateException(e.localizedMessage ?: "Image generation failed.", e)
        }
    }

    private fun downscaleIfNeeded(bitmap: Bitmap, maxDim: Int = 1440): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        return Bitmap.createScaledBitmap(bitmap, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
    }
}
