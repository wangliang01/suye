# 素页（SuYe）— Agent 工作约定

免费、无广告的开源 Android 电子书阅读器。范围与决策见 `交接文件.md`，依据见 `2026-12-30-讨论记录.md`。

## 当前状态（2026-12-31）

- 已就绪：git + GitHub 公开仓库（wangliang01/suye）、Android Compose 骨架、验证环境（AVD `suye_api33` + `.agent/skills/verify-suye`）。
- T1 完成（issue #2）：Rust core（`suye-core`，UniFFI 0.33）解析 TXT（编码识别 + 章节切分）→ Kotlin 经 UniFFI 调用 → 系统文件选择器导入 → 书架列表 → 阅读页；书库持久化（`filesDir/library/<id>/`）。
- T2 完成（issue #3）：阅读页为番茄式沉浸版面（隐藏系统栏；纸底 `#E8E3CF`、宋体正文 24sp/行高 48sp、左对齐、正文左缩进 2 字、章首标题拆「第一章」+「清晨」两行、顶部「‹ 书名」、底部「页码 + 时间 + 电量」）；Compose `TextMeasurer` 按可用宽高分页（`reader/Pagination.kt`），点击左右 1/3 或左右滑动翻页（阈值 56dp），可跨章；句柄 `reader_back`/`reader_content`/`reader_heading`/`reader_page`/`reader_next`/`reader_prev`/`reader_page_indicator`。（T11 起默认排版改为 22sp/1.6/16dp + 段首缩进 2 字、顶部胶囊返回标签，见 T11。）
- T3 完成（issue #4）：阅读页点中间 1/3 弹出排版设置面板（字体宋体/黑体、字号 16–32、行距 1.4–2.4、边距 16–40dp、对齐左/两端），即时重排，SharedPreferences `reader_typography` 持久化；`reader_menu` 用 pointerInput 手势（clickable 会让正文节点从无障碍树消失）。
- T4 完成（issue #5）：阅读主题 护眼/日间/夜间（`reader/ReaderTheme.kt`，SharedPreferences `reader_theme`）；面板顶部「主题」三芯片即时切换（选中态 ui.xml 显示 `checked="true"`），重启保留。
- T5 完成（issue #6）：目录与进度记忆（`reader/Progress.kt`；SharedPreferences `reader_progress`，每本书 `bookId -> "章节:字符偏移"`）；排版面板右上「目录」→ `TocPanel`（`toc_item_<i>`，当前章粗体）点击跳到该章首页；`ReaderPage.startOffset` 支撑重新分页后按偏移恢复最近页；翻页/跳章即写进度，force-stop 重启回到原页。
- T6 完成（issue #7）：书签（`reader/Bookmarks.kt`，SharedPreferences `reader_bookmarks`，每本书 `bookId -> "章节:偏移;..."`）；排版面板右上「书签」→ `BookmarkPanel`（`bookmark_toggle` 添加/取消当前页、条目 `bookmark_item_<i>` 点击跳转、`bookmark_delete_<i>` 删除），重启保留。
- T7 完成（issue #8）：EPUB 导入与阅读。Rust `suye-core/src/epub.rs`（rbook 0.7.13 + scraper 0.29）`parse_epub` / `read_epub_image` 输出章节→段落 run（粗/斜/下划线/ruby）+ 图片块；固定版式 EPUB 返回 `UnsupportedFixedLayout`，导入 Toast「导入失败：不支持固定版式 EPUB」；`LibraryStore.importBook` 按扩展名分派；`reader/Document.kt` + 重写的 `Pagination.kt`（`PageItem.Text|Image`）分页；`reader_image` 句柄；素材 `scripts/make-epub-fixtures.py`。决策见 `docs/adr/0001-epub-parse-and-render.md`。
- T8 完成（issue #9）：翻页动画（横向滑动式）。`Animatable<Float>` + `graphicsLayer` 平移：拖动时当前页跟手、相邻页从另一侧滑入，松手从拖动位移续滑（spring），点击从 0 滑到目标；动画结束提交 `pageIndex` 后归零偏移。句柄 `reader_turn_from`/`reader_turn_to`（动画中）。模拟器 debug gfxinfo 连续 20 次翻页：Janky frames 2.80%（18/642）、p50 17ms / p90 21ms / p95 23ms（仅趋势参考，release 真机为准）。证据 `verification/evidence/reader/run-006/`。
- T9 完成（issue #10）：release 签名构建（`keystore.properties` + `keystore/` 本地不入库）、LICENSE（AGPL-3.0）、README（下载/截图/技术亮点/基准）、GitHub Release `v0.1.0`（附件 `suye-0.1.0.apk`，16,384,301 bytes）；基准（模拟器 release）：冷启动 693/631/600ms（中位 631ms）、阅读页 PSS 61,470KB（sample）/119,467KB（10MB）、20 次翻页 gfxinfo 3.93% janky（p50 17ms）、打开 10MB TXT 首屏 377ms（冷进程）/321ms（重开）、27,801 页约 3.1s 后台补齐。大书改为分批分页（首章同步 + 每批 16 章后台补齐，`docs/adr/0003-incremental-pagination.md`）；logcat `SuyeBench` 打点 `click/parse/first-page/paged`。ReadEra 同机对比未测（x86_64 模拟器装不上，仅 arm64 原生库），记录在 `verification/evidence/benchmarks/run-001/readera-attempt.txt`。证据 `verification/evidence/benchmarks/run-001/`。
- T10 完成（issue #11）：书架页从 Material 默认风格改为纸墨风封面网格（frontend-design 审核后实现）。`BookshelfScreen`：顶栏大标题「素页」+「书架 · N 本」+ 墨色胶囊「导入」按钮（保留 `import_fab`）；`LazyVerticalGrid` 3 列（`book_list`、`book_item_<uuid>`）；每本一张排版封面（纸色按书名散列于 6 种低饱和纸色、宋体书名居中且按最长单词自适应字号 `coverTitleSize`、细线内框、朱砂「素」印），封面下「书名 + TXT/EPUB · 读到第 N 章 / 未读」（读 `reader_progress`）；空态为线描书页 + 原两句文案。v0.1.1（versionCode 2）release 已发布（`suye-0.1.1.apk`，16,400,685 bytes，sha256 `ab318846…`），冷启动复测 530/571/544ms（中位 544ms），证据 `verification/evidence/bookshelf-import/run-004/`、`verification/evidence/benchmarks/run-002/`。
- T11 完成（issue #13，v0.1.2）：按用户真机反馈 + impeccable 设计评审（30/36，`acceptable`，快照 `.impeccable/critique/`）重做阅读页顶栏与排版。① 返回标签改为胶囊（`theme.ink` 9% 底 + Canvas chevron + 14sp 墨色书名单行省略，`displayTitle` 去掉【…】副标题），保留 `reader_back`；内容区顶部留白 84→24dp。② 默认排版收紧为 22sp / 行高 1.6 / 边距 16dp（`TypographySettings`，边距范围 12–40），`defaultsVersion=2` 迁移只替换仍等于旧默认 24/20/28 的项；去掉整块左缩进 `bodyInsetDp`，改为段首首行缩进 2 字（`ReaderParagraphIndent = TextIndent(firstLine = 2.em)`，`PageItem.Text.indentFirstLine`，TXT 每段一块 `Document.toReaderChapter`）；`ChapterHeadingRegex` 吞掉「第一回：」的前导分隔符。③ Rust 硬换行合并：`parse_txt` 用 `detect_layout`（续行占比 ≥30% 且上一行 ≥8 字、不以句末标点结尾）识别硬换行，按缩进标记/空行分段并合并续行（`HardWrapIndent` / `HardWrapBlank`）；`epub.rs` 文本节点复用 `hard_wrapped_paragraphs`（Gutenberg EPUB 整章单 `<p>` 拆回多段）。回归（`verification/evidence/reader/run-008/`）：sample.txt 5 页拼接 963 字逐字一致、排版面板默认/修改/重启保留/迁移、主题、目录、书签、进度恢复、EPUB 样例 2 页、情变.txt（缩进标记硬换行）；用户截图三本 before/after 在 `run-007/`。基准（`verification/evidence/benchmarks/run-003/`）：10MB TXT 冷开首屏 645ms / 重开 311ms、13,656 页后台补齐 4.6s、PSS 10MB 101,950KB / sample 66,206KB、20 次翻页 janky 4.05%、冷启动 8 次中位 730ms、APK 16,404,949 bytes（sha256 `bda89270…`）。
- T13 完成（issue #14，v0.1.4）：真机反馈 + `fanqie-reader-ux` 规范驱动的阅读页体验重做，决策见 `docs/adr/0005-continuous-page-turn-and-typography.md`。① 三页常驻的连续跟手覆盖翻页：`offset`（单位页，负=下一页）、`turnTarget`、`animJob`；`slot(i)=(i-index+offset)*turnWidthPx`，邻页 `index±1` 常驻屏外、16dp 边缘渐变投影；拖动 1:1 跟手（首页/末页 30% 阻尼）、`releaseTurn` 按 600dp/s 或 12% 屏宽阈值多页判定、`settleTo` tween 230ms（多页最多 420ms，FastOutSlowInEasing）可打断续滑；快速连滑/连点不丢页。T8 的 `reader_turn_from`/`reader_turn_to` 句柄不再产生。② 首次组合即落进度页：首屏同步分锚点章，其余章节前后补齐；向前补页时 `pageIndex`/`turnTarget` 平移 `front.size` 并取消动画。③ 段间距 `fontSizeSp * 0.5dp`，左右 `sideInset=(marginDp+2).dp` 对称；sample.txt 5→6 页（963 字逐字一致）。④ 排版面板重做：标题行（书签/目录/完成）+ 实时预览 + 并列选项（主题/字体/对齐）+ 步进器（字号/行距/边距），底部留白 40dp；新句柄 `theme_eye/day/night`、`typo_font_serif/sans`、`typo_align_start/justify`、`typo_size_dec/inc/value`、`typo_lineheight_dec/inc/value`、`typo_margin_dec/inc/value`、`bookmark_button`、`toc_button`、`typo_close`（旧 `typo_font`、`typo_align_toggle` 移除）。默认对齐 START：像素级实测纯中文下 START 与 JUSTIFY 渲染逐字节相同，未发布的 v3/v4 迁移已删，`defaultsVersion` 仍为 2。回归证据 `verification/evidence/reader/run-009/`；基准 `verification/evidence/benchmarks/run-004/`（冷启动中位 584ms、PSS 63,104/97,113KB、10MB 首屏 674ms、14,499 页 5.2s、20 次翻页 308 帧 Janky 12.66% 主因是动画变短分母缩小、APK 16,535,345 bytes sha256 `a09c1c38…`）。
- T14 完成（issue #15，v0.1.5）：按用户真机反馈重做覆盖式翻页与段间距，决策见 `docs/adr/0006-overlay-page-turn-and-1em-paragraph-gap.md`。① 覆盖式翻页（单手势 `offset ∈ [-1, 1]`，一次手势最多翻一页）：图层下→上 = `next → cur → prev`，每张纸 `.background(theme.paper)` 不透明底；左滑 `cur` 滑出露出 `next`、右滑 `prev` 从左盖入静止 `cur`；右缘 16dp 渐变投影（黑 16% → 透明）挂动页右缘外侧。② 修复快速连滑丢页：`pointerInput` key 去掉 `index` + `curIndex()` 读最新页号，且 `onDragStart` 在 `animJob.cancel()` 后若 `turnTarget >= 0 && turnTarget != curIndex()` 先 `commitTurn(turnTarget)` 再起新手势。③ 段间距改为 1em（22sp→22dp，行高 1.6 不变）；修复 `Pagination.addText` 去掉 `!headingPending` 与 `PageContent` 漏加段间 `Spacer` 两处 bug。回归（`verification/evidence/reader/run-010/`）：中间帧四区像素误差均为 0.0、阴影宽 42px 线性衰减到 0、6 页文本 963 字逐字一致、50ms 连滑 3 次→4/6 再 2 次→6/6、混合手势与重启恢复通过。基准（`verification/evidence/benchmarks/run-005/`）：APK 16,535,345 bytes（sha256 `69ddb67d…`）、PSS 63,157 / 99,417 KB、10MB 冷开首屏 714ms / 重开 355ms（15,516 页）、20 次翻页 308 帧 Janky 33（10.71%，p50 17 / p90 28 / p95 32 ms）；冷启动受当时宿主内存偏紧影响中位 1010ms（同环境对照 v0.1.4 中位 1115ms，见 `env-note.txt`）。
- T15 完成（issue #16，v0.1.6）：按 `fanqie-reader-ux` 全量对齐阅读页工具栏，决策见 `docs/adr/0007-dual-state-topbar-and-bottom-toolbar.md`。① 双态顶栏：阅读态（`panel==NONE`）左上弱化「‹ 当前章节标题」纯文字无胶囊（`reader_back` 返回书架，`reader_header_title`）；菜单态 `reader_top_toolbar`（`statusBarsPadding` + 42dp，高对比 ‹ + `toolbar_bookmark_toggle` 朱砂实心书签 + `toolbar_bookmarks`）。系统栏随 `panel != NONE` 显示/隐藏（`LaunchedEffect(panel, theme)`，夜间 `isAppearanceLightStatusBars=false`），`BackHandler` 先关面板。② 底部三段式 `reader_toolbar`：进度行（章名 + `toolbar_progress_text` `n/N · xx.x%`）/ `toolbar_prev_chapter` \| `toolbar_slider`（自定义 3dp 轨道 + 16dp 圆点，`SliderState`，松手跳页）\| `toolbar_next_chapter` / `toolbar_toc`·`toolbar_night_toggle`（一键夜间，记住 `lastLightTheme`，月亮/太阳图标）·`toolbar_settings`（Aa → 排版面板）。③ `reader_menu`（中间 1/3）改呼出工具栏（`ReaderPanel.TOOLBAR`），排版面板经 `toolbar_settings` 进入；`toggleCurrentBookmark`/`jumpToPage`/`jumpToChapter` 提为共用函数；`BoxWithConstraints` 改为全屏根（`topHeaderHeight=80.dp + contentTop=24.dp`，分页高度与 T14 等价，sample 仍 6 页）。验证 `verification/evidence/reader/run-011/`（阅读态两章 / 工具栏护眼 / 书签切换 / 夜间 / 重启保留 / 设置面板 / 滑块 / T14 翻页回归），基准 `verification/evidence/benchmarks/run-006/`（APK 16,551,725 bytes sha256 `bf29fc87…`、PSS 63,856 / 103,480 KB、10MB 冷开首屏 663ms / 重开 325ms、309 帧 Janky 35 11.33%、冷启动中位 926ms 环境偏慢）。
- T16 unslop（v0.1.7）：阅读页覆层去 DEMO 感。① 纯垂直滑动转场：`AnimatedVisibility` + `slideInVertically/slideOutVertically`（±fullHeight，`tween(240, FastOutSlowInEasing)`，无 fadeIn/fadeOut），顶栏（阅读态标题 `reader_header_title` + 菜单态 `reader_top_toolbar`）从上方滑入/滑出，工具栏与排版/目录/书签面板从下方滑入/滑出；状态反转即打断。② 遮罩：`scrimProgress` `animateFloatAsState(0↔1, 240ms)`，浅色主题用 `theme.ink` 垂直渐变 5%→10%（工具栏）/ 8%→18%（面板），夜间用纯黑；仅 `scrimProgress > 0` 时进入组合（常驻会挡住无障碍树里的 `reader_content` 等句柄）。③ 面板骨架：`TypographyPanel` 增「翻页/手势」（仿真/覆盖/平移/上下/无动画，覆盖为 checked 禁用态）+ 手势说明、「自动阅读」（`typo_auto_read_disabled` 文案「本地 v1 暂不启用」）、「更多/版面细节」（`typo_comments_disabled`/`typo_more_disabled`），整列 `verticalScroll`；`PanelButton` 加 `enabled`（禁用 0.55 alpha，选中项保持满对比）。④ `TocPanel` 选中态：圆角高亮底（ink 7% / 夜间 16%）+ 左侧 4dp 竖条 + `AnnotatedString` 章号 12sp 弱化 / 标题 15sp 主层级（去掉 Bold），`LazyListState.animateScrollToItem(currentChapter)` 自动定位。⑤ 融边：顶栏/工具栏内缘 1dp `seamColor()`（ink 8% / 夜间 18%），面板 `BorderStroke(1.dp, seamColor())` + `shadowElevation 6.dp`、底色 `theme.paper`，预览卡 `theme.panel` + 1dp 描边。证据 `verification/evidence/typography/run-015/`（三主题面板/目录、双态顶栏、拖拽取消/翻页回归、gfxinfo 319 帧 8.15%）、`verification/evidence/toc-progress/run-002/`（372 章大书目录自动滚动）。
- T17 完成（v0.1.7，GitHub Release `v0.1.7` 附件 `suye-0.1.7.apk`，16,568,109 bytes，sha256 `fbdec952…`）：整页跟手翻页（用户 /unslop 反馈「只有正文在动，像在固定框里刷内容」）。① 新增 `PageSurface`：每页把页眉安全区（‹ 章名，`reader_back`/`reader_header_title`）+ `PageContent` + 页脚（`reader_footer`/`reader_page_indicator`/时钟/电量）+ 不透明 `theme.paper` 底放进同一个可位移容器；三页缓冲 next→cur→prev 各自带自己的页码与章名（`clockText`/`batteryLevel` 提到根节点），跨章时邻页带自己的页眉/页脚参与预览；删去原固定阅读态页眉与静态 footer。翻页动画（`offset`/`turnTarget`/`tween(230ms)` 可打断、分页）未改。② 手势层（`reader_content` + 三个 1/3 热区）保持固定内容区几何并移到纸张层之后（z 序在上）——放下面时 ui.xml 里 `reader_content`/`reader_menu` bounds 会被裁到首段文本底部（y 559 而非 273）。③ 投影 alpha 仍随拖动比例，颜色主题化：浅色 16% 黑、夜间 45% 黑（`#141312` 上 16% 只压暗 1 级不可辨）。菜单态 `reader_top_toolbar` [0,0][1080,241] 固定锚定并整块盖住页眉，双态顶栏语义不变。证据 `verification/evidence/reader/run-012/`（三主题滑动中帧、跨章 3/6↔4/6、上一页盖入、双态顶栏、返回/重开恢复、页缘阴影像素采样、gfxinfo 3 轮 Janky 9.38–10.34% vs T16 8.15%）；release 基准 `verification/evidence/benchmarks/run-007/`（冷启动中位 928ms、PSS 61,299 / 114,036 KB、10MB 首屏 733ms/重开 406ms、全书分页 4.79s/4.36s、gfxinfo 7 轮中位 19.33% 且同日 v0.1.6 对照 3 轮 9.72–29.28% 波动大，待真机校准）。
- 下一步：v1（#1）ticket #2–#16 已全部完成；v0.1.7 已发布（T16 unslop + T17 整页跟手）；待真机项见 issue「真机基准校准与 ReadEra 同机对比」（v0.1.7 模拟器翻页 gfxinfo 中位较 v0.1.6 偏高且噪声大，需真机复测）。

