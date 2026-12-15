package com.xtgxiso.guitartuner.ui.tuner

import android.Manifest
import android.content.res.Configuration
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xtgxiso.guitartuner.R
import com.xtgxiso.guitartuner.audio.TuningEngine
import com.xtgxiso.guitartuner.data.TunerReading
import com.xtgxiso.guitartuner.data.TuningMode
import com.xtgxiso.guitartuner.ui.theme.WoodPalette

object StaticTuner {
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

/**
 * 新 UI 入口：横竖屏两套布局，音频状态来自 TunerViewModel。
 * 背景 / 面板 / 按钮底座 / 图标用提供的 PNG；六弦、音名、频率、高亮、指针全部代码绘制。
 */
@Composable
fun StaticTunerScreen(
    viewModel: TunerViewModel,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val reading by viewModel.reading.collectAsStateWithLifecycle()
    val engineState by viewModel.engineState.collectAsStateWithLifecycle()
    val mode by viewModel.mode.collectAsStateWithLifecycle()
    val manualString by viewModel.manualString.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var showMicDialog by remember { mutableStateOf(false) }
    var showDeniedDialog by remember { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micGranted = granted
        if (granted) viewModel.startTuning() else showDeniedDialog = true
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun requestNotificationIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun handleStartStop() {
        if (engineState != TuningEngine.EngineState.IDLE) {
            viewModel.stopTuning()
            return
        }
        if (!micGranted) {
            showMicDialog = true
            return
        }
        requestNotificationIfNeeded()
        viewModel.startTuning()
    }

    val running = engineState != TuningEngine.EngineState.IDLE
    val paused = engineState == TuningEngine.EngineState.PAUSED
    val current = reading

    // 手动模式用设置值，自动模式跟随识别结果；点弦会自动切到手动
    val selectedNo = if (mode == TuningMode.MANUAL) {
        manualString
    } else {
        current?.stringNumber?.takeIf { it in 1..6 } ?: manualString
    }

    val statusText = when {
        error == "no_permission" -> stringResource(R.string.permission_mic_denied)
        error == "audio_init_failed" -> stringResource(R.string.status_no_signal)
        paused -> stringResource(R.string.notification_paused)
        current == null -> if (running) stringResource(R.string.status_listening) else stringResource(R.string.status_idle)
        current.isHolding && !current.isInTune -> stringResource(R.string.status_holding)
        current.isStable && current.isInTune -> stringResource(R.string.status_perfect)
        current.isInTune -> stringResource(R.string.status_in_tune)
        current.isFlat -> stringResource(R.string.status_too_low)
        else -> stringResource(R.string.status_too_high)
    }

    val state = ScreenState(
        selectedNo = selectedNo,
        reading = current,
        running = running,
        statusText = statusText,
        mode = mode,
        onSelect = { number ->
            if (mode != TuningMode.MANUAL) viewModel.setMode(TuningMode.MANUAL)
            viewModel.selectString(number)
        },
        onSetMode = { viewModel.setMode(it) },
        onStartStop = { handleStartStop() },
        onSettings = onOpenSettings,
        onBack = onBack
    )

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    if (isLandscape) StaticTunerLandscape(modifier = modifier, state = state)
    else StaticTunerPortrait(modifier = modifier, state = state)

    if (showMicDialog) {
        AlertDialog(
            onDismissRequest = { showMicDialog = false },
            title = { Text(stringResource(R.string.permission_mic_title)) },
            text = { Text(stringResource(R.string.permission_mic_desc)) },
            confirmButton = {
                TextButton(onClick = { showMicDialog = false; micLauncher.launch(Manifest.permission.RECORD_AUDIO) }) {
                    Text(stringResource(R.string.permission_allow))
                }
            },
            dismissButton = {
                TextButton(onClick = { showMicDialog = false }) {
                    Text(stringResource(R.string.permission_cancel))
                }
            }
        )
    }
    if (showDeniedDialog) {
        AlertDialog(
            onDismissRequest = { showDeniedDialog = false },
            title = { Text(stringResource(R.string.permission_mic_title)) },
            text = { Text(stringResource(R.string.permission_mic_denied)) },
            confirmButton = {
                TextButton(onClick = { showDeniedDialog = false }) {
                    Text(stringResource(R.string.permission_cancel))
                }
            }
        )
    }
}

/** 传给横竖屏布局的 UI 状态与事件集合 */
private data class ScreenState(
    val selectedNo: Int,
    val reading: TunerReading?,
    val running: Boolean,
    val statusText: String,
    val mode: TuningMode,
    val onSelect: (Int) -> Unit,
    val onSetMode: (TuningMode) -> Unit,
    val onStartStop: () -> Unit,
    val onSettings: () -> Unit,
    val onBack: () -> Unit
)

/* ============================ 竖屏布局 ============================ */
@Composable
private fun StaticTunerPortrait(modifier: Modifier = Modifier, state: ScreenState? = null) {
    val s = state ?: previewState()
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val w = maxWidth
        val h = maxHeight
        BackgroundImage(landscape = false)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = w * 0.12f, vertical = h * 0.09f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            TopBar(portrait = true, state = s)
            ModeRow(state = s)
            StringRow(compact = false, state = s)
            GaugeBlock(
                modifier = Modifier.fillMaxWidth().height(h * 0.40f),
                selected = StaticTuner.of(s.selectedNo),
                reading = s.reading,
                statusText = s.statusText
            )
            InfoPanel(
                modifier = Modifier.fillMaxWidth(0.82f).height(h * 0.11f),
                selected = StaticTuner.of(s.selectedNo),
                reading = s.reading
            )
            MainButton(modifier = Modifier.fillMaxWidth(0.86f), state = s)
        }
    }
}

