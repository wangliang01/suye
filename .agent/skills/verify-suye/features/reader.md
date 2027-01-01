# 阅读页

阅读页是素页的核心：沉浸式全屏（隐藏系统状态栏/导航栏），米黄纸底 + 宋体排版（参照番茄小说阅读页实测并校准：底色 #E8E3CF、正文默认宋体 22sp / 行高 1.6 / 边距 16dp、左对齐、段首首行缩进 2 字（续行与续页顶格）、段间距 1em、章首标题拆「第一章」+「清晨」两行、底部页码 + 时间 + 电量），按屏幕可用宽高分页，支持点击/滑动翻页。T15 起顶栏为双态（阅读态：左上弱化「‹ 当前章节标题」纯文字；菜单态：系统状态栏出现、高对比纯 ‹ 顶栏 + 本地图标），点中间 1/3 呼出底部三段式工具栏（进度行 / 上一章-滑块-下一章 / 目录·夜间·设置），排版面板由「设置」进入。T18 起覆层（顶栏/底栏/目录/设置）全部与正文共用同一张主题底色（零 Scrim、零描边、零阴影），对齐番茄三张参考图（阅读/目录/设置）。

## Sub-features

- `reader-open` 从书架点击一本书进入阅读页（T1 已实现；T2 起为沉浸式版面）。
- `reader-content` 正文按章节/段落排版并按屏幕可用宽高分页（T1 显示整章滚动；T2 分页 + 番茄式版面；T11 起每段一个内容块、段首首行缩进 2 字，一页可有多个 `reader_page`）。
- `reader-back` 阅读态顶栏（T15 双态；T18 对齐番茄图 1）：`panel == NONE` 时左上角弱化色「‹ 当前章节标题」纯文字无胶囊（`reader_back` 可点返回书架，子文本 `reader_header_title` 为当前章标题）；菜单态（`panel != NONE`）阅读态顶栏隐藏，`reader_top_toolbar` 内为高对比纯 ‹（同一 `reader_back` 句柄）+ `toolbar_search`（搜索章节）+ `toolbar_bookmark_toggle` + `toolbar_bookmarks`。顶栏与阅读页同底色、无 1dp 线/无阴影。`toolbar_search` 打开目录面板并聚焦 `toc_search_input`（`tocRequestSearchFocus`），`toolbar_bookmarks` 直接打开目录面板的书签 Tab。（T11–T14 是胶囊「‹ 书名」，已被 T15 取代。）
- `reader-toolbar` 菜单态工具栏（T15；T18 覆层对齐番茄）：读页中间 1/3 → `reader_menu` 把 `panel` 设为 `TOOLBAR`；底部 `reader_toolbar` 三段式：进度行（当前章名 + `toolbar_progress_text` 整书进度 `xx.x%`；T25 前为 `页/总数 · 百分比`）/ 上一章 `toolbar_prev_chapter` | 滑块 `toolbar_slider`（拖动松手跳页，T25 起按全书字符百分比二分定位到章节与偏移）| 下一章 `toolbar_next_chapter` / 底部常驻 `ReaderBottomMainBar` 三项：目录 `toolbar_toc` · 夜间 `toolbar_night_toggle`（切夜间并记住 `lastLightTheme`，图标月亮↔太阳，文案变对应浅色主题名）· 设置 `toolbar_settings`；底部主栏在工具栏、目录面板、设置面板共用且底色始终同纸底。`BackHandler` 在面板打开时先收起面板（设置子页先回 MAIN）；`typo_scrim`（T18 起）为透明空白收起区（零遮罩/零渐变，仅在 `panel != NONE` 时入树拦截空白点击），关闭后 `typo_scrim` 不在树中。系统状态栏随 `panel != NONE` 出现（夜间主题图标变白，`isDark` 判定）。顶栏从上方、底栏与面板从下方纯垂直滑动（`slideInVertically/slideOutVertically` ±fullHeight，`tween(240, FastOutSlowInEasing)`，无 fadeIn/fadeOut，可中途打断）；顶栏/工具栏/面板与正文同底色（`paperColor`），无 `seamColor` 描线、无 `shadowElevation`、无渐变遮罩。证据 `verification/evidence/reader/run-013/results.txt`（`03-toolbar-eye.png/xml`、`04-settings-eye.png/xml`、`18-toc-eye.png/xml` 及三主题截图与像素采样）。
- `reader-epub` EPUB 阅读（T7）：内联样式（粗体/斜体/下划线）以 SpanStyle 呈现，ruby 注音以 0.55 倍正文字号的上标紧随基字，插图按版心等比缩放整块放置（放不下换页）；句柄 `reader_image`（已加载）/ `reader_image_loading`（解码中占位，子文本为 alt）。固定版式 EPUB 导入时报「不支持固定版式 EPUB」。T11 起 Gutenberg 式「整章单 `<p>` 硬换行」会按 TXT 规则拆回多段。
- `reader-hardwrap` 公版书硬换行 TXT（T11）：Rust `parse_txt` 检测续行（续行占非空行 ≥30%），有缩进标记按缩进分段、无标记按空行分段，续行并回上一段（中英文交界补空格）；一行一段的普通 TXT 不受影响。
- `reader-turn` 点击左右区域或左右滑动翻到上一页/下一页，可跨章（T2 已实现；T13 改为连续、可打断的跟手覆盖翻页，见 `reader-turn-continuous`）。
- `reader-turn-continuous`（T13 实现，T14 改为覆盖式）：三页常驻缓冲（当前页 + 前后邻页真实内容，不透明纸底）、一次手势一屏内（`offset ∈ [-1, 1]`）：左滑 `cur` 滑出露出 `next`、右滑 `prev` 从左盖入静止 `cur`、右缘 16dp 渐变投影（黑 16% → 透明）；动画可随时打断（`onDragStart` 若上一腿未落定先 `commitTurn(turnTarget)`）、快速连滑/连点不丢页、末页/首页阻尼。决策见 `docs/adr/0006-overlay-page-turn-and-1em-paragraph-gap.md`。T17 起每页是完整 `PageSurface`（页眉 + 正文 + 页脚 + 不透明纸底一起位移；跨章时邻页带自己的章名/页码/页脚滑进滑出；右缘阴影浅色黑 16%、夜间黑 45%，alpha 仍随拖动比例）。
- `reader-pageanim` 翻页动画（T8 实现，T13 已被 `reader-turn-continuous` 取代）：T8 用 `Animatable<Float>` + spring，动画中 UI 树短暂出现 `reader_turn_from`/`reader_turn_to`；T13 改用单一 `offset`（单位：页）+ `turnTarget` + `Job`，`graphicsLayer` 平移三页、tween 230ms（多页最多 420ms，FastOutSlowInEasing），静止时 UI 树仍只显示当前页的 `reader_page`（屏外邻页在无障碍树中不可见），中间帧用拖动截图证明。旧句柄 `reader_turn_from`/`reader_turn_to` 不再产生。
- `reader-theme` 阅读主题切换：护眼（米黄纸底，默认）/ 日间（白底）/ 豆绿 / 青蓝 / 夜间（深色），即时生效并持久化（T4 已实现；T18 新增豆绿/青蓝，设置面板「颜色」行 5 个圆点 `theme_day/eye/green/sky/night`；背景行 4 张纸底卡 `typo_bg_eye/warm/bamboo/linen` + `typo_bg_custom` 自定义纸底/竹影角纹）。
- `reader-progressive-pagination` **视窗懒分页**（T25，取代 T9/T13 的后台全书分页）：只保留「当前章 ± 1 章」窗口的页表（`windowCenter` + `pages`），移除后台全书分页循环与 `pagesComplete`。进入阅读页直接落进度章；翻到邻章或跳章时由 `recenter` / `buildWindowPages` 平移窗口（整章复用仍在窗口内的章，最多补分 1 个新章 ~17ms）。翻页目标用「页身份 `(chapterIndex, startOffset)`」追踪，避免窗口重排导致页号错位；`.pointerInput(widthPx, heightPx, settings)` 去掉 `pages.size` key。页脚为「章内页码/章内总页数 · 全书字符百分比」（如 `1/3 · 21.8%`），`SuyeBench` 不再输出 `paged` 行。改排版同样只重排窗口内的章。证据 `verification/evidence/reader/run-017/results.txt`、`verification/evidence/benchmarks/run-011/README.md`；历史全书分批分页详见 `docs/adr/0003-incremental-pagination.md`。
- `reader-txt-index` **TXT 索引 + 按章懒解析、EPUB 图片尺寸只读文件头**（T28，未发版，`docs/adr/0010-txt-index-lazy-parse-and-image-head.md`）：TXT 打开只让 Rust 建索引（`parse_txt_index_from_path` → `TxtIndex.chapters: [TxtChapterIndex{title, char_count}]`，正文不进 Kotlin），分页窗口 `LazyChapters.resolve(from, to)` 按章调 `parseTxtChapterFromPath(bookId, i)`（Rust 进程内 `TXT_CACHE` 只留最近一本，命中时不读盘）；`char_count` 是 UTF-16 码元数，与 `String.length` / 分页 `startOffset` 同口径。`LibraryStore.importBook` TXT 分支走 `parseTxtIndexFromPath`，不再 `readChapters`；`LibraryStore.epubImageSize` 先 `readEpubImageHeadFromPath(path, href, 64KB)` 再 `inJustDecodeBounds`，量不出回退整图。`SuyeBench` 的 `parse` 打点现在表示「建索引 + 准备解析入口」耗时（10MB 大书 44–47ms；旧版全量解析 122–168ms），`first-page` 206–216ms（旧 320–359ms）。证据 `verification/evidence/reader/run-020/results.txt`、`verification/evidence/benchmarks/run-014/README.md`。