## 技术基线

- 包名 `top.wlv587.suye`；Kotlin + Jetpack Compose；Rust core（`suye-core/`）经 UniFFI 0.33 桥接，Kotlin 绑定生成在 `app/src/main/java/uniffi/suye_core/`，.so 在 `app/src/main/jniLibs/{x86_64,arm64-v8a}/`
- AGP 9.5.3（内置 Kotlin，不再应用 kotlin-android 插件）/ Kotlin 2.2.10 / Compose BOM 2026.12.00 / Gradle 9.9.4
- compileSdk 37.2（`compileSdk { version = release(37) { minorApiLevel = 2 } }`）、minSdk 24、JDK 17；JNA 5.19.1（UniFFI Kotlin 运行时依赖）
- 构建 APK：`./gradlew :app:assembleDebug`；构建 Rust core（测试 + 绑定 + 交叉编译）：`scripts/build-rust.sh`（Windows 上依赖 MSVC link.exe + Windows SDK lib，脚本内已设默认路径）
- Rust 测试：`cd suye-core && cargo test`（需要同样的 MSVC/SDK 环境，直接跑 `scripts/build-rust.sh` 会先跑测试）
- 协议：AGPL-3.0

## 验证（改代码前后必看）

- 验证技能：`.agent/skills/verify-suye/SKILL.md`；功能地图：`.agent/skills/verify-suye/features/README.md`
- 一键驱动：`.agent/skills/verify-suye/scripts/suye-verify.sh <doctor|emulator-start|build|install|launch|wait-ui|dump-ui|screenshot|tap-id|tap-text|toast-text|evidence|cleanup>`
- 证据：`verification/evidence/<feature>/<run-id>/`；清理不删证据；未实现的功能不要写成已验证
- 验收硬指标（Q12）：冷启动 < 1s、阅读页 PSS < 150MB、翻页 60fps、APK < 20MB、打开 10MB TXT < 1s（release 构建、中端真机为准）
- UI 的稳定句柄用 Compose `testTag`（根节点已设 `testTagsAsResourceId = true`）

## UI 与设计

- UI 参考番茄小说（用户 2026-12-30 指示：做得不错）。
- 用设计/审美类 skill（如 frontend-design）对逻辑与 UI 做审核、验收，保证确实达到目标。

## 协作

- 用户不在时，需要确认的事项按推荐方案自主推进，并在汇报中写明所选方案（用户 2026-12-30 授权）。

## Agent skills

### Issue tracker

Issues and specs live in GitHub Issues (gh CLI). See `docs/agents/issue-tracker.md`.

### Triage labels

Default five canonical labels: `needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: `GLOSSARY.md` + `docs/adr/` at repo root. See `docs/agents/domain.md`.
