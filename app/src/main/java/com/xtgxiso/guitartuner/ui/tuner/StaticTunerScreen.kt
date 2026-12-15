package com.xtgxiso.guitartuner.ui.tuner

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xtgxiso.guitartuner.R
import com.xtgxiso.guitartuner.ui.theme.WoodPalette

/**
 * 静态界面（第一阶段：只做视觉，不接音频）。
 * - 横屏用 bg_land，竖屏用 bg_port，均按 ContentScale.Crop 等比安全裁切，禁止拉伸。
 * - 面板 / 按钮底座 / 图标用提供的透明 PNG。
 * - 六弦、音名、频率、按钮文字、选中高亮、音准指针全部代码绘制。
 * - 控件集中在中央安全区，避开背景四边木夹装饰。
 *
 * 本版修复：六根弦与顶部图标全部可点击；选中弦状态提升到这里，
 * 表盘 / 信息面板的音名和频率随选中弦联动。音频逻辑仍未接入。
 */
object StaticTuner {
    // 六弦：从 1 弦(E4) 到 6 弦(E2)，频率按 A4=440Hz 标准音
    data class Str(val no: Int, val note: String, val freq: String)
    val strings = listOf(
        Str(1, "E4", "329.63"),
        Str(2, "B3", "246.94"),
        Str(3, "G3", "196.00"),
        Str(4, "D3", "146.83"),
        Str(5, "A2", "110.00"),
        Str(6, "E2", "82.41")
    )

    fun of(number: Int): Str = strings.firstOrNull { it.no == number } ?: strings[1]
}

/** 方向感知入口：横屏 / 竖屏分别布局 */
@Composable
fun StaticTunerScreen(
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
    onBack: () -> Unit = {}
) {
    // 选中弦状态提升到入口，横竖屏共用；默认 2 弦 B3，与参考图一致
    var selectedNo by remember { mutableIntStateOf(2) }
    // 麦克风图标仅做点击态预览，不调用任何音频能力
    var micOn by remember { mutableStateOf(false) }

    val config = LocalConfiguration.current
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE
    if (isLandscape) {
        StaticTunerLandscape(
            modifier = modifier,
            selectedNo = selectedNo,
            onSelect = { selectedNo = it },
            onOpenSettings = onOpenSettings,
            onBack = onBack,
            micOn = micOn,
            onMicToggle = { micOn = !micOn }
        )
    } else {
        StaticTunerPortrait(
            modifier = modifier,
            selectedNo = selectedNo,
            onSelect = { selectedNo = it },
            onOpenSettings = onOpenSettings,
            onBack = onBack,
            micOn = micOn,
            onMicToggle = { micOn = !micOn }
        )
    }
}

/* ============================ 竖屏布局 ============================ */
@Composable
private fun StaticTunerPortrait(
    modifier: Modifier = Modifier,
    selectedNo: Int = 2,
    onSelect: (Int) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onBack: () -> Unit = {},
    micOn: Boolean = false,
    onMicToggle: () -> Unit = {}
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val w = maxWidth
        val h = maxHeight
        // 背景：等比安全裁切，铺满整屏，不拉伸；作为第一层绘制，不拦截子控件点击
        BackgroundImage(landscape = false)

        // 中央安全区：左右留出木夹宽度（约屏宽 12%），上下留状态栏 + 木夹
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = w * 0.12f, vertical = h * 0.09f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            TopBar(
                portrait = true,
                onBack = onBack,
                onSettings = onOpenSettings,
                micOn = micOn,
                onMicToggle = onMicToggle
            )

            StringRow(compact = false, selectedNo = selectedNo, onSelect = onSelect)

            GaugeBlock(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(h * 0.40f),
                selected = StaticTuner.of(selectedNo)
            )

            InfoPanel(
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .height(h * 0.11f),
                selected = StaticTuner.of(selectedNo)
            )

            MainButton(modifier = Modifier.fillMaxWidth(0.86f))
        }
    }
}

/* ============================ 横屏布局 ============================ */
@Composable
private fun StaticTunerLandscape(
    modifier: Modifier = Modifier,
    selectedNo: Int = 2,
    onSelect: (Int) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onBack: () -> Unit = {},
    micOn: Boolean = false,
    onMicToggle: () -> Unit = {}
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val w = maxWidth
        val h = maxHeight
        BackgroundImage(landscape = true)

        // 横向三栏：左信息 / 中表盘 / 右六弦，控件避开左右木夹（各让 8%）
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = w * 0.09f, vertical = h * 0.14f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                TopBar(
                    portrait = false,
                    onBack = onBack,
                    onSettings = onOpenSettings,
                    micOn = micOn,
                    onMicToggle = onMicToggle
                )
                InfoPanel(
                    modifier = Modifier.fillMaxWidth(0.95f).height(h * 0.26f),
                    selected = StaticTuner.of(selectedNo)
                )
                MainButton(modifier = Modifier.fillMaxWidth(0.95f))
            }

            GaugeBlock(
                modifier = Modifier
                    .weight(1.25f)
                    .fillMaxHeight(),
                selected = StaticTuner.of(selectedNo)
            )

            StringRowCompact(
                modifier = Modifier.weight(0.7f).fillMaxHeight(),
                selectedNo = selectedNo,
                onSelect = onSelect
            )
        }
    }
}

