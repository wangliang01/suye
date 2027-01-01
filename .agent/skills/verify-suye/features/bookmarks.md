# 书签

在阅读页添加/删除书签，并在书签列表里跳回书签位置；书签本地持久化，重启保留。

## Sub-features

- `bookmark-add` 当前页添加书签（T18 起在目录面板的「书签」Tab 里点 `bookmark_toggle`，已是书签时变「取消当前页」；T15 起工具栏顶部的 `toolbar_bookmark_toggle` 可直接切换当前页书签，朱砂实心表示已加）。
- `bookmark-list` 书签 Tab 列出全部书签（章节标题 + 进度百分比，T25 起为 `进度 xx.x%`，T25 前为当前分页下的「第 N 页」；`toc_tab_bookmarks` 显示 `书签 N`）。
- `bookmark-jump` 点书签条目跳到对应页并关闭目录面板。
- `bookmark-remove` 每条书签右侧「删除」`bookmark_delete_<i>`，或对当前页点「取消当前页」。

## How to get to it (user POV)

- 阅读页点中间 1/3 → 工具栏 → 点书签列表图标（`toolbar_bookmarks`）→ 目录面板自动切到「书签」Tab（T18 起整合进 `toc_panel`，不再有独立 `bookmark_panel`）。
- 书签 Tab 右上「添加当前页 / 取消当前页」；条目点击跳转，行尾「删除」。

## Driving it with adb

Preconditions:

- 已导入样例书（`verification/fixtures/sample.txt`，T13 默认版式 6 页，T11 为 5 页）并进入阅读页。

Stable handles: `toolbar_bookmark_toggle`（顶栏当前页书签切换）、`toolbar_bookmarks`（顶栏书签列表图标，T18 打开 `toc_panel` 书签 Tab）、`toc_tab_chapters`/`toc_tab_bookmarks`、`toc_search_input`、`toc_sort_toggle`、`toc_panel`、`bookmark_toggle`（子文本「添加当前页」/「取消当前页」）、`bookmark_item_<i>`（子文本为章节标题与「进度 xx.x%」；T25 前为「第 N 页」）、`bookmark_delete_<i>`。（T18 移除 `bookmark_button`/`bookmark_panel`/`bookmark_close`；关闭书签 Tab 用 `typo_scrim` 空白区或返回键。）

- **打开书签 Tab。** `tap-id reader_menu` → `tap-id toolbar_bookmarks`（或 `toolbar_toc` 后点 `toc_tab_bookmarks`）。空态：文本「还没有书签」，`bookmark_toggle` 子文本「添加当前页」。
- **添加当前页。** 1/3 · 21.8% 页 `tap-id bookmark_toggle`。期望：`bookmark_item_0` 出现，子文本「第一章 清晨」「进度 21.8%」（注意：第 1 章第 1 页结束偏移为 `207`，`bookmark_toggle` 写入当前页 `startOffset=0` 或若该页为第 2 页则写入对应偏移，具体百分比 = `(chapterStart + mark.offset) * 100 / totalChars`）；toggle 变「取消当前页」；`run-as cat shared_prefs/reader_bookmarks.xml` 为 `<string name="<bookId>">0:0</string>`。
- **再添一条。** `tap-id toc_tab_chapters` → `tap-id toc_item_1`（或 `typo_scrim` 关闭后 `tap-id reader_next` ×3 → `1/2 · 79.2%` 第二章首页）→ 重开书签 Tab → `tap-id bookmark_toggle`。期望两项按章节/偏移排序。
- **跳转。** `tap-id bookmark_item_0`。期望：面板关闭，回到对应章节与偏移页（T25 通过 `jumpTo(ReadingProgress(mark.chapterIndex, mark.offset))` 切换窗口并定位）。
- **删除。** 重开书签 Tab → `tap-id bookmark_delete_1`。期望：条目减少，prefs 同步更新。
- **重启保留。** `am force-stop top.wlv587.suye` → `launch` → `tap-text sample` → 重开书签 Tab：条目仍在。
- **取消当前页。** 在书签 Tab 对 `bookmark_toggle` 点一次：条目消失、回到「还没有书签」、toggle 变回「添加当前页」，prefs 值为空串。
- **Proof。** T25：`verification/evidence/reader/run-017/`（`04-sample-bookmark-tab.png/xml`、`xml/after-bookmark-jump.xml`、`results.txt`）。T18 整合后回归：`verification/evidence/reader/run-013/`（`22-toolbar-bookmarked.xml`、`23-toc-bookmarks.png/xml`、`24-after-bookmark-jump.xml`、`25-after-bookmark-delete.xml`、`results.txt`）。T13 6 页版式 release 抽查：`verification/evidence/reader/run-009/results.txt` + `09-toc-bookmark-release.xml`；T11 回归 `verification/evidence/reader/run-008/`；T6 原始证据在 `verification/evidence/bookmarks/run-001/`。

## Gotchas

- T25（2027-01-01）视窗懒分页下不再持有全书页表，所以书签条目由「第 N 页」改为「进度 xx.x%」（全书字符位置），「当前页是否已加书签」改为 `bookmarkHitsPage(mark, page)` 按同章内不大于 `mark.offset` 的最大 `startOffset` 页精确匹配，点书签跳转先切窗口到 `mark.chapterIndex` 再按偏移定位。

- T18（2026-12-31）起书签并入 `TocPanel` 的第 2 个 Tab（`activeTab == 1`），`BookmarkPanel` 已删除；`toolbar_bookmarks` 设置 `tocTab = 1` 后打开 `panel = TOC`；`toolbar_bookmark_toggle` 只切换当前页书签（不改面板）。`bookmark_toggle`/`bookmark_item_<i>`/`bookmark_delete_<i>` 句柄保持不变。
- `PanelButton` 是 Box+Text：节点自身 `text` 为空，按钮文案在子 TextView 上；判断文案用 grep `text="添加当前页"` 等。
- 书签存 `章节:章节正文字符偏移`（`reader/Bookmarks.kt`，prefs `reader_bookmarks`，key=bookId）；跳转与「当前页是否已加书签」都经 `resolvePageIndex` 映射，重新分页后仍落在最近页。
- 删除 prefs 文件后同一进程有实例缓存，需 `am force-stop` 才生效（同进度）。
- 样例书 T13 默认版式 6 页：第一章占 1–3 页，第二章占 4–5 页，第三章占 6 页；T11 为 5 页；T3–T10 旧版面 8 页（第一章 1–4 页）。
