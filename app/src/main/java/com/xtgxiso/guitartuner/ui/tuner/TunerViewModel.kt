package com.xtgxiso.guitartuner.ui.tuner

import android.app.Application
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import com.xtgxiso.guitartuner.AppContainer
import com.xtgxiso.guitartuner.audio.TuningEngine
import com.xtgxiso.guitartuner.data.TuningMode
import com.xtgxiso.guitartuner.service.TunerForegroundService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 调音页 ViewModel：只负责 UI 状态与指令，音频细节全部下沉到 TuningEngine */
class TunerViewModel(app: Application) : AndroidViewModel(app) {

    private val settings = AppContainer.settings

    private val _mode = MutableStateFlow(settings.tuningMode)
    val mode: StateFlow<TuningMode> = _mode.asStateFlow()

    private val _manualString = MutableStateFlow(settings.manualString)
    val manualString: StateFlow<Int> = _manualString.asStateFlow()

    val reading = TuningEngine.readings
    val engineState = TuningEngine.state
    val error = TuningEngine.error

    init {
        syncEngine()
    }

    /** 设置变更后同步给引擎，保证设置页改动立即生效 */
    fun syncEngine() {
        TuningEngine.configure(
            settings.referenceA4,
            settings.sensitivity,
            settings.tuningMode,
            settings.manualString
        )
    }

    fun startTuning() {
        ContextCompat.startForegroundService(
            getApplication(), TunerForegroundService.startIntent(getApplication())
        )
    }

    fun stopTuning() {
        getApplication<Application>().stopService(TunerForegroundService.stopIntent(getApplication()))
    }

    fun setMode(value: TuningMode) {
        settings.tuningMode = value
        _mode.value = value
        syncEngine()
    }

    fun selectString(number: Int) {
        settings.manualString = number
        _manualString.value = number
        syncEngine()
    }
}
