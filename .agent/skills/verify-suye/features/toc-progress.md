# 目录与进度

阅读页的目录（TOC）与进度记忆：从目录跳到章节；退出后再次打开同一本书，回到上次阅读位置。

## Sub-features

- `toc-open` 阅读页打开目录（T15 起工具栏「目录」`toolbar_toc`；T18 起顶栏 `toolbar_search` 也可打开并聚焦搜索框、`toolbar_bookmarks` 直接打开书签 Tab；T18 移除排版面板的 `toc_button` 与目录内的 `toc_close`，关闭靠点 `typo_scrim` 空白区或返回键）。
- `toc-jump` 点目录条目跳到对应章节首页；T18 起当前章用暖琥珀小靶心图标 + 同色系强调文字（无厚卡片/无 4dp 竖条），未选中为墨色文本 + 0.5dp 细分割线。
- `toc-search` 本地章名关键词搜索（`toc_search_input`，实时过滤 `chapter.title.contains(q, ignoreCase = true)`，`toc_search_clear` 清空，统计行显示 `匹配 N / 总数 章`）。
- `toc-sort` 正序/倒序切换（`toc_sort_toggle`，`toc_item_<originalIndex>` 始终用原始章节索引，倒序与搜索结果也保持）。
- `toc-tabs` 目录面板整合「目录」`toc_tab_chapters` /「书签」`toc_tab_bookmarks` 双 Tab + 缩略纸墨封面头区（书名 + `共 N 章` + 已读百分比；T22 起不再显示 TXT/EPUB 格式标签）。
- `progress-save` 翻页/跳章后进度保存到 SharedPreferences `reader_progress`（每本书 `bookId -> "chapterIndex:offset"`）。
- `progress-resume` 杀进程重启后重新打开书，回到上次位置（按「章节 + 正文字符偏移」解析到重新分页后的最近一页）。

## How to get to it (user POV)

- 阅读页点中间 1/3 → 工具栏 → 点「目录」→ 点章节条目（面板自动关闭，跳到该章首页）。
- 翻到任意页退出应用 → 再次打开同一本书 → 回到那一页。

## Driving it with adb

Preconditions:

- 已导入多章节样例书（`verification/fixtures/sample.txt` 按 T13 默认版式排成 6 页：第 1/4/6 页为第一/二/三章章首；T11 为 5 页（1/3/5），T3–T10 旧版式为 8 页（1/5/8））。
- 已进入阅读页。

Stable handles: `toolbar_toc`（工具栏/底部主栏的目录按钮）、`toolbar_search`（顶栏搜索）、`toolbar_bookmarks`（顶栏书签列表）、`toc_panel`、`toc_search_input`、`toc_search_clear`、`toc_sort_toggle`、`toc_tab_chapters`、`toc_tab_bookmarks`、`toc_item_<originalIndex>`（文本为章节标题，如「第二章 午后」）、`toc_segment_<segmentIndex>`（T31：超长章展开后的「第 N 段」行，segmentIndex 是全书段表下标）、`reader_page_indicator`、`reader_heading`。T18 移除了 `toc_button` 与 `toc_close`。

