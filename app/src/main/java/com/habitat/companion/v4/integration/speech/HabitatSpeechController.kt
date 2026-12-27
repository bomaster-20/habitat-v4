package com.habitat.companion.v4.integration.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.habitat.companion.v4.core.domain.model.SpeechLanguageMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SpeechYapState(
    val isListening: Boolean = false,
    val isAvailable: Boolean = true,
    val committedTranscript: String = "",
    val partialTranscript: String = "",
    val rmsNormalized: Float = 0f,
    val errorMessage: String? = null,
    val silenceRestarts: Int = 0,
) {
    val combinedTranscript: String
        get() = listOf(committedTranscript, partialTranscript)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .trim()
}

/**
 * Main-thread safe continuous SpeechRecognizer loop for the in-app Yap Window.
 * Auto-restarts ~250ms after onResults/ERROR_NO_MATCH/ERROR_SPEECH_TIMEOUT while active,
 * capped to protect battery. Zero audio files are ever recorded or uploaded.
 */
class HabitatSpeechController(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var keepAlive = false
    private var autoRestart = true
    private var languageMode = SpeechLanguageMode.AUTO
    private var consecutiveSilence = 0
    private val maxConsecutiveSilence = 8

    private val _state = MutableStateFlow(
        SpeechYapState(isAvailable = SpeechRecognizer.isRecognitionAvailable(appContext)),
    )
    val state: StateFlow<SpeechYapState> = _state.asStateFlow()

    private val restartRunnable = Runnable {
        if (keepAlive) startRecognizerInternal()
    }

    fun start(language: SpeechLanguageMode, restartOnPause: Boolean) {
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                _state.value = _state.value.copy(
                    isAvailable = false,
                    isListening = false,
                    errorMessage = "Speech recognition unavailable on this device. Use text input.",
                )
                return@post
            }
            languageMode = language
            autoRestart = restartOnPause
            keepAlive = true
            consecutiveSilence = 0
            _state.value = _state.value.copy(isListening = true, errorMessage = null)
            startRecognizerInternal()
        }
    }

    fun stop() {
        mainHandler.post {
            keepAlive = false
            mainHandler.removeCallbacks(restartRunnable)
            val committed = _state.value.combinedTranscript
            runCatching { recognizer?.stopListening() }
            runCatching { recognizer?.cancel() }
            _state.value = _state.value.copy(
                isListening = false,
                committedTranscript = committed,
                partialTranscript = "",
                rmsNormalized = 0f,
            )
        }
    }

    fun setTranscript(text: String) {
        _state.value = _state.value.copy(committedTranscript = text, partialTranscript = "")
    }

    fun clear() {
        _state.value = SpeechYapState(isAvailable = SpeechRecognizer.isRecognitionAvailable(appContext))
    }

    fun destroy() {
        mainHandler.post {
            keepAlive = false
            mainHandler.removeCallbacks(restartRunnable)
            runCatching { recognizer?.destroy() }
            recognizer = null
        }
    }

    private fun startRecognizerInternal() {
        if (recognizer == null) {
            recognizer = runCatching { SpeechRecognizer.createSpeechRecognizer(appContext) }.getOrNull()
            recognizer?.setRecognitionListener(listener)
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            languageMode.bcp47?.let { bcp ->
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, bcp)
            }
        }
        runCatching { recognizer?.startListening(intent) }.onFailure { err ->
            keepAlive = false
            _state.value = _state.value.copy(
                isListening = false,
                errorMessage = err.message ?: "Unable to start microphone.",
            )
        }
    }

    private fun scheduleRestart(isSilence: Boolean) {
        if (!keepAlive || !autoRestart) {
            keepAlive = false
            _state.value = _state.value.copy(isListening = false, rmsNormalized = 0f)
            return
        }
        if (isSilence) {
            consecutiveSilence++
            if (consecutiveSilence >= maxConsecutiveSilence) {
                keepAlive = false
                _state.value = _state.value.copy(
                    isListening = false,
                    rmsNormalized = 0f,
                    errorMessage = "Paused after quiet stretch to save battery.",
                )
                return
            }
        } else {
            consecutiveSilence = 0
        }
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.postDelayed(restartRunnable, 250L)
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() { consecutiveSilence = 0 }
        override fun onRmsChanged(rmsdB: Float) {
            val norm = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _state.value = _state.value.copy(rmsNormalized = norm)
        }
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit

        override fun onError(error: Int) {
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                -> scheduleRestart(isSilence = true)
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> mainHandler.postDelayed(restartRunnable, 400L)
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    keepAlive = false
                    _state.value = _state.value.copy(
                        isListening = false,
                        errorMessage = "Microphone permission needed for live voice capture.",
                    )
                }
                else -> {
                    keepAlive = false
                    _state.value = _state.value.copy(
                        isListening = false,
                        rmsNormalized = 0f,
                        errorMessage = "Voice capture paused (code $error).",
                    )
                }
            }
        }

        override fun onResults(results: Bundle?) {
            val chunk = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()?.trim().orEmpty()
            if (chunk.isNotEmpty()) {
                val prev = _state.value.committedTranscript
                val next = if (prev.isBlank()) chunk else "$prev $chunk"
                _state.value = _state.value.copy(committedTranscript = next, partialTranscript = "")
            }
            scheduleRestart(isSilence = chunk.isEmpty())
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val chunk = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()?.trim().orEmpty()
            _state.value = _state.value.copy(partialTranscript = chunk)
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
