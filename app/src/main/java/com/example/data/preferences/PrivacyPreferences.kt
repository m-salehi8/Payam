package com.example.data.preferences

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PrivacySettings(
    val isGeminiEnabled: Boolean = true,
    val allowGeminiForSensitive: Boolean = false
)

class PrivacyPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("payamyar_privacy_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<PrivacySettings> = _settings.asStateFlow()

    private fun load(): PrivacySettings {
        return PrivacySettings(
            isGeminiEnabled = prefs.getBoolean(KEY_GEMINI_ENABLED, true),
            allowGeminiForSensitive = prefs.getBoolean(KEY_ALLOW_SENSITIVE, false)
        )
    }

    fun setGeminiEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GEMINI_ENABLED, enabled).apply()
        _settings.value = _settings.value.copy(isGeminiEnabled = enabled)
    }

    fun setAllowGeminiForSensitive(allowed: Boolean) {
        prefs.edit().putBoolean(KEY_ALLOW_SENSITIVE, allowed).apply()
        _settings.value = _settings.value.copy(allowGeminiForSensitive = allowed)
    }

    companion object {
        private const val KEY_GEMINI_ENABLED = "gemini_enabled"
        private const val KEY_ALLOW_SENSITIVE = "allow_gemini_sensitive"
    }
}