## How to get to it (user POV)

- 书架点击一本书 → 阅读页。
- 阅读页点击屏幕右侧 1/3 → 下一页；点击左侧 1/3 → 上一页；左右滑动 → 翻页。
- 阅读态点左上角「‹ 当前章节标题」→ 返回书架。
- 点击屏幕中间 1/3 → 底部工具栏（进度行 + 上一章/滑块/下一章 + 目录/夜间/设置）；点「夜间」一键切夜间，或点「设置」进设置面板选颜色圆点/背景；点顶部空白区（`typo_scrim`）或按返回键收起。

## Driving it with adb

Preconditions:

- 书架上已有一本已导入的书（先完成 bookshelf-import 的 `shelf-import`；样例书 `verification/fixtures/sample.txt` 共 3 章，按当前默认版面（T14：22sp/1.6/16dp + 1em 段间距）排成 6 页：第 1 页「第一章」章首、第 4 页「第二章」章首、第 6 页「第三章」章首；T11 为 5 页（1/3/5）、T11 之前为 8 页，见 run-008/run-003/run-005 历史证据）。
- `suye-verify.sh doctor` 输出 `doctor: PASS`。
- 首次进入沉浸模式时系统会弹一次「Viewing full screen」提示，`suye-verify.sh tap-text "Got it"` 关掉（每个安装只弹一次）。