/* ============================ 共用组件 ============================ */

/** 背景 PNG：ContentScale.Crop 等比裁切铺满，绝不 fitXY；仅绘制，不消费点击 */
@Composable
private fun BackgroundImage(landscape: Boolean) {
    Image(
        painter = painterResource(if (landscape) R.drawable.bg_land else R.drawable.bg_port),
        contentDescription = null,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop
    )
}

/** 顶部标题 + 返回 / 设置 / 麦克风图标，全部可点击 */
@Composable
private fun TopBar(
    portrait: Boolean,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    micOn: Boolean,
    onMicToggle: () -> Unit
) {
    if (portrait) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ClickableIcon(
                drawable = R.drawable.icon_back,
                label = "返回",
                size = 40.dp,
                highlighted = false,
                onClick = onBack
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = "吉他调音器", color = WoodPalette.DeepBrown,
                    fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(text = "GUITAR TUNER", color = WoodPalette.BrownSoft,
                    fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 2.sp)
            }
            Spacer(modifier = Modifier.weight(1f))
            ClickableIcon(
                drawable = R.drawable.icon_settings,
                label = "设置",
                size = 44.dp,
                highlighted = false,
                onClick = onSettings
            )
            Spacer(modifier = Modifier.width(10.dp))
            ClickableIcon(
                drawable = R.drawable.icon_mic,
                label = if (micOn) "关闭麦克风预览" else "开启麦克风预览",
                size = 44.dp,
                highlighted = micOn,
                onClick = onMicToggle
            )
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "吉他调音器", color = WoodPalette.DeepBrown,
                fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(text = "GUITAR TUNER", color = WoodPalette.BrownSoft,
                fontSize = 9.sp, fontWeight = FontWeight.Medium, letterSpacing = 2.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ClickableIcon(
                    drawable = R.drawable.icon_settings,
                    label = "设置",
                    size = 38.dp,
                    highlighted = false,
                    onClick = onSettings
                )
                Spacer(modifier = Modifier.width(14.dp))
                ClickableIcon(
                    drawable = R.drawable.icon_mic,
                    label = if (micOn) "关闭麦克风预览" else "开启麦克风预览",
                    size = 38.dp,
                    highlighted = micOn,
                    onClick = onMicToggle
                )
            }
        }
    }
}

/** 图标点击热区：Box 承载 clickable，保证透明 PNG 的透明区域也能点 */
@Composable
private fun ClickableIcon(
    drawable: Int,
    label: String,
    size: androidx.compose.ui.unit.Dp,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(if (highlighted) WoodPalette.MintLight else WoodPalette.Cream.copy(alpha = 0f))
            .clickable(onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(drawable),
            contentDescription = label,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
    }
}

