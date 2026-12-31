# 书架与导入

书架是应用入口页：纸墨风顶栏（大标题「素页」+ 副标题「书架 · N 本」+ 右上角墨色「导入」按钮）；有书时是 3 列封面网格——每本书一张排版封面（纸色按书名稳定散列、宋体书名居中、细线内框、右下角朱砂「素」印），封面下显示书名与「TXT/EPUB · 读到第 N 章 / 未读」；空书架显示线描书页图标和空态文案。点击封面或书名打开阅读页。

## Sub-features

- `shelf-empty` 空书架显示空态文案「书架空空如也」和提示「导入一本 TXT 或 EPUB 开始阅读」，上方有线描书页图标，副标题为「书架」。
- `shelf-import-entry` 点右上角墨色「导入」按钮（resource-id `import_fab`）打开系统文件选择器。
- `shelf-import` 导入本地 TXT / EPUB 文件：解析成功后出现在书架（TXT 已实现 T1；EPUB 已实现 T7）。按文件名扩展名分派：`.epub` 走 EPUB 解析（书名取 OPF 元数据 `dc:title`，为空才退回文件名），其余走 TXT（书名 = 文件名去扩展名）。
- `shelf-import-reject` 解析失败时 Toast 报错且不入库：固定版式 EPUB → 「导入失败：不支持固定版式 EPUB」；损坏/非法 EPUB → 「导入失败：EPUB 文件无效或已损坏」；空文件 → 「导入失败：文件为空」。
- `shelf-list` 书架以 3 列封面网格列出已导入的书（`book_list`），每项 `book_item_<uuid>` 含封面、书名、格式与进度文案（`TXT · 未读` / `EPUB · 读到第 N 章`）。
- `shelf-progress` 阅读后返回书架，该项进度文案更新为「读到第 N 章」（N 为 1 起的章节序号，取自 `reader_progress`）。
- `shelf-open` 点击书架上的封面或书名进入阅读页。
- `shelf-logo`（T12）顶栏左侧 40dp 品牌 Logo（`resource-id="shelf_logo"`，`drawable/logo_suye.png`，透明底）；桌面图标为同一 Logo 的自适应图标（`mipmap-anydpi-v26/ic_launcher.xml`，底色 `ic_launcher_background` 米白 `#F4F0E3`）。

## How to get to it (user POV)

- 冷启动应用，直接进入书架页（大标题「素页」，副标题「书架」或「书架 · N 本」）。
- 点右上角「导入」按钮 → 系统文件选择器（DocumentsUI）→ 选 TXT / EPUB 文件。
- 点封面或书名 → 进入阅读页；阅读页左上角「‹ 书名」返回书架。

## Driving it with adb

Preconditions:

- 模拟器在线，`suye-verify.sh doctor` 输出 `doctor: PASS`。
- 应用数据干净（空书架）：`adb -s emulator-5554 shell pm clear top.wlv587.suye`。
- 样例书已推到设备：`MSYS_NO_PATHCONV=1 adb -s emulator-5554 push verification/fixtures/sample.txt /sdcard/Download/sample.txt`。

- **空态。** 冷启动进入书架。运行 `suye-verify.sh launch`。UI 树出现 `text="素页"`、`text="书架"`、`text="书架空空如也"`、`text="导入一本 TXT 或 EPUB 开始阅读"`，且 `resource-id="import_fab"`（文本「导入」）与 `resource-id="shelf_logo"` 存在。
- **导入 TXT。** 运行 `suye-verify.sh tap-id import_fab` 打开系统文件选择器（package `com.google.android.documentsui`）；然后 `suye-verify.sh tap-desc "Show roots"` → `suye-verify.sh tap-text Downloads` → `suye-verify.sh tap-text sample.txt`。回到素页后：`suye-verify.sh toast-text` 输出 `text=已导入：sample`；书架出现 `resource-id="book_list"`、`resource-id="book_item_<uuid>"`、`text="书架 · 1 本"`、`text="sample"`、`text="TXT · 未读"`，空态文案消失。
- **打开书。** `suye-verify.sh tap-text sample`（封面上的书名与封面下的书名都匹配，取到哪个都在同一张可点卡片里）。期望：进入阅读页（`resource-id="reader_content"`，出现第一章正文）。
- **进度文案。** 阅读页翻一页或从目录跳到第二章后 `tap-id reader_back` 返回书架：`suye-verify.sh dump-ui` 出现 `text="TXT · 读到第 1 章"` 或 `text="TXT · 读到第 2 章"`。
- **持久化。** `adb -s emulator-5554 shell am force-stop top.wlv587.suye` → `suye-verify.sh launch` → 书架仍有 `sample` 与进度文案。
- **导入 EPUB（T7）。** 前提：样例已推送到设备：`MSYS_NO_PATHCONV=1 adb -s emulator-5554 push verification/fixtures/sample.epub /sdcard/Download/sample.epub` 和 `... fixed-layout.epub /sdcard/Download/fixed-layout.epub`；必要时发媒体扫描广播 `adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Download/sample.epub`（DocumentsUI 的 Downloads 视图只列已索引文件，刚 push 的文件可能不出现）。然后 `tap-id import_fab` → `tap-desc "Show roots"` → `tap-text Downloads` → `tap-text sample.epub`。回到素页后 0.3 秒内 `toast-text` 输出 `text=已导入：素页样例`（脚本按空格截断，真实 Toast 为「已导入：素页样例 EPUB」，见 Gotchas）；书架出现 `text="素页样例 EPUB"` 与 `resource-id="book_item_<uuid>"`（书名来自 OPF `dc:title`，不是文件名）。
- **拒绝固定版式 EPUB（T7）。** 同路径选 `fixed-layout.epub` → `toast-text` 输出 `text=导入失败：不支持固定版式 EPUB`；书架不变（仍只有之前的书），空书架时仍是「书架空空如也」。
- **Proof（T12 Logo）。** `verification/evidence/bookshelf-import/run-005/`：`01-empty-shelf.png/.xml`（空态，含 `shelf_logo`）、`02-shelf.png/.xml`（导入 sample + 素页样例 EPUB 后）、`03-launcher-drawer.png`（应用抽屉里的「素页」桌面图标）、`import-toast-*.txt`，以及标准证据（`screenshot.png`、`ui.xml`、`logcat.txt`、`metrics.txt`；release v0.1.3）。截图证据是 debug 构建（`02-shelf.png`），桌面图标与 `screenshot.png` 是 release。
- **Proof（T10 书架改版）。** `verification/evidence/bookshelf-import/run-004/`：`01-empty-shelf.png/.xml`（空态）、`02-shelf.png/.xml`（导入 3 本后的封面网格）、`03-shelf-progress.png/.xml` + `03-reader-chapter2-indicator.txt`（跳第二章返回后显示「读到第 2 章」）、`import-toast-*.txt`，以及标准证据（`screenshot.png`、`ui.xml`、`logcat.txt`、`metrics.txt`）。旧证据：`run-003` 为 T7 EPUB 导入，`run-002` 为 T1 TXT 导入，`run-001` 为骨架阶段空态。

