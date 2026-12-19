# ADR 0001：LingoTranslate 技术栈与 UI 复用策略

- 状态：已接受（锁定，后续不得中途换栈）
- 日期：2026-12-19
- 决策范围：Android APK（主交付物），GitHub 开源（MIT），GitHub Actions 云端打包
- 参考项目：June（`June/`，`https://github.com/DenserMeerkat/June`，v2.4.0，**GPL-3.0**）

## 1. 背景与参考项目扫描结论

在写任何业务代码之前，对工作区 `June/` 做了完整扫描，结论如下：

| 维度 | June 的真实实现 |
| --- | --- |
| 技术栈 | Kotlin 2.3.20、Jetpack Compose（BOM 2026.09.00 / Material3 1.5.0-alpha22）、Material 3 Expressive、AGP 9.3.1、Gradle 9.5.0 |
| 模块结构 | 多模块：`:app`（`com.denser.june`）+ `:core`（`com.denser.june.core`，Room / DataStore / 网络 / 领域模型） |
| 导航与自适应 | Navigation 3（`androidx.navigation3`）、Material 3 Adaptive 双栏、手机底栏 + 展开态分栏 |
| 主题与配色 | `JuneTheme` 基于 MaterialKolor 生成配色；Android 12+ 支持 `system_accent1_200` 动态取色；`ThemeMode` 支持跟随系统/浅色/深色；纯黑 AMOLED、可调字体 |
| UI 语言 | 大圆角 `28dp` 卡片、`surfaceContainerLow` 容器、胶囊 Pill、`FilledIconButton` 顶栏按钮、彩色图标徽章、底部悬浮胶囊导航 |
| 设置页 | 按分类分组的 Connected List + `SettingSection` + 开关/单选/滑块瓷砖；含外观、通用、语言、关于、隐私、同步等 |
| 状态与依赖注入 | ViewModel + StateFlow + Koin；Room + DataStore + OkHttp/Retrofit + kotlinx.serialization |
| i18n | Android `strings.xml` 多语言（含 `values-zh-rCN`），Weblate 社区翻译；应用内语言切换 |
| 其他 | edge-to-edge、AndroidX SplashScreen、自定义字体（含 Google Fonts 加载）、Gradle 版本目录 |

### 许可证结论

`June/LICENSE` 为 **GNU General Public License v3.0**（copyleft）。因此：

- **禁止**把 June 的 `.kt` 源码、资源、字体或图片直接复制进本项目。
- **允许且采用**：参考其 UI 设计语言、交互结构、信息架构和主题思路，独立重写全部代码与资源。
- 本项目自身以 **MIT** 发布；`June/` 仅作为本地参考目录保留在 `.gitignore` 中，不进入本仓库构建与发行物。
- 参考项目名称、链接、许可证与“仅作设计参考、未复制源码”的声明写入 `NOTICE.md` 与 `README.md`。

## 2. 选型评估

### 2.1 平台目标

| 评估项 | Kotlin + Jetpack Compose（June 同栈） | Flutter |
| --- | --- | --- |
| 硬需求 Android APK | 原生支持，工具链成熟 | 支持，但需额外安装 Flutter SDK |
| iOS / Web / 桌面（加分项，非硬需求） | 仅 Android；跨端需另起工程 | 一套代码可跨端 |
| 复用 June 的 MD3 UI 与主题 | **可直接复用设计体系与架构模式**（GPL 下独立重写） | 必须把 Compose UI 全部重写为 Dart/Widget |
| 与本机环境匹配 | 已有 Android SDK（API 35/36.1/37）、JDK 21、Gradle 缓存 | 本机无 Flutter SDK |
| 结论 | **满足全部硬需求，加分项不构成换栈理由** | 仅为非硬需求的跨端加分，代价是 UI 重写 |

### 2.2 功能风险

| 功能 | Kotlin + Compose 方案与风险 | Flutter 方案与风险 |
| --- | --- | --- |
| 系统 TTS | `android.speech.tts.TextToSpeech`，不依赖 Google Play Services，失败可回调降级 | `flutter_tts` 插件封装系统 TTS，需维护插件版本 |
| 语音输入（可选） | `RecognizerIntent` + `RECORD_AUDIO` 运行时权限，无第三方 SDK，失败可提示 | `speech_to_text` 插件，国内机型依赖系统语音服务且插件更新不可控 |
| 拍照 OCR（可选，不阻塞 MVP） | 可接国内 OCR SDK 或 ML Kit（需避免 GMS 强依赖）；本期只保留扩展点 | 需国内 OCR 插件或自写 Platform Channel |
| 本地数据库 | Room（编译期校验 SQL，成熟稳定） | sqflite / Isar / Drift，均需额外依赖与版本磨合 |
| 剪贴板 | Android `ClipboardManager`，Android 10+ 仅前台可读，按需提示 | `super_clipboard` 等插件，前后台限制相同 |
| 分享 / CSV 导出 | 原生 `ACTION_SEND` + Storage Access Framework，无需存储权限 | `share_plus` / `file_picker` 插件 |
| 国内可用性 | 全部依赖来自 Google Maven / Maven Central，可镜像；不引入任何 GMS/Firebase | 需同时配置 pub 镜像与 Gradle 镜像，供应链更长 |