- **打开书。** `suye-verify.sh tap-text sample`。期望：进入沉浸式阅读页（系统状态栏/导航栏消失），UI 树出现 `reader_root`、`reader_back`（阅读态顶栏：子节点 `reader_header_title` 文本为当前章标题，如 `第一章 清晨`）、`reader_content`、`reader_heading`（text `第一章&#10;清晨`）、多个 `reader_page`（每段一个：T14 起第 1 页 4 段，最后一段是「窗外的光一点点亮起来，照在书脊」，段首首行缩进 2 字）、`reader_next`、`reader_prev`、`reader_footer`、`reader_page_indicator`（T25 起为章内页码 · 全书百分比：`1/3 · 21.8%`；T25 前为全局页码 `1/6`）。
- **下一页（点击）。** `suye-verify.sh tap-id reader_next`。期望：`reader_page_indicator` 变 `2/3 · 51.4%`，`reader_page` 的 text 变为下一页（第 1 页结尾「…照在书脊」→ 第 2 页开头「上，也照在杯子里…」首尾衔接；续页不缩进），`reader_heading` 消失。
- **上一页（点击）。** `suye-verify.sh tap-id reader_prev`。期望：回到 `1/3 · 21.8%`，`reader_heading` 与 `reader_page` 原文回来。
- **下一页（滑动）。** `adb -s emulator-5554 shell input swipe 900 1200 180 1200 200`。期望：`2/3 · 51.4%`。
- **上一页（滑动）。** `adb -s emulator-5554 shell input swipe 180 1200 900 1200 200`。期望：`1/3 · 21.8%`。
- **短滑动不翻页。** `adb -s emulator-5554 shell input swipe 540 1200 440 1200 200`（100px，小于 12% 屏宽阈值）。期望：页码不变。
- **跨章。** 在第一页连续 `tap-id reader_next` 三次。期望：第 4 次（第二章首页）`reader_page_indicator` 为 `1/2 · 79.2%`、`reader_heading` 为 `第二章&#10;午后`；第三章为 `1/1 · 100.0%`、`第三章&#10;夜晚`；再翻不变。
- **全文一致（T11；T25 复验）。** 把 6 页的 `reader_page` 文本去掉空白后按顺序拼接，应等于 sample.txt 去空白与章节标题行后的正文（948 字，逐字一致，见 `run-017/text_check.py`）。
- **返回书架。** `suye-verify.sh tap-id reader_back`。期望：回到书架（`import_fab` 可见），系统状态栏恢复。
- **切换主题（T4；T15 起经工具栏设置；T18 起 5 色点）。** `suye-verify.sh tap-id reader_menu` → `tap-id toolbar_settings` 打开面板，`theme_day` / `theme_eye` / `theme_green` / `theme_sky` / `theme_night` 为五个颜色圆点（`reader-theme`）；点 `theme_day` → 背景变白、`theme_day` 在 ui.xml 中 `checked="true"`；点 `theme_night` → 深色背景、`theme_night` `checked="true"`；点 `theme_eye` → 回到米黄纸底。T18 主设置页无 `typo_close`，点 `typo_scrim` 空白区或按返回键关闭面板后截图对比。工具栏一键夜间：`reader_menu` → `tap-id toolbar_night_toggle`（按钮文案随之变为 `lastLightTheme` 标签/太阳图标）。
- **主题持久化（T4）。** 选 `theme_night` 并关闭面板 → `adb -s emulator-5554 shell am force-stop top.wlv587.suye` → `suye-verify.sh launch` → `tap-text sample`。期望：仍是夜间主题（`night.png` 与 `night-after-restart.png` 字节一致）；再开面板 `theme_night` `checked="true"`。
- **菜单态工具栏（T15）。** 证据 `verification/evidence/reader/run-011/`（`results.txt`）：`reader_menu`（中间 1/3）→ `reader_toolbar` + `reader_top_toolbar`（`reader_back`/`toolbar_bookmark_toggle`/`toolbar_bookmarks`）+ 系统状态栏出现；`toolbar_progress_text` = `n/6 · xx.x%`；`toolbar_prev_chapter`/`toolbar_next_chapter` 跳章（首末章置灰）；`toolbar_slider` 拖动松手跳页（4/6 → 6/6）；`toolbar_bookmark_toggle` 切换当前页书签（`checked="true"`）；`toolbar_toc` → `toc_panel`；`toolbar_settings` → `typography_panel`；遮罩或 `input keyevent 4` 收起回阅读态（`reader_header_title` 回来、状态栏隐藏）。
- **Proof。** 主题证据 `verification/evidence/reader/run-004/`：`eye.png`、`panel-eye.png`/`panel-eye.xml`、`panel-day.png`/`panel-day.xml`、`day.png`/`day.xml`、`panel-night.png`/`panel-night.xml`、`night.png`/`night.xml`、`night-after-restart.png`/`night-after-restart.xml`、`panel-after-restart.png`/`panel-after-restart.xml`、`screenshot.png`/`ui.xml`/`logcat.txt`/`metrics.txt`（标准证据，面板显示重启后保留的夜间选中态）。
- **Proof（T2 分页）。** `verification/evidence/reader/run-003/`：
  - `page-01.xml`…`page-08.xml` 为连续七次 `reader_next` 的 UI 树；8 页的 `reader_heading` + `reader_page` 文本去掉换行后拼接 = sample.txt 按章节排版后的全文（963 字，逐字一致、无重复无丢失）；`page-09-end.xml` 证明最后一页再翻不变。
  - `screenshot-01.png`（第 1 页：章首标题 + 正文）、`screenshot-02.png`（第 2 页：段中续页）、`prev-check.xml`、`ui.xml`/`screenshot.png`（标准证据，第 1 页）、`logcat.txt`、`metrics.txt`。
  - T2 第一版（Material 默认样式）的证据保留在 `run-002/`。
