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
 * 从水彩木质背景 PSD 采样得到的调色板（横竖屏背景共用）。
 * 用于代码绘制的六弦、音名、频率、指针、按钮文字，保证与 PNG 素材同色系。
 */
object WoodPalette {
    /** 奶油白（背景中心大面积底色） */
    val Cream = Color(0xFFFBF8EF)
    /** 深棕（木夹纹路与描边，稍加深保证文字对比度） */
    val DeepBrown = Color(0xFF8B5A3C)
    /** 深棕淡化版（次要文字 / 刻度） */
    val BrownSoft = Color(0xFFA98467)
    /** 薄荷绿（木夹勾边、准确区、选中高亮） */
    val Mint = Color(0xFF7FB99B)
    /** 薄荷绿淡化版（表盘底轨） */
    val MintLight = Color(0xFFD6EAD9)
    /** 浅木色（六弦底座、辅助装饰） */
    val Wood = Color(0xFFD0C2A4)
    /** 偏音调指针（暖橙棕） */
    val OffTone = Color(0xFFD98C6A)
}

/**
 * 参考图风格配色：奶油米白底 + 淡蓝表盘 + 淡紫选中 + 绿色准确区。
 * 深色模式另给一组低亮度对应色，保证夜间不刺眼。
 */
data class TunerViewPalette(
    val pageBg: Color,
    val headerBg: Color,
    val headerEdge: Color,
    val cardBg: Color,
    val ink: Color,
    val inkSoft: Color,
    val blue: Color,
    val blueDeep: Color,
    val gaugeTrack: Color,
    val gaugeTick: Color,
    val gaugeInner: Color,
    val purple: Color,
    val purpleBg: Color,
    val green: Color,
    val greenBg: Color,
    val red: Color,
    val orange: Color,
    val headstock: Color,
    val headstockEdge: Color,
    val blobBlue: Color,
    val blobPeach: Color,
    val chipBorder: Color
)

val LightTunerPalette = TunerViewPalette(
    pageBg = Color(0xFFFFF6EA),
    headerBg = Color(0xFFE8F1FF),
    headerEdge = Color(0xFFD6E5F7),
    cardBg = Color(0xFFFFFFFF),
    ink = Color(0xFF2B3A4B),
    inkSoft = Color(0xFF7C8896),
    blue = Color(0xFF6E9FD4),
    blueDeep = Color(0xFF3E6FA8),
    gaugeTrack = Color(0xFFCFE0F2),
    gaugeTick = Color(0xFF8FB4DC),
    gaugeInner = Color(0xFFEAF2FA),
    purple = Color(0xFFB79BE8),
    purpleBg = Color(0xFFF0E8FF),
    green = Color(0xFF7EC86B),
    greenBg = Color(0xFFDFF3DC),
    red = Color(0xFFD9605A),
    orange = Color(0xFFF7B267),
    headstock = Color(0xFFF6CBA7),
    headstockEdge = Color(0xFFC99C6B),
    blobBlue = Color(0xFFE6F0FB),
    blobPeach = Color(0xFFFDEBD8),
    chipBorder = Color(0xFFE4E9F0)
)

val DarkTunerPalette = TunerViewPalette(
    pageBg = Color(0xFF161C24),
    headerBg = Color(0xFF1E2A38),
    headerEdge = Color(0xFF2A3A4C),
    cardBg = Color(0xFF202B38),
    ink = Color(0xFFE7EEF6),
    inkSoft = Color(0xFF93A1B1),
    blue = Color(0xFF7FB0E6),
    blueDeep = Color(0xFFA9CBF2),
    gaugeTrack = Color(0xFF35455A),
    gaugeTick = Color(0xFF6E93BE),
    gaugeInner = Color(0xFF2A3644),
    purple = Color(0xFFB9A2EE),
    purpleBg = Color(0xFF342C4A),
    green = Color(0xFF7BD074),
    greenBg = Color(0xFF24422B),
    red = Color(0xFFEF8B85),
    orange = Color(0xFFE5A85C),
    headstock = Color(0xFF5C4431),
    headstockEdge = Color(0xFF8A6747),
    blobBlue = Color(0xFF1B2735),
    blobPeach = Color(0xFF2A241F),
    chipBorder = Color(0xFF2C3948)
)
