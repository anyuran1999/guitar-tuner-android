package com.xtgxiso.guitartuner.ui.tuner

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * 调音主界面入口。
 *
 * 当前阶段：只做静态界面（见 StaticTunerScreen），音频检测逻辑完全保留未动：
 * - 音频算法 / 引擎：audio 包（YinPitchDetector / TuningEngine / ...）
 * - 原音频版交互界面：TunerScreenLegacy.kt（完整保留，后续可直接切回）
 *
 * 保留 viewModel / onOpenSettings / darkTheme 参数，使 MainActivity 无需改动，
 * 接回音频时只需把本文件改为调用 TunerScreenLegacy 即可。
 */
@Composable
fun TunerScreen(
    viewModel: TunerViewModel,
    onOpenSettings: () -> Unit,
    darkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    StaticTunerScreen(
        viewModel = viewModel,
        modifier = modifier,
        onOpenSettings = onOpenSettings
    )
}
