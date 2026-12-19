# LingoTranslate（灵译）

面向中国学习、备考与教学场景的 Android 翻译与单词复习应用。使用 **Kotlin + Jetpack Compose + Material 3** 原生开发，离线词典与生词复习开箱即用；配置百度翻译开放平台密钥后可翻译长句与更多语言。

- 应用名：**LingoTranslate**（中文显示“灵译”）
- 包名 / namespace：`app.lingotranslate.dev`
- 最低系统：Android 8.0（API 26）；targetSdk / compileSdk：35
- 开源协议：**MIT**（见 [LICENSE](LICENSE)）
- 参考项目与归属：[NOTICE.md](NOTICE.md)
- 技术选型决策：[docs/adr/0001-tech-stack.md](docs/adr/0001-tech-stack.md)

> 本项目参考了开源项目 June 的 Material 3 设计语言与工程分层，但因其为 GPL-3.0，**未复制任何源码或资源**，全部界面与业务代码均为独立实现。详见 `NOTICE.md`。

---

## 功能清单

### 已实现的 MVP

| 模块 | 功能 | 离线可用 | 需要 API Key / 联网 |
| --- | --- | --- | --- |
| 首页 | 问候与主视觉卡片、学习统计、每日一词（朗读/加入生词本）、考试词库入口、最近翻译、离线/未配置 API 提示 | ✅ | — |
| 文本翻译 | 输入 / 粘贴 / 清空、5000 字计数、自动检测语言、8 种语言选择（另含自动检测）、交换语言、翻译、复制、分享、收藏、恢复到输入框 | 词典/短语/演示可用 | 长句与更多语言需百度翻译 |
| 翻译结果 | Provider 徽章、回退/离线演示提示、缓存命中提示、双语对照、词典释义面板、课堂大字样式 | ✅（离线词典/演示） | 在线结果需联网 + Key |
| 翻译历史 | Room 本地持久化、最近记录、全部历史 BottomSheet、仅看收藏、删除、清空、收藏 | ✅ | — |
| 考试词库 | 内置 60 个高频词条，覆盖中考 / 高考 / 四级 / 六级 / 考研 / 雅思 / 托福；搜索、考试标签筛选、例句、加入生词本 | ✅ | — |
| 生词本 | 添加 / 编辑 / 删除 / 搜索、考试标签与自定义标签、收藏、掌握度、复习统计、错词筛选、一键添加示例生词 | ✅ | — |
| CSV 导出 | Storage Access Framework 选择保存位置；`Front,Back,Tags` 前三列兼容 Anki 默认字段，另含完整备份列；UTF-8 BOM | ✅ | — |
| 复习 | 卡片复习（忘记 / 模糊 / 认识）、四选一选择测验、错词本、错词/掌握度统计、完成页与重来 | ✅ | — |
| 语音 | 系统 TTS 朗读原文/译文/单词；系统语音识别输入（点击时申请麦克风权限） | 系统能力 | 不依赖 Google Play 服务 |
| 剪贴板 | 一键粘贴；可选“进入翻译页时读取剪贴板”，只显示填入建议，不自动翻译、不上传 | ✅ | — |
| 设置 | 主题模式、动态取色、6 套种子配色、AMOLED 纯黑、课堂大字、界面语言（跟随系统/简体中文/English）、默认语言、翻译服务、API 配置、剪贴板开关、缓存/历史/生词清理、关于/许可/隐私/致谢 | ✅ | — |
| 自适应 | 手机底部 `NavigationBar`；宽度 ≥ 720dp 使用 `NavigationRail`；翻译页 ≥ 860dp 双栏对照 | ✅ | — |

### 可选增强（本期未实现，保留扩展点）

- 拍照 OCR 翻译：未声明 `CAMERA` 权限，不引入 Google Play Services；可在 `TranslationProvider` 之上增加 OCR → 文本 → 翻译流水线。
- 文档翻译、屏幕翻译、离线神经模型翻译：见“后续扩展点”。

### 离线能力边界（无 API Key 时）

- **可用**：内置 60 词离线词典（英↔中单词查询，含音标/词性/释义/例句/考试标签）、20 组中英短语库、基于内置词库的“离线演示”逐词替换、历史/生词本/复习/导出。
- **离线演示**不是机器翻译：长句只会替换已收录词并明确标注“离线演示”，不会伪装成通顺译文。
- **不支持**：离线状态下日语、韩语、法语、德语、西班牙语、俄语与未收录长句；此时会给出可读提示，引导配置百度翻译 API 或换用中英内容。

