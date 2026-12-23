package com.example

import com.example.ui.screens.VoiceCoachEventReducer
import com.example.ui.screens.VoiceCoachPhase
import com.example.ui.screens.VoiceCoachUiState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCoachSanitizerTest {

    private val forbiddenTerms = listOf(
        "vapi",
        "gemini",
        "webrtc",
        "sdk",
        "vapi_api_key",
        "powered",
        "ai studio",
        "chatbot"
    )

    @Test
    fun allVoiceCoachPhasesExposeZeroVendorOrSdkBranding() {
        VoiceCoachPhase.entries.forEach { phase ->
            val combined = "${phase.statusLabel} ${phase.helperSubtitle}".lowercase()
            forbiddenTerms.forEach { term ->
                assertFalse(
                    "Phase ${phase.name} leaked forbidden term '$term' in: $combined",
                    combined.contains(term)
                )
            }
        }
    }

    @Test
    fun applySdkEventErrorSanitizesVendorAndSdkStrings() {
        val rawNoise = "Vapi Web SDK WebRTC GEMINI VAPI_API_KEY powered by Google AI Studio Secrets chatbot failed"
        val updated = VoiceCoachEventReducer.applySdkEvent(
            current = VoiceCoachUiState(),
            eventType = "error",
            payload = rawNoise,
            hasMicPermission = true,
            isSecretConfigured = true
        )

        val err = updated.errorMessage
        val guidance = updated.reconnectionGuidance
        assertNotNull(err)
        assertNotNull(guidance)
        assertTrue(err!!.isNotBlank())
        assertTrue(guidance!!.isNotBlank())

        val combined = "$err $guidance".lowercase()
        forbiddenTerms.forEach { term ->
            assertFalse(
                "Sanitized error leaked forbidden term '$term' in: $combined",
                combined.contains(term)
            )
        }
    }

    @Test
    fun applySdkEventErrorWithoutSecretProvidesSafeGuidance() {
        val updated = VoiceCoachEventReducer.applySdkEvent(
            current = VoiceCoachUiState(),
            eventType = "error",
            payload = "Missing VAPI_API_KEY in Google AI Studio Secrets for Vapi Web SDK",
            hasMicPermission = true,
            isSecretConfigured = false
        )

        val combined = "${updated.errorMessage.orEmpty()} ${updated.reconnectionGuidance.orEmpty()}".lowercase()
        forbiddenTerms.forEach { term ->
            assertFalse(
                "Unconfigured guidance leaked forbidden term '$term' in: $combined",
                combined.contains(term)
            )
        }
    }
}
