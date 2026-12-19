# NOTICE

LingoTranslate（灵译）  
Copyright (c) 2026 LingoTranslate Contributors  
Licensed under the MIT License (see `LICENSE`).

## 参考项目与设计归属

本项目在界面设计语言、主题与设置页信息架构、模块分层上参考了以下开源项目：

- **名称**：June（Journal / Memories app）
- **作者**：DenserMeerkat 及贡献者
- **仓库**：https://github.com/DenserMeerkat/June
- **参考版本**：v2.4.0（本地扫描目录 `June/`，仅本地保留，不在本仓库及构建中）
- **许可证**：GNU General Public License v3.0（GPL-3.0），全文见 https://www.gnu.org/licenses/gpl-3.0.html

### 使用边界声明

June 采用 GPL-3.0（copyleft）。为避免许可证污染：

- 本项目**未复制、未修改、未分发** June 的任何 Kotlin 源码、XML 资源、字体、图片或图标文件。
- 本项目仅参考其公开可见的设计语言与工程思路：大圆角 Material 3 卡片、`surfaceContainerLow` 容器层级、胶囊标签、`FilledIconButton` 顶栏动作、动态取色/种子配色/深浅色/AMOLED、分组设置列表、底部导航与自适应导航，以及 `app` + `core` 的 ViewModel/StateFlow/Koin/Room/DataStore 分层。
- 本项目全部界面、组件、主题、数据层与测试代码均为独立实现，以 MIT 许可证发布。
- June 的 GPL-3.0 许可证仍约束 `June/` 目录本身；该目录已被 `.gitignore` 排除，不随本仓库分发。

## 第三方开源组件

以下组件通过 Gradle 依赖引入，未修改其源码：

| 组件 | 用途 | 许可证 |
| --- | --- | --- |
| AndroidX Core / AppCompat / Activity / Lifecycle | Android 基础与生命周期 | Apache-2.0 |
| Jetpack Compose（UI / Foundation / Material 3 / Material Icons Extended） | 声明式界面与 Material 3 组件 | Apache-2.0 |
| Koin（koin-android / koin-androidx-compose） | 依赖注入 | Apache-2.0 |
| Room（runtime / ktx / compiler） | 本地 SQLite 数据库 | Apache-2.0 |
| DataStore Preferences | 设置与本地 API 配置存储 | Apache-2.0 |
| OkHttp | 百度翻译 HTTP 客户端 | Apache-2.0 |
| kotlinx.serialization / kotlinx.coroutines | JSON 解析与协程 | Apache-2.0 |
| JUnit 4 / MockWebServer | 单元测试 | EPL-1.0 / Apache-2.0 |

## 第三方服务

- **百度翻译开放平台**（https://fanyi-api.baidu.com/）：可选的在线翻译服务。本项目不内置任何默认密钥；用户需自行申请 App ID 与 Secret Key，并遵守百度翻译开放平台的服务条款与计费规则。
- **有道词典公开网页接口**（https://dict.youdao.com/jsonapi）：可选的“在线词典增强”数据源，仅在开启该开关且在线翻译单词/短语时请求，用于补充音标、词性分组释义、例句与词形；无需密钥，但与有道官方无隶属或 SLA 关系，接口可能变动，失败时会自动回退本地词典。可在设置中关闭。
- **WebDAV 服务器**：生词同步仅连接用户自行配置的 WebDAV 地址（如坚果云、Nextcloud），项目不提供也不代管任何同步服务器，不收集用户数据。
- 应用内“设置 → 关于”下的开源许可 / 隐私说明 / 参考项目与致谢展示上述信息的精简版本。
