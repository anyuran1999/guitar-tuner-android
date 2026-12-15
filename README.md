<div align="center">

# 🎸 吉他调音器 · Guitar Tuner

**纯本地运行 · 无联网 · 无广告 · 打开即用**
**100% offline · No ads · No account · Just open and tune**

<p>
  <a href="#chinese">🇨🇳 中文</a> &nbsp;|&nbsp; <a href="#english">🇺🇸 English</a>
</p>

<a href="https://github.com/anyuran1999/guitar-tuner-android/raw/main/app-release-signed.apk"><img alt="下载 APK" src="https://img.shields.io/badge/%E4%B8%8B%E8%BD%BD-Download%20APK%20%7C%2012.91MB-2ea44f?style=for-the-badge&logo=android&logoColor=white"></a>

<p><sub>Android 10+ · v3 签名 · SHA-256 校验见下方 / see checksum below</sub></p>

</div>

---

<a name="chinese"></a>

## 🇨🇳 中文说明

一款**纯本地运行**的安卓吉他调音工具：打开即用，无联网、无账号、无广告、无数据上传。基于 Kotlin + Jetpack Compose + MVVM，使用 YIN 算法实时识别六根空弦音高，适配 Android 10（API 29）及以上，并针对国产定制系统（含小米澎湃 OS）的后台保活、音频焦点、深色模式与手势导航做了适配。

### 📥 下载安装

- 点击页面顶部的绿色 **下载 APK** 按钮，下载 `app-release-signed.apk`（约 12.91MB）。
- 传到手机后点击安装；首次安装需在系统设置中允许"安装未知来源应用"。
- **官方包校验值（SHA-256）**：
  ```
  b325e213ce6030f86fbd01e1e172ba3946b9d25be7feae5bd755ce24f0bafff6
  ```
  安装前可用任意哈希校验工具核对，确保下载的包未被篡改。

### 📌 当前版本状态

- **下载按钮与源码已同步到同一版本**：新 UI（木质水彩背景、横竖屏两套布局、六根弦可点击切换）已接回音频检测，**可以真正调音**。
- 自动模式会跟随识别到的弦高亮；点击任意一根弦会切到「手动选弦」并锁定目标音，表盘指针、音名与频率按实时音分联动。声音衰减后读数保持约 3 秒，方便微调。
- `ui/tuner/TunerScreenLegacy.kt` 保留了上一版蓝白交互界面作为备份，不参与当前运行。

### ✨ 功能特性

- **音高识别**：AudioRecord 实时采集麦克风（44.1kHz / 单声道 / PCM16），纯 Kotlin 实现的 YIN 算法，差分 + 累积均值归一化 + 抛物线插值，音高精度 ±3 音分，弹响后约 46ms 出结果。
- **低音优化**：检测周期上限按 70Hz 设定，完整覆盖 6 弦 E2（82.41Hz），避免低频误判到低八度。
- **六弦识别**：自动匹配 E2/A2/D3/G3/B3/E4；支持自动识别弦与手动选弦两种模式，点击六弦胶囊即可锁定目标弦（E2 82.41 / A2 110 / D3 146.83 / G3 196 / B3 246.94 / E4 329.63 Hz）。
- **交互表盘**：木质水彩背景上的大号拱形表盘（Canvas 自绘刻度与指针），偏低左偏、偏高右偏；±5 音分为绿色安全带、±5~15 音分为黄色提示区，指针绑定平滑后音分不再乱跳；大字号显示音名、弦号与音分状态，横竖屏各有独立布局。
- **音分偏差轨迹图**：表盘下方以滚动折线显示最近 3 秒的音分偏差，含 0 音分标准线与 ±5 音分绿带（纵轴 -50~+50¢），并实时显示当前音分、稳定平均值与状态，便于看出调音趋势。
- **读数保持与已调准**：拨弦声音衰减后最后一次有效读数保持约 3 秒；音分经 EMA 平滑后指针稳定；连续约 0.5 秒落在 ±5 音分内才判定"已调准"。静音时画面冻结并显示"等待拨弦 / 信号弱"，不出现乱跳。
- **降噪与延迟**：RMS 能量门 + YIN 置信度双层过滤，灵敏度三档可调；手动选弦只在目标频率附近认定，避免高八度误判。
- **设置项**：A4 基准音 430–450Hz、深浅色跟随系统、灵敏度低/中/高三档。
- **息屏调音**：microphone 类型前台服务 + 唤醒锁，息屏持续运行；来电或第三方占用音频时自动暂停、焦点恢复后续采。

