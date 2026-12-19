# LingoTranslate（灵译）

面向中国学习、备考与教学场景的 Android 翻译与单词复习应用。**Kotlin + Jetpack Compose + Material 3 Expressive 风格**原生开发；离线词典与生词复习开箱即用，配置百度翻译开放平台密钥后可翻译长句与更多语言，在线单词翻译自动补充词性、多释义、例句与词形。

- 应用名：**LingoTranslate**（中文显示“灵译”）
- 包名 / namespace：`app.lingotranslate.dev`
- 当前版本：**1.2.2**（versionCode 6）；最低 Android 8.0（API 26），targetSdk / compileSdk 35
- 开源协议：**MIT**（见 [LICENSE](LICENSE)）；参考项目归属见 [NOTICE.md](NOTICE.md)
- 技术选型决策：[docs/adr/0001-tech-stack.md](docs/adr/0001-tech-stack.md)
- MD3 Expressive 设计说明：[docs/design/m3-expressive.md](docs/design/m3-expressive.md)

> 本项目参考了开源项目 June（GPL-3.0）的 Material 3 设计语言、设置页信息架构与工程分层；**未复制任何源码或资源**，全部界面和业务代码均为独立实现，并以 MIT 发布。

---

## v1.2.2 更新摘要（F-Droid 投稿前修复）

1. **WebDAV 根目录写入 404 修复**：坚果云等服务的 `/dav/` 是虚拟根目录，直接在根下 PUT 文件会返回 404。填写 WebDAV 根地址时，现在自动在根下创建 `LingoTranslate/` 子目录，GET/PUT 统一写入 `<根>/LingoTranslate/lingo-vocabulary.json`；填写具体目录或 `.json` 文件地址的行为保持不变。
2. **纯黑模式修正**：启用 AMOLED 纯黑时强制深色主题，并将 Activity 窗口背景同步为纯黑（此前 overscroll / 转场仍露出 `#131313`）；选择浅色主题会自动关闭纯黑，二者不再互斥冲突。纯黑下卡片用极近黑分层，避免背景偏离纯黑。
3. **设置页图标收敛**：三级页面的小图标改为 June 风格的扁平单色图标（secondary 着色、无 MD3 形状徽章），危险操作仍以 error 色区分。
4. **可复现构建**：Gradle Archive 任务关闭时间戳、固定文件顺序，便于 F-Droid 比对 APK。

---

## v1.2.1 更新摘要

1. **WebDAV 上传 404 修复**：改用 `HttpUrl` 按路径段重组并 URL 编码；无论填目录地址还是完整 `.json` 文件地址，同步前都会确保文件父目录存在（`PROPFIND` → 必要时 `MKCOL`，`405` 视为已存在）；`PUT` 返回 `404/409` 时重新建目录并重试一次；`200/201/204` 及任意 `2xx` 均视为上传成功。
2. **WebDAV 请求诊断**：每次请求输出 `WebDAV <METHOD> <完整URL> -> HTTP <code>` 到 Logcat（tag `LingoWebDav`）；失败提示包含方法、URL 与状态码；不打印密码、Authorization 或请求正文。

---

## v1.2 更新摘要

1. **修复形状与图标错位**：`CloverShape` 的圆角矩形改用 `left/top/right/bottom` 构造（此前误把圆心参数当成左上角，导致所有四叶草徽章底图向左上偏移约 9dp）；`WaveShape` 强制偶数瓣，修复 9/7 瓣 Cookie 底图不中心对称的问题。设置、首页、学习页徽章与 WordTile 现均与图标居中对齐。
2. **恢复首页问候卡片**：渐变 Hero 卡片回归首页顶部（问候语、标语、副标题），保留“开始翻译”（平滑滚动到翻译主面板）与“浏览词库”两个入口；下方仍直接是合并的翻译主面板。
3. **设置页信息整理**：根页底部“LingoTranslate · MIT · vX”一行移入“关于灵译”；“关于灵译”页不再展示签名标签（正式签名后不再显示“非生产签名”），副标题改为“版本、开源许可与隐私说明”。
4. **修复设置回退动画**：按设置层级深度区分方向——进入子页时子页从右滑入、父页左移退出；返回时父页从左滑入、子页向右退出，符合回退直觉。
5. **版本**：`1.2.0`（versionCode 4）。