/* ============================ 横屏布局 ============================ */
@Composable
private fun StaticTunerLandscape(modifier: Modifier = Modifier, state: ScreenState? = null) {
    val s = state ?: previewState()
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val w = maxWidth
        val h = maxHeight
        BackgroundImage(landscape = true)
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = w * 0.09f, vertical = h * 0.14f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                TopBar(portrait = false, state = s)
                ModeRow(state = s)
                InfoPanel(
                    modifier = Modifier.fillMaxWidth(0.95f).height(h * 0.26f),
                    selected = StaticTuner.of(s.selectedNo),
                    reading = s.reading
                )
                MainButton(modifier = Modifier.fillMaxWidth(0.95f), state = s)
            }
            GaugeBlock(
                modifier = Modifier.weight(1.25f).fillMaxHeight(),
                selected = StaticTuner.of(s.selectedNo),
                reading = s.reading,
                statusText = s.statusText
            )
            StringRowCompact(modifier = Modifier.weight(0.7f).fillMaxHeight(), state = s)
        }
    }
}

/* ============================ 共用组件 ============================ */
@Composable
private fun BackgroundImage(landscape: Boolean) {
    Image(
        painter = painterResource(if (landscape) R.drawable.bg_land else R.drawable.bg_port),
        contentDescription = null,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop
    )
}

/** 自动 / 手动模式切换：点弦会自动切到手动，这里可以切回自动 */
@Composable
private fun ModeRow(state: ScreenState) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(WoodPalette.Cream)
            .border(width = 1.dp, color = WoodPalette.Wood, shape = RoundedCornerShape(50))
            .padding(3.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        ModeChip(
            label = stringResource(R.string.mode_auto),
            active = state.mode == TuningMode.AUTO,
            onClick = { state.onSetMode(TuningMode.AUTO) }
        )
        Spacer(modifier = Modifier.width(4.dp))
        ModeChip(
            label = stringResource(R.string.mode_manual),
            active = state.mode == TuningMode.MANUAL,
            onClick = { state.onSetMode(TuningMode.MANUAL) }
        )
    }
}