/** 六弦横排（代码绘制文字；点击整块胶囊切换选中弦） */
@Composable
private fun StringRow(
    compact: Boolean,
    selectedNo: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StaticTuner.strings.forEach { s ->
            val selected = s.no == selectedNo
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) WoodPalette.MintLight else WoodPalette.Cream)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) WoodPalette.Mint else WoodPalette.Wood,
                        shape = RoundedCornerShape(12.dp)
                    )
                    // 点击热区放在装饰层之后、内容之前，保证透明区域也能命中
                    .clickable(onClickLabel = "选择${s.no}弦 ${s.note}") { onSelect(s.no) }
                    .padding(vertical = 10.dp, horizontal = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${s.no}弦 ${s.note}",
                    color = if (selected) WoodPalette.DeepBrown else WoodPalette.BrownSoft,
                    fontSize = if (compact) 11.sp else 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

/** 六弦竖排（横屏右栏），同样带点击热区 */
@Composable
private fun StringRowCompact(
    modifier: Modifier = Modifier,
    selectedNo: Int,
    onSelect: (Int) -> Unit
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StaticTuner.strings.forEach { s ->
            val selected = s.no == selectedNo
            Box(
                modifier = Modifier
                    .width(110.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) WoodPalette.MintLight else WoodPalette.Cream)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) WoodPalette.Mint else WoodPalette.Wood,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable(onClickLabel = "选择${s.no}弦") { onSelect(s.no) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${s.no}弦  ${s.note}  ${s.freq}Hz",
                    color = if (selected) WoodPalette.DeepBrown else WoodPalette.BrownSoft,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

/** 表盘：拱形底轨 + 刻度 + 绿色准确区 + 代码绘制指针 + 随选中弦变化的音名/频率 */
@Composable
private fun GaugeBlock(modifier: Modifier = Modifier, selected: StaticTuner.Str) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // tuner_slot PNG 作为表盘底座，仅绘制不拦截点击
        Image(
            painter = painterResource(R.drawable.tuner_slot),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(0.96f),
            contentScale = ContentScale.Fit
        )
        // Canvas 绘制刻度与指针：当前为静态预览，指针恒指 0 音分；接入音频后按实时 cents 旋转
        Canvas(modifier = Modifier.fillMaxSize(0.86f)) {
            val cx = size.width / 2f
            val cy = size.height * 0.78f
            val radius = minOf(size.width * 0.44f, size.height * 0.72f)
            val stroke = (radius * 0.10f).coerceIn(10f, 24f)

            drawArc(
                color = WoodPalette.MintLight,
                startAngle = 195f, sweepAngle = 150f, useCenter = false,
                topLeft = Offset(cx - radius, cy - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = WoodPalette.Mint,
                startAngle = 263f, sweepAngle = 14f, useCenter = false,
                topLeft = Offset(cx - radius, cy - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = stroke, cap = StrokeCap.Butt)
            )
            for (c in -50..50 step 10) {
                val angle = Math.toRadians((270f + (c / 50f) * 75f).toDouble())
                val inner = radius - stroke * 0.95f
                val outer = radius - stroke * 0.45f
                drawLine(
                    color = if (c == 0) WoodPalette.Mint else WoodPalette.BrownSoft,
                    start = Offset(cx + inner * kotlin.math.cos(angle).toFloat(), cy + inner * kotlin.math.sin(angle).toFloat()),
                    end = Offset(cx + outer * kotlin.math.cos(angle).toFloat(), cy + outer * kotlin.math.sin(angle).toFloat()),
                    strokeWidth = if (c == 0 || c == -50 || c == 50) 4f else 2.5f,
                    cap = StrokeCap.Round
                )
            }
            val needleAngle = Math.toRadians(270.0)
            val innerR = radius - stroke * 1.05f
            val tip = Offset(cx + innerR * kotlin.math.cos(needleAngle).toFloat(), cy + innerR * kotlin.math.sin(needleAngle).toFloat())
            val base = Offset(cx + (innerR - 10.dp.toPx()) * kotlin.math.cos(needleAngle).toFloat(), cy + (innerR - 10.dp.toPx()) * kotlin.math.sin(needleAngle).toFloat())
            drawLine(color = WoodPalette.Mint, start = base, end = tip, strokeWidth = 5f, cap = StrokeCap.Round)
            drawCircle(color = WoodPalette.Mint, radius = 6.dp.toPx(), center = base)
            drawCircle(color = WoodPalette.Cream, radius = 2.5.dp.toPx(), center = base)
        }

        Text(
            text = "IN TUNE",
            color = WoodPalette.Mint,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp)
        )

        // 中央读数随选中弦变化
        Column(
            modifier = Modifier.offset(y = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = selected.note, color = WoodPalette.DeepBrown,
                fontSize = 46.sp, fontWeight = FontWeight.Bold, lineHeight = 50.sp)
            Text(text = "${selected.no}弦 · ${selected.note.dropLast(1)}",
                color = WoodPalette.BrownSoft, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(text = "${selected.freq} Hz", color = WoodPalette.DeepBrown,
                fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(text = "太棒了，音准正确！", color = WoodPalette.Mint,
                fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        Text(text = "-50 cents", color = WoodPalette.BrownSoft, fontSize = 12.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 6.dp, bottom = 4.dp))
        Text(text = "+50 cents", color = WoodPalette.BrownSoft, fontSize = 12.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 4.dp))
    }
}

/** 信息面板：panel_info PNG 做底座，音名 + 频率随选中弦变化 */
@Composable
private fun InfoPanel(modifier: Modifier = Modifier, selected: StaticTuner.Str) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.panel_info),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = selected.note, color = WoodPalette.DeepBrown,
                fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(text = "${selected.no}弦 · ${selected.freq} Hz",
                color = WoodPalette.BrownSoft, fontSize = 13.sp)
        }
    }
}

/** 主按钮：btn_main_normal / btn_main_pressed 两态 */
@Composable
private fun MainButton(modifier: Modifier = Modifier) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .height(56.dp)
            .clickable(onClickLabel = if (pressed) "停止调音" else "开始调音") { pressed = !pressed },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(
                if (pressed) R.drawable.btn_main_pressed else R.drawable.btn_main_normal
            ),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
        Text(
            text = if (pressed) "停止调音" else "开始调音",
            color = WoodPalette.DeepBrown,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Preview(name = "竖屏静态", showBackground = true, widthDp = 411, heightDp = 731)
@Composable
private fun PreviewPortrait() { StaticTunerPortrait() }

@Preview(name = "横屏静态", showBackground = true, widthDp = 731, heightDp = 411)
@Composable
private fun PreviewLandscape() { StaticTunerLandscape() }