- **翻页动画（T8）。** 前提：TXT sample 已导入、进入阅读页 1/8（run-006 时版面为 T2 默认、共 8 页；T11 后为 5 页、T13 后为 6 页，页码断言按当前版面换算）。
  - 点击翻页：`tap-id reader_next` → `sleep 0.9` → `reader_page_indicator` = `2/8`；再点一次 → `3/8`；`tap-id reader_prev` 两次 → 回到 `1/8`。
  - 滑动翻页：`adb shell input swipe 900 1200 180 1200 200` → `2/8`；反向 `input swipe 180 1200 900 1200 200` → `1/8`；短滑动 `input swipe 540 1200 440 1200 200` 不翻页。
  - 最后一页：连点 7 次 `reader_next` → `8/8`，再点一次仍 `8/8`。
  - 连续翻页：连点 10 次下一页 → `8/8`、再连点 10 次上一页 → `1/8`（验证动画落定后偏移归零、正文节点存在 `reader_page`）。
  - **Proof。** `verification/evidence/reader/run-006/`：`02-click-turn-mid.png`（点击动画中间帧）、`05-swipe-mid.png`、`video/turn-click.mp4` + `video/montage.png`（录屏抽帧：第 1 页左滑出、第 2 页右滑入）、`07-continuous-after-next.xml`、`07-after-continuous.xml`、`08-after-anim-final.png`、`gfxinfo-animated.txt`，以及标准证据。
- **翻页帧率（T8 趋势数据）。** 连续 20 次点击翻页后 `dumpsys gfxinfo top.wlv587.suye`：本次模拟器 `Total frames rendered: 642`、`Janky frames: 18 (2.80%)`、p50 17ms / p90 21ms / p95 23ms（模拟器 debug 只作趋势参考，release 真机为准）。T11 release 复测：938 帧、Janky 38（4.05%）、p50 18ms / p90 27ms / p95 31ms（`benchmarks/run-003/gfxinfo-release.txt`）；T13 release 复测：308 帧、Janky 39（12.66%）、p50 17ms / p90 34ms / p95 44ms（`benchmarks/run-004/gfxinfo-release.txt`；动画从约 470ms 缩到 230ms 使总帧数下降，百分比高的主因是分母缩小，真机 60fps 待校准）。
- **EPUB 阅读（T7）。** 前提：书架已导入 `verification/fixtures/sample.epub`（书名「素页样例 EPUB」；T11 默认版面下 2 章排成 2 页，T13 段间距下仍 2 页，T7 时 3 页）。`tap-text "素页样例 EPUB"`。期望：
  - 1/2（T11 起）：`reader_heading` = `第一章&#10;晨光`；两段 `reader_page` 分别为「清晨的光落在书页上，加粗的句子、倾斜的字和带下划线的词都能看清。」和「生僻字也能注音：漢字hàn zì是书中常见的 ruby 写法。」，随后是 `reader_image` 和「图片下面还有一段正文，用来确认图文顺序：一页一句，翻页不丢字。」（截图可见粗体/斜体/下划线、`hàn zì` 小号上标）。T7 时这四块分在 1/3 与 2/3 两页。
  - `tap-id reader_next` → 2/2：`reader_heading` = `第二章&#10;夜读`，两段正文（含 strong/em 的粗体「重点」、斜体「强调」）。
  - 目录：`tap-id reader_menu` → `tap-id toolbar_toc` → `toc_item_0`「第一章 晨光」、`toc_item_1`「第二章 夜读」；点 `toc_item_0` 回 `1/2`。（T18 移除了排版面板里的 `toc_button`。）
  - 进度：force-stop → launch → 重开该书仍为 `1/2`。
  - TXT 回归（T7 时）：同样 8 页，`verification/evidence/reader/run-005/txt-pages/page-01..08.xml` 与 T2 证据 `run-003` 的 `reader_heading`/`reader_page`/`reader_page_indicator` 逐页逐字一致。
  - **Proof。** `verification/evidence/reader/run-005/`：`01-epub-first-page.png/xml`、`02-epub-page2.png/xml`、`03-epub-page3.png/xml`、`04-epub-toc.xml`、`05-epub-toc-jump.xml`、`06-epub-after-restart.xml`、`07-shelf-both.xml`、`08-txt-regression-p1.xml`、`txt-pages/`，以及标准证据。
