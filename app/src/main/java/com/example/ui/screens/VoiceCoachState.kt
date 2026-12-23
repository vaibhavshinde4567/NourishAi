package com.example.ui.screens

import org.json.JSONObject
import java.util.Locale

/**
 * Distinct interaction phases for the dedicated Vapi AI Voice Coach experience.
 */
enum class VoiceCoachPhase(
    val statusLabel: String,
    val helperSubtitle: String
) {
    IDLE(
        statusLabel = "Ready",
        helperSubtitle = "Tap Start Conversation to speak live with your AI nutrition coach."
    ),
    PERMISSION_REQUIRED(
        statusLabel = "Mic Needed",
        helperSubtitle = "Allow microphone access so your AI Voice Coach can hear you."
    ),
    CONNECTING(
        statusLabel = "Connecting",
        helperSubtitle = "Establishing encrypted live voice channel..."
    ),
    LISTENING(
        statusLabel = "Listening",
        helperSubtitle = "Listening for your voice. Speak naturally whenever you're ready."
    ),
    THINKING(
        statusLabel = "Thinking",
        helperSubtitle = "Processing your question and preparing guidance..."
    ),
    SPEAKING(
        statusLabel = "Speaking",
        helperSubtitle = "Your AI Voice Coach is speaking. You can interrupt naturally."
    ),
    ERROR(
        statusLabel = "Connection Issue",
        helperSubtitle = "Unable to maintain the voice session. Review guidance below and retry."
    )
}

data class VoiceTranscriptEntry(
    val id: String,
    val role: String, // "user" or "assistant"
    val text: String,
    val isPartial: Boolean = false
)

data class VoiceCoachUiState(
    val phase: VoiceCoachPhase = VoiceCoachPhase.IDLE,
    val isCallActive: Boolean = false,
    val isMuted: Boolean = false,
    val isSdkLoaded: Boolean = false,
    val volumeLevel: Float = 0f,
    val durationSeconds: Long = 0L,
    val transcripts: List<VoiceTranscriptEntry> = emptyList(),
    val errorMessage: String? = null,
    val reconnectionGuidance: String? = null
)

object VoiceCoachEventReducer {

