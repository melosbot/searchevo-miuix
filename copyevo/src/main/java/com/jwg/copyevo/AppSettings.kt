package com.jwg.copyevo

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class CopyEvoThemeMode(val storageKey: String, val label: String) {
    SYSTEM("system", "跟随系统"),
    LIGHT("light", "浅色"),
    DARK("dark", "深色"),
    MONET_SYSTEM("monet_system", "动态取色（跟随壁纸）"),
    ;

    companion object {
        fun fromKey(key: String?, default: CopyEvoThemeMode = SYSTEM): CopyEvoThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: default
    }
}

data class CopyEvoPrefsSnapshot(
    val modelProfile: OcrModelProfile = OcrModelProfile.LITE,
    val ocrMode: OcrMode = OcrMode.NORMAL,
    val experimentalSpeed: Boolean = AppSettings.DEFAULT_EXPERIMENTAL_SPEED,
    val fileLogging: Boolean = AppSettings.DEFAULT_FILE_LOGGING,
    val themeMode: CopyEvoThemeMode = CopyEvoThemeMode.SYSTEM,
)

object AppSettings {
    private const val PREFS_NAME = "copyevo_settings"
    private const val KEY_EXPERIMENTAL_SPEED = "experimental_speed"
    private const val KEY_FILE_LOGGING = "file_logging"
    private const val KEY_OCR_MODE = "ocr_mode"
    private const val KEY_OCR_MODEL_PROFILE = "ocr_model_profile"
    private const val KEY_THEME_MODE = "theme_mode"

    // Low-power defaults: disable FP16/NNAPI probing & continuous Downloads log file creation by default.
    const val DEFAULT_EXPERIMENTAL_SPEED = false
    const val DEFAULT_FILE_LOGGING = false

    private val _state = MutableStateFlow<CopyEvoPrefsSnapshot?>(null)

    fun stateFlow(context: Context): StateFlow<CopyEvoPrefsSnapshot> {
        if (_state.value == null) {
            _state.value = readSnapshot(context)
        }
        @Suppress("UNCHECKED_CAST")
        return _state.asStateFlow() as StateFlow<CopyEvoPrefsSnapshot>
    }

    fun readSnapshot(context: Context): CopyEvoPrefsSnapshot = CopyEvoPrefsSnapshot(
        modelProfile = getOcrModelProfile(context),
        ocrMode = getOcrMode(context),
        experimentalSpeed = isExperimentalSpeedEnabled(context),
        fileLogging = isFileLoggingEnabled(context),
        themeMode = getThemeMode(context),
    )

    fun isExperimentalSpeedEnabled(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_EXPERIMENTAL_SPEED, DEFAULT_EXPERIMENTAL_SPEED)
    }

    fun setExperimentalSpeedEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_EXPERIMENTAL_SPEED, enabled).apply()
        _state.value = readSnapshot(context)
    }

    fun getOcrMode(context: Context): OcrMode {
        val key = prefs(context).getString(KEY_OCR_MODE, OcrMode.NORMAL.storageKey)
        return OcrMode.fromKey(key)
    }

    fun setOcrMode(context: Context, mode: OcrMode) {
        prefs(context).edit().putString(KEY_OCR_MODE, mode.storageKey).apply()
        _state.value = readSnapshot(context)
    }

    fun getOcrModelProfile(context: Context): OcrModelProfile {
        val key = prefs(context).getString(KEY_OCR_MODEL_PROFILE, OcrModelProfile.LITE.storageKey)
        return OcrModelProfile.resolveAvailable(OcrModelProfile.fromKey(key))
    }

    fun setOcrModelProfile(context: Context, profile: OcrModelProfile) {
        val resolved = OcrModelProfile.resolveAvailable(profile)
        prefs(context).edit().putString(KEY_OCR_MODEL_PROFILE, resolved.storageKey).apply()
        _state.value = readSnapshot(context)
    }

    fun isFileLoggingEnabled(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_FILE_LOGGING, DEFAULT_FILE_LOGGING)
    }

    fun setFileLoggingEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_FILE_LOGGING, enabled).apply()
        _state.value = readSnapshot(context)
    }

    fun getThemeMode(context: Context): CopyEvoThemeMode {
        val key = prefs(context).getString(KEY_THEME_MODE, CopyEvoThemeMode.SYSTEM.storageKey)
        return CopyEvoThemeMode.fromKey(key)
    }

    fun setThemeMode(context: Context, mode: CopyEvoThemeMode) {
        prefs(context).edit().putString(KEY_THEME_MODE, mode.storageKey).apply()
        _state.value = readSnapshot(context)
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )
}
