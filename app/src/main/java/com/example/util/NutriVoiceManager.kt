package com.example.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

enum class VoicePhase {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING,
    ERROR
}

data class VoiceSessionState(
    val phase: VoicePhase = VoicePhase.IDLE,
    val statusMessage: String = "Tap Start to speak with Nutri",
    val partialTranscript: String = "",
    val finalTranscript: String = "",
    val lastSpokenResponse: String = "",
    val errorMessage: String? = null,
    val isMuted: Boolean = false,
    val isTtsReady: Boolean = false
)

/**
 * Bidirectional turn-based voice manager for Nutri AI:
 * - Captures speech with Android SpeechRecognizer (with RECORD_AUDIO check)
 * - Requests AudioFocus cleanly during listening/speaking and releases afterward
 * - Speaks streamed responses via TextToSpeech with interrupt, replay, and mute support
 * - Degrades honestly to readable chat + retry when STT/TTS is unavailable
 */
class NutriVoiceManager(
    context: Context,
    private val onRecognizedQuery: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _state = MutableStateFlow(VoiceSessionState())
    val state: StateFlow<VoiceSessionState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var focusRequest: AudioFocusRequest? = null

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(appContext) { status ->
                val engine = tts
                if (status == TextToSpeech.SUCCESS && engine != null) {
                    val langResult = engine.setLanguage(Locale.getDefault())
                    val supported = langResult != TextToSpeech.LANG_MISSING_DATA &&
                        langResult != TextToSpeech.LANG_NOT_SUPPORTED
                    if (!supported) {
                        engine.setLanguage(Locale.US)
                    }
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _state.value = _state.value.copy(
                                phase = VoicePhase.SPEAKING,
                                statusMessage = "Nutri is speaking (tap Interrupt anytime)..."
                            )
                        }

                        override fun onDone(utteranceId: String?) {
                            abandonFocus()
                            if (_state.value.phase == VoicePhase.SPEAKING) {
                                _state.value = _state.value.copy(
                                    phase = VoicePhase.IDLE,
                                    statusMessage = "Tap Mic to ask another question"
                                )
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            abandonFocus()
                            _state.value = _state.value.copy(
                                phase = VoicePhase.IDLE,
                                statusMessage = "Audio playback unavailable — response displayed in chat."
                            )
                        }
                    })
                    _state.value = _state.value.copy(isTtsReady = true)
                } else {
                    _state.value = _state.value.copy(isTtsReady = false)
                }
            }
        } catch (_: Throwable) {
            _state.value = _state.value.copy(isTtsReady = false)
        }
    }

    fun hasRecordPermission(): Boolean {
        return try {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
    }

    fun startListening() {
        if (!hasRecordPermission()) {
            _state.value = _state.value.copy(
                phase = VoicePhase.ERROR,
                errorMessage = "Microphone permission is required for voice chat.",
                statusMessage = "Microphone permission required"
            )
            return
        }

        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _state.value = _state.value.copy(
                phase = VoicePhase.ERROR,
                errorMessage = "Speech recognition service is unavailable on this device. You can type your question below.",
                statusMessage = "Speech input unavailable"
            )
            return
        }

        interruptSpeaking()
        requestFocus()

        try {
            speechRecognizer?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(
                        phase = VoicePhase.LISTENING,
                        errorMessage = null,
                        partialTranscript = "",
                        statusMessage = "Listening... speak clearly"
                    )
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    if (_state.value.phase == VoicePhase.LISTENING) {
                        _state.value = _state.value.copy(
                            phase = VoicePhase.PROCESSING,
                            statusMessage = "Finishing speech recognition..."
                        )
                    }
                }

                override fun onError(error: Int) {
                    abandonFocus()
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error occurred."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission was denied."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Network error during speech recognition. Check connection and retry."
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                            "No speech detected. Tap Start and speak closer to the mic."
                        else -> "Speech recognition error (code $error). Tap Retry or type below."
                    }
                    _state.value = _state.value.copy(
                        phase = VoicePhase.ERROR,
                        errorMessage = msg,
                        statusMessage = "Could not capture speech"
                    )
                }

                override fun onResults(results: Bundle?) {
                    abandonFocus()
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (spoken.isBlank()) {
                        _state.value = _state.value.copy(
                            phase = VoicePhase.ERROR,
                            errorMessage = "No words recognized. Tap Retry or type your question.",
                            statusMessage = "No speech recognized"
                        )
                    } else {
                        _state.value = _state.value.copy(
                            phase = VoicePhase.PROCESSING,
                            partialTranscript = spoken,
                            finalTranscript = spoken,
                            errorMessage = null,
                            statusMessage = "Heard: \"$spoken\" • Asking Nutri..."
                        )
                        onRecognizedQuery(spoken)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotEmpty()) {
                        _state.value = _state.value.copy(partialTranscript = partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            _state.value = _state.value.copy(
                phase = VoicePhase.LISTENING,
                errorMessage = null,
                statusMessage = "Initializing microphone..."
            )
            recognizer.startListening(intent)
        } catch (t: Throwable) {
            abandonFocus()
            _state.value = _state.value.copy(
                phase = VoicePhase.ERROR,
                errorMessage = t.localizedMessage ?: "Failed starting speech recognizer.",
                statusMessage = "Voice input failed"
            )
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Throwable) {
        }
        if (_state.value.phase == VoicePhase.LISTENING) {
            _state.value = _state.value.copy(
                phase = VoicePhase.IDLE,
                statusMessage = "Listening stopped"
            )
        }
    }

    fun speakResponse(rawText: String) {
        val cleaned = rawText
            .replace(Regex("[#*_`>]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isEmpty()) return

        _state.value = _state.value.copy(lastSpokenResponse = cleaned)

        if (_state.value.isMuted) {
            _state.value = _state.value.copy(
                phase = VoicePhase.IDLE,
                statusMessage = "Muted · Response ready in chat"
            )
            return
        }

        val engine = tts
        if (engine == null || !_state.value.isTtsReady) {
            _state.value = _state.value.copy(
                phase = VoicePhase.IDLE,
                statusMessage = "Voice playback unavailable — read response in chat below."
            )
            return
        }

        requestFocus()
        val id = UUID.randomUUID().toString()
        _state.value = _state.value.copy(
            phase = VoicePhase.SPEAKING,
            statusMessage = "Speaking response..."
        )
        engine.speak(cleaned.take(1500), TextToSpeech.QUEUE_FLUSH, null, id)
    }

    fun interruptSpeaking() {
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
        abandonFocus()
        if (_state.value.phase == VoicePhase.SPEAKING) {
            _state.value = _state.value.copy(
                phase = VoicePhase.IDLE,
                statusMessage = "Playback stopped · Tap Mic to speak"
            )
        }
    }

    fun replayLastResponse() {
        val last = _state.value.lastSpokenResponse
        if (last.isNotBlank()) {
            speakResponse(last)
        }
    }

    fun toggleMute() {
        val nextMuted = !_state.value.isMuted
        if (nextMuted) {
            interruptSpeaking()
        }
        _state.value = _state.value.copy(
            isMuted = nextMuted,
            statusMessage = if (nextMuted) "Voice output muted" else "Voice output unmuted"
        )
    }

    fun notifyProcessingError(message: String) {
        abandonFocus()
        _state.value = _state.value.copy(
            phase = VoicePhase.ERROR,
            errorMessage = message,
            statusMessage = "Voice turn failed — tap Retry or use text chat"
        )
    }

    fun release() {
        try {
            speechRecognizer?.destroy()
        } catch (_: Throwable) {
        } finally {
            speechRecognizer = null
        }
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Throwable) {
        } finally {
            tts = null
        }
        abandonFocus()
    }

    private fun requestFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .build()
                    .also { focusRequest = it }
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            }
        } catch (_: Throwable) {
        }
    }

    private fun abandonFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        } catch (_: Throwable) {
        }
    }
}
