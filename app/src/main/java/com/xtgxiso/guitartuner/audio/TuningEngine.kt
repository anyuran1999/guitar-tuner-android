package com.xtgxiso.guitartuner.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.xtgxiso.guitartuner.data.GuitarString
import com.xtgxiso.guitartuner.data.GuitarStrings
import com.xtgxiso.guitartuner.data.Sensitivity
import com.xtgxiso.guitartuner.data.TunerReading
import com.xtgxiso.guitartuner.data.TuningMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * 调音引擎（全局单例）：串联采集 → 降噪 → YIN 检测 → 弦匹配 → 读数发射。
 * 由前台服务持有生命周期，UI 只观察 StateFlow，不直接碰 AudioRecord。
 */
object TuningEngine {

    enum class EngineState { IDLE, RUNNING, PAUSED }

    private val source = MicrophoneAudioSource()
    private val detector = YinPitchDetector(threshold = 0.15f)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var loopJob: Job? = null
    private var focusManager: AudioFocusManager? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private val _readings = MutableStateFlow<TunerReading?>(null)
    val readings: StateFlow<TunerReading?> = _readings.asStateFlow()

    private val _state = MutableStateFlow(EngineState.IDLE)
    val state: StateFlow<EngineState> = _state.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // 配置由 UI 侧同步，Volatile 保证跨线程可见
    @Volatile var referenceA4: Float = 440f
    @Volatile var sensitivity: Sensitivity = Sensitivity.MEDIUM
    @Volatile var tuningMode: TuningMode = TuningMode.AUTO
    @Volatile var manualString: Int = 6

    private var smoothedFrequency = 0f

    fun configure(a4: Float, sensitivity: Sensitivity, mode: TuningMode, manualString: Int) {
        val modeChanged = mode != tuningMode || manualString != this.manualString
        referenceA4 = a4
        this.sensitivity = sensitivity
        tuningMode = mode
        this.manualString = manualString
        if (modeChanged) {
            smoothedFrequency = 0f
            _readings.value = null
        }
    }

    fun start(context: Context) {
        if (loopJob?.isActive == true) return
        if (ContextCompat.checkSelfPermission(
                context, Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            _error.value = "no_permission"
            return
        }
        _error.value = null

        // 音频焦点回调：让出/恢复采集
        val fm = AudioFocusManager(context.applicationContext)
        fm.onFocusLost = {
            if (loopJob?.isActive == true) {
                source.stop()
                _readings.value = null
                _state.value = EngineState.PAUSED
            }
        }
        fm.onFocusGained = {
            if (loopJob?.isActive == true) {
                ensureSourceStarted()
                _state.value = EngineState.RUNNING
            }
        }
        focusManager = fm

        // 低功耗锁：息屏时保持 CPU 唤醒以持续采样
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "GuitarTuner::Tuning")
        wakeLock?.acquire()

        // 先启动循环（焦点未就绪时空转），再申请焦点
        _state.value = EngineState.PAUSED
        loopJob = scope.launch { detectionLoop() }

        val focusGranted = fm.request()
        if (focusGranted) {
            // 已获焦：正常启动采集
            ensureSourceStarted()
            _state.value = EngineState.RUNNING
        } else {
            // 未获焦（延迟或被占用）：仍启动采集，等待 onFocusGained 回调切换为 RUNNING
            ensureSourceStarted()
            _state.value = EngineState.PAUSED
        }
    }

    private fun ensureSourceStarted() {
        try {
            source.start()
        } catch (e: Exception) {
            _error.value = "audio_init_failed"
        }
    }

    fun stop() {
        loopJob?.cancel()
        loopJob = null
        source.stop()
        focusManager?.abandon()
        focusManager = null
        if (wakeLock?.isHeld == true) wakeLock?.release()
        wakeLock = null
        smoothedFrequency = 0f
        _readings.value = null
        _state.value = EngineState.IDLE
    }

    private suspend fun detectionLoop() {
        while (currentCoroutineContext().isActive) {
            if (_state.value == EngineState.PAUSED) {
                delay(60)
                continue
            }

            val n = source.readFrame()
            if (n <= 0) {
                delay(8)
                continue
            }

            // 环境降噪：RMS 低于门限视为静音/背景噪声
            var sumSq = 0f
            var i = 0
            while (i < n) {
                val v = source.samples[i]
                sumSq += v * v
                i++
            }
            val rms = sqrt(sumSq / n)
            val noiseGate = when (sensitivity) {
                Sensitivity.LOW -> 0.018f
                Sensitivity.MEDIUM -> 0.008f
                Sensitivity.HIGH -> 0.003f
            }
            if (rms < noiseGate) {
                _readings.value = null
                delay(10)
                continue
            }

            val result = detector.detect(source.samples, MicrophoneAudioSource.SAMPLE_RATE)
            val minClarity = when (sensitivity) {
                Sensitivity.LOW -> 0.90f
                Sensitivity.MEDIUM -> 0.85f
                Sensitivity.HIGH -> 0.78f
            }
            if (result == null || result.clarity < minClarity) {
                _readings.value = null
                delay(8)
                continue
            }

            // 轻度平滑，抑制指针抖动又不引入明显延迟
            smoothedFrequency = if (smoothedFrequency <= 0f) {
                result.frequency
            } else {
                smoothedFrequency * 0.55f + result.frequency * 0.45f
            }

            val reading: TunerReading? = when (tuningMode) {
                TuningMode.AUTO -> {
                    val matched = GuitarStrings.matchAuto(smoothedFrequency, referenceA4)
                    if (matched == null) {
                        null
                    } else {
                        val (string, cents) = matched
                        buildReading(smoothedFrequency, string, cents, result.clarity)
                    }
                }
                TuningMode.MANUAL -> {
                    val string = GuitarStrings.byNumber(manualString)
                    val cents = GuitarStrings.centsBetween(
                        smoothedFrequency, string.targetFrequency(referenceA4)
                    )
                    buildReading(smoothedFrequency, string, cents, result.clarity)
                }
            }
            _readings.value = reading
        }
    }

    private fun buildReading(
        frequency: Float, string: GuitarString, cents: Float, clarity: Float
    ): TunerReading = TunerReading(
        frequency = frequency,
        noteName = GuitarStrings.noteNameOf(frequency, referenceA4),
        stringNumber = string.number,
        stringNote = string.displayName,
        cents = cents.coerceIn(-100f, 100f),
        isInTune = abs(cents) <= 5f,
        clarity = clarity
    )
}
