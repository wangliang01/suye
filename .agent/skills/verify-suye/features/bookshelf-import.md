# 书架与导入

书架是应用入口页：纸墨风顶栏（大标题「素页」+ 副标题「书架 · N 本」+ 右上角墨色「导入」按钮）；有书时是 3 列封面网格——每本书一张宣纸竹影封面（内置底图 `res/drawable-nodpi/cover_default.webp` 864×1152：宣纸底、右上/左下墨竹、双线框、右下角朱砂「素」印，上面叠宋体书名居中、按最长单词自适应字号），封面下是书名（最多 2 行省略）与进度：有章节结构的书显示「{当前章}章/{总章数}章」，无章节结构（单章 / 未切章）的书显示「已读 X%」；空书架显示线描书页图标和空态文案。点击封面、书名或进度文案打开/继续阅读。

## Sub-features

- `shelf-empty` 空书架显示空态文案「书架空空如也」和提示「导入一本 TXT 或 EPUB 开始阅读」，上方有线描书页图标，副标题为「书架」。
- `shelf-import-entry` 点右上角墨色「导入」按钮（resource-id `import_fab`）打开系统文件选择器。
- `shelf-import` 导入本地 TXT / EPUB 文件：解析成功后出现在书架（TXT 已实现 T1；EPUB 已实现 T7）。按文件名扩展名分派：`.epub` 走 EPUB 解析（书名取 OPF 元数据 `dc:title`，为空才退回文件名），其余走 TXT（书名 = 文件名去扩展名）。导入时把解析出的章节总数写入 `meta.json` 的 `chapterCount`。T26 起导入是流式落盘（`copyTo` 到 `filesDir/library/<id>/source.bin`，不整包读进 Java 堆），EPUB 解析/读图都按 `source.bin` 路径直读——373MB 的《降魔修心：彩绘西游记》可正常导入（见 `reader.md` T26）。
- `shelf-import-reject` 解析失败时 Toast 报错且不入库：固定版式 EPUB → 「导入失败：不支持固定版式 EPUB」；损坏/非法 EPUB → 「导入失败：EPUB 文件无效或已损坏」；空文件 → 「导入失败：文件为空」。
- `shelf-list` 3 列封面网格（`GridCells.Fixed(3)`，列距 12dp / 行距 20dp / 左右边距 20dp，封面圆角 4dp）：`book_list` 下每项 `book_item_<uuid>` 含封面、书名（≤ 2 行省略）与进度 `N章/M章` 或 `已读 X%`；**不再显示 TXT/EPUB 格式标签**（T20）。整卡可点，底部进度文案即继续阅读入口。
- `shelf-progress` 分流规则见 `library/ShelfProgress.kt` 的 `shelfProgressLabel(chapterCount, totalChars, progress)`（T20d）：
  - **有章节结构（章节数 > 1）**：`{当前章}章/{总章数}章`（当前章 = `reader_progress.chapterIndex + 1`，未读 `0章/M章`，越界夹紧 0..M）。总章数来自 `meta.json` 的 `chapterCount`：导入时写入；旧书为 0，由书架展示时的后台解析（或阅读页 `LaunchedEffect`）经 `LibraryStore.updateChapterCount` 回填。
  - **无章节结构（章节数 <= 1，含单章整本 / 未切章）**：`已读 X%`，X = `progress.offset * 100 / totalChars` 向下取整夹紧 0..100；无进度或 totalChars <= 0 兜底 `已读 0%`。`totalChars` 是首章正文段落文本长度之和（`Chapter.charCount()` / `EpubChapter.charCount()`，与分页 `startOffset` 同口径），由 `LibraryStore.readBookStats` 只读解析 source.bin 得到，**不落盘**；`SuyeApp` 只给「旧书 chapterCount=0」与「单章且有进度」两类书后台解析一次并缓存在内存（App 层）。
- `shelf-open` 点击书架上的封面、书名或进度文案进入阅读页。
- `shelf-logo`（T12）顶栏左侧 40dp 品牌 Logo（`resource-id="shelf_logo"`，`drawable/logo_suye.png`，透明底）；桌面图标为同一 Logo 的自适应图标（`mipmap-anydpi-v26/ic_launcher.xml`，底色 `ic_launcher_background` 米白 `#F4F0E3`）。

## How to get to it (user POV)