- **覆盖式翻页（T14）。** 证据 `verification/evidence/reader/run-010/`：`results.txt`、`01-page1-para-gap.png`（行间 39px / 段间 86–87px）、`02-mid-next.png`/`03-mid-prev.png`/`04-page2.png`（四区像素误差均为 0.0，16dp 阴影带宽 42px 衰减至 0）、`page-01..06.xml`（963 字逐字一致）。
- **整页跟手翻页（T17）。** 证据 `verification/evidence/reader/run-012/`：`results.txt`、`00-reading-eye.xml`（护眼 3/6 稳态 bounds 与旧版逐像素一致）、`01-mid-drag-eye.png/.xml`（3/6 慢拖中帧：当前页页眉/页脚随页左移，静止下一页带自己的「第二章 午后」页眉与页脚）、`02-after-cross-chapter.xml/.png`（4/6 第二章）、`03-mid-drag-prev-eye.png/.xml`（上一页从左盖入）、`04-mid-drag-day.png`、`05-mid-drag-night.png`、`06-reading-night.xml`、`07-toolbar-night.xml`（菜单态顶栏/工具栏固定锚定）、`08-back-to-shelf.xml`、`09-reopen-restored.xml`、`gfxinfo-20-turns.txt`（319 帧 Janky 33 = 10.34%，p50 17 / p90 29 / p95 34 ms）。
- **连续跟手翻页（T13）。** 前提：已进 sample 阅读页 1/6，面板已关闭（scrim 会吃掉手势）。
  - 快滑：`adb shell "input swipe 900 1200 150 1200 50; input swipe 900 1200 150 1200 50; input swipe 900 1200 150 1200 50"` → `4/6`；再来两次 → `6/6`；末页再滑仍 `6/6`（阻尼）。
  - 快连点：`adb shell "input tap 980 1200; input tap 980 1200; input tap 980 1200"` → 1/6 到 4/6；左 1/3 连点 5 次 → 6/6 回到 1/6。
  - 慢拖：`adb shell input motionevent DOWN 900 1200` → 多次 `motionevent MOVE` → `motionevent UP`；拖出 >12% 屏宽翻页、拖回取消则回原页；拖动中截图可看到相邻页真实内容与 16dp 边缘投影（`mid-drag-next-chapter.png`、`mid-drag-prev-fixed.png`）。
  - 进度恢复：1/6 → 连点右 1/3 三次 → 4/6 → `am force-stop` → `launch` → `tap-text sample`，**直接** 4/6（不再闪 1/6）。
  - **Proof。** `verification/evidence/reader/run-009/`：`results.txt`（动作 + 断言逐条记录）、`page-01.xml`…`page-06.xml`（6 页正文拼接 963 字逐字一致）、`mid-drag-prev.png`/`mid-drag-prev-fixed.png`/`mid-drag-next-chapter.png`（三页缓冲与边缘投影）、`01-page-eye.png/xml`、`02-panel-default.png/xml`、`03-*` / `04-*`（主题）、`05-*` / `06-*`（改设置与重启保留）、`07-epub-*`（EPUB 回归）、`08-align-start.png`/`08-align-justify.png`（START vs JUSTIFY 逐字节相同）、`09-toc-bookmark-release.xml`（release 目录/书签抽查）。
- **T11 排版回归（2026-12-31）。** `verification/evidence/reader/run-008/`：
  - `01-empty.png/xml` 空态、`02-shelf.png/xml` 导入 sample.txt；`03-page01..05.xml` 为 5 页连续 `reader_next` 的 UI 树，拼接 963 字与 sample.txt 逐字一致；`03-page01.png` 第 1 页（段首缩进 + 胶囊返回标签）、`03-page05.png` 最后一页。
  - 排版面板：`04-typo-panel-default.png/xml` 默认 宋体/22/1.6/16/左对齐；`05-after-size24.png/xml` 字号 22→24 后 `1/6`；`06-panel-changed.png/xml` 黑体/24/1.7/12/两端对齐；`07-after-all.png/xml`、`08-after-restart.xml`、`08-panel-after-restart.png/xml` 重启后一致。
  - 迁移：`old-typography-prefs.xml`（24/20/28）→ `09-migrated-panel.xml` 变 22/1.6/16 且 prefs 写入 `defaultsVersion=2`；`custom-typography-prefs.xml`（SANS/26/20/28/JUSTIFY）→ `10-custom-migrated-panel.xml` 保留 黑体/26/两端对齐、只迁移 1.6/16。
  - 主题：`11-night.png` 与重启后 `11-night-restart.png` 字节一致。
  - 目录/书签/进度：`12-toc.png/xml`、`13-toc-jump-ch2.png/xml`（`3/5`）、`14-bookmark-1.xml`、`15-bookmark-2.xml`、`16-bookmark-jump.xml`、`17-bookmark-deleted.xml`、`18-progress-before.xml`/`18-progress-after.xml`（`2/5` 文本一致）。
  - EPUB 与长标题：`20-epub-p1.png/xml`、`20-epub-p2.png/xml`（2 页）；`22-long-title.png/xml`（42 字书名单行省略）。
  - 公版书：`21-qingbian-p1.png/xml`（情变.txt 缩进标记硬换行合并）。
  - 用户反馈三本 before/after：`run-007/before-long-title.png`、`after-long-title.png`、`before-sanguo-txt.png`、`after-sanguo-txt.png`、`after-sanguo-txt-heading.xml`、`before-hlm-epub.png`、`after-hlm-epub.png`。

- **页脚时间/电量实时刷新（T24）。** 证据 `verification/evidence/reader/run-016/`（进 sample 阅读页后不必重启）：
  - 电量：`dumpsys battery unplug` + `dumpsys battery set level 42` → 等 1.5s 截图，页脚电池图标填充条变短；逐像素对比整屏只应有页脚区域变化（本次 462 px，正文 0）。
  - 插拔电：`dumpsys battery set ac 1` → 图标出现闪电（淡填充）；`set ac 0` → 闪电消失。
  - 时间：等跨分钟（或 `settings put global auto_time 0` + `date 010106402027.00` 改系统时间），页脚时间立即变（05:19 → 05:20 → 06:40）。
  - 回前台：HOME → 改时间 → `am start -n top.wlv587.suye/.MainActivity`，页脚即最新（ON_RESUME 兑底）。
  - 不重分页：`logcat -c` 后改电量/时间，`logcat -d | grep SuyeBench` 应为 0 行，`reader_page_indicator` 页码不变。
  - 收尾：`dumpsys battery reset`、`settings put global auto_time 1`。

