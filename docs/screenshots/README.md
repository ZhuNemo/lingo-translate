# 截图占位说明

本目录用于存放 LingoTranslate 的真机截图，当前尚未提交截图文件。v1.1 起底部导航只保留“首页 / 学习”，设置移至首页右上角，建议补充：

- `home-light.png` / `home-dark.png`：首页（翻译主面板、在线富词典结果、每日一词、考试词库、右上角设置）
- `study-vocab-light.png` / `study-vocab-dark.png`：学习 → 生词本（搜索、筛选、卡片与详情 BottomSheet）
- `study-review-light.png` / `study-review-dark.png`：学习 → 复习（卡片复习、选择题测验、错词本）
- `history-light.png` / `history-dark.png`：翻译记录二级页
- `settings-root-light.png` / `settings-root-dark.png`：三级设置首页
- `settings-webdav-light.png` / `settings-webdav-dark.png`：WebDAV 同步页（请打码 URL 中的个人信息与账号）

建议使用 360dp 宽度的真机或模拟器截图，浅色与深色各一组，并避免包含个人 API 配置、WebDAV 地址或真实剪贴板内容。

## F-Droid 宣传图生成

`tools/generate_fdroid_screenshots.py` 会把真实截图套进 June 风格的手机边框 + 简短标题版式，输出 1080×1920 PNG 到 `docs/screenshots/fdroid/{zh,en}/`。

- 背景使用与 App 一致的多种渐变：首页蓝→紫、学习青→蓝、设置紫→靛蓝。
- 首页采用特殊版式：上半部分放更多说明，手机下半部分由半透明特性面板遮挡。
- 中英文各一套，文案在脚本 `COPY` 中维护。

```bash
python tools/generate_fdroid_screenshots.py --out docs/screenshots/fdroid \
  --screenshots home=path/home.png study=path/study.png settings=path/settings.png
```

`--langs zh en` 可选择语言，`--demo` 生成占位预览（见 `fdroid-demo/`）。当前成品位于 `docs/screenshots/fdroid/zh/` 与 `docs/screenshots/fdroid/en/`。