## Gotchas

- `run-001` 是 2026-12-30 骨架阶段的证据（Material 默认书架 + 占位 Toast）；`run-004`（T10）起书架为纸墨风封面网格，旧 run 的截图与句柄位置不再代表当前 UI（文本与 resource-id 契约未变）。
- 书架进度文案在进入书架组合时读取 `reader_progress`：从阅读页返回会重新组合书架，所以进度是最新的；`pm clear` 后全部回到「未读」。
- Toast 不出现在 `uiautomator dump` 里；用 `suye-verify.sh toast-text`（`dumpsys notification` 的 Toast Queue）确认，且要在点击后约 2 秒内执行。
- `toast-text` 的抓取正则是 `text=[^ ]+`，遇到空格截断：EPUB 书名的 Toast「已导入：素页样例 EPUB」只会输出 `text=已导入：素页样例`，不是导入失败。
- 文件选择器是系统 DocumentsUI（package `com.google.android.documentsui`），不是素页界面；Recent 视图可能不显示刚 push 的文件，需走 `Show roots` → `Downloads`。
- `adb push` 到设备路径在 Git Bash 下必须 `MSYS_NO_PATHCONV=1`，否则 `/sdcard/...` 被转成 Windows 路径。
- `testTag` 只有在根节点设置 `testTagsAsResourceId = true` 时才暴露成 `resource-id`（当前已设置）。
- `pm clear` 会删除书库（filesDir/library）；清空后要重新 `suye-verify.sh launch`。
- EPUB 素材由 `py scripts/make-epub-fixtures.py` 生成（可重复执行）：`verification/fixtures/sample.epub`（两章、内联样式、ruby、480×270 PNG 插图）与 `verification/fixtures/fixed-layout.epub`（`rendition:layout` = `pre-paginated`，用于验证拒绝）。
- DocumentsUI 的 Downloads 视图只显示媒体库已索引的文件；刚 push 的 `.epub` 可能不出现，发媒体扫描广播或等待片刻再打开选择器。选择器里条目用 `content-desc="Preview the file <名字>"` 定位，点 `tap-text <名字>` 选中。
- `toast-text` 必须在点击后约 2 秒内执行；脚本里是 `tap-text <文件> >/dev/null` 后 `sleep 0.3` 再抓。
- 封面书名自适应字号：最长的一个词放不进内框宽度就按比例缩小（下限 11sp），所以 `large-10mb` 这类英文书名不会被从单词中间断开（`coverTitleSize`）。
- 品牌资源由 `py scripts/make-logo.py` 从 `docs/branding/logo-source.png`（1024×1024 原图）生成：`drawable/logo_suye.png`（256px 透明底）、各密度 `mipmap-*/ic_launcher.png` + `ic_launcher_foreground.png`、`mipmap-anydpi-v26/ic_launcher.xml`、`values/colors.xml`。改 Logo 只改原图后重跑脚本，不要手改生成物。
- `shelf_logo` 是 Compose `Image`（`contentDescription = null`，纯装饰），UI 树里节点 `text` 为空，用 `resource-id="shelf_logo"` 判断存在。
- 模拟器应用抽屉里「素页」图标位于最后一屏底部（需先 `KEYCODE_HOME` 再上滑）；`03-launcher-drawer.png` 为证据。
