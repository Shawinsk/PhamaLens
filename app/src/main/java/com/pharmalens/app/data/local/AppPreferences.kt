package com.pharmalens.app.data.local

import android.content.Context
import com.pharmalens.app.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val pharmacistName: String = "Sarah Jenkins, RPh",
    val soundEnabled: Boolean = true,
    val geminiApiKey: String = BuildConfig.GEMINI_API_KEY
) {
    val isGeminiConfigured: Boolean get() = geminiApiKey.isNotBlank()
}

/**
 * Persists counter preferences and optional Live AI key locally on device.
 */
class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("pharmalens_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load(): AppSettings = AppSettings(
        pharmacistName = prefs.getString(KEY_PHARMACIST, "Sarah Jenkins, RPh") ?: "Sarah Jenkins, RPh",
        soundEnabled = prefs.getBoolean(KEY_SOUND, true),
        geminiApiKey = prefs.getString(KEY_GEMINI, BuildConfig.GEMINI_API_KEY) ?: BuildConfig.GEMINI_API_KEY
    )

    fun updateSettings(
        pharmacistName: String,
        soundEnabled: Boolean,
        geminiApiKey: String
    ) {
        prefs.edit()
            .putString(KEY_PHARMACIST, pharmacistName.trim().ifEmpty { "Pharmacist on Duty" })
            .putBoolean(KEY_SOUND, soundEnabled)
            .putString(KEY_GEMINI, geminiApiKey.trim())
            .apply()
        _settings.value = load()
    }

    fun toggleSound(): Boolean {
        val next = !_settings.value.soundEnabled
        prefs.edit().putBoolean(KEY_SOUND, next).apply()
        _settings.value = load()
        return next
    }

    private companion object {
        const val KEY_PHARMACIST = "pharmacist_name"
        const val KEY_SOUND = "sound_enabled"
        const val KEY_GEMINI = "gemini_api_key"
    }
}