---

## v1.1 更新摘要

1. **导航精简**：底部导航由 5 个减为 **首页 / 学习** 两个；设置移至首页右上角；翻译历史收进翻译面板的二级入口。
2. **首页合并翻译**：翻译成为首页主任务，保留每日一词与考试词库；移除首页“生词 / 已掌握 / 待巩固 / 翻译记录”统计与最近翻译列表。
3. **学习页**：生词本与复习合并到“学习”，顶部胶囊分段切换；保留搜索、筛选、卡片详情、CSV 导出与复习卡片/测验/错词本。
4. **在线富词典**：在线翻译单词/短语后，结果卡片展示音标、按词性分组的多个释义、词形变化与双语例句；可展开/收起长释义。
5. **弱化来源提示**：在线单词翻译成功时不再显示“百度翻译 / 来自百度翻译”等徽章或说明；仅在离线演示、回退、错误时给出必要提示。
6. **WebDAV 生词同步（可选）**：支持自定义 WebDAV 目录、测试连接、手动同步、启动自动同步；按更新时间双向合并，tombstone 传播删除；不配置或失败均不影响本地数据。
7. **三级设置 + MD3 Expressive**：设置改为 Root → 分类 → 详情三级页面；引入 Cookie / Clover / Sunny / Arch 等形状库、浮动胶囊底部导航、弹簧过渡与形状/按压缩放动效。

---

## 截图占位

| 首页（翻译 + 富词典） | 学习（生词本 / 复习） | 设置三级页 / WebDAV |
| --- | --- | --- |
| _待补充_ `docs/screenshots/home-light.png` | _待补充_ `docs/screenshots/study-vocab-light.png` | _待补充_ `docs/screenshots/settings-root-light.png` |
| _待补充_ `docs/screenshots/home-dark.png` | _待补充_ `docs/screenshots/study-review-light.png` | _待补充_ `docs/screenshots/settings-webdav-light.png` |

说明见 [docs/screenshots/README.md](docs/screenshots/README.md)。

---

## 功能清单

| 模块 | 功能 | 离线可用 | 需要联网 / Key |
| --- | --- | --- | --- |
| 首页 | 问候 Hero 卡片（开始翻译 / 浏览词库）、翻译主面板（输入 / 粘贴 / 清空 / 字数 / 自动检测 / 8 种语言 / 交换 / 收藏 / 复制 / 分享 / 朗读 / 语音输入）、每日一词、考试词库入口、右上角设置、离线提示 | 词典/短语/演示可用 | 长句与更多语言需百度 Key |
| 在线富结果 | 音标（英/美）、词性分组释义、展开全部释义、双语例句、词形变化；基础翻译 + 在线词典增强 | 本地词典释义 | 富词典为有道公开接口，无需 Key，但需联网且开关开启 |
| 翻译历史 | 二级全屏页：仅收藏筛选、删除、清空、点击回填首页；不再占据首页版面 | ✅ | — |
| 考试词库 | 内置 60 个高频词条，覆盖中考 / 高考 / 四级 / 六级 / 考研 / 雅思 / 托福；搜索、标签筛选、例句、加入生词本 | ✅ | — |
| 生词本 | 增删改查、搜索、掌握度筛选、收藏/错词/已掌握、考试与自定义标签、CSV 导出（Anki 兼容前三列 `Front,Back,Tags`，UTF-8 BOM） | ✅ | — |
| WebDAV 同步 | 自定义目录 URL / 用户名 / 应用密码、测试连接、立即同步、启动自动同步、状态与上次同步时间；按词条更新时间合并，删除用 tombstone 传播 | 本地存储始终可用 | 可选，自备 WebDAV 服务 |
| 复习 | 卡片复习（忘记 / 模糊 / 认识）、四选一测验、错词本、掌握度与错题统计、完成页与重来、一键示例生词 | ✅ | — |
| 语音与输入 | 系统 TTS 朗读原文/译文/单词；系统语音识别（按需申请 `RECORD_AUDIO`，失败友好提示）；剪贴板一键粘贴与可选填入建议 | 系统能力 | 不依赖 GMS |
| 设置（三级） | Root：外观 / 翻译与语言 / 数据与同步 / 关于灵译（根页底部版本行已移入关于页）；二级分类页；三级详情页（主题与配色、文字与课堂、语言、翻译服务与 API、输入与剪贴板、WebDAV、许可/隐私/致谢）；进入/返回按层级使用相反方向滑动过渡 | ✅ | API / WebDAV 配置为可选 |
| 外观与动效 | 深浅色/跟随系统、Android 12+ 动态取色、6 套种子配色、AMOLED 纯黑、课堂大字模式；Cookie/Clover/Sunny/Arch 形状、弹簧过渡、浮动胶囊底部导航、宽屏 NavigationRail | ✅ | — |

