# 排版设置

阅读页内的同底色底部设置面板（T15 起从菜单态工具栏的「设置」`toolbar_settings` 进入）。T18 起按番茄参考图 3 重做为六行骨架 + 底部常驻主栏（`ReaderBottomMainBar`：目录/夜间/设置）：
1. **亮度**：自绘粗圆角胶囊滑块 `typo_brightness_slider`（真实写 `window.attributes.screenBrightness`，-1 为系统默认）+ 右侧「护眼」胶囊开关 `typo_eyecare_toggle`（在 EYE ↔ DAY 间切换并同步颜色圆点）。
2. **字号**：`A-` `typo_size_dec` / `typo_size_value`（22）/ `A+` `typo_size_inc` + 右侧分段胶囊 `宋体` `typo_font_serif` | `黑体` `typo_font_sans`。
3. **颜色**：5 个圆点 `theme_day`（白）/`theme_eye`（护眼米黄）/`theme_green`（豆绿）/`theme_sky`（青蓝）/`theme_night`（夜间黑），选中带描边环。
4. **背景**：4 张纸底卡 `typo_bg_eye`（护眼 #E8E3CF）/`typo_bg_warm`（暖宣 #F2E5C9）/`typo_bg_bamboo`（竹影 #E2ECD9 + 竹叶角纹；浅色下不改主题，夜间下切 GREEN）/`typo_bg_linen`（素麻 #F4F3EF）+ `+ 自定义` `typo_bg_custom`（子页：8 色盘、`typo_bamboo_toggle` 竹影角纹开关、`typo_bg_tone_slider` 明暗连续条、`typo_bg_reset` 恢复默认）。
5. **翻页**：只展示当前真实支持的「覆盖」高亮胶囊 `typo_turn_cover`（不显示假动画）。
6. **其他**：`间距设置` `typo_spacing_button` 打开子页（实时预览卡 + 行距 −/+、边距 −/+、对齐 左对齐/两端对齐 + 右上 `完成` `typo_close`）；`更多 ›` `typo_more_button` 打开子页（`typo_keep_screen_toggle` 阅读时屏幕常亮 `FLAG_KEEP_SCREEN_ON` + `typo_reset_defaults` 恢复默认排版与主题 + `typo_close`）。

另有子页返回 `typo_sub_back`。修改后正文立即重新分页并全局持久化（`reader_typography` 与 `reader_theme`）。T18 起主设置页没有顶部标题行、没有 `toc_button`/`bookmark_button`/`typo_close`/旧假置灰项（`typo_turn_sim` 等）；关闭主设置页用点 `typo_scrim` 空白区或返回键。默认值仍为宋体 / 22sp / 行距 1.6 / 16dp / **两端对齐（T21 起由左对齐改为两端对齐）** / 护眼。

## Sub-features

- `typo-font` 字体切换（宋体 ↔ 黑体，T3 已实现；T18 为分段胶囊 `typo_font_serif`/`typo_font_sans`）。
- `typo-size` 字号增减 A-/A+（T3 已实现；步进 2，范围 16–32）。
- `typo-lineheight` 行距 −/+（T3 已实现；T18 移入 `间距设置` 子页，范围 1.4–2.4 步进 0.1）。
- `typo-margin` 页边距 −/+（T3 已实现；T18 移入 `间距设置` 子页，范围 12–40dp 步进 4）。
- `typo-align` 对齐：左对齐 ↔ 两端对齐（T3 已实现；T18 移入 `间距设置` 子页；T21 起默认两端对齐）。
- `typo-persist` 设置持久化（SharedPreferences `reader_typography`，force-stop 重启后保留，T3 已实现）。
- `typo-preview` 实时预览（T13；T18 在 `间距设置` 子页里，按当前设置与主题渲染两段示例文字）。
- `typo-theme` 主题颜色圆点 5 个（护眼/日间/豆绿/青蓝/夜间）+ 背景卡片和自定义纸底（T18）。
- `typo-brightness` 窗口亮度真实调节（T18，`screenBrightness`，退出阅读页 `DisposableEffect` 复位；读数持久化在 `reader_theme` 的 `screen_brightness`）。
- `typo-keep-screen-on` 阅读时屏幕常亮（T18，`更多` 子页 `typo_keep_screen_toggle` → `FLAG_KEEP_SCREEN_ON`，退出阅读页清除）。
- `typo-reset-defaults` 恢复默认排版与主题（T18，`更多` 子页 `typo_reset_defaults`：重置 typography/theme/custom paper/bamboo/brightness/keepScreenOn）。
- `typo-defaults-migration` 默认值迁移（T11；T21 扩展到 v3）：`defaultsVersion < 2` 时把仍等于旧默认（24 / 2.0 / 28）的项换成 22 / 1.6 / 16；`defaultsVersion < 3` 时把 `align=START` 换成 `JUSTIFY`。手动改过的其它值保留；用户在面板里重选过对齐后（`defaultsVersion` 已是 3）不再被覆盖。

