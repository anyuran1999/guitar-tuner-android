package com.xtgxiso.guitartuner

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xtgxiso.guitartuner.data.ThemeMode
import com.xtgxiso.guitartuner.service.TunerForegroundService
import com.xtgxiso.guitartuner.ui.settings.SettingsScreen
import com.xtgxiso.guitartuner.ui.settings.SettingsViewModel
import com.xtgxiso.guitartuner.ui.theme.GuitarTunerTheme
import com.xtgxiso.guitartuner.ui.tuner.TunerScreen
import com.xtgxiso.guitartuner.ui.tuner.TunerViewModel
import com.xtgxiso.guitartuner.util.AppIntegrity

/** 唯一 Activity：承载 Compose 页面与主题切换，无启动页、无复杂动画 */
class MainActivity : ComponentActivity() {

    private val tunerViewModel: TunerViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()

    /** 签名完整性校验结果：false 时只展示警告，不启动任何采集服务 */
    private val signatureOk: Boolean by lazy { AppIntegrity.isOfficialSignature(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 完整性校验失败：给出明确提示并阻止进入调音，绝不静默启动麦克风
        if (!signatureOk) {
            Toast.makeText(this, R.string.integrity_title, Toast.LENGTH_LONG).show()
        }

        AppContainer.init(application)

        // edge-to-edge：内容延伸到状态栏/导航栏与挖孔区域，由 Compose 处理 insets
        enableEdgeToEdge()

        setContent {
            val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // 状态栏图标颜色跟随深浅模式，适配手势导航与澎湃OS 深色模式
            DisposableEffect(darkTheme) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
                onDispose { }
            }

            var screen by remember { mutableStateOf(Screen.TUNER) }

            GuitarTunerTheme(darkTheme = darkTheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    if (!signatureOk) {
                        // 签名不符：只展示警告，不注册任何采集逻辑，防止冒名包滥用麦克风
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.integrity_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.integrity_desc),
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 16.dp)
                            )
                        }
                    } else {
                        when (screen) {
                            Screen.TUNER -> TunerScreen(
                                viewModel = tunerViewModel,
                                onOpenSettings = { screen = Screen.SETTINGS },
                                darkTheme = darkTheme
                            )
                            Screen.SETTINGS -> SettingsScreen(
                                viewModel = settingsViewModel,
                                onBack = {
                                    tunerViewModel.syncEngine()
                                    screen = Screen.TUNER
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    /** 用户真正退出应用时停止服务，保证无后台残留进程 */
    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            stopService(TunerForegroundService.stopIntent(this))
        }
    }

    private enum class Screen { TUNER, SETTINGS }
}