### 2.3 打包成本

| 评估项 | Kotlin + Compose | Flutter |
| --- | --- | --- |
| 本地构建 | `./gradlew assembleRelease`，JDK 17/21 + Android SDK 即可 | 需 Flutter SDK + Android SDK + Dart 依赖 |
| GitHub Actions | `ubuntu-latest` + JDK 17 + Android SDK，`./gradlew lintDebug testDebugUnitTest assembleRelease` | 需 `subosito/flutter-action` 额外步骤 |
| 签名 | Gradle `signingConfigs` 读取 Secrets 解码的 keystore，未配置回退 debug 签名 | 同样需配置 signingConfig，但多一层 Flutter 构建参数 |
| 国内镜像 | Gradle 发行版与 Maven 镜像文档化即可 | 需同时配置 `PUB_HOSTED_URL`、`FLUTTER_STORAGE_BASE_URL` 与 Gradle 仓库 |

### 2.4 维护成本

| 评估项 | Kotlin + Compose | Flutter |
| --- | --- | --- |
| 团队熟悉度 / 与参考项目一致性 | 与 June 同栈，可直接沿用 ViewModel + StateFlow + Koin + Room + DataStore 模式 | 需维护两套生态认知 |
| 调试 | Android Studio 原生调试、Compose Preview、Lint | Flutter DevTools + Android 原生层双栈调试 |
| 插件升级 | AndroidX/BOM 统一版本，风险可控 | 插件对 Flutter/Dart 版本敏感，国内镜像易滞后 |
| 代码量 | 复用参考设计，重写成本可控 | UI 全量重写，工作量显著更高 |

## 3. 决策规则核对

1. **默认沿用参考项目技术栈**：June 实际为 Kotlin + Jetpack Compose + Material 3 + Gradle 多模块。→ 命中。
2. 只有“明确必须跨 iOS/Web/桌面，且接受 UI 重写与插件风险”才考虑 Flutter：本项目 iOS/Web/桌面仅为加分项，未提出硬性跨端要求。→ 不命中。
3. 参考项目不是 Flutter。→ 不适用。
4. 参考项目许可证为 GPL-3.0：不拷源码，但完整复用其设计语言与架构模式，独立实现。

## 4. 最终决策

**选择：Kotlin + Jetpack Compose + Material 3，Gradle 多模块（`:app` + `:core`），Android 优先。**

### 4.1 理由

- 与参考项目同栈，UI 设计语言、主题结构、设置页信息架构、状态管理模式可最大化沿用，同时不触碰 GPL 源码复制红线。
- 全部核心能力（TTS、语音识别、剪贴板、分享、CSV 导出、Room、DataStore、OkHttp）均有原生或 AndroidX 方案，**不依赖 Google Play Services、Firebase、Google Fonts、Google 翻译 API**。
- 国内网络环境下只需 Gradle 依赖拉取，且可用镜像加速；运行期只访问可选的百度翻译开放平台（国内直连）。
- GitHub Actions 可直接用 JDK 17 + Android SDK 完成 lint、单测、release 构建与 artifact 上传。

### 4.2 版本锁定（本项目实际使用）

| 组件 | 版本 | 说明 |
| --- | --- | --- |
| Gradle | 8.9 | Wrapper 锁定；本机与 CI 一致 |
| Android Gradle Plugin | 8.7.3 | 稳定版，支持 compileSdk 35 |
| Kotlin | 2.0.21 | Compose Compiler Gradle Plugin 同版本 |
| KSP | 2.0.21-1.0.28 | Room 注解处理 |
| Compose BOM | 2024.12.01 | Material3 1.3.x，Material 3 组件齐全 |
| compileSdk / targetSdk / minSdk | 35 / 35 / 26 | 本机已安装 `platforms;android-35`，构建工具使用 `36.0.0` |
| JDK | 17（CI 与字节码目标） | 本地 Android Studio JBR 21 可运行 Gradle 8.9 |
| Koin | 4.0.0 | 依赖注入，沿用 June |
| Room / DataStore | 2.6.1 / 1.1.1 | 历史、生词本、内置词典 / 设置与本地 API Key |
| OkHttp / kotlinx.serialization | 4.12.0 / 1.7.3 | 百度翻译开放平台请求与 JSON 解析 |
| 百度翻译开放平台 API | `https://fanyi-api.baidu.com/api/trans/vip/translate` | 国内直连；无 Key 自动使用离线词典 |

