package com.xtgxiso.guitartuner.data

import android.content.Context

/**
 * 设置存储：使用系统 SharedPreferences，不引入 DataStore 依赖，控制包体。
 * 所有数据仅存本机，退出应用不会残留后台进程。
 */
class SettingsRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("tuner_settings", Context.MODE_PRIVATE)

    /** A4 基准音，默认 440Hz，范围 430–450Hz */
    var referenceA4: Float
        get() = prefs.getFloat(KEY_A4, 440f).coerceIn(430f, 450f)
        set(value) = prefs.edit().putFloat(KEY_A4, value.coerceIn(430f, 450f)).apply()

    var themeMode: ThemeMode
        get() = ThemeMode.entries.getOrElse(prefs.getInt(KEY_THEME, 0)) { ThemeMode.SYSTEM }
        set(value) = prefs.edit().putInt(KEY_THEME, value.ordinal).apply()

    var sensitivity: Sensitivity
        get() = Sensitivity.entries.getOrElse(prefs.getInt(KEY_SENSITIVITY, 1)) { Sensitivity.MEDIUM }
        set(value) = prefs.edit().putInt(KEY_SENSITIVITY, value.ordinal).apply()

    var tuningMode: TuningMode
        get() = TuningMode.entries.getOrElse(prefs.getInt(KEY_MODE, 0)) { TuningMode.AUTO }
        set(value) = prefs.edit().putInt(KEY_MODE, value.ordinal).apply()

    /** 手动选弦模式下的目标弦号，默认 6 弦 */
    var manualString: Int
        get() = prefs.getInt(KEY_MANUAL_STRING, 6).coerceIn(1, 6)
        set(value) = prefs.edit().putInt(KEY_MANUAL_STRING, value.coerceIn(1, 6)).apply()

    companion object {
        private const val KEY_A4 = "a4"
        private const val KEY_THEME = "theme"
        private const val KEY_SENSITIVITY = "sensitivity"
        private const val KEY_MODE = "mode"
        private const val KEY_MANUAL_STRING = "manual_string"
    }
}