- 冷启动应用，直接进入书架页（大标题「素页」，副标题「书架」或「书架 · N 本」）。
- 点右上角「导入」按钮 → 系统文件选择器（DocumentsUI）→ 选 TXT / EPUB 文件。
- 点封面 / 书名 / 进度文案 → 进入阅读页；阅读页左上角「‹ 书名」返回书架。

## Driving it with adb

Preconditions:

- 模拟器在线，`suye-verify.sh doctor` 输出 `doctor: PASS`。
- 应用数据干净（空书架）：`adb -s emulator-5554 shell pm clear top.wlv587.suye`。
- 样例书已推到设备：`MSYS_NO_PATHCONV=1 adb -s emulator-5554 push verification/fixtures/sample.txt /sdcard/Download/sample.txt`。

- **空态。** 冷启动进入书架。运行 `suye-verify.sh launch`。UI 树出现 `text="素页"`、`text="书架"`、`text="书架空空如也"`、`text="导入一本 TXT 或 EPUB 开始阅读"`，且 `resource-id="import_fab"`（文本「导入」）与 `resource-id="shelf_logo"` 存在。
- **导入 TXT。** 运行 `suye-verify.sh tap-id import_fab` 打开系统文件选择器（package `com.google.android.documentsui`）；然后 `suye-verify.sh tap-desc "Show roots"` → `suye-verify.sh tap-text Downloads` → `suye-verify.sh tap-text sample.txt`。回到素页后：`suye-verify.sh toast-text` 输出 `text=已导入：sample`；书架出现 `resource-id="book_list"`、`resource-id="book_item_<uuid>"`、`text="书架 · 1 本"`、`text="sample"`、`text="0章/3章"`（sample 共 3 章），空态文案消失。
- **打开书。** `suye-verify.sh tap-text sample`（封面上的书名与封面下的书名都匹配，取到哪个都在同一张可点卡片里）。期望：进入阅读页（`resource-id="reader_content"`，出现第一章正文）。
- **进度文案。** 阅读页翻到第二章后 `tap-id reader_back` 返回书架：`suye-verify.sh dump-ui` 出现 `text="2章/3章"`（仍在第一章内则为 `text="1章/3章"`）。
- **3 列对齐与格式核对（T20 / T20d）。** `suye-verify.sh dump-ui > build/ui.xml` 后取全部 `book_item_*` 的 `bounds`：三列 x1 固定为 53 / 389 / 724，列间距 32px（12dp×2.625）、左右留白 53/53 对称、列宽 303–304px；进度节点 text 全部匹配 `^(\d+章/\d+章|已读 \d+%)$`；全树无独立 `TXT` / `EPUB` 节点。长书名条目：封面下书名 2 行省略（`xml` 里 text 仍是全名，省略是绘制行为，以截图为准）。
- **无章节结构书显示百分比（T20d）。** 用 `verification/fixtures/single-chapter.txt`（7 段 1079 字、无章节标记 → 解析兜底 1 章「正文」、4 页）：未读书架显示 `已读 0%`；打开即返回（`reader_progress` = `0:0`）仍 `已读 0%`；翻 2 页（3/4 页，`0:596`）返回书架显示 `已读 55%`（596*100/1079=55）；force-stop 重启仍是 `已读 55%`（totalChars 后台重新解析、不落盘）。`run-as` 查看 `shared_prefs/reader_progress.xml` 核对 offset，与 fixture 段落总字数换算。
- **持久化。** `adb -s emulator-5554 shell am force-stop top.wlv587.suye` → `suye-verify.sh launch` → 书架仍有 `sample` 与进度文案。
- **导入 EPUB（T7）。** 前提：样例已推送到设备：`MSYS_NO_PATHCONV=1 adb -s emulator-5554 push verification/fixtures/sample.epub /sdcard/Download/sample.epub` 和 `... fixed-layout.epub /sdcard/Download/fixed-layout.epub`；必要时发媒体扫描广播 `adb shell am broadcast -a android.intent.action.MEDIA_SCAN_FILE -d file:///sdcard/Download/sample.epub`（DocumentsUI 的 Downloads 视图只列已索引文件，刚 push 的文件可能不出现）。然后 `tap-id import_fab` → `tap-desc "Show roots"` → `tap-text Downloads` → `tap-text sample.epub`。回到素页后 0.3 秒内 `toast-text` 输出 `text=已导入：素页样例`（脚本按空格截断，真实 Toast 为「已导入：素页样例 EPUB」，见 Gotchas）；书架出现 `text="素页样例 EPUB"` 与 `resource-id="book_item_<uuid>"`（书名来自 OPF `dc:title`，不是文件名），进度为 `0章/2章`。
- **拒绝固定版式 EPUB（T7）。** 同路径选 `fixed-layout.epub` → `toast-text` 输出 `text=导入失败：不支持固定版式 EPUB`；书架不变（仍只有之前的书），空书架时仍是「书架空空如也」。
- **旧书 chapterCount 降级与回填（T20）。** 把某本书 `meta.json` 里的 `chapterCount` 删掉（`run-as` 改写），force-stop 重启：该书进度显示「未读」；点开一次（阅读页解析完成 `LaunchedEffect` 回写）→ `tap-id reader_back` → 书架重读为 `N章/M章`。
- **Proof（T12 Logo）。** `verification/evidence/bookshelf-import/run-005/`：`01-empty-shelf.png/.xml`（空态，含 `shelf_logo`）、`02-shelf.png/.xml`（导入 sample + 素页样例 EPUB 后）、`03-launcher-drawer.png`（应用抽屉里的「素页」桌面图标）、`import-toast-*.txt`，以及标准证据（`screenshot.png`、`ui.xml`、`logcat.txt`、`metrics.txt`；release v0.1.3）。截图证据是 debug 构建（`02-shelf.png`），桌面图标与 `screenshot.png` 是 release。
- **Proof（T10 书架改版）。** `verification/evidence/bookshelf-import/run-004/`：`01-empty-shelf.png/.xml`（空态）、`02-shelf.png/.xml`（导入 3 本后的封面网格）、`03-shelf-progress.png/.xml` + `03-reader-chapter2-indicator.txt`（跳第二章返回后显示「读到第 2 章」）、`import-toast-*.txt`，以及标准证据。旧证据：`run-003` 为 T7 EPUB 导入，`run-002` 为 T1 TXT 导入，`run-001` 为骨架阶段空态。
- **Proof（T20d 进度百分比）。** `verification/evidence/bookshelf-import/run-007/`：`01-five-books-unread.png/.xml`（5 本混排：sample `0章/3章`、single-chapter `已读 0%`、长书名 `0章/3章`、三国演义 `0章/109章`、素页样例 EPUB `0章/2章`；3 列 x1=53/389/724、gap 32）、`02`–`05`（single-chapter 打开 / `0:0` 仍 0% / 翻 2 页到 3/4 / 返回 `已读 55%`）、`06-restart-persist.*`（重启保留）、`07`–`08`（旧 meta 去 chapterCount → 书架后台识别 109/1 章并回填）、`results.txt`；`verify-suye` 单测 7 例见 `app/src/test/.../ShelfProgressTest.kt`。
- **Proof（T20 书架 3 列）。** `verification/evidence/bookshelf-import/run-006/`：`00-empty.png`（空态）、`13-one-book-final.png/.xml`（单本）、`14-five-books-final.png/.xml`（五本：长书名 + EPUB + 旧书回填 + 已读进度）、`12-long-title-crop.png`（长书名 2 行省略放大）、`08-legacy-no-chaptercount.*` → `09-legacy-backfilled.*`（旧 meta「未读」→ 回填「1章/109章」）、`11-progress-updated.*`（sample `0章/3章` → `2章/3章`）、`06-one-book-bamboo-v5.png`（封面竹影定稿）、`results.txt`（bounds/像素/格式核对）；`02`–`05` 是竹影迭代废弃中间产物。

