# 书架与导入

书架是应用入口页：纸墨风顶栏（大标题「素页」+ 副标题「书架 · N 本」+ 右上角墨色「导入」按钮）；有书时是 3 列封面网格——每本书的封面优先用 EPUB 内嵌封面（T31，导入时抽到 `<书目录>/cover.img`，`BookCover` 整张 `Crop` 铺满且不叠书名，节点 `book_cover_image_<id>`），没有内嵌封面时用内置宣纸竹影底图 `res/drawable-nodpi/cover_default.webp` 864×1152（宣纸底、右上/左下墨竹、双线框、右下角朱砂「素」印，该底图上再叠宋体书名居中、按最长单词自适应字号），封面下是书名（最多 2 行省略）与进度：有章节结构的书显示「{当前章}章/{总章数}章」，无章节结构（单章 / 未切章）的书显示「已读 X%」；空书架显示线描书页图标和空态文案。点击封面、书名或进度文案打开/继续阅读。

## Sub-features

- `shelf-empty` 空书架显示空态文案「书架空空如也」和提示「导入一本 TXT 或 EPUB 开始阅读」，上方有线描书页图标，副标题为「书架」。
- `shelf-import-entry` 点右上角墨色「导入」按钮（resource-id `import_fab`）打开系统文件选择器。
- `shelf-import` 导入本地 TXT / EPUB 文件：解析成功后出现在书架（TXT 已实现 T1；EPUB 已实现 T7）。按文件名扩展名分派：`.epub` 走 EPUB 解析（书名取 OPF 元数据 `dc:title`，为空才退回文件名），其余走 TXT（书名 = 文件名去扩展名）。导入时把解析出的章节总数写入 `meta.json` 的 `chapterCount`。T26 起导入是流式落盘（`copyTo` 到 `filesDir/library/<id>/source.bin`，不整包读进 Java 堆），EPUB 解析/读图都按 `source.bin` 路径直读——373MB 的《降魔修心：彩绘西游记》可正常导入（见 `reader.md` T26）。
- `shelf-import-reject` 解析失败时 Toast 报错且不入库：损坏/非法 EPUB → 「导入失败：EPUB 文件无效或已损坏」；空文件 → 「导入失败：文件为空」。
- `shelf-list` 3 列封面网格（`GridCells.Fixed(3)`，列距 12dp / 行距 20dp / 左右边距 20dp，封面圆角 4dp）：`book_list` 下每项 `book_item_<uuid>` 含封面、书名（≤ 2 行省略）与进度 `N章/M章` 或 `已读 X%`；**不再显示 TXT/EPUB 格式标签**（T20）。有内嵌封面的书封面区是 `book_cover_image_<uuid>` 节点（T31），此时不叠书名文字。整卡可点，底部进度文案即继续阅读入口。
- `shelf-progress` 分流规则见 `library/ShelfProgress.kt` 的 `shelfProgressLabel(chapterCount, totalChars, progress)`（T20d）：
  - **有章节结构（章节数 > 1）**：`{当前章}章/{总章数}章`（当前章 = `reader_progress.chapterIndex + 1`，未读 `0章/M章`，越界夹紧 0..M）。总章数来自 `meta.json` 的 `chapterCount`：导入时写入；旧书为 0，由书架展示时的后台解析（或阅读页 `LaunchedEffect`）经 `LibraryStore.updateChapterCount` 回填。
  - **无章节结构（章节数 <= 1，含单章整本 / 未切章）**：`已读 X%`，X = `progress.offset * 100 / totalChars` 向下取整夹紧 0..100；无进度或 totalChars <= 0 兜底 `已读 0%`。`totalChars` 是首章正文段落文本长度之和（`Chapter.charCount()` / `EpubChapter.charCount()`，与分页 `startOffset` 同口径），由 `LibraryStore.readBookStats` 只读解析 source.bin 得到，**不落盘**；`SuyeApp` 只给「旧书 chapterCount=0」与「单章且有进度」两类书后台解析一次并缓存在内存（App 层）。
