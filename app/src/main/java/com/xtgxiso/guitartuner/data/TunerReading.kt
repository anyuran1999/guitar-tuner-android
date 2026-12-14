package com.xtgxiso.guitartuner.data

/**
 * 一次调音读数，UI 与通知均以此为准。
 * @param frequency 识别到的基频 Hz
 * @param noteName 十二平均律音名
 * @param stringNumber 当前弦号 1..6
 * @param stringNote 当前弦音名
 * @param cents 相对目标音的音分偏差：正=偏高，负=偏低
 * @param isInTune 是否落在 ±5 音分准确区
 * @param clarity YIN 置信度 0..1
 */
data class TunerReading(
    val frequency: Float,
    val noteName: String,
    val stringNumber: Int,
    val stringNote: String,
    val cents: Float,
    val isInTune: Boolean,
    val clarity: Float
) {
    val isFlat: Boolean get() = cents < -5f
    val isSharp: Boolean get() = cents > 5f
}
