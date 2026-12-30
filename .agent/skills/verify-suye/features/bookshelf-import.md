# 书架与导入

书架是应用入口页：显示书架上的书；空书架显示空态；通过右下角「导入」按钮把本地 TXT/EPUB 加入书架；点击书打开阅读页。

## Sub-features

- `shelf-empty` 空书架显示空态文案「书架空空如也」和提示「导入一本 TXT 或 EPUB 开始阅读」。
- `shelf-import-entry` 点右下角「导入」浮动按钮（resource-id `import_fab`）打开系统文件选择器。
- `shelf-import` 导入本地 TXT / EPUB 文件：解析成功后出现在书架（TXT 已实现 T1；EPUB 已实现 T7）。按文件名扩展名分派：`.epub` 走 EPUB 解析（书名取 OPF 元数据 `dc:title`，为空才退回文件名），其余走 TXT（书名 = 文件名去扩展名）。
- `shelf-import-reject` 解析失败时 Toast 报错且不入库：固定版式 EPUB → 「导入失败：不支持固定版式 EPUB」；损坏/非法 EPUB → 「导入失败：EPUB 文件无效或已损坏」；空文件 → 「导入失败：文件为空」。
- `shelf-list` 书架列出已导入的书。
- `shelf-open` 点击书架上的书进入阅读页。

## How to get to it (user POV)

- 冷启动应用，直接进入书架页（标题「素页」）。
- 点右下角「导入」按钮 → 系统文件选择器（DocumentsUI）→ 选 TXT 文件。
- 点书架上的书名 → 进入阅读页。

## Driving it with adb

Preconditions:

- 模拟器在线，`suye-verify.sh doctor` 输出 `doctor: PASS`。
- 应用数据干净（空书架）：`adb -s emulator-5554 shell pm clear top.wlv587.suye`。
- 样例书已推到设备：`MSYS_NO_PATHCONV=1 adb -s emulator-5554 push verification/fixtures/sample.txt /sdcard/Download/sample.txt`。

- **空态。** 冷启动进入书架。运行 `suye-verify.sh launch`。UI 树出现 `text="素页"`、`text="书架空空如也"`、`text="导入一本 TXT 或 EPUB 开始阅读"`，且 `resource-id="import_fab"` 存在。
- **导入 TXT。** 运行 `suye-verify.sh tap-id import_fab` 打开系统文件选择器（package `com.google.android.documentsui`）；然后 `suye-verify.sh tap-desc "Show roots"` → `suye-verify.sh tap-text Downloads` → `suye-verify.sh tap-text sample.txt`。回到素页后：`suye-verify.sh toast-text` 输出 `text=已导入：sample`；书架出现 `text="sample"` 与 `resource-id="book_list"`，空态文案消失。
- **打开书。** `suye-verify.sh tap-text sample`。期望：进入阅读页（`resource-id="reader_content"`，出现第一章正文）。
- **持久化。** `adb -s emulator-5554 shell am force-stop top.wlv587.suye` → `suye-verify.sh launch` → 书架仍有 `sample`。
- **导入 EPUB（T7）。** 前提：样例已推送到设备：`MSYS_NO_PATHCONV=1 adb -s emulator-5554 push verification/fixtures/sample.epub /sdcard/Download/sample.epub` 和 `... fixed-layout.epub /sdcard/Download/fixed-layout.epub`；必要时发媒体扫描广播 `adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Download/sample.epub`（DocumentsUI 的 Downloads 视图只列已索引文件，刚 push 的文件可能不出现）。然后 `tap-id import_fab` → `tap-desc "Show roots"` → `tap-text Downloads` → `tap-text sample.epub`。回到素页后 0.3 秒内 `toast-text` 应输出 `text=已导入：素页样例 EPUB`；书架出现 `text="素页样例 EPUB"` 与 `resource-id="book_item_<uuid>"`（书名来自 OPF `dc:title`，不是文件名）。
- **拒绝固定版式 EPUB（T7）。** 同路径选 `fixed-layout.epub` → `toast-text` 输出 `text=导入失败：不支持固定版式 EPUB`；书架不变（仍只有之前的书），空书架时仍是「书架空空如也」。
- **Proof（T7）。** `verification/evidence/bookshelf-import/run-003/`：`03-picker-epub.xml`（选择器里出现两个 epub）、`04-after-fixed-import.xml`（仍空书架）、`05-fixed-rejected.xml`、`06-sample-epub-imported.xml`、`06-shelf-with-epub.png`、`01/02` 过程树，以及标准证据。TXT 导入证据见 `run-002`；骨架阶段空态证据见 `run-001`。

## Gotchas

- `run-001` 是 2026-12-30 骨架阶段的证据（空态 + 导入按钮占位 Toast）；同日 T1 已实现 TXT 导入/书架/打开，`run-002` 为 T1 证据。EPUB 导入（T7）未实现。
- Toast 不出现在 `uiautomator dump` 里；用 `suye-verify.sh toast-text`（`dumpsys notification` 的 Toast Queue）确认，且要在点击后约 2 秒内执行。
- 文件选择器是系统 DocumentsUI（package `com.google.android.documentsui`），不是素页界面；Recent 视图可能不显示刚 push 的文件，需走 `Show roots` → `Downloads`。
- `adb push` 到设备路径在 Git Bash 下必须 `MSYS_NO_PATHCONV=1`，否则 `/sdcard/...` 被转成 Windows 路径。
- `testTag` 只有在根节点设置 `testTagsAsResourceId = true` 时才暴露成 `resource-id`（当前已设置）。
- `pm clear` 会删除书库（filesDir/library）；清空后要重新 `suye-verify.sh launch`。
- EPUB 素材由 `py scripts/make-epub-fixtures.py` 生成（可重复执行）：`verification/fixtures/sample.epub`（两章、内联样式、ruby、480×270 PNG 插图）与 `verification/fixtures/fixed-layout.epub`（`rendition:layout` = `pre-paginated`，用于验证拒绝）。
- DocumentsUI 的 Downloads 视图只显示媒体库已索引的文件；刚 push 的 `.epub` 可能不出现，发媒体扫描广播或等待片刻再打开选择器。选择器里条目用 `content-desc="Preview the file <名字>"` 定位，点 `tap-text <名字>` 选中。
- `toast-text` 必须在点击后约 2 秒内执行；脚本里是 `tap-text <文件> >/dev/null` 后 `sleep 0.3` 再抓。
