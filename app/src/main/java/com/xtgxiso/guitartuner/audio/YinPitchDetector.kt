package com.xtgxiso.guitartuner.audio

import kotlin.math.max
import kotlin.math.min

/**
 * YIN 音高检测算法（无第三方依赖的纯 Kotlin 实现）。
 *
 * 步骤：
 *  1. 差分函数 d(τ) = Σ (x[i] - x[i+τ])²
 *  2. 累积均值归一化 d'(τ) = d(τ)·τ / Σd(j)，消除音量影响
 *  3. 取第一个低于阈值的谷值——YIN 相对自相关的关键改进，避免误选到倍周期（低八度）
 *  4. 抛物线插值细化 τ，分辨率优于单个采样周期，满足 ±3 音分精度
 *
 * 低音优化：τ 上限按 70Hz 设定（44100/70≈630），足以覆盖 6 弦 E2（82.41Hz，周期约 535 点）。
 */
class YinPitchDetector(
    private val threshold: Float = 0.15f
) : PitchDetector {

    companion object {
        private const val MAX_TAU = 1024
    }

    // 复用数组，避免逐帧分配导致 GC 抖动、影响低延迟
    private val difference = FloatArray(MAX_TAU + 1)

    override fun detect(buffer: FloatArray, sampleRate: Int): PitchResult? {
        val tauMin = max(2, (sampleRate / 1000f).toInt())     // 识别上限 1000Hz
        val tauMax = min(MAX_TAU, (sampleRate / 70f).toInt()) // 识别下限 70Hz，覆盖 E2
        val n = buffer.size
        if (n <= tauMax + 1) return null

        // ---- 1. 差分函数 ----
        for (tau in 1..tauMax) {
            var sum = 0f
            val limit = n - tau
            var i = 0
            while (i < limit) {
                val delta = buffer[i] - buffer[i + tau]
                sum += delta * delta
                i++
            }
            difference[tau] = sum
        }

        // ---- 2. 归一化；3. 找首个低于阈值的谷 ----
        var runningSum = 0f
        var tauEstimate = -1
        for (tau in 1..tauMax) {
            runningSum += difference[tau]
            if (runningSum > 0f) {
                val normalized = difference[tau] * tau / runningSum
                difference[tau] = normalized
                if (tau >= tauMin && normalized < threshold) {
                    tauEstimate = tau
                    break
                }
            }
        }
        if (tauEstimate < 0) return null

        // 继续推进到谷底（差分值开始回升）
        while (tauEstimate < tauMax && difference[tauEstimate + 1] < difference[tauEstimate]) {
            tauEstimate++
        }

        // ---- 4. 抛物线插值，获得亚采样精度 ----
        var betterTau = tauEstimate.toFloat()
        if (tauEstimate > 1 && tauEstimate < tauMax) {
            val s0 = difference[tauEstimate - 1]
            val s1 = difference[tauEstimate]
            val s2 = difference[tauEstimate + 1]
            val denominator = 2f * (2f * s1 - s0 - s2)
            if (denominator != 0f) {
                betterTau += (s2 - s0) / denominator
            }
        }
        if (betterTau <= 0f) return null

        val frequency = sampleRate / betterTau
        if (frequency < 70f || frequency > 1000f) return null

        val clarity = (1f - difference[tauEstimate]).coerceIn(0f, 1f)
        return PitchResult(frequency, clarity)
    }
}
