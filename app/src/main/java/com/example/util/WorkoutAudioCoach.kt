package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class AudioCoachFrequency(val label: String) {
    ALL_CUES("All Cues"),
    TRANSITIONS_ONLY("Transitions Only"),
    MINIMAL("Minimal")
}

data class WorkoutAudioState(
    val voiceEnabled: Boolean = true,
    val isMuted: Boolean = false,
    val isPaused: Boolean = false,
    val isSpeaking: Boolean = false,
    val frequency: AudioCoachFrequency = AudioCoachFrequency.ALL_CUES,
    val volume: Float = 0.85f,
    val selectedLanguage: Locale = Locale.US,
    val selectedVoiceName: String = "System Default",
    val ttsAvailable: Boolean = true,
    val lastSpokenCue: String = "",
    val statusNote: String = "Visual cues always active; toggle voice anytime."
)

/**
 * Safe TTS wrapper for guided workout and Yoga voice coaching.
 * Never blocks workouts if TTS is missing or muted: visual text cues always remain active.
 */
class WorkoutAudioCoach(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _state = MutableStateFlow(WorkoutAudioState())
    val state: StateFlow<WorkoutAudioState> = _state.asStateFlow()

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var focusRequest: AudioFocusRequest? = null

    init {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts
                    val langOk = engine?.setLanguage(_state.value.selectedLanguage)
                    val available = langOk != TextToSpeech.LANG_MISSING_DATA &&
                        langOk != TextToSpeech.LANG_NOT_SUPPORTED
                    ttsReady = available
                    engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _state.value = _state.value.copy(isSpeaking = true)
                        }

                        override fun onDone(utteranceId: String?) {
                            _state.value = _state.value.copy(isSpeaking = false)
                            abandonFocus()
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _state.value = _state.value.copy(isSpeaking = false)
                            abandonFocus()
                        }
                    })
                    _state.value = _state.value.copy(
                        ttsAvailable = available,
                        statusNote = if (available) "Audio coach ready" else "Text-only mode (TTS language unavailable)"
                    )
                } else {
                    ttsReady = false
                    _state.value = _state.value.copy(
                        ttsAvailable = false,
                        statusNote = "Text-only mode (TTS unavailable on device)"
                    )
                }
            }
        } catch (_: Exception) {
            ttsReady = false
            _state.value = _state.value.copy(
                ttsAvailable = false,
                statusNote = "Text-only mode active"
            )
        }
    }

    fun setVoiceEnabled(enabled: Boolean) {
        if (!enabled) stopSpeaking()
        _state.value = _state.value.copy(
            voiceEnabled = enabled,
            statusNote = if (enabled) "Voice guidance ON" else "Text-only guidance active"
        )
    }

    fun toggleMute() {
        val next = !_state.value.isMuted
        if (next) stopSpeaking()
        _state.value = _state.value.copy(
            isMuted = next,
            statusNote = if (next) "Audio muted" else "Audio unmuted"
        )
    }

    fun setPaused(paused: Boolean) {
        if (paused) stopSpeaking()
        _state.value = _state.value.copy(isPaused = paused)
    }

    fun setFrequency(frequency: AudioCoachFrequency) {
        _state.value = _state.value.copy(frequency = frequency)
    }

    fun setVolume(volume: Float) {
        _state.value = _state.value.copy(volume = volume.coerceIn(0f, 1f))
    }

    fun setLanguage(locale: Locale) {
        val res = tts?.setLanguage(locale)
        val ok = res != null && res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
        _state.value = _state.value.copy(
            selectedLanguage = locale,
            ttsAvailable = ok,
            statusNote = if (ok) "Language: ${locale.displayLanguage}" else "Language unavailable — using text cues"
        )
    }

    fun getAvailableVoices(): List<Voice> {
        return try {
            tts?.voices?.filter { it.locale.language == _state.value.selectedLanguage.language }?.take(6) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun selectVoice(voice: Voice) {
        try {
            tts?.voice = voice
            _state.value = _state.value.copy(selectedVoiceName = voice.name)
        } catch (_: Exception) {}
    }

    fun speakTransition(text: String) = speakCue(text, isTransition = true)

    fun speakFormOrBreathCue(text: String) = speakCue(text, isTransition = false)

    private fun speakCue(text: String, isTransition: Boolean) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val cur = _state.value
        // Always update visual transcript regardless of audio state
        _state.value = cur.copy(lastSpokenCue = clean)

        if (!cur.voiceEnabled || cur.isMuted || cur.isPaused || !cur.ttsAvailable || !ttsReady) {
            return
        }
        when (cur.frequency) {
            AudioCoachFrequency.MINIMAL -> if (!isTransition) return
            AudioCoachFrequency.TRANSITIONS_ONLY -> if (!isTransition) return
            AudioCoachFrequency.ALL_CUES -> Unit
        }
        requestFocus()
        try {
            val params = android.os.Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, cur.volume)
            }
            tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, params, "workout_${System.currentTimeMillis()}")
        } catch (_: Exception) {
            _state.value = _state.value.copy(isSpeaking = false)
        }
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Exception) {}
        _state.value = _state.value.copy(isSpeaking = false)
        abandonFocus()
    }

    fun shutdown() {
        stopSpeaking()
        try {
            tts?.shutdown()
        } catch (_: Exception) {}
        tts = null
        ttsReady = false
    }

    private fun requestFocus() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .build()
                focusRequest = req
                audioManager?.requestAudioFocus(req)
            }
        } catch (_: Exception) {}
    }

    private fun abandonFocus() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { audioManager?.abandonAudioFocusRequest(it) }
                focusRequest = null
            }
        } catch (_: Exception) {}
    }
}
