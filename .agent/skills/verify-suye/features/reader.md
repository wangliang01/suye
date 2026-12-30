# 阅读页

阅读页是素页的核心：沉浸式全屏（隐藏系统状态栏/导航栏），米黄纸底 + 宋体大字排版（参照番茄小说阅读页实测：底色 #E8E3CF、正文宋体 24sp / 行高 48sp、左对齐、正文块左缩进 2 字、标题 28dp 左边距、顶部小号灰字书名、底部页码 + 时间 + 电量），按屏幕可用宽高分页，支持点击/滑动翻页。

## Sub-features

- `reader-open` 从书架点击一本书进入阅读页（T1 已实现；T2 起为沉浸式版面）。
- `reader-content` 正文按章节/段落排版并按屏幕可用宽高分页（T1 显示整章滚动；T2 分页 + 番茄式版面）。
- `reader-epub` EPUB 阅读（T7）：内联样式（粗体/斜体/下划线）以 SpanStyle 呈现，ruby 注音以 0.55 倍正文字号的上标紧随基字，插图按版心等比缩放整块放置（放不下换页）；句柄 `reader_image`（已加载）/ `reader_image_loading`（解码中占位，子文本为 alt）。固定版式 EPUB 导入时报「不支持固定版式 EPUB」。
- `reader-turn` 点击左右区域或左右滑动翻到上一页/下一页，可跨章（T2 已实现）。
- `reader-pageanim` 翻页动画（T8 已实现）：横向滑动式 —— 当前页与相邻页保持一整页宽间距；拖动时两页跟随手指，松手或点击后用 spring 滑到位，动画结束后才提交 `pageIndex`。动画进行中 UI 树短暂出现 `reader_turn_from`（旧页）/`reader_turn_to`（新页），静止时只渲染当前页。点击动画约 200–300ms，`dump-ui` 来不及抓中间节点；中间帧用录屏抽帧证明（见 Proof）。
- `reader-theme` 阅读主题切换：护眼（米黄纸底，默认）/ 日间（白底）/ 夜间（深色），即时生效并持久化（T4 已实现）。
- `reader-progressive-pagination` 大书分批分页（T9 已实现）：首章同步分完（首屏立即可见），其余章节每批 16 章后台补齐；页表只追加，页码总数随补齐增长到 `1/总页数`；改排版重新分页后按当前阅读位置（章节 + 字符偏移）定位。

## How to get to it (user POV)

- 书架点击一本书 → 阅读页。
- 阅读页点击屏幕右侧 1/3 → 下一页；点击左侧 1/3 → 上一页；左右滑动 → 翻页。
- 点击左上角「‹ 书名」→ 返回书架。
- 点击屏幕中间 1/3 → 底部面板 → 「主题」护眼/日间/夜间。

## Driving it with adb

Preconditions:

- 书架上已有一本已导入的书（先完成 bookshelf-import 的 `shelf-import`；样例书 `verification/fixtures/sample.txt` 共 3 章，按当前版面排成 8 页：第 1 页「第一章」章首、第 5 页「第二章」章首、第 8 页「第三章」章首）。
- `suye-verify.sh doctor` 输出 `doctor: PASS`。
- 首次进入沉浸模式时系统会弹一次「Viewing full screen」提示，`suye-verify.sh tap-text "Got it"` 关掉（每个安装只弹一次）。

