# LingoTranslate（灵译）

[English](README.en.md) | 简体中文

[![Build](https://github.com/ZhuNemo/lingo-translate/actions/workflows/android-release.yml/badge.svg)](https://github.com/ZhuNemo/lingo-translate/actions/workflows/android-release.yml)
[![Release](https://img.shields.io/github/v/release/ZhuNemo/lingo-translate?include_prereleases)](https://github.com/ZhuNemo/lingo-translate/releases)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/platform-Android%208%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)

面向学习、备考与教学场景的 Android 翻译与单词复习应用。Kotlin + Jetpack Compose + Material 3 原生开发，离线词典与生词复习开箱即用；配置百度翻译密钥后可翻译长句与更多语言，在线单词翻译会自动补充音标、词性释义、例句与词形。

- 包名：`app.lingotranslate.dev`
- 当前版本：1.2.2（versionCode 6），最低 Android 8.0（API 26），targetSdk / compileSdk 35
- 许可证：[MIT](LICENSE)，设计参考归属见 [NOTICE.md](NOTICE.md)
- 技术选型：[docs/adr/0001-tech-stack.md](docs/adr/0001-tech-stack.md) · 设计说明：[docs/design/m3-expressive.md](docs/design/m3-expressive.md)

## 截图

| 首页：翻译与富词典 | 学习：生词本与复习 | 设置：三级菜单与 WebDAV |
| :---: | :---: | :---: |
| <img src="docs/screenshots/fdroid/zh/home.png" width="240" alt="首页"> | <img src="docs/screenshots/fdroid/zh/study.png" width="240" alt="学习"> | <img src="docs/screenshots/fdroid/zh/settings.png" width="240" alt="设置"> |

宣传图由 `tools/generate_fdroid_screenshots.py` 生成，说明见 [docs/screenshots/README.md](docs/screenshots/README.md)。

## 功能亮点

- **翻译**：自动检测语言、8 种语言、交换、复制、分享、朗读、语音输入；在线失败自动回退离线词典。
- **离线可用**：60 个高频词、20 组中英短语、逐词“离线演示”（明确标注）、翻译历史、生词本、复习与 CSV 导出。
- **富词典**：在线单词/短语补充音标、按词性分组的释义、词形变化与双语例句；长句不会发送到词典接口。
- **备考词库**：中考 / 高考 / 四级 / 六级 / 考研 / 雅思 / 托福，支持搜索、标签筛选与加入生词本。
- **生词本与复习**：增删改查、搜索筛选、卡片复习、四选一测验、错词本、掌握度统计；CSV 导出兼容 Anki 前三列。
- **WebDAV 同步**：可选，自定义目录、测试连接、手动/启动同步；按更新时间合并，tombstone 传播删除。
- **外观**：深浅色/跟随系统、Android 12+ 动态取色、6 套种子配色、AMOLED 纯黑、课堂大字模式、Material 3 Expressive 形状与动效。
- **隐私优先**：无 GMS、Firebase、广告、统计或崩溃分析 SDK；数据默认留在本机。

## 技术栈

Kotlin 2.0.21 · Jetpack Compose BOM 2024.12.01 · Material 3 · Koin 4.0.0 · Room 2.6.1 · DataStore 1.1.1 · OkHttp 4.12.0 · kotlinx.serialization 1.7.3 · Coroutines 1.9.0 · Gradle 8.9 / AGP 8.7.3 / KSP 2.0.21-1.0.28。

```text
app/  UI（Compose）、ViewModel、主题、组件、设置与翻译交互
core/ 模型、翻译 Provider/引擎/缓存、Repository、Room 数据库、词典种子数据、DI
```

翻译管线：`输入 → TranslationEngine → 百度翻译（可选） → 有道富词典（单词/短语） → 离线词典/短语/演示回退`。

## 本地构建

环境：JDK 17+、Android SDK Platform 35、Build-Tools 36.0.0。无需 Flutter / Node。

```bash
# local.properties（已被 .gitignore 忽略）
sdk.dir=D\:\\AndroidSDK

./gradlew :core:testDebugUnitTest   # 62 个单元测试
./gradlew lintDebug                 # Android Lint
./gradlew assembleDebug             # Debug APK
./gradlew assembleRelease           # Release APK（未配置签名时回退 debug 签名）
# 产物：app/build/outputs/apk/release/app-release.apk
```

## 配置

### 百度翻译（可选）

在 [百度翻译开放平台](https://fanyi-api.baidu.com/) 申请 App ID 与 Secret Key，然后在应用内 `设置 → 翻译与语言 → 翻译服务 → 百度翻译 API` 填写。密钥仅保存在本机 DataStore，界面脱敏、不写日志；配置变更会清空翻译缓存。也可通过 `local.properties` 或环境变量 `BAIDU_APP_ID` / `BAIDU_SECRET_KEY` 在构建期注入，但这会打包进 APK，仅建议个人自用。

### 在线词典增强（可选）

设置中开启后，在线翻译单词/短语时会查询有道公开接口补充音标、释义、例句与词形；长句不会发送，失败静默回退本地词典，也可随时关闭。

### WebDAV 同步（可选）

`设置 → 数据与同步 → WebDAV 同步`。填写 HTTPS 目录地址或完整 `.json` 文件地址、用户名与应用专用密码，即可测试连接、立即同步或启用启动时同步。合并以词条更新时间为准，删除通过 tombstone 传播；网络或权限失败不会改动本地数据。若填写的是 WebDAV 根地址，应用会自动创建 `LingoTranslate/` 子目录存放快照。

## 隐私与权限

| 权限 | 用途 |
| --- | --- |
| `INTERNET` | 可选的百度翻译、有道词典增强与 WebDAV 同步 |
| `ACCESS_NETWORK_STATE` | 首页离线/在线提示 |
| `RECORD_AUDIO` | 点击语音输入时按需申请，用于系统语音识别 |

翻译历史与生词本保存在本机 Room；只有主动启用相应功能，文本才会发送给百度翻译、有道词典或用户自配的 WebDAV 服务器。剪贴板仅在点击“粘贴”时读取；自动读取剪贴板默认关闭，且只显示填入建议。应用禁止明文流量，WebDAV 仅支持 HTTPS。

## 测试

`./gradlew :core:testDebugUnitTest` 运行 9 个测试类、62 个用例，覆盖语言检测、翻译引擎、百度/有道 Provider、WebDAV 合并与 Room 依赖图。

## 已知限制

- 在线词典增强依赖有道公开网页接口，无官方 SLA，字段变化时会回退本地词典。
- 离线词典为 60 个示例词与 20 组短语，离线演示为逐词替换。
- WebDAV 采用整库快照合并，无字段级冲突合并与后台定时同步。
- 尚未实现 OCR、文档翻译与离线神经模型翻译。

## 许可证与致谢

本项目以 [MIT License](LICENSE) 发布，版权归 LingoTranslate Contributors。界面设计语言参考 [June](https://github.com/DenserMeerkat/June)（GPL-3.0），未复制其源码或资源，详见 [NOTICE.md](NOTICE.md)。感谢 Jetpack Compose、Material 3、Koin、Room、OkHttp 与 kotlinx 系列开源项目。