## How to get to it (user POV)

- 阅读页 → 点屏幕中间 1/3 → 呼出工具栏（`reader_toolbar`）→ 点「设置」（`toolbar_settings`）→ 同底色设置面板；点顶部空白区（`typo_scrim`）或按返回键关闭回阅读态。
- 面板内点「间距设置」/「更多 ›」进入子页，点子页左上 `<`（`typo_sub_back`）或 `完成`（`typo_close`）退回/关闭。

## Driving it with adb

Preconditions:

- 已打开一本书进入阅读页（见 reader.md）。
- 设置初始为默认值：宋体 / 22 / 1.6 / 16 / 两端对齐 / 护眼（重置：面板 → `更多 ›` → `typo_reset_defaults`；或 `run-as top.wlv587.suye rm -f shared_prefs/reader_typography.xml shared_prefs/reader_theme.xml` 后 `am force-stop` 重启）。
- `suye-verify.sh doctor` 输出 `doctor: PASS`。

- **打开设置面板。** `suye-verify.sh tap-id reader_menu` → `suye-verify.sh tap-id toolbar_settings`。期望：`typography_panel` 出现，`typo_brightness_slider`、`typo_eyecare_toggle`、`typo_size_dec`/`typo_size_value`（`22`）/`typo_size_inc`、`typo_font_serif`/`typo_font_sans`、`theme_day/eye/green/sky/night`、`typo_bg_eye/warm/bamboo/linen/custom`、`typo_turn_cover`、`typo_spacing_button`、`typo_more_button` 均在树中；颜色选中态 `checkable="true" checked="true"` 在对应 `theme_*` 上（文案是子节点 `content-desc`：日间/护眼/豆绿/青蓝/夜间）。
- **改字号/字体。** `tap-id typo_size_inc` → `typo_size_value` 22→24（再点 26）；`tap-id typo_font_sans` → `typo_font_sans` checked=true；`tap-id typo_close` 不在主页，用 `tap-id typo_scrim` 关闭后正文按新设置重排。
- **颜色圆点。** 依次点 `theme_day` / `theme_green` / `theme_sky` / `theme_night` / `theme_eye`，对应圆点唯一选中且纸底立即切换（护眼 `#E8E3CF`、日间 `#FFFFFF`、夜间 `#141312`）。
- **护眼开关。** 点 `typo_eyecare_toggle`：护眼→日间（`theme_day` checked=true）；再点回护眼（`theme_eye` checked=true）。
- **背景卡与自定义。** 从夜间点 `typo_bg_warm` → `typo_bg_warm` checked=true 且 theme 切 EYE + custom_paper_argb；浅色下点 `typo_bg_bamboo` → `typo_bg_bamboo` checked=true、theme 不变、`shared_prefs/reader_theme.xml` 中 `custom_paper_argb=#E2ECD9` 对应十进制 + `bamboo_texture=true`（只有当前是夜间时才会切 `theme=GREEN`）；点 `typo_bg_eye` 恢复；点 `typo_bg_custom` → 子页有 8 个调色圆点（无 tag，按坐标点）/`typo_bamboo_toggle`/`typo_bg_tone_slider`/`typo_bg_reset`；点第 2 个色盘 → `custom_paper_argb=-658970`（#F5F1E6），拖明暗条 → `custom_paper_argb=-395792`；返回 `typo_sub_back` 后点 `typo_bg_eye` 清除自定义。
- **间距设置。** `tap-id typo_spacing_button` → 子页 `typography_panel` 内出现 `typo_lineheight_dec/value/inc`（1.6）、`typo_margin_dec/value/inc`（16）、`typo_align_start`/`typo_align_justify`（T21 起默认 JUSTIFY）、`typo_sub_back`、`typo_close`；点 `typo_lineheight_inc` → 1.7、`typo_margin_inc` → 20、点 `typo_align_start` → prefs `align=START` 且正文右缘变参差（再点 `typo_align_justify` 恢复）；点 `typo_close` 关闭面板回到阅读态。
- **更多（屏幕常亮 / 恢复默认）。** `tap-id typo_more_button` → `typo_keep_screen_toggle`、`typo_reset_defaults`、`typo_sub_back`、`typo_close`；点 `typo_keep_screen_toggle` 后 `dumpsys window` 可见 `fl=KEEP_SCREEN_ON ...`；点 `typo_reset_defaults` 后 `reader_theme`/`reader_typography` 全部回默认（EYE/SERIF/22/16/JUSTIFY/bamboo=false/custom_paper 删除/screen_brightness=-1.0/keep_screen_on=false），dumpsys 中 `sbrt=` 与 `KEEP_SCREEN_ON` 消失。
- **亮度。** 在 `typo_brightness_slider` 上横向拖动（bounds `[169,1489][830,1568]`）：`run-as cat shared_prefs/reader_theme.xml` 出现 `<float name="screen_brightness" value="0.8487645" />`；`dumpsys window` 主窗 `mAttrs` 出现 `sbrt=0.8487645`。
- **持久化。** 改字号 24 / 黑体 / 豆绿 / 亮度后 `am force-stop top.wlv587.suye` → `launch` → 重开 sample → 打开设置面板：`typo_size_value`=24、`typo_font_sans` checked=true、`theme_green` checked=true，prefs 同步。
- **默认值迁移（T11 / T21）。** force-stop 后把 `shared_prefs/reader_typography.xml` 写成旧默认（`SERIF/24/20/28/START`、`defaultsVersion=2`）→ launch → 打开 sample：prefs 应变为 `SERIF/22/16/16/JUSTIFY`、`defaultsVersion=3`；若把 `align` 写成 START 但 `defaultsVersion=3`，则保留 START（用户手选不被覆盖）。
- **Proof（T18 重做，最近证据）。** `verification/evidence/reader/run-013/`：`04-settings-eye.png/xml`、`05-settings-size26.*`、`06-settings-font-sans.xml`、`07-settings-day.png/xml`、`08-settings-green.png/xml`、`09-settings-sky.xml`、`10-settings-night.png/xml`、`11-settings-bg-warm.png/xml`、`12-settings-bg-bamboo.png/xml`、`13-settings-custom-bg.png/xml`、`14-settings-spacing.png/xml`、`15-settings-more.png/xml`、`37-settings-brightness-max.png`、`39-relaunch-green.png`、`40-settings-after-relaunch.xml`、`41/42-after-reset`、`45/45b-eyecare-toggle`、`46-spacing-justify`、`47-custom-bg-adjusted.png`、`47b-custom-bg-tone-fixed.png`、`results.txt`（含同底色/零遮罩/零描线像素采样与 dumpsys 验证）。
- **历史证据。** T16 `verification/evidence/typography/run-015/`；T13 `verification/evidence/reader/run-009/`；T11 `verification/evidence/reader/run-008/`；T3 `verification/evidence/typography/run-001/`。