### 🔒 隐私与安全

设计上把"不泄露、不被冒名"作为硬约束：

- **无 INTERNET 权限**，源码零网络调用，无第三方 SDK / 广告 / 统计，音频只在本机内存处理，不落盘、不上传。
- **权限最小化**：仅麦克风、前台服务、麦克风前台服务（Android 14+）、通知、唤醒锁；关闭应用数据备份与明文流量。
- **组件面收窄**：只有一个导出 Activity（启动入口），服务不导出，无 Receiver / Provider 可被外部唤起。
- **签名完整性校验**：应用启动核对自身签名证书 SHA-256 指纹，被第三方重签名打包后拒绝进入调音功能，防止冒名应用滥用麦克风。
- **R8 代码压缩与混淆**：release 构建开启代码与资源精简，包体约 12.91MB（含横竖屏背景与按钮素材）。

> 说明：签名校验属于"提高破解门槛"，不能抵御专业级逆向修改；真正的机密数据不存在本应用中。签名密钥（`.jks`）**不在本仓库中**。

### 🛠 技术栈

| 项 | 选型 |
|---|---|
| 语言 | Kotlin |
| UI | Jetpack Compose (Material 3) |
| 架构 | MVVM（ViewModel + StateFlow） |
| 音频 | AudioRecord + 自研 YIN 算法 |
| 构建 | Gradle 8.9 / AGP 8.7+ / compileSdk 35 |
| 本地存储 | SharedPreferences（仅设置项） |

### 📁 工程结构

```
app/src/main/java/com/xtgxiso/guitartuner/
├── MainActivity.kt              # 唯一入口 + 完整性校验 + 主题/edge-to-edge
├── AppContainer.kt              # 依赖容器
├── audio/
│   ├── YinPitchDetector.kt      # YIN 音高检测算法
│   ├── MicrophoneAudioSource.kt # AudioRecord 采集
│   ├── AudioFocusManager.kt     # 音频焦点管理
│   └── TuningEngine.kt          # 采集-检测-发射调度
├── data/                        # 六弦模型 / 读数模型 / 设置存储
├── service/                     # 前台服务（息屏持续调音）
├── util/AppIntegrity.kt         # 签名完整性校验
└── ui/
    ├── theme/                   # 浅色/深色主题与参考图配色
    └── tuner/                   # TunerScreen（路由）/ StaticTunerScreen（新 UI 静态版）
                                 # TunerScreenLegacy（旧版音频交互界面，待接回）/ ViewModel
```

新 UI 资源位于 `app/src/main/res/drawable-nodpi/`：`bg_land.png` / `bg_port.png`（横竖屏背景）、`panel_info.png`、`btn_main_normal.png` / `btn_main_pressed.png`、`icon_mic.png` / `icon_settings.png` / `icon_back.png`、`tuner_slot.png`。

### 🔨 自行编译

需要 JDK 17 + Android SDK Platform 35 / Build Tools 35.0.0。仓库已包含 Gradle Wrapper（8.9）。

```bash
export JAVA_HOME=/path/to/jdk-17
export PATH="$JAVA_HOME/bin:$PATH"
./gradlew assembleRelease          # Windows 用 gradlew.bat
```

`assembleRelease` 产出未签名包 `app/build/outputs/apk/release/app-release-unsigned.apk`，需用你自己的 keystore 签名后才能安装：

```bash
apksigner sign --ks your.jks --ks-key-alias <alias> \
  --out app-release.apk app/build/outputs/apk/release/app-release-unsigned.apk
apksigner verify app-release.apk
```

> 首次运行 Wrapper 会从 Gradle 官方下载 8.9；国内网络较慢时，可把 `gradle/wrapper/gradle-wrapper.properties` 的 `distributionUrl` 换成腾讯云镜像 `https://mirrors.cloud.tencent.com/gradle/gradle-8.9-bin.zip`。
> 本仓库**不含签名密钥**。若自行编译并希望通过完整性校验，请把 `util/AppIntegrity.kt` 中的 `OFFICIAL_SHA256` 替换为你自己证书的指纹（不带冒号的大写十六进制），否则应用会显示"完整性校验未通过"。