---

## 截图占位

> 仓库暂未附真机截图，以下位置用于后续补充（建议宽度 360dp，浅色/深色各一组）。

| 首页 | 翻译（结果 + 词典） | 生词本 | 复习（卡片 / 测验） | 设置 |
| --- | --- | --- | --- | --- |
| _待补充_ `docs/screenshots/home-light.png` | _待补充_ `docs/screenshots/translate-light.png` | _待补充_ `docs/screenshots/vocabulary-light.png` | _待补充_ `docs/screenshots/review-light.png` | _待补充_ `docs/screenshots/settings-light.png` |

---

## 参考项目复用清单

扫描对象：`June/`（[DenserMeerkat/June](https://github.com/DenserMeerkat/June) v2.4.0，GPL-3.0）。

| June 的设计 / 结构 | 本项目对应实现 | 说明 |
| --- | --- | --- |
| `app` + `core` 多模块；ViewModel + StateFlow + Koin + Room + DataStore | `:app` + `:core`，相同分层与状态管理 | 独立代码 |
| 大圆角卡片（28dp）、`surfaceContainerLow` 容器层级、胶囊标签 | `LingoTheme` Shapes、`SettingSection`、`PillTag`、`IconBadge` | 独立实现 |
| 动态取色（Android 12+ `system_accent`）+ 种子配色 + 深浅色/跟随系统 + AMOLED | `LingoTheme.kt`：`dynamicLight/DarkColorScheme` + 6 套手工调校配色 + 纯黑覆盖 | 独立实现 |
| 顶栏 `FilledIconButton` 动作按钮、居中/大标题 | `LingoIconButton` + 各页 `CenterAlignedTopAppBar` | 独立实现 |
| 设置页分组列表 + 分类标题 + 关于页 | `SettingSection` / `SettingRow` / `SettingSwitchRow` + 三大 BottomSheet（许可/隐私/致谢） | 独立实现，无 June 源码 |
| 底部导航 + 展开态自适应 | `NavigationBar`（手机）/ `NavigationRail`（≥ 720dp） | 独立实现 |
| 应用内语言切换 + `strings.xml` 多语言 | 默认中文 + `values-en`，`AppCompatDelegate.setApplicationLocales` | 独立实现 |

未使用 June 的 Google Fonts 加载、地图、媒体、同步等模块；本项目坚持系统字体、国内优先、权限最小化。

---

## 技术栈与架构

- **语言 / UI**：Kotlin 2.0.21、Jetpack Compose（BOM 2024.12.01）、Material 3、Navigation 非依赖式状态导航、自适应布局。
- **状态与 DI**：ViewModel + StateFlow + Channel 事件；Koin 4.0.0。
- **本地存储**：Room 2.6.1（history / vocabulary / dictionary 三张表）、DataStore Preferences（设置与 API 配置）。
- **网络**：OkHttp 4.12.0；百度翻译开放平台；kotlinx.serialization 1.7.3 解析 JSON。
- **构建**：Gradle 8.9（Wrapper）、AGP 8.7.3、KSP 2.0.21-1.0.28、JDK 17 字节码目标。
- **测试**：JUnit 4 + kotlinx-coroutines-test + MockWebServer。

```text
app/                                  # UI 层（applicationId = app.lingotranslate.dev）
  src/main/java/app/lingotranslate/dev/
    LingoApplication.kt / MainActivity.kt / di/AppModule.kt
    ui/theme/LingoTheme.kt            # 配色、字体缩放、Shapes、动态取色、AMOLED
    ui/components/                    # 通用 M3 组件、BottomSheet、Dialog、HistoryCard
    ui/viewmodel/                     # App / Home / Translate / Vocabulary / Dictionary / Review / Settings
    ui/screens/                       # LingoApp、Home、Translate、Vocabulary、Review、Dictionary、Settings
    util/                             # TTS、网络状态、Intent 帮助函数、本地化标签
  src/main/res/                       # 中文默认 + values-en、主题、自适应图标、locales_config
core/                                 # 领域与数据层（namespace = app.lingotranslate.core）
  src/main/java/app/lingotranslate/core/
    model/Models.kt                   # Room 实体、枚举、AppSettings、TranslationOutcome
    dictionary/SeedData.kt            # 60 个词条、20 组短语、8 个示例生词
    local/LingoDatabase.kt            # Room DAO / Database / TypeConverter
    provider/                         # TranslationProvider、Offline、Baidu、Engine、Cache
    repository/                       # Translation / Learning / Settings
    util/                             # LanguageDetector、CsvExporter
    di/CoreModule.kt
  src/test/...                        # 43 个单元测试
docs/adr/0001-tech-stack.md           # 阶段 0 技术选型 ADR
.github/workflows/android-release.yml # 云端打包
NOTICE.md / LICENSE / README.md
```

### Provider 抽象与回退

```text
UI → TranslateViewModel → TranslationRepository → TranslationEngine
                                                   ├─ BaiduTranslationProvider（已配置 Key 且选中/自动）
                                                   │     └─ 超时/网络/HTTP/错误码 → 转为可读异常
                                                   ├─ OfflineDictionaryProvider（词典 / 短语 / 离线演示）
                                                   └─ TranslationCache（LRU 120 条，TTL 10 分钟，仅内存）
```

- 默认超时 8 秒（connect / read / write / call）；网络错误、HTTP 429/5xx 自动重试 1 次，再失败回退离线。
- `AUTO`：有有效百度配置时优先百度，失败自动回退离线；无配置直接离线。`BAIDU`：未配置 Key 时标记 `isFallback` 并回退；失败同样回退。`OFFLINE`：不发任何网络请求。
- API 配置变化或清理缓存时清空翻译缓存，避免旧 Provider 结果串用。
- 日志脱敏：不启用 OkHttp 日志拦截器；异常消息不回显密钥、签名或原文；Koin 日志在 release 下关闭。
- 扩展新 Provider：实现 `TranslationProvider`（`id` / `isAvailable()` / `translate()`），在 `CoreModule` 与 `TranslationEngine` 中接入即可。

---

## 快速开始（本地构建）

### 环境要求

- JDK 17 或更高（本机使用 Android Studio 自带 JBR 21 验证；CI 使用 Temurin 17）。
- Android SDK：Platform **Android 35**、Build-Tools **36.0.0**（在 `app/build.gradle.kts` 与 `core/build.gradle.kts` 中显式指定 `buildToolsVersion = "36.0.0"`）。
- 无需安装 Flutter、Node、Google Play Services。

### 配置 SDK 路径

在仓库根目录创建 `local.properties`（已被 `.gitignore` 忽略）：

```properties
# Windows 示例
sdk.dir=D\:\\AndroidSDK
# macOS / Linux 示例
# sdk.dir=/Users/you/Library/Android/sdk
```

### 常用命令

```bash
# 查看 Wrapper 与 JDK（如未设置 JAVA_HOME，可指向 Android Studio 自带 JBR）
export JAVA_HOME="/path/to/jdk-17"        # Windows Git Bash 示例：D:/Android studio/jbr

# 单元测试（43 个用例）
./gradlew :core:testDebugUnitTest

# 静态检查（Android Lint）
./gradlew lintDebug

# Debug APK
./gradlew assembleDebug

# Release APK（未配置签名时自动使用 debug 签名，应用内会标注“非生产签名”）
./gradlew assembleRelease
# 产物：app/build/outputs/apk/release/app-release.apk
```

Windows 下可使用 `gradlew.bat` 执行相同任务。若本机未配置 `JAVA_HOME`，Android Studio 打开项目后会自动使用内置 JDK。

---

## 国内访问速度优先与镜像配置

本项目不使用 Google Fonts、Firebase、Google Play Services、Google Maps、Crashlytics 或默认 Google 翻译 API；字体全部使用系统默认字体，界面默认中文，运行期仅可选访问国内可直连的百度翻译开放平台。

### Gradle 发行版镜像

Gradle Wrapper 默认使用官方地址。国内网络下载缓慢时，可临时把 `gradle/wrapper/gradle-wrapper.properties` 中的 `distributionUrl` 替换为腾讯云镜像（本仓库在本地验证时使用的即该镜像的同一 Gradle 8.9 包）：

```properties
distributionUrl=https\://mirrors.cloud.tencent.com/gradle/gradle-8.9-bin.zip
```

### Maven / Google Maven 镜像（可选）

在 `~/.gradle/init.d/mirrors.gradle` 中添加（只影响本机，不改仓库）：

```groovy
def mirrorUrls = [
    'https://maven.aliyun.com/repository/google',
    'https://maven.aliyun.com/repository/public',
    'https://maven.aliyun.com/repository/gradle-plugin'
]
settingsEvaluated { settings ->
    settings.pluginManagement.repositories {
        mirrorUrls.each { url -> maven { setUrl(url) } }
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    settings.dependencyResolutionManagement.repositories {
        mirrorUrls.each { url -> maven { setUrl(url) } }
        google()
        mavenCentral()
    }
}
```

> 说明：本项目为 Kotlin + Compose 技术栈，不涉及 `PUB_HOSTED_URL` / `FLUTTER_STORAGE_BASE_URL`（Flutter 未采用，见 ADR）。镜像不可用时移除该 init 脚本即可回退官方源。

---

## API 配置说明（百度翻译开放平台）

在线翻译为**可选能力**，默认不携带任何密钥。

### 1. 申请密钥

1. 打开 [百度翻译开放平台](https://fanyi-api.baidu.com/)，注册并完成开发者认证。
2. 开通“通用文本翻译”服务，获取 **App ID** 与 **Secret Key**（注意区分“开发者密钥”）。
3. 百度控制台如配置了 IP 白名单，手机出口 IP 会变化，建议先不限制或按需调整。

### 2. 在应用内配置（推荐）

`设置 → 翻译与语言 → 百度翻译 API 配置`：

- 输入 App ID 与 Secret Key，点击“保存配置”。密钥仅保存在应用私有 DataStore 中，界面脱敏显示，不写日志。
- 保存后自动清理翻译缓存；可随时“清除本地配置”。
- 选择“自动”或“百度翻译（国内版）”后生效；选择“仅离线词典”时不会发起网络请求。

### 3. 构建期注入（可选，供个人/CI 构建）

在**未提交**的 `local.properties` 中写入，或在执行 Gradle 前设置同名环境变量：

```properties
BAIDU_APP_ID=your-app-id
BAIDU_SECRET_KEY=your-secret-key
```

- `core/build.gradle.kts` 读取 `local.properties` 或环境变量并写入 `BuildConfig`，仓库内不包含真实值。
- 构建期密钥会被打包进 APK，可被逆向提取；仅建议个人自用或受控分发。正式多用户产品应改用自有后端代理。
- 本地配置优先于构建期配置；清除本地配置后回退到构建期配置（如存在）。

### 4. 网络行为

| 项目 | 值 |
| --- | --- |
| 端点 | `POST https://fanyi-api.baidu.com/api/trans/vip/translate` |
| 签名 | `MD5(appId + q + salt + secretKey)` 小写十六进制 |
| 超时 | 8 秒（connect/read/write/call 各自） |
| 重试 | 网络异常、HTTP 429/5xx 最多重试 1 次，之后回退离线 |
| 缓存 | 内存 LRU 120 条，TTL 10 分钟；设置页或配置变更时清空 |
| 回退 | 在线不可用/错误/未配置时自动使用离线词典，并在结果卡片展示原因 |
| 常见错误 | 52003 App ID 无效、54001 签名错误、54003 频率受限、54004 余额不足、58000 IP 白名单等已映射为中文提示 |

---

## GitHub Actions 云端打包 APK

工作流：`.github/workflows/android-release.yml`

- **触发**：推送 `v*` tag（如 `v1.0.0`）或手动 `workflow_dispatch`。
- **环境**：`ubuntu-latest`、Temurin JDK 17、`gradle/actions/setup-gradle@v4`、`android-actions/setup-android@v3`，安装 `platforms;android-35` 与 `build-tools;36.0.0`。
- **步骤**：准备签名 → `./gradlew lintDebug testDebugUnitTest assembleRelease` → 收集 `dist/app-release.apk` → 上传 artifact → tag 时创建 GitHub Release。
- **Artifact**：`LingoTranslate-APK-<ref>`，包含 `app-release.apk` 与 `SIGNING_INFO.txt`，保留 30 天。

### 配置正式签名（GitHub Secrets）

在仓库 `Settings → Secrets and variables → Actions` 添加：

| Secret | 含义 |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | keystore 文件的 Base64（单行）：`base64 -w0 release.keystore`（Windows PowerShell：`[Convert]::ToBase64String([IO.File]::ReadAllBytes("release.keystore"))`） |
| `KEYSTORE_PASSWORD` | keystore 密码 |
| `KEY_ALIAS` | 签名 alias |
| `KEY_PASSWORD` | 该 alias 的密钥密码 |

- 工作流把 keystore 解码到 `$RUNNER_TEMP/release.keystore`，通过环境变量 `RELEASE_STORE_FILE` 等传给 Gradle，**不写入仓库**。
- 若设置了 `ANDROID_KEYSTORE_BASE64` 但缺少其余三项，构建会直接失败并给出错误，避免误用 debug 签名冒充正式包。

### 本地正式签名（可选）

除 GitHub Secrets 外，本地构建也可在仓库根目录创建被 `.gitignore` 忽略的 `keystore.properties`：

```properties
storeFile=release.keystore
storePassword=你的 keystore 密码
keyAlias=你的 alias
keyPassword=你的密钥密码
```

或设置环境变量 `RELEASE_STORE_FILE`（绝对路径）/ `RELEASE_STORE_PASSWORD` / `RELEASE_KEY_ALIAS` / `RELEASE_KEY_PASSWORD`。缺少任一项时自动回退 debug 签名，应用内仍显示“非生产签名”。**切勿提交 keystore 或 `keystore.properties`。**

### 未配置签名时

- 自动回退为 **debug 签名** 构建 `app-release.apk`，仍会上传 artifact。
- 工作流输出 `::warning::`、Step Summary 与 `SIGNING_INFO.txt` 明确标注“非生产签名”；Release 说明（tag 触发时）同样标注。
- 应用内 `设置 → 关于` 通过 `BuildConfig.IS_RELEASE_SIGNED` 显示“非生产签名（debug 签名）”或“正式发布签名”。

### 本地模拟 CI 步骤

```bash
./gradlew lintDebug testDebugUnitTest assembleRelease --stacktrace
```

发布标签示例：

```bash
git tag v1.0.0
git push origin v1.0.0
```

---

## 权限与隐私

| 权限 | 类型 | 用途 |
| --- | --- | --- |
| `INTERNET` | 必需 | 仅用于可选的百度翻译请求 |
| `ACCESS_NETWORK_STATE` | 普通权限 | 首页离线/在线提示 |
| `RECORD_AUDIO` | 运行时按需 | 仅点击“语音输入”时申请，用于系统语音识别；拒绝后不阻塞其他功能 |

- 未声明 `CAMERA`（未实现 OCR）、位置、通讯录、存储等权限。CSV 导出使用系统文件选择器（SAF），无需存储权限。
- 不接入广告、统计、崩溃分析、账号或云同步 SDK；`allowBackup=false`、`usesCleartextTraffic=false`。
- 翻译历史、生词本、设置仅保存在本机；卸载或清空应用数据即删除。
- 剪贴板：一键“粘贴”由用户主动触发；可选“进入翻译页时读取剪贴板”默认关闭，开启后只在页面恢复时读取一次并显示“填入”建议，不自动翻译、不上传。
- 语音输入通过系统 `RecognizerIntent` 完成，语音识别由设备上的系统语音服务处理；不同厂商 ROM 可能未预装或限制该服务，失败时会提示改用键盘/剪贴板。

更多说明见应用内 `设置 → 关于 → 隐私说明`。

---

## 测试覆盖

`core/src/test/java/app/lingotranslate/core/`：

- `LanguageDetectorTest`：中/英/日/韩/俄/法/德/西检测与符号回退。
- `TranslationEngineTest`：无 Key 离线、在线成功、在线失败回退离线并缓存、显式百度无 Key 降级、离线未收录异常、自动检测 + 短语库、离线演示标记、在线检测语言保留、同语言/空输入校验、缓存 TTL 与 LRU 淘汰。
- `BaiduTranslationProviderTest`（MockWebServer）：签名与表单字段、语言码映射、无凭据快速失败、错误码映射且不泄漏密钥、数字错误码、5xx 重试、畸形响应。
- `LearningRepositoryTest`：词典种子、生词增删改查、重复/非法校验、标签规范化、示例生词幂等、复习评分与测验统计、中英反查、从词库加入。
- `TranslationRepositoryTest`：历史落库、历史上限裁剪、收藏/删除/清空、缓存计数与清理。
- `CsvExporterTest`：Anki 兼容列、逗号/引号/换行转义、标签空格规则、BOM。

---

## 已知限制

- 离线词典目前为 60 个高频示例词，覆盖常见备考标签，但不足以替代完整离线词库；长句离线“演示翻译”仅逐词替换并会明确标注。
- 离线模式不支持中英以外的语言方向；未配置 API Key 时只能使用内置词典、短语与演示。
- 百度翻译的 `q` 单次长度、QPS、免费额度受百度开放平台账户策略限制；本项目未实现多段拆分与批量合并。
- 语音识别依赖设备系统服务（非 Google 联网识别），部分国内 ROM 可能不支持或无中文识别包；已做失败降级提示。
- 系统 TTS 需设备安装 TTS 引擎与对应语言语音包；缺失时提示错误。
- 拍照 OCR、文档翻译、屏幕翻译、离线模型翻译尚未实现（仅预留扩展方向）。
- 界面文案支持简体中文与英文；错误信息目前以中文为主（离线引擎提示为中文）。
- 未提供 iOS / Web / 桌面端（非硬需求，ADR 已锁定 Android 原生栈）。
- 仓库暂未包含真机截图（README 已留截图占位）。

---

## 后续扩展点

1. **OCR 拍照翻译**：新增 `OcrEngine` 接口（国内 OCR SDK 或本地模型），在 Translate 输入卡片增加拍照入口，按需申请 `CAMERA`，失败回退手动输入。
2. **更多在线 Provider**：实现 `TranslationProvider` 接入腾讯云 / 阿里云 / 火山 / 有道，与百度结果做自动择优与熔断；设置页 Provider 列表可扩展。
3. **离线词库升级**：导入开源 ECDICT / 考试词表到 Room（保持许可证兼容），增加词形变化、词根词缀、更多短语。
4. **间隔重复算法**：将 `gradeReview` 从掌握度规则升级为 SM-2 / FSRS，记录到期时间与每日复习计划。
5. **测验增强**：拼写填空、听音选词、例句填空；错题自动进入错词本并支持只测错词。
6. **CSV 导入与备份**：兼容导出格式回导、整库 JSON 备份/恢复。
7. **主屏幕小组件 / 快捷方式**：每日一词、快速翻译、从选中文本分享到灵译。
8. **多端**：如未来确需跨端，再单独评估 Kotlin Multiplatform / Compose Multiplatform，不影响当前 Android 交付。

---

## 本地验证记录（2026-12-19）

- **环境**：Windows；Android Studio 自带 JBR（OpenJDK 21.0.10）；Android SDK Platform 35、Build-Tools 36.0.0；Gradle 8.9（从腾讯云镜像取得同版本发行包并预置到本机 Wrapper 缓存）。
- **完整命令**：`./gradlew lintDebug testDebugUnitTest assembleRelease --console=plain` → **BUILD SUCCESSFUL**。
- **单元测试**：**43 个通过，0 失败，0 跳过**（Baidu 8、CSV 4、LanguageDetector 7、LearningRepository 9、TranslationEngine 12、TranslationRepository 3）。
- **Android Lint**：`lintDebug` 通过，**0 errors / 93 warnings**（均为依赖新版本提示、未使用资源、英文复数候选、API 级别属性提示等非阻断项）。
- **Release APK**：`app/build/outputs/apk/release/app-release.apk`，大小 **2,517,689 bytes（约 2.5 MB）**；同时复制到 `dist/app-release.apk`（`dist/` 被 `.gitignore` 忽略）。
  - `aapt dump badging`：`package name='app.lingotranslate.dev' versionCode='1' versionName='1.0.0'`，`sdkVersion 26`，`targetSdkVersion 35`，`launchable-activity app.lingotranslate.dev.MainActivity`。
  - `zipalign -c 4`：通过。
  - `apksigner verify --print-certs`：v2 签名校验通过，证书 `CN=Android Debug` → **非生产签名**；`BuildConfig.IS_RELEASE_SIGNED=false`，应用内“关于”会显示“非生产签名（debug 签名）”。
  - SHA-256：`c603335536eb3e11effd75a4a25191b7a2bf64865c93a4fd2f52fae520d5730e`。
- **未执行项**：本机没有连接 Android 设备，也没有可用 AVD / 系统镜像，因此**未做真机或模拟器安装启动**；已通过编译、Lint、单测、APK 打包、`aapt`/`apksigner`/`zipalign` 校验。GitHub Actions 工作流已本地核对配置与命令，尚未在 GitHub Runner 上实际触发。首次真机运行时建议重点确认系统 TTS 与语音识别在对应厂商 ROM 上的可用性。

---

## 许可证与致谢

- 本项目代码以 **MIT License** 开源，版权人为 **LingoTranslate Contributors**（见 `LICENSE`）。
- 设计参考：**June**（https://github.com/DenserMeerkat/June），Copyright DenserMeerkat，**GPL-3.0**。本项目未复制其源码或资源，仅借鉴设计语言与工程结构；完整声明见 [NOTICE.md](NOTICE.md)。
- 感谢 Jetpack Compose、Material 3、Koin、Room、OkHttp、kotlinx.serialization、kotlinx.coroutines 等开源社区的工作。
- 感谢百度翻译开放平台提供可选在线翻译能力。