@Composable
private fun ModeChip(label: String, active: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        color = if (active) WoodPalette.DeepBrown else WoodPalette.BrownSoft,
        fontSize = 12.sp,
        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) WoodPalette.MintLight else WoodPalette.Cream)
            .clickable(onClickLabel = label, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 5.dp)
    )
}

@Composable
private fun TopBar(portrait: Boolean, state: ScreenState) {
    if (portrait) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ClickableIcon(R.drawable.icon_back, "返回", 40.dp, false, state.onBack)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = stringResource(R.string.tuner_title), color = WoodPalette.DeepBrown,
                    fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(text = "GUITAR TUNER", color = WoodPalette.BrownSoft,
                    fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 2.sp)
            }
            Spacer(modifier = Modifier.weight(1f))
            ClickableIcon(R.drawable.icon_settings, stringResource(R.string.settings), 44.dp, false, state.onSettings)
            Spacer(modifier = Modifier.width(10.dp))
            ClickableIcon(
                R.drawable.icon_mic,
                if (state.running) stringResource(R.string.stop_tuning) else stringResource(R.string.start_tuning),
                44.dp, state.running, state.onStartStop
            )
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = stringResource(R.string.tuner_title), color = WoodPalette.DeepBrown,
                fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(text = "GUITAR TUNER", color = WoodPalette.BrownSoft,
                fontSize = 9.sp, fontWeight = FontWeight.Medium, letterSpacing = 2.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ClickableIcon(R.drawable.icon_settings, stringResource(R.string.settings), 38.dp, false, state.onSettings)
                Spacer(modifier = Modifier.width(14.dp))
                ClickableIcon(
                    R.drawable.icon_mic,
                    if (state.running) stringResource(R.string.stop_tuning) else stringResource(R.string.start_tuning),
                    38.dp, state.running, state.onStartStop
                )
            }
        }
    }
}

/** 六弦横排：选中态跟随自动识别或手动选择；点击切到手动并选弦 */
@Composable
private fun StringRow(compact: Boolean, state: ScreenState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StaticTuner.strings.forEach { s ->
            val selected = s.no == state.selectedNo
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
                    .clickable(onClickLabel = "选择${s.no}弦 ${s.note}") { state.onSelect(s.no) }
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

/** 六弦竖排（横屏右栏） */
@Composable
private fun StringRowCompact(modifier: Modifier = Modifier, state: ScreenState) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StaticTuner.strings.forEach { s ->
            val selected = s.no == state.selectedNo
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
                    .clickable(onClickLabel = "选择${s.no}弦 ${s.note}") { state.onSelect(s.no) }
                    .padding(vertical = 8.dp),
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

/** 表盘：拱形底轨 + 刻度 + 准确区 + 指针（按实时音分偏转）+ 中央读数 */
@Composable
private fun GaugeBlock(
    modifier: Modifier = Modifier,
    selected: StaticTuner.Str,
    reading: TunerReading?,
    statusText: String
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.tuner_slot),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(0.96f),
            contentScale = ContentScale.Fit
        )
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
            // 指针角度：-50 音分 -> 195°（左），+50 音分 -> 345°（右）
            val cents = reading?.cents?.coerceIn(-50f, 50f) ?: 0f
            val needleAngle = Math.toRadians((270f + (cents / 50f) * 75f).toDouble())
            val innerR = radius - stroke * 1.05f
            val baseR = innerR - 10.dp.toPx()
            val tip = Offset(cx + innerR * kotlin.math.cos(needleAngle).toFloat(), cy + innerR * kotlin.math.sin(needleAngle).toFloat())
            val base = Offset(cx + baseR * kotlin.math.cos(needleAngle).toFloat(), cy + baseR * kotlin.math.sin(needleAngle).toFloat())
            val needleColor = if (reading == null || reading.isInTune) WoodPalette.Mint else WoodPalette.DeepBrown
            drawLine(color = needleColor, start = base, end = tip, strokeWidth = 5f, cap = StrokeCap.Round)
            drawCircle(color = needleColor, radius = 6.dp.toPx(), center = base)
            drawCircle(color = WoodPalette.Cream, radius = 2.5.dp.toPx(), center = base)
        }

        Text(
            text = when {
                reading == null -> "READY"
                reading.isInTune -> "IN TUNE"
                reading.isFlat -> "TOO LOW"
                else -> "TOO HIGH"
            },
            color = if (reading == null || reading.isInTune) WoodPalette.Mint else WoodPalette.DeepBrown,
            fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp)
        )

        Column(
            modifier = Modifier.offset(y = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = reading?.noteName ?: selected.note, color = WoodPalette.DeepBrown,
                fontSize = 46.sp, fontWeight = FontWeight.Bold, lineHeight = 50.sp)
            Text(
                text = if (reading == null) "${selected.no}弦 · ${selected.note.dropLast(1)}"
                       else "${reading.stringNumber}弦 · ${formatCents(reading.cents)}¢",
                color = WoodPalette.BrownSoft, fontSize = 14.sp, fontWeight = FontWeight.Bold
            )
            Text(
                text = if (reading == null) "${selected.freq} Hz"
                       else "%.2f Hz".format(reading.frequency),
                color = WoodPalette.DeepBrown, fontSize = 13.sp, fontWeight = FontWeight.Medium
            )
            Text(text = statusText, color = WoodPalette.Mint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        Text(text = "-50 cents", color = WoodPalette.BrownSoft, fontSize = 12.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 6.dp, bottom = 4.dp))
        Text(text = "+50 cents", color = WoodPalette.BrownSoft, fontSize = 12.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 4.dp))
    }
}