- **打开书。** `suye-verify.sh tap-text sample`。期望：进入沉浸式阅读页（系统状态栏/导航栏消失），UI 树出现 `reader_root`、`reader_back`（text `‹  sample`）、`reader_content`、`reader_heading`（text `第一章&#10;清晨`）、`reader_page`、`reader_next`、`reader_prev`、`reader_footer`、`reader_page_indicator`（text `1/8`）。
- **下一页（点击）。** `suye-verify.sh tap-id reader_next`。期望：`reader_page_indicator` 变 `2/8`，`reader_page` 的 text 变为下一页（第 1 页结尾「…划过地面的声」→ 第 2 页开头「音，一下又一下」，首尾衔接），`reader_heading` 消失。
- **上一页（点击）。** `suye-verify.sh tap-id reader_prev`。期望：回到 `1/8`，`reader_heading` 与 `reader_page` 原文回来。
- **下一页（滑动）。** `adb -s emulator-5554 shell input swipe 900 1200 180 1200 200`。期望：`2/8`。
- **上一页（滑动）。** `adb -s emulator-5554 shell input swipe 180 1200 900 1200 200`。期望：`1/8`。
- **短滑动不翻页。** `adb -s emulator-5554 shell input swipe 540 1200 440 1200 200`（100px，小于 56dp 阈值）。期望：页码不变。
- **跨章。** 在第一页连续 `tap-id reader_next` 四次。期望：第 5 页 `reader_page_indicator` 为 `5/8`、`reader_heading` 为 `第二章&#10;午后`；第 8 页为 `第三章&#10;夜晚`；再翻不变（`page-09-end.xml` 证明最后一页再翻不变）。
- **返回书架。** `suye-verify.sh tap-id reader_back`。期望：回到书架（`import_fab` 可见），系统状态栏恢复。
- **切换主题（T4）。** `suye-verify.sh tap-id reader_menu` 打开面板，`theme_eye` / `theme_day` / `theme_night` 为三个主题芯片（`reader-theme`）；点 `theme_day` → 背景变白、`theme_day` 在 ui.xml 中 `checked="true"`；点 `theme_night` → 深色背景、`theme_night` `checked="true"`；点 `theme_eye` → 回到米黄纸底。点 `typo_close` 关闭面板后截图对比。
- **主题持久化（T4）。** 选 `theme_night` 并关闭面板 → `adb -s emulator-5554 shell am force-stop top.wlv587.suye` → `suye-verify.sh launch` → `tap-text sample`。期望：仍是夜间主题（`night.png` 与 `night-after-restart.png` 字节一致）；再开面板 `theme_night` `checked="true"`。
- **Proof。** 主题证据 `verification/evidence/reader/run-004/`：`eye.png`、`panel-eye.png`/`panel-eye.xml`、`panel-day.png`/`panel-day.xml`、`day.png`/`day.xml`、`panel-night.png`/`panel-night.xml`、`night.png`/`night.xml`、`night-after-restart.png`/`night-after-restart.xml`、`panel-after-restart.png`/`panel-after-restart.xml`、`screenshot.png`/`ui.xml`/`logcat.txt`/`metrics.txt`（标准证据，面板显示重启后保留的夜间选中态）。
- **Proof（T2 分页）。** `verification/evidence/reader/run-003/`：
  - `page-01.xml`…`page-08.xml` 为连续七次 `reader_next` 的 UI 树；8 页的 `reader_heading` + `reader_page` 文本去掉换行后拼接 = sample.txt 按章节排版后的全文（963 字，逐字一致、无重复无丢失）；`page-09-end.xml` 证明最后一页再翻不变。
  - `screenshot-01.png`（第 1 页：章首标题 + 正文）、`screenshot-02.png`（第 2 页：段中续页）、`prev-check.xml`、`ui.xml`/`screenshot.png`（标准证据，第 1 页）、`logcat.txt`、`metrics.txt`。
  - T2 第一版（Material 默认样式）的证据保留在 `run-002/`。
