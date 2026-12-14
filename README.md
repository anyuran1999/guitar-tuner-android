# 吉他调音器 GuitarTuner

一款**纯本地运行**的安卓吉他调音工具：打开即用，无联网、无账号、无广告、无数据上传。基于 Kotlin + Jetpack Compose + MVVM，使用 YIN 算法实时识别六根空弦音高，适配 Android 10（API 29）及以上，并针对国产定制系统（含小米澎湃 OS）的后台保活、音频焦点、深色模式与手势导航做了适配。

## 功能特性

- **音高识别**：AudioRecord 实时采集麦克风（44.1kHz / 单声道 / PCM16），纯 Kotlin 实现的 YIN 算法，差分 + 累积均值归一化 + 抛物线插值，音高精度 ±3 音分，弹响后约 46ms 出结果。
- **低音优化**：检测周期上限按 70Hz 设定，完整覆盖 6 弦 E2（82.41Hz），避免低频误判到低八度。
- **六弦识别**：自动匹配 E2/A2/D3/G3/B3/E4；支持自动识别弦与手动选弦两种模式。
- **交互表盘**：Canvas 自绘指针表盘，偏低左偏红、偏高右偏红、±5 音分居中变绿；大字号显示音名、弦号与实时频率。
- **降噪与延迟**：RMS 能量门 + YIN 置信度双层过滤，灵敏度三档可调，轻度平滑抑制跳针。
- **设置项**：A4 基准音 430–450Hz、深浅色跟随系统、灵敏度低/中/高三档。
- **息屏调音**：microphone 类型前台服务 + 唤醒锁，息屏持续运行；来电或第三方占用音频时自动暂停、焦点恢复后续采。

## 隐私与安全

设计上把"不泄露、不被冒名"作为硬约束：

- **无 INTERNET 权限**，源码零网络调用，无第三方 SDK / 广告 / 统计，音频只在本机内存处理，不落盘、不上传。
- **权限最小化**：仅麦克风、前台服务、麦克风前台服务（Android 14+）、通知、唤醒锁；关闭应用数据备份与明文流量。
- **组件面收窄**：只有一个导出 Activity（启动入口），服务不导出，无 Receiver / Provider 可被外部唤起。
- **签名完整性校验**：应用启动核对自身签名证书 SHA-256 指纹，被第三方重签名打包后拒绝进入调音功能，防止冒名应用滥用麦克风。
- **R8 代码压缩与混淆**：release 构建开启代码与资源精简，包体约 7.7MB。

> 说明：签名校验属于"提高破解门槛"，不能抵御专业级逆向修改；真正的机密数据不存在本应用中。

## 技术栈

| 项 | 选型 |
|---|---|
| 语言 | Kotlin |
| UI | Jetpack Compose (Material 3) |
| 架构 | MVVM（ViewModel + StateFlow） |
| 音频 | AudioRecord + 自研 YIN 算法 |
| 构建 | Gradle 8.9 / AGP 8.7+ / compileSdk 35 |
| 本地存储 | SharedPreferences（仅设置项） |

## 工程结构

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
└── ui/                          # 主题 / 指针表盘 / 调音页 / 设置页
```

## 编译

需要 JDK 17 + Android SDK Platform 35 / Build Tools 35.0.0。

- **Android Studio**：打开工程根目录，等待 Gradle Sync，Run 或 `Build > Generate Signed Bundle/APK`。
- **命令行**：仓库已包含 Gradle Wrapper（8.9），无需预装 Gradle：

```bash
export JAVA_HOME=/path/to/jdk-17
export PATH="$JAVA_HOME/bin:$PATH"
./gradlew assembleRelease          # Windows 用 gradlew.bat
```

> 首次运行 Wrapper 会从 Gradle 官方下载 8.9 发行版；国内网络较慢时，可把 `gradle/wrapper/gradle-wrapper.properties` 里的 `distributionUrl` 换成腾讯云镜像 `https://mirrors.cloud.tencent.com/gradle/gradle-8.9-bin.zip`。

`assembleRelease` 产出未签名包 `app/build/outputs/apk/release/app-release-unsigned.apk`，需用你自己的 keystore 签名后才能安装：

```bash
apksigner sign --ks your.jks --ks-key-alias <alias> \
  --out app-release.apk app/build/outputs/apk/release/app-release-unsigned.apk
apksigner verify app-release.apk
```

> 注意：本仓库**不含签名密钥**。请使用你自己生成的 keystore 签名；若要通过本应用的签名完整性校验，需将 `util/AppIntegrity.kt` 中的 `OFFICIAL_SHA256` 替换为你证书指纹（不带冒号的大写十六进制），否则应用会显示"完整性校验未通过"。

## 兼容性说明

- 最低 Android 10 / API 29。Android 9 及更低版本无法运行（Compose 依赖调用了 API 29 的方法）。
- 模拟器通常没有真实麦克风，只能查看界面；音高识别需在有麦克风的真机上验证。