## Gotchas

- T24（2027-01-01）页脚时间/电量：`PageSurface` 不再收 `clockText: String`/`batteryLevel: Int`，改收 `rememberClockState(): State<String>` 与 `rememberBatteryState(): State<BatteryStatus>`，**在 `PageFooter` 内部才 `.value`**（分钟/电量变化只重组页脚，不牵涉正文与分页；三页缓冲共享同一份 State，翻页中滑出的邻页拿到同一时间）。两个播送必须用 `ContextCompat.RECEIVER_EXPORTED`：`ACTION_BATTERY_CHANGED` / `ACTION_TIME_TICK` / `TIME_CHANGED` / `TIMEZONE_CHANGED` 都是系统（from null, uid=-1）发的受保护广播，用 `RECEIVER_NOT_EXPORTED` 会被 BroadcastQueue 以 `Exported Denial` 拦掉（`logcat | grep 'Exported Denial'`，时间完全不更新、电量只在首次组合的粘性快照里）。充电判定用 `EXTRA_PLUGGED != 0` 而非 `EXTRA_STATUS`：插电未充、以及模拟器 `dumpsys battery unplug` 只改 powered 不改 status 时，status 会漏判。反注册在 `DisposableEffect` 的 `onDispose`（连同 `LifecycleEventObserver` 的 removeObserver）。
- T2（2026-12-30）版面重做为番茄式沉浸阅读页（依据用户提供的番茄截图实测）：`reader/Pagination.kt` 定义配色与样式（纸底 `#E8E3CF`、墨色 `#17140D`、暖灰 `#8C8774`；标题粗体宋体）；`ReaderScreen` 隐藏系统栏并绘制顶部返回标签、底部「页码 + HH:mm + 电量」。
- T17（2026-12-31）整页跟手：`PageSurface`（页眉安全区 + `PageContent` + 页脚安全区 + 不透明纸底 `paperColor`）放进三页缓冲各自的 `Box(fillMaxSize)`，由 `graphicsLayer.translationX` 整页位移；`clockText`/`batteryLevel` 在根节点取一次传给三页。**手势层（`reader_content` + 三个 1/3 热区）必须放在纸张层之后（z 序在上）**：放到纸张层下面时 ui.xml 里 `reader_content`/`reader_menu`/`reader_prev`/`reader_next` 的 bounds 会被裁到首个正文段底部（y=559 而非 273），tap 坐标也随之偏移；页眉/页脚在手势层 padding 之外仍可直接点。投影色：浅色 `Color.Black 16%`、夜间 `Color.Black 45%`（夜间纸底 `#141312` 上 16% 只压暗 1 级、几乎不可见）。滑动中帧的无障碍树会同时列出两页各自的 `reader_header_title`/`reader_footer`（下一帧静止页 + 当前页被平移），断言稳态单页时用静止后的 XML。
- T18（2026-12-31）番茄截图对齐：三张番茄参考图（阅读/目录/设置）驱动的覆层重构，**零 Scrim 渐变、零 1dp `seamColor` 描线、零面板阴影**；`typo_scrim` 只在面板打开时作为透明空白点击区入树（无背景色）；`paperColor = theme.effectivePaper(customPaperArgb)` 统一用于正文、顶栏、底栏、目录、设置；自定义纸色仅在浅色主题生效（夜间锁定深色纸底 #141312）；`bambooTexture && !theme.isDark` 才在 `PageSurface` 右上/左下画 3 笔轻量竹叶角纹；`settingsSubPage` 子页在 `panel == NONE` 时复位 MAIN；`brightness` 用 `window.attributes.screenBrightness`（-1 为系统默认，`DisposableEffect` 退出时复位），`keepScreenOn` 用 `FLAG_KEEP_SCREEN_ON`（退出清除）；`BackHandler` 在设置子页先回 MAIN 再关面板。三主题截图与像素采样见 `verification/evidence/reader/run-013/results.txt`。
- T14（2026-12-31）覆盖翻页与段间距：段间距改 `paragraphGapDp = settings.fontSizeSp.dp`（1em），`PageContent` 根 Column 须加 `.background(theme.paper)` 否则两页重影；`PageContent` 补段间 `Spacer(height = paragraphGap)`，`Pagination.addText` 去掉 `!headingPending`。`pointerInput` key 不含 `index`（防 commit 重启吞手势），`onDragStart` 若 `turnTarget >= 0 && turnTarget != curIndex()` 先 `commitTurn(turnTarget)`（单手势 `offset ∈ [-1,1]` 下保连滑不丢页）。已知：模拟 `input motionevent` 在屏幕 `x≥~1017` 起手会触发系统边缘手势；正文 `BoxWithConstraints` 在 `padding(horizontal = sideInset)` 内，拖动时纸边与文字会在左右边距处被裁切（T13 遗留，像素核验需扣除 `sideInset = 18dp = 47px`）。
- T13（2026-12-31）翻页（已被 T14 取代几何与多页手势）：`MainActivity.kt` 的 `ReaderScreen` 用 `offset`（单位页，负=向左滑=下一页）、`turnTarget`、`animJob`；`slot(i)=(i-index+offset)*turnWidthPx`，`index±1` 邻页用 `key(i)` 常驻屏外；`dragBy` 1:1 跟手（首页/末页越界 30% 阻尼），`releaseTurn` 按 600dp/s 或 12% 屏宽决定多页位移（`floor/ceil/roundToInt`），`settleTo` 用 tween 230ms + 每多一页 110ms（上限 420ms，FastOutSlowInEasing）；拖动/点击都会 `animJob.cancel()` 后从当前 `offset` 续滑。T8 的 `reader_turn_from`/`reader_turn_to` 句柄不再产生。T13 之前「动画期间忽略点击」的限制已取消。
- T13（2026-12-31）段间距（T14 改为 1em）：`paginateChapters(paragraphGapPx)`，`paragraphGapPx = fontSizeSp × 0.5dp`（22sp 时 11dp）；T14 补回渲染侧 `Spacer` 并去掉 `!headingPending`。左右 `sideInset = (marginDp + 2).dp` 两边相同（满行右缘剩余约 14px 是行宽除不尽一个全角字）。
- T11（2026-12-31）起默认排版：正文 22sp / 行高 1.6 / 边距 16dp / 左对齐；段首首行缩进 2 字（`ReaderParagraphIndent = TextIndent(firstLine = 2.em)`，`PageItem.Text.indentFirstLine`），续行与续到下一页的切片不缩进；旧的整块左缩进 `bodyInsetDp`/`ReaderBodyInset` 已删除。默认值迁移靠 `reader_typography` 里的 `defaultsVersion=2`（只替换仍等于旧默认 24/20/28 的项）。
- 章节标题拆成两行（「第一章」小号 +「清晨」大号，`reader_heading` 在章首页存在、其余页不存在）；`ChapterHeadingRegex` 会吞掉序号后的 `：:、．.-—`（「第一回：宴桃園…」主标题不带冒号）。
- 顶部返回标签（T11）：胶囊 `theme.ink` 9% 底 + Canvas chevron（2dp 圆头）+ 14sp 墨色书名，`maxLines=1` 省略；`displayTitle()` 去掉【…】宣传副标题；顶部 padding 40dp，内容区顶部留白 24dp、底部 44dp（`heightPx` 按 24+44 扣减）。**T15 起改为双态顶栏**（阅读态弱化「‹ 当前章节标题」无胶囊；菜单态 `reader_top_toolbar`），见 `docs/adr/0007-dual-state-topbar-and-bottom-toolbar.md`。
- 阅读页稳定句柄（T15；T18 增 `toolbar_search`）：`reader_root`、`reader_back`（阅读态在左上，子节点 `reader_header_title` = 当前章标题；菜单态在 `reader_top_toolbar` 内）、`reader_header_title`、`reader_content`、`reader_heading`（章首标题，仅章首页）、`reader_page`（当前页正文，每段一个节点）、`reader_next`（右侧 1/3 点击区）、`reader_prev`（左侧 1/3 点击区）、`reader_menu`（中间 1/3，呼出工具栏）、`reader_footer`、`reader_page_indicator`（T25 起为 `章内页码/章内总页数 · 全书百分比%`，如 `1/3 · 21.8%`）、`reader_top_toolbar`、`toolbar_search`、`toolbar_bookmark_toggle`、`toolbar_bookmarks`、`reader_toolbar`、`toolbar_progress_text`（T25 起为 `xx.x%`）、`toolbar_prev_chapter`、`toolbar_slider`、`toolbar_next_chapter`、`toolbar_toc`、`toolbar_night_toggle`、`toolbar_settings`。
- 系统全屏提示「Viewing full screen」只在该安装首次出现，需先 `tap-text "Got it"`；之后不再弹。
- 中间 1/3 点击（`reader_menu`）：T15 起呼出工具栏 `reader_toolbar`（`panel = TOOLBAR`）；排版面板改由 `toolbar_settings` 进入。`panel != NONE` 时 `LaunchedEffect(panel, theme)` 显示状态栏（夜间主题 `isAppearanceLightStatusBars = false`），`panel == NONE` 时隐藏；`BackHandler` 先收起面板。滑动阈值 12% 屏宽或 600dp/s（T13；T8/T11 为 56dp）。
- T4（2026-12-30）主题：`reader/ReaderTheme.kt`（EYE 护眼 `#E8E3CF`/DAY 日间 `#FFFFFF`/NIGHT 夜间 `#141312`，SharedPreferences `reader_theme`）；正文/标题/顶栏/页脚/面板颜色都随主题变。主题芯片的选中态用 semantics `selected`，在 ui.xml 里显示为 `checkable="true" checked="true"`（不是 `selected="true"`）。重置主题：`adb -s emulator-5554 shell run-as top.wlv587.suye rm -f shared_prefs/reader_theme.xml` 后 force-stop 重启。
- 进度恢复要用 `adb -s emulator-5554 shell am force-stop top.wlv587.suye` 后 `suye-verify.sh launch` 验证（T5 才做进度持久化，T2 重进书从第一页开始）。
- 帧率以 release 构建真机数据为准；模拟器 debug 的 gfxinfo 只作趋势参考。
- T7（2026-12-30）分页重写为「内容项列表」模型：`reader/Pagination.kt` 的 `ReaderPage.items: List<PageItem>`（`PageItem.Text` 富文本段落 / `PageItem.Image` 插图）；T11 起 TXT 也是每段一个块（`Document.toReaderChapter()`）。EPUB 章节由 Rust `parseEpub` 输出块（段落 run + 图片），Kotlin `toReaderChapter(rubyFontSizeSp)` 转成 AnnotatedString；图片尺寸经 `LibraryStore.epubImageSize`（BitmapFactory 只读头）读取后等比缩放到版心宽、上限为版心高。
- 同页可能有多段 `reader_page`（TXT / EPUB 都是每个段落一个 Text）；续到下一页的段落切片不缩进（`indentFirstLine = line == 0`）。
- T11（2026-12-31）Rust 硬换行合并：`suye-core/src/lib.rs` 的 `detect_layout` 把「紧跟在不以句末标点结尾、≥8 字的行之后的非缩进行」计为续行，续行占非空行 ≥30%（非空行 ≥4）判硬换行；≥2 行缩进标记（全角空格/两个半角空格/制表符）走 `HardWrapIndent`（缩进行或空行另起一段），否则 `HardWrapBlank`（空行分段）。EPUB 的 `walk` 对含换行的文本节点调用 `hard_wrapped_paragraphs`，把 Gutenberg「整章单 `<p>`」拆回多段。一行一段的普通 TXT（sample.txt、large-10mb.txt）实测续行占比 0%–1%，不受影响；常见公版书 69%–95%。细节见 `docs/adr/0004-paragraph-indent-and-hard-wrap.md`。
- EPUB 解析细节见 `docs/adr/0001-epub-parse-and-render.md`。
- T8 动画在 `ReaderScreen` 内用 `Animatable<Float>` + `graphicsLayer { translationX }`：拖动时当前页跟手、相邻页从另一侧滑入；松手后从拖动位移续滑（spring 到 `-step * widthPx`），点击则从 0 滑到目标。动画结束后必须先复位 `animBase/animTarget` 再 `animOffset.snapTo(0f)`，否则新页会带着终点位移渲染成空白页（已踩坑并修复）。`reader_page` 在动画中间帧可能短暂出现两个（旧页+新页），静止后只剩当前页。
- T25（2027-01-01）视窗懒分页（替代 T9/T13 全书分批分页）：
  - 只维护 `windowCenter ± 1` 章的页表，`recenter` 在跨章落定后平移窗口、按章节复用旧页表、最多补分 1 个新章。
  - `settleTo` 通过页身份 `(chapterIndex, startOffset)` 查找目标，不保存固定整型索引；`commitTurn` 落定到相邻章时才调用 `recenter` 并更新 `pageIndex`。
  - `.pointerInput(widthPx, heightPx, settings)` 不再以 `pages.size` 为 key，防止窗口平移时重置手势识别。
  - `SuyeBench` 打点不再输出 `paged` 行，首屏完成即打完 `click`/`parse`/`first-page`。历史全书后台分页记录见 T9 (`docs/adr/0003-incremental-pagination.md`)。
