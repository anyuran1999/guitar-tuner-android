package com.xtgxiso.guitartuner.ui.tuner

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xtgxiso.guitartuner.R
import com.xtgxiso.guitartuner.audio.TuningEngine
import com.xtgxiso.guitartuner.data.GuitarStrings
import com.xtgxiso.guitartuner.data.TuningMode
import com.xtgxiso.guitartuner.ui.theme.OffRed
import com.xtgxiso.guitartuner.ui.theme.TuneGreen

/** 调音主界面：极简、大字、打开即用 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TunerScreen(
    viewModel: TunerViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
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
        if (!granted) showDeniedDialog = true
    }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* 用户拒绝也不阻断本机调音，仅影响息屏常驻体验 */ }

    fun requestNotificationIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun handleStartClick() {
        if (!micGranted) {
            showMicDialog = true
            return
        }
        requestNotificationIfNeeded()
        viewModel.startTuning()
    }

    val running = engineState != TuningEngine.EngineState.IDLE
    val paused = engineState == TuningEngine.EngineState.PAUSED

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tuner_title)) },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.settings)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 模式切换 + 手动选弦
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModeChip(
                    selected = mode == TuningMode.AUTO,
                    label = stringResource(R.string.mode_auto),
                    onClick = { viewModel.setMode(TuningMode.AUTO) }
                )
                ModeChip(
                    selected = mode == TuningMode.MANUAL,
                    label = stringResource(R.string.mode_manual),
                    onClick = { viewModel.setMode(TuningMode.MANUAL) }
                )
            }

            if (mode == TuningMode.MANUAL) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GuitarStrings.ALL.forEach { string ->
                        ModeChip(
                            selected = manualString == string.number,
                            label = "${string.number}${stringResource(R.string.string_label)}",
                            onClick = { viewModel.selectString(string.number) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 指针表盘
            TuningGauge(
                cents = reading?.cents,
                isInTune = reading?.isInTune == true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
            )

            // 大字读数
            Text(
                text = reading?.noteName ?: "--",
                style = MaterialTheme.typography.displayLarge,
                color = if (reading?.isInTune == true) TuneGreen
                    else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${reading?.stringNumber ?: "-"} ${stringResource(R.string.string_label)} · ${reading?.stringNote ?: "--"}",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "${reading?.frequency?.toInt() ?: "--"} ${stringResource(R.string.hz_unit)}",
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            // 状态提示：委托属性不能智能转换，先取局部快照
            val currentReading = reading
            val statusText = when {
                error == "no_permission" -> stringResource(R.string.permission_mic_denied)
                error == "audio_init_failed" -> stringResource(R.string.status_no_signal)
                paused -> stringResource(R.string.notification_paused)
                currentReading == null -> if (running) {
                    stringResource(R.string.status_listening)
                } else {
                    stringResource(R.string.status_idle)
                }
                currentReading.isInTune -> stringResource(R.string.status_in_tune)
                currentReading.isFlat -> stringResource(R.string.status_too_low)
                else -> stringResource(R.string.status_too_high)
            }
            val statusColor = when {
                currentReading?.isInTune == true -> TuneGreen
                currentReading != null -> OffRed
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.titleLarge,
                color = statusColor,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.in_tune_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 开始 / 停止
            if (running) {
                OutlinedButton(
                    onClick = { viewModel.stopTuning() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                ) {
                    Text(stringResource(R.string.stop_tuning), fontSize = 20.sp)
                }
            } else {
                Button(
                    onClick = { handleStartClick() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                ) {
                    Text(stringResource(R.string.start_tuning), fontSize = 20.sp)
                }
            }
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

@Composable
private fun ModeChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        modifier = modifier
    )
}
