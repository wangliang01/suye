# 书签

在阅读页添加/删除书签，并在书签列表里跳回书签位置；书签本地持久化，重启保留。

## Sub-features

- `bookmark-add` 当前页添加书签（书签面板里的 `bookmark_toggle`，已是书签时变「取消当前页」；T15 起工具栏顶部的 `toolbar_bookmark_toggle` 可直接切换当前页书签，朱砂实心表示已加）。
- `bookmark-list` 书签面板列出全部书签（章节标题 + 当前分页下的页码）。
- `bookmark-jump` 点书签条目跳到对应页并关闭面板。
- `bookmark-remove` 每条书签右侧「删除」，或对当前页点「取消当前页」。

## How to get to it (user POV)

- 阅读页点中间 1/3 → 工具栏 → 点书签列表图标（`toolbar_bookmarks`）→ 书签面板（或经 设置 → 书签 `bookmark_button`）。
- 面板右上「添加当前页 / 取消当前页」；条目点击跳转，行尾「删除」。

## Driving it with adb

Preconditions:

- 已导入样例书（`verification/fixtures/sample.txt`，T13 默认版式 6 页，T11 为 5 页）并进入阅读页。

Stable handles: `toolbar_bookmark_toggle`（工具栏顶部当前页书签切换，T15）、`toolbar_bookmarks`（工具栏顶部书签列表图标，T15）、`bookmark_button`（排版面板里的书签按钮）、`bookmark_panel`、`bookmark_toggle`（子文本「添加当前页」/「取消当前页」）、`bookmark_close`、`bookmark_item_<i>`（子文本为章节标题与「第 N 页」）、`bookmark_delete_<i>`。

- **打开书签面板。** `tap-id reader_menu` → `tap-id toolbar_bookmarks`（或 设置 → `bookmark_button`）。空态：文本「还没有书签」，`bookmark_toggle` 子文本「添加当前页」。
- **添加当前页。** 1/6 页 `tap-id bookmark_toggle`。期望：`bookmark_item_0` 出现，子文本「第一章 清晨」「第 1 页」；toggle 变「取消当前页」；`run-as cat shared_prefs/reader_bookmarks.xml` 为 `<string name="<bookId>">0:0</string>`。
- **再添一条。** `tap-id bookmark_close` → `tap-id reader_next` ×3（4/6，第二章首页）→ 重开面板 → `tap-id bookmark_toggle`。期望两项「第一章 清晨 · 第 1 页」「第二章 午后 · 第 4 页」，prefs `0:0;1:0`（按章节/偏移排序）。
- **跳转。** `tap-id bookmark_item_0`。期望：面板关闭，`reader_page_indicator` = `1/6`。
- **删除。** 重开面板 → `tap-id bookmark_delete_1`。期望：只剩「第 1 页」一项，prefs `0:0`。
- **重启保留。** `am force-stop top.wlv587.suye` → `launch` → `tap-text sample` → 重开面板：条目仍在（T3 证据 09-after-restart.png 与 04-bookmark-added-1.png 字节一致）。
- **取消当前页。** 在书签页对 `bookmark_toggle` 点一次：条目消失、回到「还没有书签」、toggle 变回「添加当前页」，prefs 值为空串。
- **Proof。** T13 6 页版式 release 抽查：`verification/evidence/reader/run-009/results.txt` + `09-toc-bookmark-release.xml`；T11 后的回归：`verification/evidence/reader/run-008/`（`14-bookmark-1.xml`、`15-bookmark-2.xml`、`16-bookmark-jump.xml`、`17-bookmark-deleted.xml`）。T6 原始证据在 `verification/evidence/bookmarks/run-001/`（01–10 + 标准 `screenshot.png`/`ui.xml`/`logcat.txt`/`metrics.txt`，旧版面 8 页、第二条书签偏移 273）。

## Gotchas

- `PanelButton` 是 Box+Text：节点自身 `text` 为空，按钮文案在子 TextView 上；判断文案用 grep `text="添加当前页"` 等。
- 书签存 `章节:章节正文字符偏移`（`reader/Bookmarks.kt`，prefs `reader_bookmarks`，key=bookId）；跳转与「当前页是否已加书签」都经 `resolvePageIndex` 映射，重新分页后仍落在最近页。
- 删除 prefs 文件后同一进程有实例缓存，需 `am force-stop` 才生效（同进度）。
- 样例书 T13 默认版式 6 页：第一章占 1–3 页，第二章占 4–5 页，第三章占 6 页；T11 为 5 页；T3–T10 旧版面 8 页（第一章 1–4 页）。
