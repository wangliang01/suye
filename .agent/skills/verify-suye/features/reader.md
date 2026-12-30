# 阅读页

阅读页是素页的核心：打开一本书后显示正文，支持翻页（含翻页动画）、主题切换，并记住阅读进度。

## Sub-features

- `reader-open` 从书架点击一本书进入阅读页（已实现，T1）。
- `reader-content` 正文按章节/段落显示（T1 已实现：显示第一章；分页 T2；EPUB T7）。
- `reader-turn` 点击左右区域或滑动翻到上一页/下一页（T2，未实现）。
- `reader-pageanim` 翻页动画（T8，未实现）。
- `reader-theme` 阅读主题切换（T4，未实现）。

## How to get to it (user POV)

- 书架点击一本书 → 阅读页。
- 阅读页点击屏幕左侧/右侧（或滑动）翻页。
- 阅读页菜单 → 主题。

## Driving it with adb

Preconditions:

- 书架上已有一本已导入的书（先完成 bookshelf-import 的 `shelf-import`）。
- `suye-verify.sh doctor` 输出 `doctor: PASS`。

- **打开书。** `suye-verify.sh tap-text sample`。期望：进入阅读页，UI 树出现 `resource-id="reader_content"`、`resource-id="reader_chapter_title"`（text `第一章 清晨`）与第一章两段正文。
- **返回书架。** `suye-verify.sh tap-id reader_back`。期望：回到书架（`import_fab` 可见）。
- **下一页（未实现，T2）。** 点屏幕右侧 `adb -s emulator-5554 shell input tap 900 1200`。期望：`suye-verify.sh dump-ui` 的正文文本变化。
- **上一页（未实现，T2）。** 点屏幕左侧 `adb -s emulator-5554 shell input tap 180 1200`。
- **翻页帧率（未实现，T8）。** 连续翻页后 `suye-verify.sh evidence reader run-XXX`，看 `metrics.txt` 的 gfxinfo。
- **Proof。** `verification/evidence/reader/run-001/`：`ui.xml` 含 `第一章 清晨` 与两段正文，`screenshot.png` 为阅读页。

## Gotchas

- T1（2026-12-30）实现：点书进入阅读页只显示第一章（标题 + 段落，verticalScroll）。分页/翻页（T2）、排版设置（T3）、主题（T4）、目录/进度（T5）、书签（T6）、EPUB（T7）、翻页动画（T8）未实现。
- 阅读页稳定句柄：`reader_content`、`reader_chapter_title`、`reader_back`。
- 进度恢复要用 `adb -s emulator-5554 shell am force-stop top.wlv587.suye` 后 `suye-verify.sh launch` 验证，不能只切后台。
- 帧率以 release 构建真机数据为准；模拟器 debug 的 gfxinfo 只作趋势参考。