- T26（2027-01-01）大 EPUB 流式按需读取 + 插图缓存上限（`docs/adr/0009-streaming-epub-io.md`）：
  - 导入：`LibraryStore.importBook` 用 `openInputStream(uri).copyTo(output)` 流式落盘 `source.bin`，EPUB 解析走 Rust `parseEpubFromPath(source.absolutePath)`（`Epub::open`，不整包读入内存）；TXT 不变。373MB《降魔修心：彩绘西游记》可导入（无 OOM）、打开 `parse 17–49ms / first-page 66–218ms`、插图正常。
  - 读图：`LibraryStore.readEpubImage` → `readEpubImageFromPath(path, href)`，每次只解压指定图片 entry。
  - 插图缓存：`ReaderScreen` 的 `imageCache` 为 `EpubImageCache`（`MainActivity.kt`，`mutableStateMapOf` + `ArrayDeque` 访问序，解码字节上限 `width*height*4` 累计 32MB，`get` 命中移队尾、`put` 超限淘汰最旧、至少留 1 张）；修复前连翻 40 页 PSS 156→237MB 单调上涨，修复后连翻 80 页稳定 147–174MB。
  - T27（2027-01-01，v0.1.15）：SVG `<image href / xlink:href>` 也识别为图片块（`epub.rs` `walk` 的 `"img" | "image"` 分支；`attrs()` 按本地名取 `href`，兼容带命名空间的 `xlink:href`）。jiangmo 封面页 `cover_page.xhtml` 现在首屏显示封面图（`reader_image` [375,510][704,1917]，标题仍是默认「第1节」），证据 `verification/evidence/reader/run-019/`；修复前首页为空「第1节」（run-018）。
