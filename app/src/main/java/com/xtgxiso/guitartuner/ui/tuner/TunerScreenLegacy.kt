package com.xtgxiso.guitartuner.ui.tuner

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xtgxiso.guitartuner.R
import com.xtgxiso.guitartuner.audio.TuningEngine
import com.xtgxiso.guitartuner.data.GuitarStrings
import com.xtgxiso.guitartuner.data.TuningMode
import com.xtgxiso.guitartuner.ui.theme.DarkTunerPalette
import com.xtgxiso.guitartuner.ui.theme.LightTunerPalette
import com.xtgxiso.guitartuner.ui.theme.TunerViewPalette

/**
 * 调音主界面：浅蓝标题栏、模式胶囊、六弦横排、大号拱形表盘、两侧琴头、底部频率卡。
 * 布局强调留白与呼吸感，远距离可辨。
 */
@Composable
fun TunerScreenLegacy(
    viewModel: TunerViewModel,
    onOpenSettings: () -> Unit,
    darkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette: TunerViewPalette = if (darkTheme) DarkTunerPalette else LightTunerPalette

    val reading by viewModel.reading.collectAsStateWithLifecycle()
    val engineState by viewModel.engineState.collectAsStateWithLifecycle()
    val mode by viewModel.mode.collectAsStateWithLifecycle()
    val manualString by viewModel.manualString.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var showMicDialog by remember { mutableStateOf(false) }
    var showDeniedDialog by remember { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        micGranted = granted
        if (granted) viewModel.startTuning() else showDeniedDialog = true
    }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* 拒绝也不阻断本机调音，仅影响息屏常驻体验 */ }

    fun requestNotificationIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun handleMicClick() {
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
    val currentReading = reading

    val centsValue = currentReading?.cents
    val statusText = when {
        error == "no_permission" -> stringResource(R.string.permission_mic_denied)
        error == "audio_init_failed" -> stringResource(R.string.status_no_signal)
        paused -> stringResource(R.string.notification_paused)
        currentReading == null -> if (running) stringResource(R.string.status_listening)
            else stringResource(R.string.status_idle)
        currentReading.isHolding && !currentReading.isInTune -> stringResource(R.string.status_holding)
        currentReading.isStable && currentReading.isInTune -> stringResource(R.string.status_perfect)
        currentReading.isInTune -> stringResource(R.string.status_in_tune)
        currentReading.isFlat -> stringResource(R.string.status_too_low)
        else -> stringResource(R.string.status_too_high)
    }
    // 表盘中央副标题：待机时提示弹奏，工作时显示弦号与音分，避免长句堆叠
    val detailText = when {
        currentReading == null -> "等待弹奏"
        currentReading.stringNumber != null ->
            "${currentReading.stringNumber}弦 · ${formattedCents(centsValue!!)}¢"
        else -> formattedCents(centsValue!!) + "¢"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.pageBg)
    ) {
        // 底部的淡蓝/奶油色柔边装饰（压低透明度，避免抢视觉）
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = palette.blobBlue.copy(alpha = 0.28f),
                radius = size.width * 0.22f,
                center = Offset(size.width * 0.0f, size.height * 0.95f)
            )
            drawCircle(
                color = palette.blobPeach.copy(alpha = 0.28f),
                radius = size.width * 0.24f,
                center = Offset(size.width * 1.02f, size.height * 0.99f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 顶部浅蓝标题栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.headerBg)
                    .border(width = 1.dp, color = palette.headerEdge)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "🎸", fontSize = 28.sp)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.tuner_title),
                        color = palette.ink,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "GUITAR TUNER",
                        color = palette.inkSoft,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 2.sp
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                CircleIconButton(
                    palette = palette,
                    description = stringResource(R.string.settings),
                    onClick = onOpenSettings
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = null,
                        tint = palette.blueDeep,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                CircleIconButton(
                    palette = palette,
                    description = stringResource(R.string.start_tuning),
                    active = running,
                    onClick = { handleMicClick() }
                ) {
                    MicGlyph(color = if (running) Color.White else palette.blueDeep)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 模式胶囊：自动识别弦 / 手动选弦
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(palette.cardBg)
                    .border(width = 1.dp, color = palette.chipBorder, shape = RoundedCornerShape(50))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                ModePill(
                    selected = mode == TuningMode.AUTO,
                    label = stringResource(R.string.mode_auto),
                    palette = palette,
                    onClick = { viewModel.setMode(TuningMode.AUTO) }
                )
                ModePill(
                    selected = mode == TuningMode.MANUAL,
                    label = stringResource(R.string.mode_manual),
                    palette = palette,
                    onClick = { viewModel.setMode(TuningMode.MANUAL) }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 六弦横排：1 弦在前，6 弦在后
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GuitarStrings.ALL.forEach { string ->
                    val selected = if (mode == TuningMode.MANUAL) {
                        manualString == string.number
                    } else {
                        currentReading?.stringNumber == string.number
                    }
                    StringChip(
                        number = string.number,
                        noteName = string.noteName,
                        selected = selected,
                        palette = palette,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (mode == TuningMode.MANUAL) viewModel.selectString(string.number)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 表盘 + 两侧琴头装饰
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(244.dp)
            ) {
                HeadstockVisual(
                    mirror = false,
                    darkTheme = darkTheme,
                    palette = palette,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 4.dp)
                        .size(width = 80.dp, height = 168.dp)
                )
                HeadstockVisual(
                    mirror = true,
                    darkTheme = darkTheme,
                    palette = palette,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 4.dp)
                        .size(width = 80.dp, height = 168.dp)
                )
                TuningGauge(
                    cents = centsValue,
                    isInTune = currentReading?.isInTune == true,
                    isStable = currentReading?.isStable == true,
                    isHolding = currentReading?.isHolding == true,
                    noteName = currentReading?.noteName ?: "--",
                    detailText = detailText,
                    statusText = statusText,
                    palette = palette,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .padding(horizontal = 34.dp)
                        .height(244.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 底部频率卡：音名 + 参考频率，去掉与按钮重复的提示
            FrequencyCard(
                note = currentReading?.noteName ?: "--",
                stringNote = currentReading?.stringNote ?: "--",
                frequency = currentReading?.frequency,
                palette = palette,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 64.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 开始 / 停止按钮
            val buttonBg = if (running) palette.cardBg else palette.purple
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(buttonBg)
                    .border(
                        width = if (running) 1.5.dp else 0.dp,
                        color = palette.purple,
                        shape = RoundedCornerShape(18.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                TextButton(onClick = { handleMicClick() }) {
                    Text(
                        text = if (running) stringResource(R.string.stop_tuning)
                            else stringResource(R.string.start_tuning),
                        color = palette.ink,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showMicDialog) {
        AlertDialog(
            onDismissRequest = { showMicDialog = false },
            title = { Text(stringResource(R.string.permission_mic_title)) },
            text = { Text(stringResource(R.string.permission_mic_desc)) },
            confirmButton = {
                TextButton(onClick = {
                    showMicDialog = false
                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }) { Text(stringResource(R.string.permission_allow)) }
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

private fun formattedCents(cents: Float): String =
    if (cents >= 0f) "+${cents.toInt()}" else "${cents.toInt()}"

/** 琴头展示：浅色用用户抠出的透明 PNG，深色用 Canvas 自绘以适配夜间配色 */
@Composable
private fun HeadstockVisual(
    mirror: Boolean,
    darkTheme: Boolean,
    palette: TunerViewPalette,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        if (darkTheme) {
            GuitarHeadstock(
                palette = palette,
                mirror = mirror,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(
                    if (!mirror) R.drawable.headstock_left else R.drawable.headstock_right
                ),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }

        // 只显示外侧标注，字号收紧避免贴边
        val labelStyle = androidx.compose.ui.text.TextStyle(
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = palette.blueDeep
        )
        if (!mirror) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                listOf("E6", "A5", "D4").forEach { Text(text = it, style = labelStyle) }
            }
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                listOf("G3", "B2", "E1").forEach { Text(text = it, style = labelStyle) }
            }
        }
    }
}

@Composable
private fun CircleIconButton(
    palette: TunerViewPalette,
    description: String,
    active: Boolean = false,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .shadow(elevation = 2.dp, shape = CircleShape)
            .clip(CircleShape)
            .background(if (active) palette.green else palette.cardBg),
        contentAlignment = Alignment.Center
    ) {
        IconButton(onClick = onClick) {
            content()
        }
    }
}

/** Canvas 自绘麦克风图标，避免引入 material-icons-extended 增大包体 */
@Composable
private fun MicGlyph(color: Color) {
    Canvas(modifier = Modifier.size(21.dp)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.36f, h * 0.10f),
            size = Size(w * 0.28f, h * 0.48f),
            cornerRadius = CornerRadius(w * 0.14f)
        )
        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.24f, h * 0.36f),
            size = Size(w * 0.52f, h * 0.34f),
            style = Stroke(width = 2.3f)
        )
        drawLine(
            color = color,
            start = Offset(w * 0.5f, h * 0.70f),
            end = Offset(w * 0.5f, h * 0.88f),
            strokeWidth = 2.3f
        )
        drawLine(
            color = color,
            start = Offset(w * 0.32f, h * 0.88f),
            end = Offset(w * 0.68f, h * 0.88f),
            strokeWidth = 2.3f
        )
    }
}

@Composable
private fun ModePill(
    selected: Boolean,
    label: String,
    palette: TunerViewPalette,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) palette.purpleBg else Color.Transparent)
            .padding(horizontal = 18.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        TextButton(onClick = onClick) {
            Text(
                text = label,
                color = if (selected) palette.purple else palette.inkSoft,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun StringChip(
    number: Int,
    noteName: String,
    selected: Boolean,
    palette: TunerViewPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) palette.purpleBg else palette.cardBg)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) palette.purple else palette.chipBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "${number}弦 $noteName",
            color = if (selected) palette.purple else palette.ink,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun FrequencyCard(
    note: String,
    stringNote: String,
    frequency: Float?,
    palette: TunerViewPalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(palette.cardBg)
            .border(width = 1.dp, color = palette.chipBorder, shape = RoundedCornerShape(18.dp))
            .padding(vertical = 12.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (frequency == null) "--" else note,
            color = palette.ink,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = if (frequency == null) {
                "A4 = 440 Hz"
            } else {
                "$stringNote · ${String.format("%.2f", frequency)} Hz"
            },
            color = palette.inkSoft,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
    }
}