### 离线能力边界

- 无 API Key 时可用：60 词内置词典、20 组中英短语、逐词“离线演示”翻译（明确标注）、历史、生词本、复习、CSV、每日一词与考试词库。
- **在线词典增强**仅适用于单词/最短语（≤3 个词、≤32 字符），长句不会发送到词典接口；不依赖百度 Key，但如果百度翻译未配置/在线失败，则主翻译仍走离线，不会触发增强。
- 日语、韩语、法语、德语、西班牙语、俄语在线需要百度翻译；离线仅支持中英。

---

## 参考项目复用清单（June，GPL-3.0）

扫描对象：`June/`（https://github.com/DenserMeerkat/June ，v2.4.0，GPL-3.0，仅本地参考、已被 `.gitignore` 忽略）。

| June 的设计 / 结构 | LingoTranslate 实现 |
| --- | --- |
| `app` + `core` 多模块；ViewModel + StateFlow + Koin + Room + DataStore | 相同分层与依赖注入；`CoreModuleTest` 解析真实依赖图防回归 |
| 大圆角卡片、`surfaceContainerLow` 容器层级、胶囊标签 | `ExpressiveShapes.card()`、`SettingSection`、`PillTag`、`IconBadge` |
| 动态取色 + 种子配色 + 深浅色/跟随系统 + AMOLED | `LingoTheme.kt`：Android 12+ 动态取色、6 套配色、纯黑覆盖 |
| 顶栏 `FilledIconButton`、居中标题 | `LingoIconButton` + `CenterAlignedTopAppBar` |
| 分组设置页、关于页与多语言设置 | 三级设置页面；默认中文 + `values-en`，`AppCompatDelegate.setApplicationLocales` |
| 底部导航 + 展开态自适应（June 为悬浮胶囊底栏） | 手机：浮动胶囊 + 弹簧展开选中 Pill；≥720dp：NavigationRail |
| 设计语言（Material 3 Expressive） | 自研 `ExpressiveShapes.kt` / `LingoMotion`：Cookie、Clover、Sunny、Flower、Arch 与弹簧物理；说明见 `docs/design/m3-expressive.md` |

GPL 边界：未复制 June 任何 Kotlin/XML/资源/字体文件；建议、参考其公开可观察的设计模式后独立编写。

---

## 技术栈与架构

- Kotlin 2.0.21、Jetpack Compose BOM 2024.12.01（Material 3 1.3.1）、Koin 4.0.0、Room 2.6.1（v2 schema）、DataStore 1.1.1、OkHttp 4.12.0、kotlinx.serialization 1.7.3。
- Gradle 8.9、AGP 8.7.3、KSP 2.0.21-1.0.28；JDK 17 字节码目标（本机用 Android Studio JBR 21 验证）。