    fun formatDuration(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val minutes = safe / 60L
        val seconds = safe % 60L
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    fun sanitizeVoiceErrorMessage(raw: String): String {
        val cleaned = raw.trim()
            .replace(Regex("\\[object\\s+Object\\]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("@?vapi[-\\s_]*(ai/web|web|sdk|api|assistant|public|key)?", RegexOption.IGNORE_CASE), "voice")
            .replace(Regex("\\bwebrtc\\b", RegexOption.IGNORE_CASE), "live audio")
            .replace(Regex("\\bgemini\\b", RegexOption.IGNORE_CASE), "Nutri")
            .replace(Regex("\\bchatbot\\b", RegexOption.IGNORE_CASE), "coach")
            .replace(Regex("\\bpowered(\\s+by)?\\b", RegexOption.IGNORE_CASE), "")
            .replace(Regex("vapi_api_key|google ai studio secrets|buildconfig\\.[a-z0-9_]+|assistant id", RegexOption.IGNORE_CASE), "voice configuration")
            .replace(Regex("\\bsdk\\b", RegexOption.IGNORE_CASE), "service")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
        return cleaned.ifBlank { "Unable to establish live voice session." }
    }

    fun buildReconnectionGuidance(
        rawError: String,
        hasMicPermission: Boolean,
        isSecretConfigured: Boolean
    ): String {
        val lower = rawError.lowercase(Locale.US)
        return when {
            !isSecretConfigured ->
                "Live voice coaching is temporarily unavailable for this build. Ensure voice service configuration is enabled and try again."
            !hasMicPermission || lower.contains("permission") || lower.contains("notallowed") || lower.contains("microphone") ->
                "Enable microphone permission for Nourish AI in Android Settings, then tap Reconnect."
            lower.contains("401") || lower.contains("403") || lower.contains("unauthorized") || lower.contains("invalid") ->
                "Unable to verify live voice credentials. Please retry in a moment or switch to text coaching."
            lower.contains("network") || lower.contains("fetch") || lower.contains("import") || lower.contains("ice") || lower.contains("webrtc") || lower.contains("timeout") ->
                "Check your internet connection or network firewall for live audio and retry connecting."
            else ->
                "Ensure your network and microphone are active, then tap Start Conversation to reconnect."
        }
    }

    /**
     * Pure state reducer mapping authentic `@vapi-ai/web` SDK events to UI state.
     * Never invents dummy responses or synthetic transcript bubbles.
     */
    fun applySdkEvent(
        current: VoiceCoachUiState,
        eventType: String,
        payload: String,
        hasMicPermission: Boolean = true,
        isSecretConfigured: Boolean = true
    ): VoiceCoachUiState {
        return when (eventType) {
            "sdk-loaded" -> current.copy(isSdkLoaded = true)

            "call-start" -> current.copy(
                phase = VoiceCoachPhase.LISTENING,
                isCallActive = true,
                isSdkLoaded = true,
                isMuted = false,
                volumeLevel = 0f,
                durationSeconds = 0L,
                errorMessage = null,
                reconnectionGuidance = null
            )

            "call-end" -> current.copy(
                phase = if (current.phase == VoiceCoachPhase.ERROR) VoiceCoachPhase.ERROR else VoiceCoachPhase.IDLE,
                isCallActive = false,
                isMuted = false,
                volumeLevel = 0f,
                transcripts = current.transcripts.map { it.copy(isPartial = false) }
            )

            "speech-start" -> {
                if (!current.isCallActive) current
                else current.copy(phase = VoiceCoachPhase.SPEAKING)
            }

            "speech-end" -> {
                if (!current.isCallActive) current
                else current.copy(
                    phase = VoiceCoachPhase.LISTENING,
                    volumeLevel = 0f
                )
            }

            "volume-level" -> {
                val vol = payload.toFloatOrNull()?.coerceIn(0f, 1f) ?: current.volumeLevel
                current.copy(volumeLevel = if (current.isCallActive) vol else 0f)
            }

            "thinking" -> {
                if (!current.isCallActive) current
                else current.copy(phase = VoiceCoachPhase.THINKING)
            }

            "transcript" -> {
                val obj = runCatching { JSONObject(payload) }.getOrNull() ?: return current
                val roleRaw = obj.optString("role", "assistant").lowercase(Locale.US)
                val role = if (roleRaw == "user") "user" else "assistant"
                val text = obj.optString("text", "").trim()
                if (text.isEmpty()) return current
                val isPartial = obj.optBoolean("isPartial", false)

                val updatedList = updateTranscriptList(
                    existing = current.transcripts,
                    role = role,
                    text = text,
                    isPartial = isPartial
                )
                val nextPhase = when {
                    !current.isCallActive -> current.phase
                    role == "user" && !isPartial -> VoiceCoachPhase.THINKING
                    role == "assistant" -> VoiceCoachPhase.SPEAKING
                    else -> VoiceCoachPhase.LISTENING
                }
                current.copy(
                    transcripts = updatedList,
                    phase = nextPhase
                )
            }

            "muted" -> {
                val muted = payload.equals("true", ignoreCase = true)
                current.copy(isMuted = muted)
            }

            "error" -> {
                val cleanMsg = sanitizeVoiceErrorMessage(
                    payload.trim().ifBlank { "Live voice connection failed." }
                )
                val isPermissionIssue = !hasMicPermission ||
                    payload.contains("NotAllowedError", ignoreCase = true) ||
                    payload.contains("permission", ignoreCase = true)
                current.copy(
                    phase = if (isPermissionIssue) VoiceCoachPhase.PERMISSION_REQUIRED else VoiceCoachPhase.ERROR,
                    isCallActive = false,
                    volumeLevel = 0f,
                    errorMessage = cleanMsg,
                    reconnectionGuidance = buildReconnectionGuidance(
                        rawError = payload,
                        hasMicPermission = hasMicPermission,
                        isSecretConfigured = isSecretConfigured
                    )
                )
            }

            else -> current
        }
    }

    private fun updateTranscriptList(
        existing: List<VoiceTranscriptEntry>,
        role: String,
        text: String,
        isPartial: Boolean
    ): List<VoiceTranscriptEntry> {
        val last = existing.lastOrNull()
        return if (last != null && last.role == role && last.isPartial) {
            existing.dropLast(1) + last.copy(
                text = text,
                isPartial = isPartial
            )
        } else if (last != null && last.role == role && !last.isPartial && !isPartial && last.text == text) {
            existing
        } else {
            existing + VoiceTranscriptEntry(
                id = "${role}_${existing.size}_${text.hashCode()}",
                role = role,
                text = text,
                isPartial = isPartial
            )
        }
    }
}

/**
 * Isolated WebView HTML bridge for `@vapi-ai/web`.
 * Static markup contains ZERO secrets: `publicApiKey` and `assistantId` are injected
 * only into runtime memory via `evaluateJavascript` when starting a conversation.
 */
internal const val VAPI_VOICE_COACH_HTML = """
<!doctype html>
<html>
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Nourish AI Voice Coach Bridge</title>
</head>
<body style="margin:0;padding:0;background:transparent;">
<script type="module">
let vapiInstance = null;
let vapiCtorPromise = null;
let lastSpeechTimestamp = 0;

function extractErrorMessage(err) {
  if (err == null) return 'Live voice connection error';
  if (typeof err === 'string') {
    const trimmed = err.trim();
    return trimmed && trimmed !== '[object Object]' ? trimmed : 'Live voice connection error';
  }
  if (err instanceof Error && err.message) return String(err.message);
  if (typeof err === 'object') {
    if (typeof err.message === 'string' && err.message.trim() && err.message !== '[object Object]') return err.message.trim();
    if (err.error) {
      const nested = extractErrorMessage(err.error);
      if (nested && nested !== 'Live voice connection error') return nested;
    }
    if (typeof err.errorMsg === 'string' && err.errorMsg.trim()) return err.errorMsg.trim();
    if (typeof err.msg === 'string' && err.msg.trim()) return err.msg.trim();
    if (typeof err.reason === 'string' && err.reason.trim()) return err.reason.trim();
    if (typeof err.detail === 'string' && err.detail.trim()) return err.detail.trim();
    try {
      const s = JSON.stringify(err);
      if (s && s !== '{}') return s.slice(0, 260);
    } catch (_) {}
  }
  return 'Live voice connection error';
}

function emit(type, payload) {
  try {
    if (window.NourishVoiceCoachBridge && typeof window.NourishVoiceCoachBridge.onEvent === 'function') {
      window.NourishVoiceCoachBridge.onEvent(type, payload == null ? '' : String(payload));
    }
  } catch (_) {}
}

async function getVapiConstructor() {
  if (!vapiCtorPromise) {
    vapiCtorPromise = import('https://esm.sh/@vapi-ai/web')
      .then((mod) => {
        const Ctor = mod.default || mod.Vapi || mod;
        emit('sdk-loaded', 'ready');
        return Ctor;
      })
      .catch((err) => {
        vapiCtorPromise = null;
        throw err;
      });
  }
  return vapiCtorPromise;
}

window.startNourishVoiceCoach = async function(publicApiKey, assistantId) {
  try {
    if (!publicApiKey) {
      emit('error', 'Live voice service is not configured for this session.');
      return;
    }
    if (!assistantId) {
      emit('error', 'Voice coach profile is unavailable.');
      return;
    }

    const VapiCtor = await getVapiConstructor();
    if (vapiInstance) {
      try { await vapiInstance.stop(); } catch (_) {}
      vapiInstance = null;
    }

    // Secret passed strictly in runtime memory from BuildConfig.VAPI_API_KEY
    vapiInstance = new VapiCtor(publicApiKey);

    vapiInstance.on('call-start', () => {
      lastSpeechTimestamp = Date.now();
      emit('call-start', '');
    });

    vapiInstance.on('call-end', () => {
      emit('call-end', '');
    });

    vapiInstance.on('speech-start', () => {
      lastSpeechTimestamp = Date.now();
      emit('speech-start', '');
    });

    vapiInstance.on('speech-end', () => {
      lastSpeechTimestamp = Date.now();
      emit('speech-end', '');
    });

    vapiInstance.on('volume-level', (volume) => {
      const numeric = typeof volume === 'number' ? volume : Number(volume);
      if (!Number.isNaN(numeric)) {
        emit('volume-level', numeric.toFixed(3));
      }
    });

    vapiInstance.on('message', (msg) => {
      if (!msg || typeof msg !== 'object') return;

      if (msg.type === 'transcript' && typeof msg.transcript === 'string') {
        const text = msg.transcript.trim();
        if (text.length > 0) {
          emit('transcript', JSON.stringify({
            role: msg.role || 'assistant',
            text: text,
            isPartial: msg.transcriptType === 'partial'
          }));
        }
      } else if (msg.type === 'speech-update') {
        if (msg.role === 'assistant' && msg.status === 'started') {
          emit('speech-start', '');
        } else if (msg.role === 'assistant' && msg.status === 'stopped') {
          emit('speech-end', '');
        } else if (msg.role === 'user' && msg.status === 'stopped') {
          emit('thinking', '');
        }
      } else if (msg.type === 'model-output') {
        emit('thinking', '');
      }
    });

    vapiInstance.on('error', (err) => {
      console.error('[VoiceCoach] Runtime error:', err);
      emit('error', extractErrorMessage(err));
    });

    await vapiInstance.start(assistantId);
  } catch (e) {
    console.error('[VoiceCoach] Start error:', e);
    emit('error', extractErrorMessage(e));
  }
};

window.stopNourishVoiceCoach = async function() {
  if (vapiInstance) {
    try { await vapiInstance.stop(); } catch (_) {}
    vapiInstance = null;
  }
  emit('call-end', '');
};

window.setNourishVoiceCoachMuted = function(muted) {
  if (vapiInstance && typeof vapiInstance.setMuted === 'function') {
    try {
      vapiInstance.setMuted(Boolean(muted));
      emit('muted', String(Boolean(muted)));
    } catch (e) {
      emit('error', (e && e.message) ? e.message : 'Unable to update microphone mute state.');
    }
  }
};

window.destroyNourishVoiceCoach = async function() {
  if (vapiInstance) {
    try { await vapiInstance.stop(); } catch (_) {}
    vapiInstance = null;
  }
};

// Pre-warm the @vapi-ai/web module silently without opening mic
getVapiConstructor().catch(() => {});
</script>
</body>
</html>
"""
