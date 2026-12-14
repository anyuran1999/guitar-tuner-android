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
 *
 * 关键体验设计：拨弦后声音会快速衰减，若静音即清空读数，指针只会"闪一下"。
 * 因此引入 HOLD_MS 保持窗口——最后一次有效读数会停留一段时间供用户判读，
 * 并用连续帧一致性判定"已锁定"，避免刚起振的抖动误导。
 */
object TuningEngine {

    enum class EngineState { IDLE, RUNNING, PAUSED }

    private const val HOLD_MS = 3000L        // 声音消失后读数保持显示 3 秒
    private const val STABLE_FRAMES = 6      // 连续 6 帧音分接近即判定稳定
    private const val STABLE_CENTS = 2.5f    // 稳定判定的音分容差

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
    private var lastGoodReading: TunerReading? = null
    private var lastGoodAtMs = 0L
    private var stableFrames = 0
    private var lastStableCents = 0f

    fun configure(a4: Float, sensitivity: Sensitivity, mode: TuningMode, manualString: Int) {
        val modeChanged = mode != tuningMode || manualString != this.manualString
        referenceA4 = a4
        this.sensitivity = sensitivity
        tuningMode = mode
        this.manualString = manualString
        if (modeChanged) resetReadout()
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
                resetReadout()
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
        resetReadout()
        _state.value = EngineState.IDLE
    }

    /** 清空读数与稳定/保持状态，避免切模式或停止后残留旧值 */
    private fun resetReadout() {
        smoothedFrequency = 0f
        lastGoodReading = null
        lastGoodAtMs = 0L
        stableFrames = 0
        _readings.value = null
    }

    /**
     * 无有效信号时：不立即清空，先保持最后一次读数一段时间。
     * 超过 HOLD_MS 才真正清空，这样拨弦衰减后用户仍有时间判读。
     */
    private fun handleNoSignal() {
        val last = lastGoodReading
        if (last == null) {
            if (_readings.value != null) _readings.value = null
            return
        }
        val age = System.currentTimeMillis() - lastGoodAtMs
        if (age <= HOLD_MS) {
            // 只在状态变化（首次进入保持）时发射，避免每帧刷新造成无谓重组
            if (!last.isHolding) {
                last.copy(isHolding = true).also {
                    lastGoodReading = it
                    _readings.value = it
                }
            }
        } else {
            lastGoodReading = null
            stableFrames = 0
            _readings.value = null
        }
    }

    /** 连续帧一致性判定：音分落在容差内则累计，漂移则重置 */
    private fun isStable(cents: Float): Boolean {
        if (stableFrames > 0 && abs(cents - lastStableCents) <= STABLE_CENTS) {
            stableFrames = (stableFrames + 1).coerceAtMost(STABLE_FRAMES + 6)
        } else {
            stableFrames = 1
            lastStableCents = cents
        }
        return stableFrames >= STABLE_FRAMES
    }

    private suspend fun detectionLoop() {
        while (currentCoroutineContext().isActive) {
            if (_state.value == EngineState.PAUSED) {
                delay(60)
                continue
            }

            val n = source.readFrame()
            if (n <= 0) {
                handleNoSignal()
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
                handleNoSignal()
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
                handleNoSignal()
                delay(8)
                continue
            }

            // 轻度平滑，抑制指针抖动又不引入明显延迟
            smoothedFrequency = if (smoothedFrequency <= 0f) {
                result.frequency
            } else {
                smoothedFrequency * 0.55f + result.frequency * 0.45f
            }

            // 先按原始检测值确定弦与目标，再用稳定后的音分驱动指针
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

            if (reading == null) {
                handleNoSignal()
                delay(8)
                continue
            }

            // 有效读数：记录时间并立即发射（首次响应不受稳定判定延迟）
            val stable = isStable(reading.cents)
            val fresh = reading.copy(isStable = stable, isHolding = false)
            lastGoodReading = fresh
            lastGoodAtMs = System.currentTimeMillis()
            _readings.value = fresh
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