@Composable
private fun InfoPanel(modifier: Modifier = Modifier, selected: StaticTuner.Str, reading: TunerReading?) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.panel_info),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = reading?.noteName ?: selected.note, color = WoodPalette.DeepBrown,
                fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(
                text = if (reading == null) "${selected.no}弦 · ${selected.freq} Hz"
                       else "${reading.stringNumber}弦 · %.2f Hz".format(reading.frequency),
                color = WoodPalette.BrownSoft, fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun MainButton(modifier: Modifier = Modifier, state: ScreenState) {
    Box(
        modifier = modifier
            .height(56.dp)
            .clickable(
                onClickLabel = if (state.running) stringResource(R.string.stop_tuning) else stringResource(R.string.start_tuning),
                onClick = state.onStartStop
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(
                if (state.running) R.drawable.btn_main_pressed else R.drawable.btn_main_normal
            ),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
        Text(
            text = stringResource(if (state.running) R.string.stop_tuning else R.string.start_tuning),
            color = WoodPalette.DeepBrown, fontSize = 18.sp, fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ClickableIcon(drawable: Int, label: String, size: Dp, highlighted: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(if (highlighted) WoodPalette.MintLight else androidx.compose.ui.graphics.Color.Transparent)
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

private fun formatCents(cents: Float): String =
    if (cents >= 0f) "+${cents.toInt()}" else "${cents.toInt()}"

/** 仅用于 Compose Preview 的占位状态，不参与运行时 */
private fun previewState() = ScreenState(
    selectedNo = 2,
    reading = null,
    running = false,
    statusText = "点击下方按钮开始调音",
    mode = TuningMode.AUTO,
    onSelect = {},
    onSetMode = {},
    onStartStop = {},
    onSettings = {},
    onBack = {}
)

@Preview(name = "竖屏静态", showBackground = true, widthDp = 411, heightDp = 731)
@Composable
private fun PreviewPortrait() { StaticTunerPortrait() }

@Preview(name = "横屏静态", showBackground = true, widthDp = 731, heightDp = 411)
@Composable
private fun PreviewLandscape() { StaticTunerLandscape() }