```text
app/src/main/java/app/lingotranslate/dev/
  ui/theme/          LingoTheme.kt, ExpressiveShapes.kt（形状库 + LingoMotion 弹簧）
  ui/components/     LingoComponents.kt（含 SpringCard、WordTile、IconBadge）、LingoBottomSheet、ConfirmDialog、HistoryCard
  ui/viewmodel/      AppViewModel（启动同步）、Home、Translate、Vocabulary、Dictionary、Review、Settings（WebDAV）
  ui/screens/        LingoApp（2 Tab + 浮层路由 + 胶囊底栏）、HomeScreen、TranslateScreen（TranslatorWorkspace 富词典）、
                     StudyScreen、VocabularyScreen（VocabularyPane）、ReviewScreen（ReviewPane）、HistoryScreen、
                     SettingsScreen（三级导航 + API/语言弹层）、WebDavPage、DictionaryScreen
  util/              TtsController、NetworkStatus、Intents、Labels
core/src/main/java/app/lingotranslate/core/
  model/Models.kt    Room 实体、DictionaryDetails/SenseGroup/Example/WordForm、AppSettings、SyncTombstone
  provider/          TranslationProvider、OfflineDictionaryProvider、BaiduTranslationProvider、YoudaoDictionaryEnricher、TranslationEngine、TranslationCache
  repository/        TranslationRepository、LearningRepository、SettingsRepository、WebDavSyncRepository
  local/             LingoDatabase（v2：vocabulary.updatedAt + sync_tombstones + MIGRATION_1_2）
  dictionary/SeedData.kt、util/LanguageDetector.kt、CsvExporter.kt、di/CoreModule.kt
core/src/test/...    9 个测试类 / 62 个用例
docs/adr、docs/design、docs/screenshots
.github/workflows/android-release.yml
```

### 翻译与富词典管线

```text
输入 → TranslationEngine（8s 超时、网络/5xx 重试 1 次、LRU 缓存）
  ├─ 百度翻译开放平台（AUTO/BAIDU 且已配置 Key）成功
  │     └─ 单词/短语 + onlineDictionaryEnabled → YoudaoDictionaryEnricher（6–8s，无重试）
  │           └─ 失败/无数据：忽略，结果仍成功，仅展示本地词典面板
  ├─ 在线失败 → 自动回退 OfflineDictionaryProvider（并展示回退原因）
  └─ 离线词典 / 短语库 / 逐词“离线演示”（isDemo 明确标注）
```

- 富词典数据源：`https://dict.youdao.com/jsonapi?q=...`（有道词典公开网页接口，无需 Key，国内直连；非官方 SLA 接口，可能变动）。英语词解析 `ec.word`（`ukphone/usphone`、`trs` 词性释义、`wfs` 词形），中文词解析 `ce/newhh`（英汉释义 + 现代汉语词典释义与拼音），例句取 `blng_sents_part` 前 4 条。每个词性最多保留 24 条释义，UI 默认每词性显示 4 条，可展开全部。
- 缓存 key 包含 `enrichOnline` 开关；设置中关闭“在线词典增强”后只保留基础翻译结果。

---

## 快速开始 / 构建命令

环境：JDK 17+、Android SDK Platform 35、Build-Tools 36.0.0；无需 Flutter/Node。

```properties
# local.properties（已被 .gitignore 忽略）
sdk.dir=D\:\\AndroidSDK
# 可选：构建期注入百度翻译密钥（不要提交）
# BAIDU_APP_ID=your-app-id
# BAIDU_SECRET_KEY=your-secret-key
```

```bash
export JAVA_HOME="D:/Android studio/jbr"   # 按本机 JDK 路径调整（Windows Git Bash 示例）

./gradlew :core:testDebugUnitTest          # 62 个单元测试
./gradlew lintDebug                        # Android Lint
./gradlew assembleDebug                    # Debug APK
./gradlew assembleRelease                  # 未配置签名时回退 debug 签名（非生产签名）
# 产物：app/build/outputs/apk/release/app-release.apk
```

### 国内镜像