## Gotchas

- `run-001` 是 2026-12-30 骨架阶段的证据（Material 默认书架 + 占位 Toast）；`run-004`（T10）起为纸墨风封面网格但副文案仍是「TXT/EPUB · 读到第 N 章」；`run-006`（T20/T20c）起为 3 列 + 无格式标签 + `X章/Y章`；`run-007`（T20d）起无章节结构的书显示 `已读 X%`。旧 run 的文本断言不再代表当前 UI。
- 书架进度文案在进入书架组合时读取 `reader_progress`，进度本身每次返回书架重新组合即最新；**章节总数**依赖 `meta.json` 的 `chapterCount`：导入时写入，旧书由书架后台解析（T20d）或打开阅读页后回填，回填后 `SuyeApp` 会 `store.listBooks()` 重读。**单章书的百分比分母**（总字符数）不落盘，由 `SuyeApp` 后台对单章且有进度的书只读解析 `source.bin` 得到并缓存在内存（冷启动后首次显示会先闪一下 `已读 0%` 再变实际百分比）。`pm clear` 后全部回到「未读 / 已读 0%」。
- 检查「无格式标签」时注意：`素页样例 EPUB` 是书名本身含 EPUB 字样（OPF `dc:title`），不能按「出现 EPUB 字样」误判为格式标签。
- 无章节标记的 TXT（散文/单篇）`parseTxt` 兜底 1 章（章名「正文」），T20d 起书架显示 `已读 X%` 而不是 `0章/1章`；fixture `verification/fixtures/single-chapter.txt`（1079 字 4 页）。`chapterCount = 0` 的旧书靠书架后台解析识别章节数并回填，解析完成前可能短暂显示 `已读 0%`。
- Toast 不出现在 `uiautomator dump` 里；用 `suye-verify.sh toast-text`（`dumpsys notification` 的 Toast Queue）确认，且要在点击后约 2 秒内执行。
- `toast-text` 的抓取正则是 `text=[^ ]+`，遇到空格截断：EPUB 书名的 Toast「已导入：素页样例 EPUB」只会输出 `text=已导入：素页样例`，不是导入失败。
- 文件选择器是系统 DocumentsUI（package `com.google.android.documentsui`），不是素页界面；Recent 视图可能不显示刚 push 的文件，需走 `Show roots` → `Downloads`。
- `adb push` 到设备路径在 Git Bash 下必须 `MSYS_NO_PATHCONV=1`，否则 `/sdcard/...` 被转成 Windows 路径。
- `testTag` 只有在根节点设置 `testTagsAsResourceId = true` 时才暴露成 `resource-id`（当前已设置）。
- `pm clear` 会删除书库（filesDir/library）；清空后要重新 `suye-verify.sh launch`。
- EPUB 素材由 `py scripts/make-epub-fixtures.py` 生成（可重复执行）：`verification/fixtures/sample.epub`（两章、内联样式、ruby、480×270 PNG 插图）与 `verification/fixtures/fixed-layout.epub`（`rendition:layout` = `pre-paginated`，用于验证拒绝）。
- DocumentsUI 的 Downloads 视图只显示媒体库已索引的文件；刚 push 的 `.epub` 可能不出现，发媒体扫描广播或等待片刻再打开选择器。选择器里条目用 `content-desc="Preview the file <名字>"` 定位，点 `tap-text <名字>` 选中。
- `toast-text` 必须在点击后约 2 秒内执行；脚本里是 `tap-text <文件> >/dev/null` 后 `sleep 0.3` 再抓。
- 封面书名自适应字号：最长的一个词放不进内框宽度就按比例缩小（下限 11sp），所以 `large-10mb` 这类英文书名不会被从单词中间断开（`coverTitleSize`）。封面内书名最多 3 行省略；封面下方书名固定 2 行省略（T20）。
- 封面是内置整图（T20c，2027-01-01 起）：`res/drawable-nodpi/cover_default.webp`（用户提供的 864×1152 PNG 原图 911KB → WebP q82 70KB），`BookCover` 只做 `Image(ContentScale.Crop)` + 宋体书名叠加；图自带双线框、墨竹、朱砂「素」印（UI 树里因此不再有单独的「素」文本节点，也不能再按「素」节点判断封面）。封面比例 `aspectRatio(0.75f)` 与底图 3:4 一致（原 0.72）。手绘复刻三版（T20 竹影 v1–v5、T20b 渐变/噪点/书脊 `drawCoverTexture`）均已删除，`CoverTones` 散色也不再用；要改封面观感请直接换底图图片。缩略封面（目录面板 `compact`）用同一张图。EPUB 内嵌封面图未解析，所有书统一走默认底图。
- 品牌资源由 `py scripts/make-logo.py` 从 `docs/branding/logo-source.png`（1024×1024 原图）生成：`drawable/logo_suye.png`（256px 透明底）、各密度 `mipmap-*/ic_launcher.png` + `ic_launcher_foreground.png`、`mipmap-anydpi-v26/ic_launcher.xml`、`values/colors.xml`。改 Logo 只改原图后重跑脚本，不要手改生成物。
- `shelf_logo` 是 Compose `Image`（`contentDescription = null`，纯装饰），UI 树里节点 `text` 为空，用 `resource-id="shelf_logo"` 判断存在。
- 模拟器应用抽屉里「素页」图标位于最后一屏底部（需先 `KEYCODE_HOME` 再上滑）；`03-launcher-drawer.png` 为证据。
