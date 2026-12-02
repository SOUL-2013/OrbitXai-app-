package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.orbitxDataStore by preferencesDataStore(name = "orbitx_ai_prefs")

data class LocalAppPreferences(
    val selectedModelId: String = "gemini-3.8-flash",
    val pollinationsToken: String = "",
    val ttsSpeechRate: Float = 1.0f,
    val speechLanguageCode: String = "en-US",
    val recentTools: List<String> = emptyList(),
    val demoModeBannerDismissed: Boolean = false
)

class AppPreferencesStore(private val context: Context) {

    private object Keys {
        val SELECTED_MODEL = stringPreferencesKey("selected_model_id")
        val POLLINATIONS_TOKEN = stringPreferencesKey("pollinations_token")
        val TTS_RATE = floatPreferencesKey("tts_speech_rate")
        val SPEECH_LANG = stringPreferencesKey("speech_language_code")
        val RECENT_TOOLS = stringPreferencesKey("recent_tools_csv")
        val DEMO_DISMISSED = booleanPreferencesKey("demo_banner_dismissed")
    }

    val preferences: Flow<LocalAppPreferences> = context.orbitxDataStore.data.map { prefs ->
        val rawRecent = prefs[Keys.RECENT_TOOLS].orEmpty()
        LocalAppPreferences(
            selectedModelId = prefs[Keys.SELECTED_MODEL] ?: "gemini-3.8-flash",
            pollinationsToken = prefs[Keys.POLLINATIONS_TOKEN] ?: "",
            ttsSpeechRate = prefs[Keys.TTS_RATE] ?: 1.0f,
            speechLanguageCode = prefs[Keys.SPEECH_LANG] ?: "en-US",
            recentTools = if (rawRecent.isBlank()) emptyList() else rawRecent.split("|").filter { it.isNotBlank() },
            demoModeBannerDismissed = prefs[Keys.DEMO_DISMISSED] ?: false
        )
    }

    suspend fun setSelectedModel(modelId: String) {
        context.orbitxDataStore.edit { it[Keys.SELECTED_MODEL] = modelId }
    }

    suspend fun setPollinationsToken(token: String) {
        context.orbitxDataStore.edit { it[Keys.POLLINATIONS_TOKEN] = token.trim() }
    }

    suspend fun setTtsSpeechRate(rate: Float) {
        context.orbitxDataStore.edit { it[Keys.TTS_RATE] = rate.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setSpeechLanguageCode(code: String) {
        context.orbitxDataStore.edit { it[Keys.SPEECH_LANG] = code }
    }

    suspend fun recordRecentTool(toolName: String) {
        context.orbitxDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_TOOLS].orEmpty()
                .split("|")
                .filter { it.isNotBlank() && it != toolName }
            val updated = (listOf(toolName) + current).take(6)
            prefs[Keys.RECENT_TOOLS] = updated.joinToString("|")
        }
    }

    suspend fun clearSensitiveTokens() {
        context.orbitxDataStore.edit { it.remove(Keys.POLLINATIONS_TOKEN) }
    }
}
