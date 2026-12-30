# ADR 0002：翻页动画用横向平移（graphicsLayer）+ spring

- 状态：已采纳（2026-12-30，T8 / issue #9）
- 背景：T8 要求点击与滑动触发翻页动画，连续翻页流畅（目标 60fps）。可选方案：覆盖（覆盖式页面上滑）、仿真（卷曲/3D）、平移（横向滑动）。

## 决定

- **横向平移式**：当前页与相邻页始终保持一整页宽间距，用 `graphicsLayer { translationX }` 平移。
- 状态机在 `ReaderScreen`：`animBase`（旧页 index，-1 表示静止）、`animTarget`（目标页）、`Animatable<Float>` 位移、`dragDelta` 拖动位移。
  - 点击：`animOffset` 从 0 spring 到 `-(target-index) * widthPx`，结束后 `pageIndex = target`、复位 `animBase/animTarget`、`snapTo(0f)`。
  - 拖动：当前页跟手，相邻页从另一侧滑入；松手若超过 56dp 阈值，从拖动位移续滑到终点，否则回弹到 0。
- 动画期间 UI 树出现 `reader_turn_from` / `reader_turn_to` 两个页容器；静止时只渲染当前页，无障碍树只有当前页的 `reader_page`。
- `pageIndex` 只在动画结束后提交，进度（`reader_progress`）不会在动画中途写入。
- 不选仿真（卷曲/3D）：实现复杂、易掉帧，且不是番茄式的阅读手感；覆盖式与用户截图里的版式不搭。平移式实现最简单，也最容易保证帧率。

## 后果

- 好处：拖动与点击共用同一套平移参数，手感一致；`PageContent` 抽成 composable 供旧页/新页复用，TXT/EPUB 内容都能动画。
- 代价 / 已知限制：
  - 连续快速点击时，前一次动画未结束的点击会被忽略（`turning` 时不再启动新动画），不会丢页。
  - 动画结束后必须复位 `animBase/animTarget` 再 `snapTo(0f)`，否则新页带着终点位移渲染成空白页（T8 验证中踩到并修复）。
  - 模拟器 debug 的 gfxinfo 只作趋势参考；真机 release 的 60fps 需在 T9 基准测试中复测。
- 验证：`verification/evidence/reader/run-006/`（点击/滑动中间帧、录屏抽帧、连续翻页、gfxinfo）。