- `shelf-open` 点击书架上的封面、书名或进度文案进入阅读页。
- `shelf-logo`（T12）顶栏左侧 40dp 品牌 Logo（`resource-id="shelf_logo"`，`drawable/logo_suye.png`，透明底）；桌面图标为同一 Logo 的自适应图标（`mipmap-anydpi-v26/ic_launcher.xml`，底色 `ic_launcher_background` 米白 `#F4F0E3`）。
- `shelf-select-mode`（T30）长按任意 `book_item_<id>` 进入多选态并自动勾选该书；多选态下单击卡片切换勾选（不再进入阅读页）。顶栏叠出 `shelf_selection_top_bar`（左 `shelf_select_all`「全选 / 取消全选」、中「书架」+ `shelf_selection_count`「已选择 N 本」、右 `shelf_done`「完成」），底栏 `shelf_bottom_bar` 只有 `shelf_reset_progress`「重置进度」与 `shelf_delete`「删除」。顶栏/底栏纯垂直滑动进出（`tween(240, FastOutSlowInEasing)`，无遮罩、无 fade）；每张封面右上角叠 `book_check_<id>` 勾选圆圈（已选朱砂实心圆 + 白勾，未选浅纸圆 + 描边），封面仍 3:4 不跳动。选中 0 本时两项 `enabled=false` 置灰；系统返回键先退出多选；按「完成」退出；空书架不进多选。多选态下卡片节点带 `checkable="true"` 且选中为 `checked="true"`（来自 `semantics { selected }`）。
- `shelf-reset-progress`（T30）底栏「重置进度」：删除 `reader_progress` 中所选书的 key（不写 `"0:0"`，其余 key 不动；书签保留），Toast「已重置 N 本书的进度」，书架进度文案立即刷新（有章节 `0章/N章`、无章节 `已读 0%`），**重置后留在多选态**；之后重进该书从第一页开始。
- `shelf-delete`（T30）底栏「删除」：弹 M3 `AlertDialog` 二次确认（标题「删除这本书？」/「删除所选 N 本书？」，正文「将删除所选书籍及其本地文件，阅读进度与书签记录也会一并清除，且无法恢复。」）；确认后删 `filesDir/library/<id>/` 目录与 `reader_progress` / `reader_bookmarks` 对应记录，Toast「已删除 N 本书」，退出多选并刷新书架；删到一本不剩回到空态。取消则弹窗关闭、选中保留。
- `shelf-theme`（T30）书架跟随阅读主题：底色 = `theme.effectivePaper(customPaperArgb)`（护眼 `#E8E3CF` / 日间 `#FFFFFF` / 夜间 `#141312` / 自定义纸底），标题与正文用 `theme.ink`、次要文字 `theme.muted`、胶囊 `effectivePill`、分割线 `effectiveDivider`；竹影开启且非夜间时在书架背景画与阅读页相同的 3 笔；多选顶栏、底栏、删除弹窗均同一底色（`theme.panel` 弹窗底）。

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
- **固定版式 EPUB 现在能导入（T31，取代 T7 的「拒绝」）。** 同路径选 `fixed-layout.epub`（文字页）或 `fixed-layout-image.epub`（两页纯图 + EPUB3 封面）→ `toast-text` 输出 `text=已导入：固定版式样例` / `text=已导入：固定版式图册`，书架出现新书，打开见 `reader.md`。
- **内嵌封面（T31）。** 导入 `cover.epub`（EPUB2 `<meta name="cover">`）或《我就是你啊》→ `<书目录>/cover.img` 非空（cover.epub 10,694 bytes；wojiushini 52,220 bytes），书架封面区渲成 `book_cover_image_<id>`，与源图 3:4 Crop 后逐像素平均差 < 2。无内嵌封面的书（sample.epub / fixed-layout.epub）目录下 `cover.img` 为 0 字节（负面缓存），书架回退内置底图 + 宋体书名。
- **旧书 chapterCount 降级与回填（T20）。** 把某本书 `meta.json` 里的 `chapterCount` 删掉（`run-as` 改写），force-stop 重启：该书进度显示「未读」；点开一次（阅读页解析完成 `LaunchedEffect` 回写）→ `tap-id reader_back` → 书架重读为 `N章/M章`。
- **长按多选与重置进度（T30）。** 前提：书架 ≥ 2 本、其中 sample 与 single-paragraph-60k 有进度。长按卡片：`MSYS_NO_PATHCONV=1 adb -s emulator-5554 shell input swipe <x> <y> <x> <y> 800`（卡片中心坐标从 `dump-ui` 的 `book_item_*` bounds 取）。期望：`shelf_selection_top_bar`、`shelf_bottom_bar` 出现；文本「全选」「书架」「已选择 1 本」「完成」「重置进度」「删除」；被长按卡片 `checked="true"`，`book_check_<id>` 在封面右上角且 bounds 在封面内。点另一张卡 → 「已选择 2 本」且不进阅读页；点 `shelf_select_all` → 文案变「取消全选」+「已选择 8 本」+ 全部卡片 `checked="true"`；再点 → 「全选」+「已选择 0 本」+ 两按钮 `enabled="false"`。选有进度的书点 `shelf_reset_progress` → `toast-text` 含「已重置 2 本书的进度」；进度文案变 `0章/3章` / `已读 0%`，仍在多选态；`adb shell su 0 cat /data/data/top.wlv587.suye/shared_prefs/reader_progress.xml` 只剩所选 key 被删（需要 `adb root`）。点 `shelf_done` 退出；force-stop 重启文案保留。
- **批量删除（T30）。** 多选 2 本 → 点 `shelf_delete` → 出现弹窗（**按 text 点**「取消」/「删除」，弹窗内 testTag 不暴露为 resource-id）：标题「删除所选 2 本书？」、正文含「本地文件」「无法恢复」。点「取消」→ 弹窗消失、选中与书数不变。再点 `shelf_delete` → 点「删除」→ `toast-text` 含「已删除 2 本书」，书架回到原书数、被删卡片消失、无选中（普通顶栏）；`ls /data/data/top.wlv587.suye/files/library/` 无被删 id，`reader_progress.xml` / `reader_bookmarks.xml` 无被删 id、其余保留。删到最后一本 → Toast「已删除 1 本书」并回到空态（`shelf_selection_top_bar` 消失、`import_fab` 在）。
- **返回键退出多选（T30）。** 多选态 `input keyevent 4` → 顶栏/底栏消失、`dumpsys activity activities | grep topResumedActivity` 仍是 `top.wlv587.suye/.MainActivity`。
- **主题跟随与动画抓帧（T30）。** 在阅读页设置面板切日间/夜间（`reader_menu` → `toolbar_settings` → `theme_day` / `theme_night`，`reader_back` 返回）后书架底色分别 `#FFFFFF` / `#141312`，进入多选后顶栏、底栏采样点同色；自定义纸底（`typo_bg_bamboo`，GREEN + `#E2ECD9` + bamboo）书架底色 (226,236,217) 且右上/左下竹影可见。中间帧：`adb shell settings put global animator_duration_scale 10` 后长按并立即 `screencap`，可抓到顶栏下滑、底栏露头且背景仍为纸色（无遮罩）；结束后改回 `1`。
- **Proof（T12 Logo）。** `verification/evidence/bookshelf-import/run-005/`：`01-empty-shelf.png/.xml`（空态，含 `shelf_logo`）、`02-shelf.png/.xml`（导入 sample + 素页样例 EPUB 后）、`03-launcher-drawer.png`（应用抽屉里的「素页」桌面图标）、`import-toast-*.txt`，以及标准证据（`screenshot.png`、`ui.xml`、`logcat.txt`、`metrics.txt`；release v0.1.3）。截图证据是 debug 构建（`02-shelf.png`），桌面图标与 `screenshot.png` 是 release。
- **Proof（T10 书架改版）。** `verification/evidence/bookshelf-import/run-004/`：`01-empty-shelf.png/.xml`（空态）、`02-shelf.png/.xml`（导入 3 本后的封面网格）、`03-shelf-progress.png/.xml` + `03-reader-chapter2-indicator.txt`（跳第二章返回后显示「读到第 2 章」）、`import-toast-*.txt`，以及标准证据。旧证据：`run-003` 为 T7 EPUB 导入，`run-002` 为 T1 TXT 导入，`run-001` 为骨架阶段空态。
- **Proof（T20d 进度百分比）。** `verification/evidence/bookshelf-import/run-007/`：`01-five-books-unread.png/.xml`（5 本混排：sample `0章/3章`、single-chapter `已读 0%`、长书名 `0章/3章`、三国演义 `0章/109章`、素页样例 EPUB `0章/2章`；3 列 x1=53/389/724、gap 32）、`02`–`05`（single-chapter 打开 / `0:0` 仍 0% / 翻 2 页到 3/4 / 返回 `已读 55%`）、`06-restart-persist.*`（重启保留）、`07`–`08`（旧 meta 去 chapterCount → 书架后台识别 109/1 章并回填）、`results.txt`；`verify-suye` 单测 7 例见 `app/src/test/.../ShelfProgressTest.kt`。
- **Proof（T20 书架 3 列）。** `verification/evidence/bookshelf-import/run-006/`：`00-empty.png`（空态）、`13-one-book-final.png/.xml`（单本）、`14-five-books-final.png/.xml`（五本：长书名 + EPUB + 旧书回填 + 已读进度）、`12-long-title-crop.png`（长书名 2 行省略放大）、`08-legacy-no-chaptercount.*` → `09-legacy-backfilled.*`（旧 meta「未读」→ 回填「1章/109章」）、`11-progress-updated.*`（sample `0章/3章` → `2章/3章`）、`06-one-book-bamboo-v5.png`（封面竹影定稿）、`results.txt`（bounds/像素/格式核对）；`02`–`05` 是竹影迭代废弃中间产物。
- **Proof（T30 书架长按多选）。** `verification/evidence/bookshelf-import/run-008/`：`01-shelf-eye`（普通态）、`02-longpress-sample`（长按 sample → 已选择 1 本 + `book_check`）、`03-select-two`、`04-select-all`、`05-deselect-all`（0 选两按钮置灰）、`06-after-reset`（重置后 0章/3章、已读 0%）、`07-after-done`、`08-restart-persist`、`09-reopen-sample-first-page`、`10-delete-select-two`、`11-delete-confirm-dialog`、`12-delete-cancelled`、`13-after-delete`、`14-back-exit`、`15-mid-slide.png`（动画 10× 中间帧无遮罩）/`15-settled-after-slide`、`16-shelf-day`/`17-select-day`、`18-shelf-night`/`19-select-night`/`20-dialog-night`、`21-restored-eye`、`22-empty-shelf`、`23-dialog-single`、`24-empty-after-delete`、`25-shelf-bamboo`/`26-select-bamboo`（自定义纸底 + 竹影）；`bounds-compare.txt`、`prefs-*.xml`、`library-after-delete.txt`、`toast-*.txt`、`run-log.txt`、`recheck.txt`（嵌套解析复核 11/11 PASS）、`results.txt`。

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
- 封面是内置整图（T20c，2027-01-01 起）：`res/drawable-nodpi/cover_default.webp`（用户提供的 864×1152 PNG 原图 911KB → WebP q82 70KB），`BookCover` 只做 `Image(ContentScale.Crop)` + 宋体书名叠加；图自带双线框、墨竹、朱砂「素」印（UI 树里因此不再有单独的「素」文本节点，也不能再按「素」节点判断封面）。封面比例 `aspectRatio(0.75f)` 与底图 3:4 一致（原 0.72）。手绘复刻三版（T20 竹影 v1–v5、T20b 渐变/噪点/书脊 `drawCoverTexture`）均已删除，`CoverTones` 散色也不再用；要改封面观感请直接换底图图片。缩略封面（目录面板 `compact`）用同一张图。EPUB 内嵌封面按 EPUB3 `properties="cover-image"` → EPUB2 `<meta name="cover">` → 书脊首页首图（仅当该页全是图）依次取，取到即抽 `<书目录>/cover.img`（`LibraryStore.loadCoverBitmap` 按 2 的幂 `inSampleSize` 解到最大边 ≤ 540px，`ShelfCoverCache` 书架/目录缩略图共用，缺失走负面缓存不反复开 zip）；取不到才回退默认底图 + 书名。
- 品牌资源由 `py scripts/make-logo.py` 从 `docs/branding/logo-source.png`（1024×1024 原图）生成：`drawable/logo_suye.png`（256px 透明底）、各密度 `mipmap-*/ic_launcher.png` + `ic_launcher_foreground.png`、`mipmap-anydpi-v26/ic_launcher.xml`、`values/colors.xml`。改 Logo 只改原图后重跑脚本，不要手改生成物。
- `shelf_logo` 是 Compose `Image`（`contentDescription = null`，纯装饰），UI 树里节点 `text` 为空，用 `resource-id="shelf_logo"` 判断存在。
- 模拟器应用抽屉里「素页」图标位于最后一屏底部（需先 `KEYCODE_HOME` 再上滑）；`03-launcher-drawer.png` 为证据。
- T30 多选态：`AlertDialog` 是独立窗口，`testTagsAsResourceId` 只设在主窗口 Surface 上，弹窗里的 `shelf_delete_confirm` / `shelf_delete_cancel` **不出现在 `uiautomator dump` 的 resource-id 里**，也不出现在主窗口 dump 中（dump 只含弹窗窗口）——驱动时按 `text="取消"` / `text="删除"` 点击，标题/正文按 text 断言。
- T30 勾选语义：`Modifier.semantics { selected = x }` 在 UI 树里表现为 `checkable="true"` + `checked="true"`（不是 `selected="true"`）；`combinedClickable` 节点同样带这两个属性。长按用 `input swipe x y x y 800`，点击卡片后要等 ~0.3s 再 dump。
- T30 多选态底部操作栏浮在网格上方：第 3 行卡片可见 bounds 底边会被裁到栏顶（本机 2156），前两行四边和全部卡片 x1/y1/x2 不变；这是覆盖裁剪，不是卡片尺寸变了。`LazyVerticalGrid` 多选态 `contentPadding.bottom = 104.dp`。
- T30 重置进度后留在多选态（要按「完成」或返回键才退出）；重进被重置的书会写回 `"0:0"`，书架文案从 `0章/3章` 变回 `1章/3章`（起点记作已读第 1 章），不是 bug。
- T30 动画抓中间帧：`adb shell settings put global animator_duration_scale 10` 把 240ms 放慢到 2.4s，抓完改回 `1`（别忘，否则后续测试点击/等待节奏全乱）。
- T31（2027-01-02）：`LibraryStore` 新增 `COVER_FILE = "cover.img"`、`loadCoverBitmap(bookId, maxSizePx = 540)`、`fetchCoverBytes`、`decodeCover`；`importBook` 的 EPUB 分支导入后 `runCatching { fetchCoverBytes(...) }?.let { writeBytes }`——封面失败不影响导入。Rust 侧 `epub_cover_href_from_path(path)`。证据 `verification/evidence/bookshelf-import/run-009/`（含 `05-cover-pixel-diff.txt`）。
