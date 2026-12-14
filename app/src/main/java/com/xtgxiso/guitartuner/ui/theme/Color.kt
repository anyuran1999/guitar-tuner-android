package com.xtgxiso.guitartuner.ui.theme

import androidx.compose.ui.graphics.Color

/** 品牌与状态色（调音器语义色：绿=准、红=偏） */
val AccentBlue = Color(0xFF1565C0)
val AccentBlueLight = Color(0xFF64B5F6)

val TuneGreen = Color(0xFF2E7D32)
val TuneGreenBright = Color(0xFF66BB6A)
val OffRed = Color(0xFFC62828)

val GaugeTrackLight = Color(0xFFE4E9F0)
val GaugeTrackDark = Color(0xFF37424F)

/**
 * 参考图风格配色（浅色）：奶油底 + 淡蓝表盘 + 紫色选中 + 绿色准确区。
 * 深色模式另给一组低亮度对应色，保证夜间不刺眼。
 */
data class TunerViewPalette(
    val pageBg: Color,
    val headerBg: Color,
    val cardBg: Color,
    val ink: Color,
    val inkSoft: Color,
    val blue: Color,
    val blueDeep: Color,
    val gaugeTrack: Color,
    val gaugeTick: Color,
    val purple: Color,
    val purpleBg: Color,
    val green: Color,
    val greenBg: Color,
    val red: Color,
    val orange: Color,
    val headstock: Color,
    val headstockEdge: Color
)

val LightTunerPalette = TunerViewPalette(
    pageBg = Color(0xFFFBF7EF),
    headerBg = Color(0xFFEAF2FC),
    cardBg = Color(0xFFFFFFFF),
    ink = Color(0xFF2B3A4B),
    inkSoft = Color(0xFF7C8896),
    blue = Color(0xFF5B8CC4),
    blueDeep = Color(0xFF3E6FA8),
    gaugeTrack = Color(0xFFCCDDF0),
    gaugeTick = Color(0xFF7FA5D0),
    purple = Color(0xFF9C82D8),
    purpleBg = Color(0xFFEFE9FB),
    green = Color(0xFF66B85F),
    greenBg = Color(0xFFDFF3DC),
    red = Color(0xFFD9605A),
    orange = Color(0xFFFFB45C),
    headstock = Color(0xFFF1D3AF),
    headstockEdge = Color(0xFFC99C6B)
)

val DarkTunerPalette = TunerViewPalette(
    pageBg = Color(0xFF141A22),
    headerBg = Color(0xFF1B2531),
    cardBg = Color(0xFF202B38),
    ink = Color(0xFFE7EEF6),
    inkSoft = Color(0xFF93A1B1),
    blue = Color(0xFF7FB0E6),
    blueDeep = Color(0xFFA9CBF2),
    gaugeTrack = Color(0xFF35455A),
    gaugeTick = Color(0xFF6E93BE),
    purple = Color(0xFFB9A2EE),
    purpleBg = Color(0xFF342C4A),
    green = Color(0xFF7BD074),
    greenBg = Color(0xFF24422B),
    red = Color(0xFFEF8B85),
    orange = Color(0xFFFFC07A),
    headstock = Color(0xFF5C4431),
    headstockEdge = Color(0xFF8A6747)
)