- **翻页动画（T8）。** 前提：TXT sample 已导入、进入阅读页 1/8。
  - 点击翻页：`tap-id reader_next` → `sleep 0.9` → `reader_page_indicator` = `2/8`；再点一次 → `3/8`；`tap-id reader_prev` 两次 → 回到 `1/8`。
  - 滑动翻页：`adb shell input swipe 900 1200 180 1200 200` → `2/8`；反向 `input swipe 180 1200 900 1200 200` → `1/8`；短滑动 `input swipe 540 1200 440 1200 200` 不翻页。
  - 最后一页：连点 7 次 `reader_next` → `8/8`，再点一次仍 `8/8`。
  - 连续翻页：连点 10 次下一页 → `8/8`、再连点 10 次上一页 → `1/8`（验证动画落定后偏移归零、正文节点存在 `reader_page`）。
  - **Proof。** `verification/evidence/reader/run-006/`：`02-click-turn-mid.png`（点击动画中间帧）、`05-swipe-mid.png`、`video/turn-click.mp4` + `video/montage.png`（录屏抽帧：第 1 页左滑出、第 2 页右滑入）、`07-continuous-after-next.xml`、`07-after-continuous.xml`、`08-after-anim-final.png`、`gfxinfo-animated.txt`，以及标准证据。
- **翻页帧率（T8 趋势数据）。** 连续 20 次点击翻页后 `dumpsys gfxinfo top.wlv587.suye`：本次模拟器 `Total frames rendered: 642`、`Janky frames: 18 (2.80%)`、p50 17ms / p90 21ms / p95 23ms（模拟器 debug 只作趋势参考，release 真机为准）。
- **EPUB 阅读（T7）。** 前提：书架已导入 `verification/fixtures/sample.epub`（书名「素页样例 EPUB」，2 章排成 3 页）。`tap-text "素页样例 EPUB"`。期望：
  - 1/3：`reader_heading` = `第一章&#10;晨光`；两段 `reader_page` 分别为「清晨的光落在书页上，加粗的句子、倾斜的字和带下划线的词都能看清。」和「生僻字也能注音：漢字hàn zì是书中常见的 ruby 写法。」（截图可见粗体/斜体/下划线、`hàn zì` 小号上标）。
  - `tap-id reader_next` → 2/3：出现 `reader_image`，随后 `reader_page` = 「图片下面还有一段正文，用来确认图文顺序：一页一句，翻页不丢字。」
  - `tap-id reader_next` → 3/3：`reader_heading` = `第二章&#10;夜读`，两段正文（含 strong/em 的粗体「重点」、斜体「强调」）。
  - 目录：`tap-id reader_menu` → `tap-id toc_button` → `toc_item_0`「第一章 晨光」、`toc_item_1`「第二章 夜读」；点 `toc_item_0` 回 `1/3`。
  - 进度：force-stop → launch → 重开该书仍为 `1/3`。
  - TXT 回归：同样 8 页，`verification/evidence/reader/run-005/txt-pages/page-01..08.xml` 与 T2 证据 `run-003` 的 `reader_heading`/`reader_page`/`reader_page_indicator` 逐页逐字一致。
  - **Proof。** `verification/evidence/reader/run-005/`：`01-epub-first-page.png/xml`、`02-epub-page2.png/xml`、`03-epub-page3.png/xml`、`04-epub-toc.xml`、`05-epub-toc-jump.xml`、`06-epub-after-restart.xml`、`07-shelf-both.xml`、`08-txt-regression-p1.xml`、`txt-pages/`，以及标准证据。

## Gotchas

