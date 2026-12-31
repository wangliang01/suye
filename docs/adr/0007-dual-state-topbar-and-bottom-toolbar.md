# ADR 0007：双态顶栏 + 底部三段式工具栏（全量对齐 fanqie-reader-ux）

- 状态：已采纳（2026-12-31，T15 / issue #16）
- 背景：用户对照番茄小说的「阅读态 / 菜单态」两张截图反馈「返回、设置与番茄也不一样」，给回 `fanqie-reader-ux` 规范全文并确认「全量对齐」（选项 1）。旧实现：左上角是胶囊「‹ 书名」始终可见，点中间 1/3 直接弹排版设置面板（层级不对，没有工具栏层）。

## 决定

- **双态顶栏**
  - 阅读态（`panel == NONE`）：左上角弱化色「‹ 当前章节标题」纯文字无胶囊（`theme.muted`，13sp，单行省略），点击 `reader_back` 返回书架；顶部预留 40dp 状态栏区。
  - 菜单态（`panel != NONE`）：阅读态顶栏隐藏；`ReaderTopOverlayBar` 覆层出现在顶部（`theme.panel` 底 + 0.5dp 分隔线），`statusBarsPadding()` 后 42dp 高：高对比返回箭头（`reader_back`，content-desc 返回书架）+ 本地图标 `toolbar_bookmark_toggle`（当前页书签切换，选中朱砂实心 `ShelfSeal`，`semantics.selected`）与 `toolbar_bookmarks`（书签列表）。联网入口（搜索、听书、段评、下载、金币等）不做。
  - 系统栏：`LaunchedEffect(panel, theme)` 在 `panel == NONE` 时 `hide(systemBars)`，其余时刻 `show(statusBars)` 并按主题设 `isAppearanceLightStatusBars`；`BackHandler(panel != NONE)` 先关面板。
- **底部三段式工具栏**（`ReaderToolbar`，`reader_toolbar`，`theme.panel` 底 + 0.5dp 分隔线 + `navigationBarsPadding`）
  1. 进度行：当前章名（拖滑块时随预览页变化）+ `toolbar_progress_text`（`页/总数 · 百分比`）。
  2. 上一章（`toolbar_prev_chapter`，首章置灰）| `toolbar_slider`（Material3 `Slider(state = SliderState)` + 自定义 3dp 轨道/16dp 圆点；拖动时本地 `draggingFraction` 预览，松手 `onJumpPage` 跳页）| 下一章（`toolbar_next_chapter`，末章置灰）。
  3. 目录（`toolbar_toc`）| 夜间（`toolbar_night_toggle`，图标月亮/太阳随状态切换，文案显示目标：当前明亮主题名或「夜间」）| 设置（`toolbar_settings`，Aa 图标）。
- **面板层级**：`ReaderPanel { NONE, TOOLBAR, SETTINGS, TOC, BOOKMARKS }`；`reader_menu`（中间 1/3）从 `SETTINGS` 改为 `TOOLBAR`；排版面板改由 `toolbar_settings` 进入（`TypographyPanel` 内 `toc_button`/`bookmark_button` 仍可用）。`toggleCurrentBookmark`、`jumpToPage`、`jumpToChapter` 提为 `ReaderScreen` 内共用函数。`jumpToPage` 先取消动画并清 `offset`，`jumpToChapter` 找不到已分页页时落锚点等后台补齐。
- **一键夜间**：`lastLightTheme` 记住夜间之前的明亮主题；`toolbar_night_toggle` 在 `NIGHT` 与其他主题间切换，回切时恢复 `lastLightTheme`（默认 EYE）；同一变量也用于按钮文案。设置面板里的主题芯片仍是三选一，切换时同步 `lastLightTheme`。
- 遮罩：`TOOLBAR` 用 `0x14000000` 浅遮罩（不压暗正文），其余面板保持 `0x55000000`。

## 后果

- 内容区坐标：`BoxWithConstraints` 改为全屏根（`topHeaderHeight = 80.dp` + `contentTop = 24.dp` 作为正文顶部偏移，和 T2 的 Column(顶栏 Row + Weight) 等价），分页高度 `maxHeight - (80 + 24 + 44)dp` 与旧版一致（22sp 下 sample 仍 6 页、`1/6`）。
- 句柄变化：新增 `reader_header_title`、`reader_top_toolbar`、`toolbar_bookmark_toggle`、`toolbar_bookmarks`、`reader_toolbar`、`toolbar_progress_text`、`toolbar_prev_chapter`、`toolbar_next_chapter`、`toolbar_slider`、`toolbar_toc`、`toolbar_night_toggle`、`toolbar_settings`；`reader_menu` 语义从「打开排版面板」变为「呼出工具栏」。旧的 `reader_back` 在阅读态与菜单态都保留（菜单态用于返回书架）。
- 验证：`verification/evidence/reader/run-011/`（阅读态两章、护眼工具栏、书签切换、夜间工具栏、重启保留、设置面板、T14 翻页回归）。
