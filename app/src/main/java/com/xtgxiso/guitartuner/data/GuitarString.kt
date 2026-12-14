package com.xtgxiso.guitartuner.data

import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.roundToInt

/** 调音灵敏度档位 */
enum class Sensitivity { LOW, MEDIUM, HIGH }

/** 外观模式 */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** 调音模式：自动识别弦 / 手动选弦 */
enum class TuningMode { AUTO, MANUAL }

/**
 * 吉他标准弦定义。
 * @param number 弦号：1=最细的高音 E4，6=最粗的低音 E2
 * @param noteName 音名（不含八度）
 * @param midiNote MIDI 音符号，用于八度换算
 * @param baseFrequency A4=440Hz 时的标准频率
 */
data class GuitarString(
    val number: Int,
    val noteName: String,
    val midiNote: Int,
    val baseFrequency: Float
) {
    /**
     * 按当前 A4 基准音计算目标频率。
     * A4 整体平移时所有音等比缩放，音程关系不变，因此直接乘比例即可。
     */
    fun targetFrequency(a4: Float): Float = baseFrequency * (a4 / 440f)

    /** 完整显示名，如 E2 / A2 / D3 */
    val displayName: String get() = "$noteName${midiNote / 12 - 1}"
}

object GuitarStrings {
    /** 按 UI 展示顺序：1 弦在前，6 弦在后 */
    val ALL: List<GuitarString> = listOf(
        GuitarString(1, "E", 64, 329.63f), // 1 弦 E4
        GuitarString(2, "B", 59, 246.94f), // 2 弦 B3
        GuitarString(3, "G", 55, 196.00f), // 3 弦 G3
        GuitarString(4, "D", 50, 146.83f), // 4 弦 D3
        GuitarString(5, "A", 45, 110.00f), // 5 弦 A2
        GuitarString(6, "E", 40, 82.41f)  // 6 弦 E2（低音，专项优化对象）
    )

    private val NOTE_NAMES = arrayOf(
        "C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"
    )

    fun byNumber(number: Int): GuitarString =
        ALL.firstOrNull { it.number == number } ?: ALL.last()

    /**
     * 计算检测频率相对目标频率的音分偏差。
     * 正值 = 偏高（需拧松），负值 = 偏低（需拧紧）。
     */
    fun centsBetween(detected: Float, target: Float): Float =
        1200f * log2(detected / target)

    /**
     * 自动识别弦：选出与目标标准弦音分距离最小的一根。
     * 偏离超过 100 音分（半个音）视为未按标准弦弹奏，返回 null。
     */
    fun matchAuto(frequency: Float, a4: Float): Pair<GuitarString, Float>? {
        var best: GuitarString? = null
        var bestCents = Float.MAX_VALUE
        for (string in ALL) {
            val cents = centsBetween(frequency, string.targetFrequency(a4))
            if (abs(cents) < abs(bestCents)) {
                bestCents = cents
                best = string
            }
        }
        return if (best != null && abs(bestCents) <= 100f) best to bestCents else null
    }

    /** 把任意频率换算成十二平均律音名，如 E2 / F#4 */
    fun noteNameOf(frequency: Float, a4: Float): String {
        val midiFloat = 69f + 12f * log2(frequency / a4)
        val midi = midiFloat.roundToInt()
        val index = ((midi % 12) + 12) % 12
        val octave = midi / 12 - 1
        return "${NOTE_NAMES[index]}$octave"
    }
}
