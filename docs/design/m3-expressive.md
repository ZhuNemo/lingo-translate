# Material 3 Expressive 视觉与动效说明（v1.2）

参考规范：
- Material 3 Expressive 概览：https://m3.material.io/blog/building-with-m3-expressive/
- Motion physics system tokens：https://m3.material.io/styles/motion/overview/specs
- Adding Motion Physics with Jetpack Compose：https://material.io/blog/m3-expressive-motion-theming

当前工程锁定 Compose BOM 2024.12.01（Material 3 1.3.x，未包含 1.4+ 的 `MaterialShapes` / `MotionScheme` 官方 API），因此按 M3 Expressive 的**设计原则**在应用层独立实现形状库与弹簧规范，而不是升级到 alpha 版组件库。

## 采用的 M3 Expressive 原则

1. **形状多样性（Shape variety）**：用 35 形状库中的 Cookie / Clover / Sunny / Arch 思路打破“全是圆角矩形”的单调感：
   - `WaveShape`：9 / 7 / 6 / 12 瓣波浪轮廓（Cookie、Flower、Sunny）；绘制时统一归一为偶数瓣，保证底图相对图标中心对称（v1.2 修复奇数瓣导致的偏心）。
   - `CloverShape`：4 / 8 瓣三叶草轮廓（图标徽章、词块）；圆按 `left/top/right/bottom` 精确居中（v1.2 修复圆心参数误用导致的左上偏移）。
   - `ExpressiveShapes.card(mirror)`：带一个收紧角的“对话气泡”卡片轮廓（输入、结果、词典、设置分组）。
   - `ExpressiveShapes.arch`：顶部大圆弧的 Arch 卡片（考试词库）。
   - 词块（`WordTile`）按单词哈希稳定选择 5 种形状；入门徽章、空态图形使用 Cookie/Clover，并带弹簧弹出与旋转。
2. **弹簧物理（Motion physics）**：
   - 空间弹簧（位置/缩放/旋转/形变）：`dampingRatio` 0.62–0.82、`stiffness` 200–780，可轻微回弹。
   - 效果弹簧（颜色/透明度）：`dampingRatio = 1f`、`stiffness` 1500，不允许回弹。
   - 应用位置：卡片/词块/按钮按压缩放、收藏星标缩放、结果与翻译文本切换、空态弹入、底部导航激活胶囊展开、设置三级页面按层级深度区分推入（右→左）与回退（左→右）滑动并淡入淡出、弹层切换。
3. **导航与层级**：
   - 手机底部导航改为浮动胶囊（Floating capsule）+ 弹簧展开的选中 Pill，仅保留“首页 / 学习”两个目的地（M3 Expressive 导航栏的形态呼应）。
   - 宽屏保留 `NavigationRail`。
   - 首页合并翻译主任务；历史收进翻译面板的二级入口；设置移至右上角并采用 Root → 分类 → 详情三级结构。
4. **色彩与可达性**：
   - 保留动态取色、6 套种子配色、深浅色/跟随系统、AMOLED 纯黑与课堂大字模式。
   - 所有形状装饰都不承载唯一语义：图标带 `contentDescription`、选中有文字标签、正文保持系统字体与可读对比度。
   - 关闭“结果来源徽章”后，在线成功结果更干净；仅在离线演示、回退、错误等异常状态显示必要提示。

## 未采用项与原因

- 未升级 Material 3 1.4+/1.5 alpha 的 `MaterialExpressiveTheme` / `MotionScheme` / `MaterialShapes`：会牵动 Kotlin、Compose BOM、AGP 升级与 R8/依赖稳定性，违背“稳定交付、可云端打包”的约束。现有实现已覆盖其视觉与动效核心体验，后续可在稳定版发布后平滑替换为官方 token。
- 未使用无限循环装饰动画：避免耗电与干扰阅读，仅使用一次性/交互触发的弹簧动画。