### ⚠️ 兼容性

- 最低 Android 10 / API 29。Android 9 及更低版本无法运行（Compose 依赖调用了 API 29 的方法）。
- 模拟器通常没有真实麦克风，只能查看界面；音高识别需在有麦克风的真机上验证。

---

<a name="english"></a>

## 🇺🇸 English

A **fully offline** Android guitar tuner: open and tune, with no network, no account, no ads, and no data upload. Built with Kotlin + Jetpack Compose + MVVM, it uses a YIN algorithm to detect the pitch of all six open strings in real time. It supports Android 10 (API 29) and above, with adaptations for Chinese OEM ROMs (including Xiaomi HyperOS) covering foreground-service keep-alive, audio focus, dark mode, and gesture navigation.

### 📥 Download & Install

- Click the green **Download APK** button at the top of this page to get `app-release-signed.apk` (about 12.91 MB).
- Transfer it to your phone and tap to install; you may need to allow "install unknown apps" on first install.
- **Official package checksum (SHA-256)**:
  ```
  b325e213ce6030f86fbd01e1e172ba3946b9d25be7feae5bd755ce24f0bafff6
  ```
  Verify with any hash tool before installing to ensure the package has not been tampered with.

### 📌 Current status

- **The download button and the source are now in sync**: the new UI (wooden watercolor backgrounds, separate landscape/portrait layouts, six tappable strings) has audio detection reconnected and **real tuning works**.
- Auto mode highlights the detected string; tapping any string switches to "Manual" and locks the target note. The needle, note name and frequency follow the live cents reading. After a pluck fades, the last reading is held for about 3 seconds for fine tuning.
- `ui/tuner/TunerScreenLegacy.kt` keeps the previous blue-white UI as a backup and is not used at runtime.

### ✨ Features

- **Pitch detection**: Real-time microphone capture via AudioRecord (44.1 kHz / mono / PCM16), with a pure-Kotlin YIN implementation — difference function + cumulative mean normalization + parabolic interpolation. Accuracy ±3 cents, response in about 46 ms.
- **Low-note optimization**: The search window covers down to 70 Hz, fully including the 6th string E2 (82.41 Hz), avoiding octave errors.
- **Six-string tuning**: Auto-matches E2/A2/D3/G3/B3/E4; supports auto-detect and manual selection — tap a string chip to lock its target frequency (E2 82.41 / A2 110 / D3 146.83 / G3 196 / B3 246.94 / E4 329.63 Hz).
- **Analog-style gauge**: A large Canvas-drawn arc meter on a wooden watercolor background — indicator left when flat, right when sharp; a green safe band within ±5 cents and a yellow hint band for ±5~15 cents. The needle follows smoothed cents so it no longer jitters. Large note name, string number and cents status, with separate landscape and portrait layouts.
- **Cents trajectory chart**: Below the gauge, a scrolling line chart shows the last 3 seconds of cents deviation with a 0-cent reference line and ±5-cent green band (vertical axis -50~+50¢), alongside live current cents, stable average, and status — making tuning trends easy to read.
- **Reading hold & in-tune confirmation**: After a pluck fades, the last valid reading stays about 3 seconds; cents are EMA-smoothed to steady the needle; only after staying within ±5 cents for about 0.5 s is "In tune" confirmed. On silence the view freezes and shows "Waiting for pluck / weak signal" instead of jumping around.
- **Noise filtering & low latency**: Dual filtering via RMS energy gate + YIN confidence, three sensitivity levels; manual string selection only accepts frequencies near the target to avoid octave mis-detection.
- **Settings**: A4 reference 430–450 Hz, light/dark/follow-system, and three sensitivity levels.
- **Screen-off tuning**: microphone-type foreground service + wake lock keeps tuning running with the screen off; automatically pauses on incoming calls or when another app takes audio focus, and resumes afterwards.

### 🔒 Privacy & Security

Privacy and anti-impersonation are hard constraints by design:

