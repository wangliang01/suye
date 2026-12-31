# 目录与进度

阅读页的目录（TOC）与进度记忆：从目录跳到章节；退出后再次打开同一本书，回到上次阅读位置。

## Sub-features

- `toc-open` 阅读页打开目录（T15 起：工具栏「目录」`toolbar_toc`；排版面板右上「目录」`toc_button` 仍可用）。
- `toc-jump` 点目录条目跳到对应章节首页，当前章粗体。
- `progress-save` 翻页/跳章后进度保存到 SharedPreferences `reader_progress`（每本书 `bookId -> "chapterIndex:offset"`）。
- `progress-resume` 杀进程重启后重新打开书，回到上次位置（按「章节 + 正文字符偏移」解析到重新分页后的最近一页）。

## How to get to it (user POV)

- 阅读页点中间 1/3 → 工具栏 → 点「目录」→ 点章节条目（面板自动关闭，跳到该章首页）。
- 翻到任意页退出应用 → 再次打开同一本书 → 回到那一页。

## Driving it with adb

Preconditions:

- 已导入多章节样例书（`verification/fixtures/sample.txt` 按 T13 默认版式排成 6 页：第 1/4/6 页为第一/二/三章章首；T11 为 5 页（1/3/5），T3–T10 旧版式为 8 页（1/5/8））。
- 已进入阅读页。

Stable handles: `toolbar_toc`（工具栏里的目录按钮，T15）、`toc_button`（排版面板里的目录按钮）、`toc_panel`、`toc_item_0`..`toc_item_2`（文本为章节标题，如「第二章 午后」）、`toc_close`、`reader_page_indicator`、`reader_heading`。

- **打开目录。** `tap-id reader_menu` → `tap-id toolbar_toc`（或排版面板里的 `toc_button`）。期望：`toc_panel` 出现且 `toc_item_0/1/2` 文本为「第一章 清晨」「第二章 午后」「第三章 夜晚」；当前章条目为圆角高亮底块 + 左侧 4dp 竖条 + 章号 12sp 弱化 / 标题 15sp 主层级（无 Bold，截图判断），且 `LazyListState.animateScrollToItem(currentChapter)` 自动把当前章滚到可见首位。
- **大书目录自动定位（T16）。** 导入 `large-10mb.txt`（372 章）→ 打开 → `reader_menu` → 拖 `toolbar_slider` 到约 64%（`toolbar_progress_text` = `9979/15516 · 64.3%`）→ `toolbar_toc`：UI 树里是 `toc_item_240..247`（文本「第241章 大文件章节241」…），`toc_item_0` 不在树中，当前章 241 位于列表首位。证据 `verification/evidence/toc-progress/run-002/`（`01-toc-large-autoscroll.png/xml`、`results.txt`）。
- **跳转章节。** `tap-id toc_item_1`。期望：`typography_panel`/`toc_panel` 都消失；`reader_page_indicator` = `4/6`，`reader_heading` = `第二章&#10;午后`。
- **进度落盘。** 翻到 2/6：`adb shell run-as top.wlv587.suye cat shared_prefs/reader_progress.xml` → `<string name="<bookId>">0:<偏移></string>` 形式（章节:偏移；偏移随版式变，不必匹配具体数值）。
- **进度恢复。** `am force-stop top.wlv587.suye` → `suye-verify.sh launch` → `tap-text sample`。期望：`reader_page_indicator` = `2/6`，`reader_page` 文本与退出前逐字一致；返回书架再进书同样保留。
- **无进度从头开始。** 删除 `shared_prefs/reader_progress.xml` 后必须 `am force-stop` → `launch`（同进程 SharedPreferences 有实例缓存，只删文件不生效）→ 进书应为 `1/6`。
- **Proof。** T11 后的回归：`verification/evidence/reader/run-009/results.txt`（T13 6 页版式 release 抽查：`09-toc-bookmark-release.xml`）；T11 回归 `verification/evidence/reader/run-008/`（`12-toc.xml`/`12-toc.png`、`13-toc-jump-ch2.png/xml`、`18-progress-before.xml`/`18-progress-after.xml`）。T3 原始证据在 `verification/evidence/toc-progress/run-001/`（01-initial … 12-cleared-progress + 标准 `screenshot.png`/`ui.xml`/`logcat.txt`/`metrics.txt`，旧版面 8 页）。

## Gotchas

- `suye-verify.sh wait-ui <text>` 只匹配 UI 树的 `text="..."`，不匹配 resource-id（`reader_page_indicator` 的文本是 `1/6` 这种）。
- `reader_progress` 的 key 是 bookId（UUID，如 `a3f383e4-…`）；删除 prefs 文件后同一进程内缓存仍在，必须 `am force-stop` 再启动。
- 目录跳转目标是 `pages.indexOfFirst { chapterIndex == i }`，即该章第一页；跨章页码由排版决定，改字号后总页数与页码会变，进度按字符偏移迁移。
- 目录面板在 scrim 之上、从底部弹出的 `Surface`，与排版面板共用 `theme.panel`；点 scrim 或「完成」/选条目都会关闭。
