package com.xtgxiso.guitartuner.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.xtgxiso.guitartuner.AppContainer
import com.xtgxiso.guitartuner.audio.TuningEngine
import com.xtgxiso.guitartuner.data.Sensitivity
import com.xtgxiso.guitartuner.data.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 设置页 ViewModel：所有改动立即落盘并同步到调音引擎 */
class SettingsViewModel(app: Application) : AndroidViewModel(app) {

    private val settings = AppContainer.settings

    private val _a4 = MutableStateFlow(settings.referenceA4)
    val a4: StateFlow<Float> = _a4.asStateFlow()

    private val _themeMode = MutableStateFlow(settings.themeMode)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _sensitivity = MutableStateFlow(settings.sensitivity)
    val sensitivity: StateFlow<Sensitivity> = _sensitivity.asStateFlow()

    fun setA4(value: Float) {
        val v = value.coerceIn(430f, 450f)
        settings.referenceA4 = v
        _a4.value = v
        syncEngine()
    }

    fun setThemeMode(value: ThemeMode) {
        settings.themeMode = value
        _themeMode.value = value
    }

    fun setSensitivity(value: Sensitivity) {
        settings.sensitivity = value
        _sensitivity.value = value
        syncEngine()
    }

    private fun syncEngine() {
        TuningEngine.configure(
            settings.referenceA4,
            settings.sensitivity,
            settings.tuningMode,
            settings.manualString
        )
    }
}