- 历史参考（T9，已被 T25 取代）：原 `LauncherEffect` 每批 16 章后台分页并输出 `paged` 打点，10MB/372 章约 3.1–6.6s 补齐全书页表；T25 起已彻底移除。
- logcat `SuyeBench` 打点（release 保留）：`click` / `parse` / `first-page`（T25 前还有 `paged`），基准采集见 `features/benchmarks.md`。
- T28（2027-01-01）TXT 懒解析 / 图片头：`ReaderScreen` 的 `chapters` 不再是一整本 `List<ReaderChapter>`，而是 `LazyChapters(titles, charCounts, loader)`——`get(i)` 懒解析并按章 `HashMap` 缓存，`resolve(from,to)` 只给分页窗口取章；目录/工具栏/书签/页脚只用 `titles`/`charCounts`，不要调用 `get` 之外的东西（会把整本拉回来）。TXT 的 loader 是 `store.readTxtChapter(book.id, it).toReaderChapter()`（Rust 侧有 `TXT_CACHE`，同一本连续取章不读盘；缓存只留最近一本，返回书架时旧书 `readBookStats` 可能把它换出，无碍正确性）。EPUB 仍整本解析（章节标题在 XHTML 里）再包进 `LazyChapters`。`epubImageSize` 先读 64KB 头；头部解析失败（`head == null` 或宽高为 0）才回退 `readEpubImage` 整图。`SuyeBench` 的 `parse` 打点语义变为「建索引」；`parse_txt` / `read_epub_image` 整本/整图 FFI 仍保留（单测与整本对照用），Kotlin 不再调用 `parseTxt`。
