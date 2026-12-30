# 排版设置

阅读页内的排版设置面板：字体（宋体/黑体）、字号（16–32sp，步进 2）、行距（1.4–2.4，步进 0.2）、边距（16–40dp，步进 4）、对齐（左对齐/两端对齐），修改后正文立即重新分页，设置全局持久化（重启保留）。

## Sub-features

- `typo-font` 字体切换（宋体 ↔ 黑体，T3 已实现）。
- `typo-size` 字号增减 A-/A+（T3 已实现）。
- `typo-lineheight` 行距 −/+（T3 已实现）。
- `typo-margin` 页边距 −/+（T3 已实现）。
- `typo-align` 对齐：左对齐 ↔ 两端对齐（T3 已实现）。
- `typo-persist` 设置持久化（SharedPreferences `reader_typography`，force-stop 重启后保留，T3 已实现）。

## How to get to it (user POV)

- 阅读页 → 点屏幕中间 1/3 → 底部弹出「排版设置」面板；点「完成」或面板外遮罩关闭。

## Driving it with adb

Preconditions:

- 已打开一本书进入阅读页（见 reader.md）。
- 设置初始为默认值：宋体 / 24 / 2.0 / 28 / 左对齐。重置方法：`adb -s emulator-5554 shell run-as top.wlv587.suye rm -f shared_prefs/reader_typography.xml` 后 `am force-stop` 重启应用。
- `suye-verify.sh doctor` 输出 `doctor: PASS`。

- **打开设置面板。** `suye-verify.sh tap-id reader_menu`。期望：出现 `typography_panel`，控件 `typo_font`（子节点 text `宋体`）、`typo_size_dec`/`typo_size_value`（`24`）/`typo_size_inc`、`typo_lineheight_dec`/`typo_lineheight_value`（`2.0`）/`typo_lineheight_inc`、`typo_margin_dec`/`typo_margin_value`（`28`）/`typo_margin_inc`、`typo_align_toggle`（子节点 text `左对齐`）、`typo_close`（子节点 text `完成`）、`typo_scrim`。
- **改字号。** `suye-verify.sh tap-id typo_size_inc` → `typo_size_value` 变 `26`；`suye-verify.sh tap-id typo_close` 后 `reader_page_indicator` 由 `1/8` 变 `1/10`（即时重排），截图对比。
- **改其他项。** 依次 `tap-id typo_font`（宋体 → 黑体）、`typo_lineheight_inc`（2.0 → 2.1）、`typo_margin_inc`（28 → 32）、`typo_align_toggle`（左对齐 → 两端对齐），面板取值随之变化，关闭后正文即时重排（黑体、两端对齐、边距加宽）。
- **持久化。** `adb -s emulator-5554 shell am force-stop top.wlv587.suye` → `suye-verify.sh launch` → `suye-verify.sh tap-text sample`。期望：正文与重启前一致（`after-all.xml` 与 `after-restart-reader.xml` 的 heading/page/indicator 相同，均为 `1/10`）；`tap-id reader_menu` 后面板取值仍为 黑体 / 26 / 2.1 / 32 / 两端对齐。
- **Proof。** `verification/evidence/typography/run-001/`：`before-default.png`/`before.xml`（默认）、`panel-open.png`/`panel-open.xml`、`panel-size-26.png`、`after-size-26.png`/`after-size-26.xml`、`panel-all-changed.png`/`panel-all-changed.xml`、`after-all.png`/`after-all.xml`、`after-restart-reader.png`/`after-restart-reader.xml`、`panel-after-restart.png`/`panel-after-restart.xml`、`swipe-from-menu-zone.xml`（中间区起手滑动仍翻页）、`screenshot.png`/`ui.xml`/`logcat.txt`/`metrics.txt`（标准证据，面板显示重启后保留的值）。

## Gotchas

- T3（2026-12-30）实现：`reader/TypographySettings.kt`（数据、范围、SharedPreferences `reader_typography` 存取、由设置派生 TextStyle / 正文缩进 / 标题间距）；面板是 `MainActivity.kt` 的 `TypographyPanel`。标题字号跟随正文（序号 = 正文 + 2sp，主标题 = 正文 + 10sp）。
- 阅读页中间 1/3（`reader_menu`）用 `pointerInput` 的 `detectTapGestures` 而不是 `clickable`：用 `clickable` 时同级的 `reader_heading`/`reader_page` 会从无障碍树消失（ui.xml 抓不到正文）。不要改回 `clickable`。
- 面板按钮的 text 在子节点上（clickable 节点自身 text 为空），取文本要取子节点。
- 面板打开时 `typo_scrim` 遮罩挡住翻页与顶部返回；点 `typo_close` 或遮罩关闭。
- 设置是全局的（不按书保存）；改设置后按页码钳制，不保证停在同一段（进度锚点 T5 再做）。
- 截图对比要用同一本书同一页；字体/字号/行距/边距/对齐都会触发重新分页（`remember(chapters, widthPx, heightPx, settings)`）。