- **No INTERNET permission**, zero network calls in source, no third-party SDK / ads / analytics. Audio is processed only in on-device memory — never written to disk or uploaded.
- **Minimum permissions**: microphone, foreground service, microphone foreground service (Android 14+), notifications, and wake lock only. App data backup and cleartext traffic are disabled.
- **Minimal component surface**: a single exported Activity (launcher entry); the service is not exported; no Receiver / Provider can be invoked externally.
- **Signature integrity check**: on startup the app verifies its own signing certificate SHA-256; if repackaged and re-signed by a third party, it refuses to enter tuning mode, preventing an impersonating app from abusing the microphone.
- **R8 code shrinking & obfuscation**: release builds enable code and resource shrinking; package size about 12.91 MB (including landscape/portrait backgrounds and button assets).

> Note: the signature check raises the bar against casual tampering; it cannot defend against professional reverse engineering. No secret data lives in this app. The signing key (`.jks`) is **not** included in this repository.

### 🛠 Tech Stack

| Item | Choice |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose (Material 3) |
| Architecture | MVVM (ViewModel + StateFlow) |
| Audio | AudioRecord + in-house YIN algorithm |
| Build | Gradle 8.9 / AGP 8.7+ / compileSdk 35 |
| Local storage | SharedPreferences (settings only) |

### 📁 Project Structure

```
app/src/main/java/com/xtgxiso/guitartuner/
├── MainActivity.kt              # Single entry + integrity check + theme/edge-to-edge
├── AppContainer.kt              # Dependency container
├── audio/
│   ├── YinPitchDetector.kt      # YIN pitch detection
│   ├── MicrophoneAudioSource.kt # AudioRecord capture
│   ├── AudioFocusManager.kt     # Audio focus management
│   └── TuningEngine.kt          # Capture-detect-emit pipeline
├── data/                        # String model / reading model / settings store
├── service/                     # Foreground service (screen-off tuning)
├── util/AppIntegrity.kt         # Signature integrity check
└── ui/
    ├── theme/                   # Light/dark theme & reference-style palette
    └── tuner/                   # TunerScreen (router) / StaticTunerScreen (new static UI)
                                 # TunerScreenLegacy (previous audio UI, to be reconnected) / ViewModel
```

New UI assets live in `app/src/main/res/drawable-nodpi/`: `bg_land.png` / `bg_port.png` (landscape/portrait backgrounds), `panel_info.png`, `btn_main_normal.png` / `btn_main_pressed.png`, `icon_mic.png` / `icon_settings.png` / `icon_back.png`, and `tuner_slot.png`.

### 🔨 Build from Source

Requires JDK 17 + Android SDK Platform 35 / Build Tools 35.0.0. The repo includes the Gradle Wrapper (8.9).

```bash
export JAVA_HOME=/path/to/jdk-17
export PATH="$JAVA_HOME/bin:$PATH"
./gradlew assembleRelease          # use gradlew.bat on Windows
```

`assembleRelease` produces an unsigned APK at `app/build/outputs/apk/release/app-release-unsigned.apk`; sign it with your own keystore before installing:

```bash
apksigner sign --ks your.jks --ks-key-alias <alias> \
  --out app-release.apk app/build/outputs/apk/release/app-release-unsigned.apk
apksigner verify app-release.apk
```

> The wrapper downloads Gradle 8.9 on first run; if networks are slow, replace `distributionUrl` in `gradle/wrapper/gradle-wrapper.properties` with `https://mirrors.cloud.tencent.com/gradle/gradle-8.9-bin.zip`.
> This repo does **not** include a signing key. If you build your own and want to pass the integrity check, replace `OFFICIAL_SHA256` in `util/AppIntegrity.kt` with your certificate's fingerprint (uppercase hex, no colons); otherwise the app will show "integrity check failed".

### ⚠️ Compatibility

- Minimum Android 10 / API 29. Android 9 and below cannot run it (Compose dependencies call API 29 methods).
- Emulators usually have no real microphone, so only the UI can be previewed; pitch detection requires a real device with a microphone.

---

<div align="center">
<sub>License 见仓库 LICENSE 文件 · See the LICENSE file in this repository · Made with 🎸</sub>
</div>