- **打开目录。** `tap-id reader_menu` → `tap-id toolbar_toc`（或顶栏 `toolbar_search` 打开并聚焦 `toc_search_input`，`toolbar_bookmarks` 打开书签 Tab）。期望：`toc_panel` 出现，顶部圆角抓手、搜索框、缩略封面 + 书名 + `共 3 章`（无 TXT/EPUB 标签）+ 已读百分比、`toc_tab_chapters`/`toc_tab_bookmarks`、`toc_sort_toggle`「倒序」、`toc_item_0/1/2` 文本为「第一章 清晨」「第二章 午后」「第三章 夜晚」；当前章为暖琥珀靶心图标（`#B57C22`，夜间 `#D9A44B`）+ 同色文字，未选中墨色文字，行间 0.5dp 细分割线（`#D3CEBA`），`LazyListState.animateScrollToItem(currentChapter)` 自动把当前章滚到可见首位。
- **搜索。** `tap-id toc_search_input` → `adb shell input text zzz`（adb shell `input text` 不支持中文）→ `toc_search_input='zzz'`、`匹配 0 / 3 章`、`toc_search_clear`；点 `toc_search_clear` 恢复 `共 3 章`。正例可用 `large-10mb.txt`（章节名含数字）：输入 `372` → `匹配 1 / 372 章`、`toc_item_371`。
- **超长章段条目（T31）。** 打开超过 16,000 字的单章书（如 7MB `single-chapter-7mb.txt`）→ `toolbar_toc`：统计行变 `共 1 章 · 315 段`，列表首行是章头 `toc_item_0`「正文」，其后每段一行 `toc_segment_<i>`「第 N 段」（淡色、缩进 18dp）；`tap-id toc_search_input` + `input text 12` → `匹配 14 / 316 项`；点 `toc_segment_11`（「第 12 段」）→ 面板关闭、页脚 `段 12/315 · 1/26 · 3.5%`。普通章书（≤ 16,000 字/章）目录行与统计文案不变。
- **正/倒序。** `tap-id toc_sort_toggle` → 文案变「正序」，列表首项变 `toc_item_2`（第三章 夜晚）→ 再点恢复。
- **大书目录自动定位（T16；T18/T25 复核）。** 导入 `large-10mb.txt`（372 章）→ 打开 → `reader_menu` → 拖动或点击 `toolbar_slider` 到中段（T25 起滑块按全书字符百分比定位，如 `48.7%`，第 183 章）→ `toolbar_toc`：UI 树里只可见当前章附近条目（如 `toc_item_182..`），`toc_item_0` 不在树中，当前章位于列表首位。（T18 `run-013/35-toc-large-autoscroll.xml` 时仍显示 `9311/15516 · 60.0%`。）
- **跳转章节。** `tap-id toc_item_1`。期望：`typography_panel`/`toc_panel` 都消失；`reader_page_indicator` = `1/2 · 79.2%`（T25 前为 `4/6`），`reader_heading` = `第二章&#10;午后`。
- **进度落盘。** 翻到第 1 章第 2 页：`adb shell run-as top.wlv587.suye cat shared_prefs/reader_progress.xml` → `<string name="<bookId>">0:<偏移></string>` 形式（章节:偏移；偏移随版式变，不必匹配具体数值）。
- **进度恢复。** `am force-stop top.wlv587.suye` → `suye-verify.sh launch` → `tap-text sample`。期望：`reader_page_indicator` = `2/3 · 51.4%`（T25 前为 `2/6`），`reader_page` 文本与退出前逐字一致；返回书架再进书同样保留。
- **无进度从头开始。** 删除 `shared_prefs/reader_progress.xml` 后必须 `am force-stop` → `launch`（同进程 SharedPreferences 有实例缓存，只删文件不生效）→ 进书应为 `1/3 · 21.8%`（T25 前为 `1/6`）。
- **Proof。** T25 视窗懒分页：`verification/evidence/reader/run-017/`（`02-toolbar.png/xml`、`03-toc.png/xml`、`xml/after-tocjump.xml`、`xml/after-slider.xml`、`xml/sample-after-restart.xml`、`xml/large-seek2.xml`、`xml/large-reopen.xml`、`results.txt`）。T18 覆层对齐：`verification/evidence/reader/run-013/`（`18-toc-eye.png/xml`、`19-toc-search-empty.png/xml`、`20-toc-reverse.png/xml`、`21-reading-ch2.png/xml`、`23-toc-bookmarks.png/xml`、`26-toc-search-focus.png/xml`、`29-toc-night.png`、`31-toc-day.png`、`35-toc-large-autoscroll.png/xml`、`36-toc-large-search-372.png/xml`、`results.txt`）。T11 后的回归：`verification/evidence/reader/run-009/results.txt`；T11 回归 `verification/evidence/reader/run-008/`；T3 原始证据在 `verification/evidence/toc-progress/run-001/`。

## Gotchas

- `suye-verify.sh wait-ui <text>` 只匹配 UI 树的 `text="..."`，不匹配 resource-id（`reader_page_indicator` 的文本在 T25 起是 `1/3 · 21.8%` 这种「章内页码 · 全书百分比」格式，之前是 `1/6`）。
- `reader_progress` 的 key 是 bookId（UUID，如 `a3f383e4-…`）；删除 prefs 文件后同一进程内缓存仍在，必须 `am force-stop` 再启动。
- 目录跳转目标是构建以该章为中心的 `windowCenter ± 1` 窗口并落到该章首页（`resolvePageIndex(pages, ReadingProgress(i, 0))`）；跨章页码由排版决定，改字号后章内总页数与页码会变，进度按字符偏移迁移。
- 进度滑块（T25）：`toolbar_slider` 按全书总字符前缀和 `chapterOffsets` 与 `locateProgress(chapterOffsets, fraction)` 直接定位章节与偏移；在模拟器上用 `input swipe` 从滑块最左端起手时有时不触发拖动，验证点击轨道或中段拖动（`run-017/xml/after-slider.xml`、`large-seek2.xml`）。
- T18（2026-12-31）目录面板重做为约 89% 屏高的同底色 `Column`（非 `Surface`，无阴影/无描边，底色 `paperColor`），`toc_panel` bounds `[0,264][1080,2400]`（状态栏显示）；顶部 `typo_scrim` 为透明空白区（`[0,0][1080,264]`，无遮罩色），点它或按返回键关闭（搜索框聚焦时第一次返回键先收 IME）。`toc_item_<originalIndex>` 保留原始章索引，倒序/搜索不改变 key；`toc_search_input` 为 `BasicTextField`（测试时注意 `input text` 仅 ASCII）；底部常驻主栏 `toolbar_toc`/`toolbar_night_toggle`/`toolbar_settings` 与设置/工具栏共用。
- T31（2027-01-02）：目录条目由 `buildTocEntries(titles, segments)` 生成——每章一条章头行（`target = ReadingProgress(chapter, 0)`），章被切段时再加每段一条「第 N 段」（`target` 为该段 `startOffset`）；当前项高亮按 `segmentIndex` 判定，章头行只在未切段的章里算当前。统计文案三种形态：无搜索未切段 `共 N 章` / 无搜索有切段 `共 N 章 · M 段` / 搜索有切段 `匹配 X / total 项`（否则 `匹配 X / N 章`）。`toc_item_<i>` / `toc_segment_<i>` 的 key 用 `toc_<chapter>_<segment>_<isSegmentRow>` 保证唯一。