- Gradle 发行版：本机官方源下载缓慢时，可用腾讯云镜像 `https://mirrors.cloud.tencent.com/gradle/gradle-8.9-bin.zip`（仓库 Wrapper 保持官方 URL，CI 可用）。
- Maven：可在 `~/.gradle/init.d/mirrors.gradle` 指向阿里云 `google/public/gradle-plugin` 仓库；依赖仍全部来自 Google Maven / Maven Central，无 GMS 运行依赖。
- 本项目不涉及 `PUB_HOSTED_URL` / `FLUTTER_STORAGE_BASE_URL`（未采用 Flutter，见 ADR）。

---

## API 配置说明

### 1. 百度翻译开放平台（在线翻译长句/多语言）

1. 在 [百度翻译开放平台](https://fanyi-api.baidu.com/) 申请“通用文本翻译”App ID 与 Secret Key。
2. **应用内**：`首页 → 右上角设置 → 翻译与语言 → 翻译服务 → 百度翻译 API`，输入并保存；密钥仅保存在本机 DataStore（界面脱敏）、不写日志，配置变更自动清缓存。
3. **构建期可选**：`local.properties` 或环境变量 `BAIDU_APP_ID` / `BAIDU_SECRET_KEY` 注入 `BuildConfig`；会打包进 APK，可被提取，建议仅个人自用。正式多用户产品应使用自有后端代理。
4. 端点 `https://fanyi-api.baidu.com/api/trans/vip/translate`，MD5 签名；默认 8 秒超时、网络/429/5xx 重试 1 次；错误码映射中文；失败回退离线。

### 2. 在线词典增强（有道公开接口，无需 Key）

- 开关：`设置 → 翻译与语言 → 翻译服务` 页面内的“在线词典增强”（默认开启）。
- 触发条件：主翻译由百度在线完成 + 输入为单词/短语 + 开关开启；请求 `https://dict.youdao.com/jsonapi?q=<word>`。
- 隐私：仅发送单词/短语，长句不发送；失败静默回退本地词典，不影响主译文；可在设置关闭。
- 来源提示：**在线成功结果不显示“百度翻译 / 有道词典”等徽章或“来自……”说明**；仅在离线演示、回退原因、错误信息中展示必要提示。

---

## WebDAV 生词同步（可选）

路径：`首页右上角设置 → 数据与同步 → WebDAV 同步`。

1. 在坚果云 / Nextcloud / 自建 WebDAV 中准备一个目录并获取应用专用密码。
2. 填写**目录地址**（如 `https://dav.jianguoyun.com/dav/我的坚果云/灵译`）或**完整 `.json` 文件地址**（如 `https://dav.jianguoyun.com/dav/灵译.json`）、用户名、应用密码；点 **测试连接**（`PROPFIND`）→ **保存配置** 或直接 **立即同步**。
3. 默认开启“启动时自动同步”：应用下次启动在后台执行一次同步；状态区显示上次同步时间、计数与失败原因。
4. 远端文件：目录地址时写入 `<目录>/lingo-vocabulary.json`；若填完整 `.json` 地址则直接写入该文件。格式 `{"version":1,"updatedAt":…,"entries":[…],"tombstones":[…]}`。
   - **根地址兜底**：若填写的是 WebDAV 根地址（如 `https://dav.jianguoyun.com/dav/`），会在其下自动创建 `LingoTranslate/` 子目录并写入 `<根>/LingoTranslate/lingo-vocabulary.json`。坚果云等服务的 `/dav/` 是虚拟根目录，直接在根下 PUT 文件会返回 404；写入专用子目录可正常创建。GET/PUT 使用同一路径，因此后续同步不会丢文件。

**URL 拼接、目录创建与上传**

- 使用 `HttpUrl` 解析后按路径段重新 `addPathSegment` 拼接，**中文、空格等路径段自动 URL 编码**，不再用字符串直接相拼；URL 内嵌账号/片段不会进入请求或日志。
- 每次同步都会先确保**文件所在父目录**存在（包括填完整 `.json` 地址的情况）：先 `PROPFIND Depth: 0`；若 404/409/405 则 `MKCOL` 该目录，`2xx` 或 `405`（目录已存在）均视为成功。
- `GET` 远端文件（404/409 视为空快照）→ 合并 → `PUT` 回写；`PUT` 若返回 404/409，会重新确保父目录后重试一次；**200 / 201 / 204 及其他 2xx 均视为上传成功**。
- 诊断日志：Logcat tag `LingoWebDav`，每个请求打印 `WebDAV <METHOD> <完整 URL> -> HTTP <code>`（超时/网络错误打印 `TIMEOUT`/`ERROR <异常类型>`）；失败提示也包含方法、URL 与 HTTP 状态码；**不打印 Authorization、密码或请求正文**。查看命令：`adb logcat -s LingoWebDav`。

**合并规则（本地优先）**

- 以 `word.lowercase()` 为键；同词比较 `max(updatedAt, createdAt)`，较新的一方胜出（全场字段含收藏、掌握度、复习统计、标签）。
- 删除通过 `sync_tombstones` 传播：若删除时间 ≥ 词条更新时间则保持删除；若另一端更新了词条则保留词条并丢弃旧 tombstone。
- 先拉取远端并合并，再 `PUT` 合并后的快照，成功后应用到本地 Room；网络/解析/权限失败不会修改本地数据。
- 每次增删改、收藏、评分、测验都会刷新 `updatedAt`；清空生词本会为全部词条写入 tombstone。
- 安全：Basic Auth 使用 UTF-8；密码仅存本机应用私有 DataStore 并只发送到所配置的 WebDAV 服务器，不写日志。应用 Manifest 设置 `usesCleartextTraffic="false"`，**仅支持 HTTPS**；请使用 `https://` 地址与应用专用密码。

---

## GitHub Actions 云端打包、自动发版与正式签名

工作流：`.github/workflows/android-release.yml`；触发：推送到 `main`、推送 `v*` tag 或 `workflow_dispatch`。

- `ubuntu-latest` + Temurin JDK 17 + `gradle/actions/setup-gradle@v4`，**直接复用 Runner 预装的 Android SDK**：不再使用 `android-actions/setup-android@v3`（它在新版 Runner 上会因 cmdline-tools 版本不匹配重装旧版，并执行已移除的 `sdkmanager tools`，报 `Failed to find package 'tools'`）；改为自动定位预装 `sdkmanager`，接受许可后安装 `platforms;android-35` 与 `build-tools;36.0.0`。
- 执行 `./gradlew lintDebug testDebugUnitTest assembleRelease --stacktrace --no-daemon`；复制 `dist/app-release.apk` 与 `SIGNING_INFO.txt`；上传 artifact `LingoTranslate-<tag>`。
- **构建成功后直接发版**：推送 `main` 时自动生成 `v<versionName>-build.<run_number>` 标签并创建/更新 GitHub Release（例如 `v1.2.1-build.12`）；推送 `v*` tag 时直接以该 tag 发版。Release 附件包含 `app-release.apk` 与 `SIGNING_INFO.txt`，正文记录版本、提交、触发方式与签名类型。

### 正式签名 Secrets（已在仓库 Secrets 配置）

| Secret | 说明 |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | keystore 文件 Base64（单行） |
| `KEYSTORE_PASSWORD` | keystore 密码 |
| `KEY_ALIAS` | 签名 alias |
| `KEY_PASSWORD` | alias 密钥密码 |

工作流把 keystore 解码到 `$RUNNER_TEMP/release.keystore`，通过 `RELEASE_STORE_FILE` / `RELEASE_STORE_PASSWORD` / `RELEASE_KEY_ALIAS` / `RELEASE_KEY_PASSWORD` 注入 Gradle，不写入仓库；若只设置了部分 Secrets 会直接失败，不会静默降级。四项齐全时 `BuildConfig.IS_RELEASE_SIGNED=true`；未配置任何 Secrets 时回退 debug 签名并输出 `::warning::`、Step Summary 与 `SIGNING_INFO.txt` 标注“非生产签名”。应用内“关于灵译”不展示签名标签，避免正式包出现开发态提示。

本地对应方式：仓库根目录被忽略的 `keystore.properties`（`storeFile` / `storePassword` / `keyAlias` / `keyPassword`），或设置上述 `RELEASE_*` 环境变量。

发布示例：

```bash
# 日常开发：直接推送 main，构建成功后自动创建 Release（标签 v<versionName>-build.<run_number>）
git push origin main

# 可选：指定正式版本标签（使用该 tag 作为 Release）
git tag v1.2.1
git push origin v1.2.1
```

未配置完整签名 Secrets 时，工作流仍会用 debug 签名完成构建并发布，但会标记为 prerelease、输出 `::warning::`，并在 Release 正文与 `SIGNING_INFO.txt` 中标注“非生产签名”。

---

## 权限与隐私

| 权限 | 用途 |
| --- | --- |
| `INTERNET` | 可选百度翻译、在线词典增强、可选 WebDAV 同步 |
| `ACCESS_NETWORK_STATE` | 首页离线/在线提示 |
| `RECORD_AUDIO`（运行时按需） | 仅点击语音输入时申请，用于系统语音识别；拒绝不阻塞其他功能 |

- 无 `CAMERA`（未实现 OCR）、位置、通讯录、存储权限；CSV 导出走系统文件选择器（SAF）。
- 无广告/统计/崩溃分析/账号 SDK；`allowBackup=false`、`usesCleartextTraffic=false`。
- 数据去向：翻译历史与生词本保存在本机 Room；启用百度翻译才向百度发送待翻译文本；启用在线词典增强才向 `dict.youdao.com` 发送单词/短语；配置 WebDAV 才向用户指定服务器发送生词 JSON；均可在设置关闭/清除。
- 剪贴板默认仅点击“粘贴”读取；可选“进入首页时读取剪贴板”默认关闭，只显示填入建议，不自动翻译、不上传。
- 隐私说明全文见 `设置 → 关于灵译 → 隐私说明`。

---

## 测试覆盖（62 个用例）

- `LanguageDetectorTest`（7）：中/英/日/韩/俄/法/德/西检测与回退。
- `TranslationEngineTest`（15）：离线/在线/回退/缓存/错误、单词富词典增强、关闭增强、长句跳过增强、增强失败不影响主翻译。
- `BaiduTranslationProviderTest`（8，MockWebServer）：签名表单、语言码、错误码、重试、无凭据快速失败、畸形 JSON。
- `YoudaoDictionaryEnricherTest`（4，MockWebServer）：英文 `ec` 词性/多释义/例句/词形；中文 `ce+newhh`；HTTP/畸形响应返回 null；空输入不请求。
- `LearningRepositoryTest`（10）：生词 CRUD、标签规范化、示例生词幂等、评分/测验统计、`updatedAt` 与 tombstone、词典反查。
- `TranslationRepositoryTest`（3）：历史落库/裁剪、收藏删除清空、缓存清理。
- `CsvExporterTest`（4）：Anki 列、转义、标签规则、BOM。
- `WebDavSyncRepositoryTest`（10，MockWebServer）：合并规则、tombstone、远端拉取+上传+本地落库、缺失目录 MKCOL、非法远端 JSON 中止、401/404 映射、非法 URL 拒绝；完整 `.json` 地址先建父目录（MKCOL 405 视为已存在）并接受 `204` 上传；中文/空格目录路径的 URL 编码；每次请求的 URL/方法/状态码日志；WebDAV 根地址自动写入 `LingoTranslate/` 子目录。
- `CoreModuleTest`（1）：真实 Koin `coreModule` + 内存 DAO 解析翻译/学习/增强/WebDAV 依赖图。

---

## 本地验证记录（2026-12-19，v1.2.2）

- **完整命令**：`./gradlew lintDebug testDebugUnitTest assembleRelease --console=plain` → **BUILD SUCCESSFUL**。
- **单测**：**62 个通过，0 失败，0 跳过**（9 个测试类，含 WebDAV 根地址写入用例）。
- **Lint**：**0 errors / 90 warnings**（未使用资源、英文复数候选、Manifest API 属性提示等非阻断项）。
- **APK（本地默认包）**：`app/build/outputs/apk/release/app-release.apk`，**2,608,949 bytes（约 2.5 MB）**，`versionCode=6 / versionName=1.2.2`，包名 `app.lingotranslate.dev`，minSdk 26 / targetSdk 35；`aapt`/`zipalign`/`apksigner` v2 通过；SHA-256 `be52025fedce22587afce7240ddb8ab4b59e558867594bbac4e8c4bc0570c5ca`；签名 `CN=Android Debug`（**非生产签名**，供直接安装测试；正式包由 GitHub Actions 用 Secrets 重签）。
- **可复现构建**：已关闭归档时间戳并固定文件顺序；F-Droid 可用同一 commit 复现构建并比对 APK。
- **正式签名链路已验证**：使用临时测试 keystore 通过 `RELEASE_STORE_FILE/RELEASE_STORE_PASSWORD/RELEASE_KEY_ALIAS/RELEASE_KEY_PASSWORD` 注入构建，产物 `apksigner` 证书为 `CN=Lingo Test Release`、`BuildConfig.IS_RELEASE_SIGNED=true`（测试证书仅存于本机临时目录，未进入仓库/交付 APK）。
- **未执行项**：本机仍无连接设备/可用模拟器，未做 v1.2.1 真机交互验证；WebDAV 上传 404 修复通过 MockWebServer 覆盖（.json 完整地址先 MKCOL 父目录、405 视为已存在、204/201 成功、中文/空格路径编码、请求日志），未连接真实坚果云账号端到端复测；有道接口解析基于真实响应结构并通过 MockWebServer 单测，但未在真机网络环境端到端复测；GitHub Actions 已多次推送验证，需将四个 Secrets 从 **Codespaces secrets** 复制到同一菜单下的 **Actions** 后重跑，正式签名方能生效。

---

## 已知限制与后续扩展点

**已知限制**

- 在线词典增强使用有道公开网页接口，无官方 SLA，字段或可用性变化时自动回退本地词典；每个词性最多保留 24 条释义，长释义可展开。
- 富词典仅在主翻译走百度在线成功时触发；未配置百度 Key 或强制离线模式时只展示本地基础词典。
- WebDAV 同步为整库快照合并，词条量大时单次请求体积较大；无自动定时同步（仅启动时 + 手动）；未实现字段级冲突合并（整条按更新时间取较新）。
- 离线词典仍为 60 个高频示例词与 20 组短语；离线演示仍为逐词替换。
- 语音识别/TTS 依赖设备系统服务；无真机复测。
- 仍未实现 OCR、文档翻译、屏幕翻译、离线神经模型翻译。

**后续扩展点**

1. 升级稳定版 Material 3 Expressive 官方 `MaterialShapes` / `MotionScheme`，替换自定义实现。
2. OCR 拍照翻译、文档翻译（保留 `TranslationProvider` 扩展点）。
3. 接入更多国内在线翻译 Provider，并做超时熔断与结果择优。
4. 完整离线词库导入（ECDICT/考试词表）、SM-2/FSRS 间隔重复、WebDAV 增量同步与后台定时同步。
5. CSV 回导、整库备份恢复、桌面小组件与系统分享入口。

---

## 许可证与致谢

- 本项目 **MIT License**，版权人 **LingoTranslate Contributors**（见 `LICENSE`）。
- 设计参考 **June**（https://github.com/DenserMeerkat/June，Copyright DenserMeerkat，GPL-3.0），未复制源码与资源；完整归属见 [NOTICE.md](NOTICE.md)。
- 感谢 Jetpack Compose、Material 3、Koin、Room、OkHttp、kotlinx.serialization、kotlinx.coroutines 等开源项目。
- 在线翻译：百度翻译开放平台（用户自备密钥）；在线词典增强：有道词典公开接口（非官方 SLA，可关闭）。
