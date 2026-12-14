package com.xtgxiso.guitartuner.audio

/**
 * 音高检测结果。
 * @param frequency 识别到的基频 Hz
 * @param clarity 置信度 0..1，越接近 1 越可信
 */
data class PitchResult(
    val frequency: Float,
    val clarity: Float
)

/** 音高检测器抽象，便于日后替换算法而不动上层代码 */
interface PitchDetector {
    fun detect(buffer: FloatArray, sampleRate: Int): PitchResult?
}