- T2（2026-12-30）版面重做为番茄式沉浸阅读页（依据用户提供的番茄截图实测）：`reader/Pagination.kt` 定义配色与样式（纸底 `#E8E3CF`、墨色 `#17140D`、暖灰 `#8C8774`；正文宋体 24sp / 行高 48sp / 左对齐；标题粗体宋体 26sp+34sp）和分页；`ReaderScreen` 隐藏系统栏并绘制顶部「‹ 书名」、底部「页码 + HH:mm + 电量」。
- 章节标题拆成两行（「第一章」小号 +「清晨」大号，`reader_heading` 在章首页存在、其余页不存在）；正文每段不再加全角空格缩进，而是整个正文块相对标题左缩进 2 字（`ReaderBodyInset = 48dp`）。
- 阅读页稳定句柄：`reader_root`（整页）、`reader_back`（顶部「‹ 书名」，点按返回）、`reader_content`（正文点击/滑动区域）、`reader_heading`（章首标题，仅章首页）、`reader_page`（当前页正文）、`reader_next`（右侧 1/3 点击区）、`reader_prev`（左侧 1/3 点击区）、`reader_footer`、`reader_page_indicator`（`n/总数`）。
- 系统全屏提示「Viewing full screen」只在该安装首次出现，需先 `tap-text "Got it"`；之后不再弹。
- 中间 1/3 点击打开底部面板（T3 排版设置 + T4 主题）；滑动阈值 56dp。
- T4（2026-12-30）主题：`reader/ReaderTheme.kt`（EYE 护眼 `#E8E3CF`/DAY 日间 `#FFFFFF`/NIGHT 夜间 `#141312`，SharedPreferences `reader_theme`）；正文/标题/顶栏/页脚/面板颜色都随主题变。主题芯片的选中态用 semantics `selected`，在 ui.xml 里显示为 `checkable="true" checked="true"`（不是 `selected="true"`）。重置主题：`adb -s emulator-5554 shell run-as top.wlv587.suye rm -f shared_prefs/reader_theme.xml` 后 force-stop 重启。
- 进度恢复要用 `adb -s emulator-5554 shell am force-stop top.wlv587.suye` 后 `suye-verify.sh launch` 验证（T5 才做进度持久化，T2 重进书从第一页开始）。
- 帧率以 release 构建真机数据为准；模拟器 debug 的 gfxinfo 只作趋势参考。
- T7（2026-12-30）分页重写为「内容项列表」模型：`reader/Pagination.kt` 的 `ReaderPage.items: List<PageItem>`（`PageItem.Text` 富文本段落 / `PageItem.Image` 插图）；TXT 章节经 `reader/Document.kt` 的 `toReaderChapter()` 仍是单个文本块，行为不变。EPUB 章节由 Rust `parseEpub` 输出块（段落 run + 图片），Kotlin `toReaderChapter(rubyFontSizeSp)` 转成 AnnotatedString；图片尺寸经 `LibraryStore.epubImageSize`（BitmapFactory 只读头）读取后等比缩放到版心宽、上限为版心高。
- 同页可能有多段 `reader_page`（EPUB 每个段落一个 Text）；TXT 仍只有一段。插图解码在 IO 线程，缓存 key 为图片 src（同一 `ReaderScreen` 内复用）。
- EPUB 解析细节见 `docs/adr/0001-epub-parse-and-render.md`。
- T8 动画在 `ReaderScreen` 内用 `Animatable<Float>` + `graphicsLayer { translationX }`：拖动时当前页跟手、相邻页从另一侧滑入；松手后从拖动位移续滑（spring 到 `-step * widthPx`），点击则从 0 滑到目标。动画结束后必须先复位 `animBase/animTarget` 再 `animOffset.snapTo(0f)`，否则新页会带着终点位移渲染成空白页（已踩坑并修复）。`reader_page` 在动画中间帧可能短暂出现两个（旧页+新页），静止后只剩当前页。
- T9（2026-12-31）分页改为分批：`remember` 里同步分第 1 章（`firstPages`），`LaunchedEffect` 每批 16 章分页、批间 `yield()`，`pages` 状态只追加；`pagesComplete` 之前不写回进度（避免部分页表把已保存进度覆盖成第 1 页）；翻页/目录/书签跳转更新 `anchor: ReadingProgress`，重新分页后按它定位。10MB / 372 章：点击→首屏 377ms（冷进程），27,801 页约 3.1s 补齐。细节见 `docs/adr/0003-incremental-pagination.md`。
- logcat `SuyeBench` 打点（release 保留）：`click` / `parse` / `first-page` / `paged`，基准采集见 `features/benchmarks.md`。
