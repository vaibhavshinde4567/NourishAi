package com.example.util

import com.example.BuildConfig

/**
 * Resolves the Vapi Public API Key injected into BuildConfig at build time by the
 * Secrets Gradle Plugin from Google AI Studio Secrets (.env / VAPI_API_KEY).
 *
 * Security guarantees:
 * - Never hardcodes or commits an API key in source code.
 * - Never logs, prints, or returns raw placeholder tokens as live credentials.
 * - Never synthesizes or creates fallback API keys.
 */
object VapiSdkConfig {
    const val PLACEHOLDER_VALUE = "VAPI_API_KEY_DEFAULT_VALUE"
    const val ASSISTANT_ID = "2d005c45-aa43-4fc0-82c2-16fce684b24c"

    /**
     * Returns the runtime Vapi Public API Key from `BuildConfig.VAPI_API_KEY`,
     * or `null` if the secret has not been populated in Google AI Studio Secrets / `.env`.
     */
    fun resolvePublicApiKey(rawBuildConfigValue: String = BuildConfig.VAPI_API_KEY): String? {
        val trimmed = rawBuildConfigValue.trim()
        if (trimmed.isEmpty() ||
            trimmed == PLACEHOLDER_VALUE ||
            trimmed.equals("null", ignoreCase = true)
        ) {
            return null
        }
        return trimmed
    }

    fun isConfigured(rawBuildConfigValue: String = BuildConfig.VAPI_API_KEY): Boolean {
        return resolvePublicApiKey(rawBuildConfigValue) != null
    }
}
