package com.xtgxiso.guitartuner.ui.tuner

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.platform.LocalContext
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
 * 调音主界面：参考图风格——顶部标题栏、模式胶囊、六弦横排、大号拱形表盘、
 * 两侧琴头装饰、底部频率卡片。打开即用，远距离可辨。
 */
@Composable
fun TunerScreen(
    viewModel: TunerViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette: TunerViewPalette = if (isSystemInDarkTheme()) DarkTunerPalette else LightTunerPalette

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

    // 中央状态文案与音分提示
    val centsValue = currentReading?.cents
    val pitchText = when {
        currentReading == null -> "Pitch: -- / --"
        currentReading.isInTune -> "Pitch: Perfect / In Tune, ${formattedCents(centsValue!!)} cents"
        else -> "Pitch: ${formattedCents(centsValue!!)} cents"
    }
    val statusText = when {
        error == "no_permission" -> stringResource(R.string.permission_mic_denied)
        error == "audio_init_failed" -> stringResource(R.string.status_no_signal)
        paused -> stringResource(R.string.notification_paused)
        currentReading == null -> if (running) stringResource(R.string.status_listening)
            else stringResource(R.string.status_idle)
        currentReading.isHolding && !currentReading.isInTune -> stringResource(R.string.status_holding)
        currentReading.isStable && currentReading.isInTune -> stringResource(R.string.status_locked)
        currentReading.isInTune -> stringResource(R.string.status_in_tune)
        currentReading.isFlat -> stringResource(R.string.status_too_low)
        else -> stringResource(R.string.status_too_high)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.pageBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 顶部标题栏：左侧吉他图标 + 标题，右侧设置与麦克风圆形按钮
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "🎸", fontSize = 32.sp)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.tuner_title),
                        color = palette.ink,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "GUITAR TUNER",
                        color = palette.inkSoft,
                        fontSize = 11.sp,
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
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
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

            Spacer(modifier = Modifier.height(12.dp))

            // 六弦横排：始终显示六根；自动模式高亮识别弦，手动模式点击选弦
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        note = string.displayName,
                        selected = selected,
                        palette = palette,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (mode == TuningMode.MANUAL) viewModel.selectString(string.number)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 表盘 + 两侧琴头装饰
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
            ) {
                GuitarHeadstock(
                    palette = palette,
                    mirror = false,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(width = 92.dp, height = 190.dp)
                )
                GuitarHeadstock(
                    palette = palette,
                    mirror = true,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(width = 92.dp, height = 190.dp)
                )
                TuningGauge(
                    cents = centsValue,
                    isInTune = currentReading?.isInTune == true,
                    isStable = currentReading?.isStable == true,
                    isHolding = currentReading?.isHolding == true,
                    noteName = currentReading?.noteName ?: "--",
                    stringNumber = currentReading?.stringNumber,
                    stringNote = currentReading?.stringNote ?: "--",
                    frequency = currentReading?.frequency,
                    pitchText = pitchText,
                    statusText = statusText,
                    palette = palette,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .height(300.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // 底部频率卡片：显示目标音名与实时频率
            FrequencyCard(
                note = currentReading?.stringNote ?: "--",
                frequency = currentReading?.frequency,
                palette = palette,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 开始 / 停止（大字按钮，持琴站立也易点按）
            val buttonBg = if (running) palette.cardBg else palette.purple
            val buttonFg = if (running) palette.ink else Color.White
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(buttonBg)
                    .border(
                        width = if (running) 1.5.dp else 0.dp,
                        color = palette.purple,
                        shape = RoundedCornerShape(16.dp)
                    )
                    ,
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.TextButton(onClick = { handleMicClick() }) {
                    Text(
                        text = if (running) stringResource(R.string.stop_tuning)
                            else stringResource(R.string.start_tuning),
                        color = buttonFg,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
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
            .size(46.dp)
            .shadow(elevation = 3.dp, shape = CircleShape)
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
    Canvas(modifier = Modifier.size(24.dp)) {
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
            style = Stroke(width = 2.5f)
        )
        drawLine(
            color = color,
            start = Offset(w * 0.5f, h * 0.70f),
            end = Offset(w * 0.5f, h * 0.88f),
            strokeWidth = 2.5f
        )
        drawLine(
            color = color,
            start = Offset(w * 0.32f, h * 0.88f),
            end = Offset(w * 0.68f, h * 0.88f),
            strokeWidth = 2.5f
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
            .padding(horizontal = 20.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.TextButton(onClick = onClick) {
            Text(
                text = label,
                color = if (selected) palette.purple else palette.inkSoft,
                fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun StringChip(
    number: Int,
    note: String,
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
                color = if (selected) palette.purple else palette.cardBg,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.TextButton(onClick = onClick) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "🎸 ${number}弦 $note",
                    color = if (selected) palette.purple else palette.ink,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun FrequencyCard(
    note: String,
    frequency: Float?,
    palette: TunerViewPalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(palette.cardBg)
            .shadow(elevation = 3.dp, shape = RoundedCornerShape(18.dp))
            .padding(vertical = 12.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (frequency == null) "--" else note,
            color = palette.ink,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (frequency == null) {
                stringResource(R.string.status_idle)
            } else {
                "$note (${String.format("%.2f", frequency)} ${stringResource(R.string.hz_unit)})"
            },
            color = palette.inkSoft,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
    }
}