## Gotchas

- T18（2026-12-31）面板整页重做：`TypographyPanel` 主页是 6 行 `SettingRow` + 底部 `ReaderBottomMainBar`，无独立 `Surface` 阴影/描边、无背景遮罩；底色 `paperColor`。**T18 已移除** `toc_button`、`bookmark_button`、主页面 `typo_close`、`typo_turn_sim/slide/updown/none`、`typo_auto_read_disabled`、`typo_comments_disabled`、`typo_more_disabled`；旧配方需要同步更新。
- 子页 `SPACING`/`MORE` 共用 `typo_close`（右上「完成」，关闭面板）与 `typo_sub_back`（左上返回 MAIN）；`CUSTOM_BG` 有 `typo_bg_reset`（右上恢复默认），通过 `onSubPageChange` 进/退。
- `CapsuleSlider`（亮度/明暗）用 `BoxWithConstraints` + `pointerInput(detectTapGestures / detectHorizontalDragGestures)` + `rememberUpdatedState(onValueChange)`，不是 Material `Slider`；`typo_brightness_slider` 节点自身没有文本，验证用 prefs 与 dumpsys `sbrt=`。
- 自定义纸底只在浅色主题生效：`ReaderTheme.effectivePaper(customPaperArgb)`；选颜色圆点/`typo_bg_eye` 会清空 `custom_paper_argb`；夜间锁定 `#141312`。竹影角纹 `bambooTexture && !theme.isDark` 时绘制在 `PageSurface` 右上/左下（3 笔轻量 Canvas）。
- `onCustomPaperChange` 规则：仅当当前 `theme.isDark` 时切到预设的浅色主题（eye/warm→EYE、bamboo→GREEN、linen→DAY）；浅色下点背景卡不改 theme，只写 `custom_paper_argb` 与 `bamboo_texture`。此时颜色圆点无选中（因 `customPaperArgb != null`），背景卡按 `custom_paper_argb` 显示选中（bamboo 预设还要求 `bamboo_texture == preset.bamboo`）；`typo_bg_eye` 走 `onThemeChange(EYE)` + `onBambooChange(false)`。
- `CUSTOM_BG` 子页明暗滑块的 `tone` 用 `remember { mutableFloatStateOf(0.5f) }`，不要以 `customPaperArgb` 为 key：拖动会写回 custom paper 改变 key，把 knob 重置回中点（run-013 `47b-custom-bg-tone-fixed.png`）。
- 亮度用 `window.attributes.screenBrightness`：`-1f` 表示 `BRIGHTNESS_OVERRIDE_NONE`（系统默认）；退出阅读页 `DisposableEffect` 复位为默认并清除 `FLAG_KEEP_SCREEN_ON`。`settingsSubPage` 在 `panel == NONE` 时复位 MAIN；`BackHandler` 在设置子页先回 MAIN。
- 面板打开时 `typo_scrim`（透明空白点击区）挡住翻页与顶部返回；点 `typo_scrim` 空白、返回键或底部主栏切换关闭/切面板（主页无 `typo_close`）。
- 面板按钮的 text 在子节点上（clickable 节点自身 text 为空），取文本要取子节点。
- `reader_menu` 用 `pointerInput` 的 `detectTapGestures` 而不是 `clickable`：用 `clickable` 时 `reader_heading`/`reader_page` 会从无障碍树消失。不要改回 `clickable`。
- 设置是全局的（不按书保存）；改设置会触发重新分页并按 `anchor`（章节 + 字符偏移）定位。
- **两端对齐（T19 / T21 / T23）**：`TextAlign.Justify` 在 Android 上只拉词间空格（纯中文行不动），所以 Justify 时测量与绘制统一按 `Start` 断行，`Pagination.justifySpec` 对段内非末行把右侧余量均摊成字距（上限 0.25em；安全余量 T19 为 8px、**T21 收到 2px**），`PageContent` 绘制用 `Start` 避免二次拉伸。**T23 起字距不在分页时写入 span**：`PageItem.Text.justify` 只带回 `JustifySpec(IntArray 行区间, FloatArray sp)`，由 `justifiedText()` 在绘制当前页时拼 span（`remember(item)`）——逐像素与逐字回归一致，10MB 大书两端对齐的额外内存从 +31.3MB 降到 +3.5MB（`verification/evidence/benchmarks/run-009/README.md`）。T21 起默认对齐改为 JUSTIFY：满行右墨迹距右缘从 65–66px 收敛到 52–54px（左 49px，差 1.1dp），与「中文按字宽断行、每行右端余量全落右侧」的根因一致；只改变字距、不断行，sample 6 页 948 字与《三国演义》第 4 页 308 字修复前后逐字一致（`verification/evidence/reader/run-015/results.txt`）。
