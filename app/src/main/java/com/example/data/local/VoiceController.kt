package com.example.data.local

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class VoiceUiState(
    val listening: Boolean = false,
    val speaking: Boolean = false,
    val partialTranscript: String = "",
    val languageTag: String = "en-US",
    val speechRate: Float = 1.0f,
    val recognizerAvailable: Boolean = true,
    val statusMessage: String? = null
)

class VoiceController(private val context: Context) {

    private val _state = MutableStateFlow(
        VoiceUiState(recognizerAvailable = SpeechRecognizer.isRecognitionAvailable(context))
    )
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false

    init {
        textToSpeech = TextToSpeech(context.applicationContext) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
            if (ttsReady) {
                applyTtsLanguage(_state.value.languageTag)
                textToSpeech?.setSpeechRate(_state.value.speechRate)
                textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _state.value = _state.value.copy(speaking = true)
                    }
                    override fun onDone(utteranceId: String?) {
                        _state.value = _state.value.copy(speaking = false)
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.value = _state.value.copy(speaking = false)
                    }
                })
            }
        }
    }

    fun setLanguage(languageTag: String) {
        _state.value = _state.value.copy(languageTag = languageTag)
        applyTtsLanguage(languageTag)
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.5f, 2.0f)
        _state.value = _state.value.copy(speechRate = clamped)
        textToSpeech?.setSpeechRate(clamped)
    }

    private fun applyTtsLanguage(tag: String) {
        if (!ttsReady) return
        val locale = Locale.forLanguageTag(tag)
        val res = textToSpeech?.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            _state.value = _state.value.copy(
                statusMessage = "Device TTS voice pack for $tag not installed; falling back to default system voice."
            )
        }
    }

    fun startListening(onFinalResult: (String) -> Unit) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _state.value = _state.value.copy(
                recognizerAvailable = false,
                statusMessage = "On-device Speech Recognition service is unavailable on this device."
            )
            return
        }
        stopSpeaking()
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(listening = true, partialTranscript = "", statusMessage = "Listening (${_state.value.languageTag})...")
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    _state.value = _state.value.copy(listening = false)
                }
                override fun onError(error: Int) {
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech network error"
                        SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Try again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out"
                        else -> "Speech recognition error ($error)"
                    }
                    _state.value = _state.value.copy(listening = false, statusMessage = msg)
                }
                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val finalStr = matches?.firstOrNull().orEmpty().trim()
                    _state.value = _state.value.copy(listening = false, partialTranscript = finalStr, statusMessage = null)
                    if (finalStr.isNotBlank()) {
                        onFinalResult(finalStr)
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (partial.isNotBlank()) {
                        _state.value = _state.value.copy(partialTranscript = partial)
                    }
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, _state.value.languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        speechRecognizer?.startListening(intent)
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
        _state.value = _state.value.copy(listening = false)
    }

    fun speak(text: String) {
        if (!ttsReady) {
            _state.value = _state.value.copy(statusMessage = "On-device Text-to-Speech is still initializing.")
            return
        }
        val cleanText = text
            .replace(Regex("```[\\s\\S]*?```"), " Code block omitted. ")
            .replace(Regex("[#*_`>]"), "")
            .take(3500)
        textToSpeech?.setSpeechRate(_state.value.speechRate)
        applyTtsLanguage(_state.value.languageTag)
        _state.value = _state.value.copy(speaking = true, statusMessage = null)
        textToSpeech?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "orbitx_tts_${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        textToSpeech?.stop()
        _state.value = _state.value.copy(speaking = false)
    }

    fun clearStatus() {
        _state.value = _state.value.copy(statusMessage = null)
    }

    fun destroy() {
        speechRecognizer?.destroy()
        speechRecognizer = null
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
    }
}