> 未采用 June 的 AGP 9.3.1 / Kotlin 2.3.20 / Material3 1.5 alpha：这些版本更前沿，但与本机 Android SDK 平台及缓存不匹配，alpha API 变动也会增加交付风险。本项目锁定成熟稳定组合，视觉与交互仍按 June 的 Material 3 风格独立实现。

### 4.3 复用方案（设计参考，独立重写）

| June 的设计资产 | LingoTranslate 的独立实现 |
| --- | --- |
| 大圆角卡片 + `surfaceContainerLow` 容器层级 | `LingoTheme` 统一 Shapes（28dp extraLarge）与配色；`SettingSection`/`SettingCard` |
| 动态取色 + 种子色 + 深浅色/跟随系统 + AMOLED | `LingoTheme.kt`：`dynamicLightColorScheme/dynamicDarkColorScheme`（Android 12+）+ 6 组手工调校种子配色 + 纯黑覆盖 + `ThemeMode` |
| 胶囊 Pill、彩色图标徽章、空态/横幅 | `PillTag`、`IconBadge`、`StatusBanner`、`EmptyState` 等自有组件 |
| 顶部栏 `FilledIconButton` 动作按钮 | `LingoTopBar` 系列 + `LingoIconButton` |
| 设置页分组列表与关于/主题面板 | `SettingsScreen` + 外观/语言/翻译/API 配置 BottomSheet + 许可与隐私 BottomSheet |
| 底部导航 + 展开态自适应 | 手机 `NavigationBar`，宽度 ≥ 720dp 使用 `NavigationRail` |
| `app` + `core` 分层、ViewModel + StateFlow + Koin + Room + DataStore | 同样的分层与状态管理；`core` 承载模型、数据库、Provider、仓库、CSV 与单测 |
| 多语言资源 + 应用内语言切换 | 默认中文 `values/strings.xml` + `values-en/strings.xml`，`AppCompatDelegate.setApplicationLocales` 切换并持久化 |

### 4.4 风险与缓解

| 风险 | 缓解措施 |
| --- | --- |
| GPL 许可证污染 | 不复制 June 任何源码/资源；只参考设计模式并独立实现；`NOTICE.md` 明确归属；`June/` 被 `.gitignore` 排除 |
| 百度翻译 API 不可用、超时或限额 | 单次请求超时 8 秒、网络错误/5xx 重试 1 次、内存缓存、失败自动回退离线词典，并给出可读错误与回退提示 |
| 未配置 API Key | 默认 `AUTO` 自动走离线词典与离线演示翻译，不崩溃；设置页明确提示 |
| 动态取色仅 Android 12+ | 低版本自动使用种子配色；设置页展示当前系统是否支持 |
| 系统 TTS / 语音识别服务缺失或被禁用 | 捕获初始化与识别错误，SnackBar 友好提示，不阻塞文本翻译；语音输入权限按需申请 |
| 剪贴板隐私（Android 10+ 限制） | 默认不自动读取；仅提供“粘贴”按钮与可选“进入翻译页时读取剪贴板”开关，只做填入建议、不自动上传 |
| 国内依赖拉取慢 | README 提供 Gradle 发行版与 Maven 镜像配置；依赖全部来自 Google Maven / Maven Central，无 GMS 运行依赖 |
| 本地无正式签名证书 | 本地与 CI 未配置签名 Secrets 时用 debug 签名产出 `app-release.apk`，日志、Step Summary、应用内“关于”明确标注“非生产签名” |

### 4.5 对 GitHub Actions APK 打包的影响

- 使用 `ubuntu-latest` + `actions/setup-java@v4`（Temurin JDK 17）+ `android-actions/setup-android@v3`，安装 `platforms;android-35` 与 `build-tools;36.0.0`。
- 流水线：`./gradlew lintDebug testDebugUnitTest assembleRelease`。
- 签名：从 `ANDROID_KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD` 解码并写入 `$RUNNER_TEMP/release.keystore`，通过环境变量 `RELEASE_STORE_FILE` 等注入 `app/build.gradle.kts`；不写入仓库。Secrets 不完整时回退 debug 签名并输出 warning 与 Step Summary。
- 产物：`dist/app-release.apk` 由 `actions/upload-artifact@v4` 上传；`v*` tag 触发时由 `softprops/action-gh-release@v2` 创建 GitHub Release。
- 无 Flutter 步骤、无 pub 镜像需求，流水线更短、更稳定。

## 5. 锁定声明

后续开发不再评估或切换到 Flutter、React Native 等其它技术栈。OCR、文档翻译、屏幕翻译、离线模型翻译等可选增强以接口或后续扩展点形式记录在 README，不阻塞本期 MVP。
