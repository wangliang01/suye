# 阅读页

阅读页是素页的核心：打开一本书后显示正文，支持翻页（含翻页动画）、主题切换，并记住阅读进度。

## Sub-features

- `reader-open` 从书架点击一本书进入阅读页。
- `reader-content` 正文按章节/段落显示，应用排版设置与主题。
- `reader-turn` 点击左右区域或滑动翻到上一页/下一页。
- `reader-pageanim` 翻页动画（目标 60fps）。
- `reader-theme` 阅读主题切换（日间/夜间/护眼等）。

## How to get to it (user POV)

- 书架点击一本书 → 阅读页。
- 阅读页点击屏幕左侧/右侧（或滑动）翻页。
- 阅读页菜单 → 主题。

## Driving it with adb

Preconditions:

- 书架上已有一本已导入的书（先完成 bookshelf-import 的 `shelf-import`）。
- `suye-verify.sh doctor` 输出 `doctor: PASS`。

- **打开书。** `suye-verify.sh tap-text <书名>`。期望：进入阅读页，UI 树出现正文文本（`verification/fixtures/sample.txt` 的第一段）。
- **下一页。** 点屏幕右侧：`adb -s emulator-5554 shell input tap 900 1200`（或 `suye-verify.sh tap-id reader_next`）。期望：`suye-verify.sh dump-ui` 的正文文本变化。
- **上一页。** 点屏幕左侧：`adb -s emulator-5554 shell input tap 180 1200`（或 `suye-verify.sh tap-id reader_prev`）。期望：回到上一页文本。
- **翻页帧率。** 连续翻页后 `suye-verify.sh evidence reader run-001`，看 `metrics.txt` 的 gfxinfo：`Janky frames` 比例与 95th percentile。
- **Proof。** `verification/evidence/reader/run-001/`：翻页前后 `ui.xml` 文本不同 + 截图。

## Gotchas

- 阅读页尚未实现（2026-12-30 骨架只有书架空态）。上述 journey 会失败，失败原因记在这里。
- 翻页热区与菜单热区可能重叠；实现时用 `testTag` 暴露稳定句柄（如 `reader_next` / `reader_prev`）。
- 帧率以 release 构建真机数据为准；模拟器 debug 的 gfxinfo 只作趋势参考。
- 进度恢复要用 `adb -s emulator-5554 shell am force-stop top.wlv587.suye` 后 `suye-verify.sh launch` 验证，不能只切后台。
