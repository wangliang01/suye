# 排版设置

阅读页内的排版设置面板：字体（宋体/黑体）、字号（16–32sp，步进 2）、行距（1.4–2.4，步进 0.1）、边距（12–40dp，步进 4）、对齐（左对齐/两端对齐），修改后正文立即重新分页，设置全局持久化（重启保留）。默认值（T11 起）：宋体 / 22sp / 行距 1.6 / 边距 16dp / 左对齐。

## Sub-features

- `typo-font` 字体切换（宋体 ↔ 黑体，T3 已实现）。
- `typo-size` 字号增减 A-/A+（T3 已实现）。
- `typo-lineheight` 行距 −/+（T3 已实现）。
- `typo-margin` 页边距 −/+（T3 已实现；T11 起范围 12–40dp）。
- `typo-align` 对齐：左对齐 ↔ 两端对齐（T3 已实现）。
- `typo-persist` 设置持久化（SharedPreferences `reader_typography`，force-stop 重启后保留，T3 已实现）。
- `typo-defaults-migration` 默认值迁移（T11）：`reader_typography` 无 `defaultsVersion=2` 时，只把仍等于旧默认（24 / 2.0 / 28）的项换成新默认（22 / 1.6 / 16），手动改过的值保留。

## How to get to it (user POV)

- 阅读页 → 点屏幕中间 1/3 → 底部弹出「排版设置」面板；点「完成」或面板外遮罩关闭。

## Driving it with adb

Preconditions:

- 已打开一本书进入阅读页（见 reader.md）。
- 设置初始为默认值（T11 起）：宋体 / 22 / 1.6 / 16 / 左对齐（T3–T10 为 宋体 / 24 / 2.0 / 28 / 左对齐）。重置方法：`adb -s emulator-5554 shell run-as top.wlv587.suye rm -f shared_prefs/reader_typography.xml` 后 `am force-stop` 重启应用（release 不可 run-as，只能 `pm clear`）。
- `suye-verify.sh doctor` 输出 `doctor: PASS`。

- **打开设置面板。** `suye-verify.sh tap-id reader_menu`。期望：出现 `typography_panel`，控件 `typo_font`（子节点 text `宋体`）、`typo_size_dec`/`typo_size_value`（`22`）/`typo_size_inc`、`typo_lineheight_dec`/`typo_lineheight_value`（`1.6`）/`typo_lineheight_inc`、`typo_margin_dec`/`typo_margin_value`（`16`）/`typo_margin_inc`、`typo_align_toggle`（子节点 text `左对齐`）、`typo_close`（子节点 text `完成`）、`typo_scrim`。
- **改字号。** `suye-verify.sh tap-id typo_size_inc` → `typo_size_value` 变 `24`；`suye-verify.sh tap-id typo_close` 后 `reader_page_indicator` 由 `1/5` 变 `1/6`（即时重排），截图对比。
- **改其他项。** 依次 `tap-id typo_font`（宋体 → 黑体）、`typo_lineheight_inc`（1.6 → 1.7）、`typo_margin_dec`（16 → 12）、`typo_align_toggle`（左对齐 → 两端对齐），面板取值随之变化，关闭后正文即时重排（黑体、两端对齐、边距收窄）。
- **持久化。** `adb -s emulator-5554 shell am force-stop top.wlv587.suye` → `suye-verify.sh launch` → `suye-verify.sh tap-text sample`。期望：正文与重启前一致（重启前后 `reader_heading`/`reader_page`/`reader_page_indicator` 相同，均为 `1/6`，只有时钟不同）；`tap-id reader_menu` 后面板取值仍为 黑体 / 24 / 1.7 / 12 / 两端对齐。
- **默认值迁移（T11）。** force-stop 后把 `shared_prefs/reader_typography.xml` 写成旧默认（`SERIF/24/20/28/START`）→ launch → 打开 sample → 面板应显示 宋体 / 22 / 1.6 / 16 / 左对齐，且 prefs 写入 `defaultsVersion=2`；若旧值里有用户改动（如 `SANS/26/20/28/JUSTIFY`），迁移后保留 黑体/26/两端对齐，只把 2.0→1.6、28→16。
- **Proof。** `verification/evidence/typography/run-001/`（T3 原始证据，页面数为旧版面 8→10 页）：`before-default.png`/`before.xml`（默认）、`panel-open.png`/`panel-open.xml`、`panel-size-26.png`、`after-size-26.png`/`after-size-26.xml`、`panel-all-changed.png`/`panel-all-changed.xml`、`after-all.png`/`after-all.xml`、`after-restart-reader.png`/`after-restart-reader.xml`、`panel-after-restart.png`/`panel-after-restart.xml`、`swipe-from-menu-zone.xml`（中间区起手滑动仍翻页）、`screenshot.png`/`ui.xml`/`logcat.txt`/`metrics.txt`。
- **Proof（T11 新默认）。** `verification/evidence/reader/run-008/`：`04-typo-panel-default.png/xml`、`05-after-size24.png/xml`、`06-panel-changed.png/xml`、`07-after-all.png/xml`、`08-panel-after-restart.png/xml`、`09-migrated-panel.xml`、`10-custom-migrated-panel.xml`、`old-typography-prefs.xml`、`custom-typography-prefs.xml`。

## Gotchas

- T3（2026-12-30）实现：`reader/TypographySettings.kt`（数据、范围、SharedPreferences `reader_typography` 存取、由设置派生 TextStyle / 标题间距）；面板是 `MainActivity.kt` 的 `TypographyPanel`。标题字号跟随正文（序号 = 正文 + 2sp，主标题 = 正文 + 10sp）。
- T11（2026-12-31）：默认 22 / 1.6 / 16，边距范围 12–40；删除 `bodyInsetDp`（段首缩进改由 `ReaderParagraphIndent` 处理，不再依赖字号设置）；`loadTypography` 用 `defaultsVersion=2` 迁移旧默认值，`saveTypography` 每次写入 `defaultsVersion=2`。新增的排版偏好只影响「仍在旧默认值」的项。
- 阅读页中间 1/3（`reader_menu`）用 `pointerInput` 的 `detectTapGestures` 而不是 `clickable`：用 `clickable` 时同级的 `reader_heading`/`reader_page` 会从无障碍树消失（ui.xml 抓不到正文）。不要改回 `clickable`。
- 面板按钮的 text 在子节点上（clickable 节点自身 text 为空），取文本要取子节点。
- 面板打开时 `typo_scrim` 遮罩挡住翻页与顶部返回；点 `typo_close` 或遮罩关闭。
- 设置是全局的（不按书保存）；改设置后按页码钳制，不保证停在同一段（进度锚点 T5 再做）。
- 截图对比要用同一本书同一页；字体/字号/行距/边距/对齐都会触发重新分页（`remember(chapters, widthPx, heightPx, settings)`）。
