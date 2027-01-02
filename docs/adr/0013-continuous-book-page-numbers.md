# ADR 0013：全书连续页码（段页数账本 + 空闲渐进统计）

- 状态：已采纳（2027-01-02，T33）
- 背景：T25 视窗懒分页后，页脚显示「章内/段内页码/段内总页数 · 全书百分比」（超长章再加 `段 n/N · ` 前缀，如 `1/3 · 21.8%`、`段 1/315 · 1/27 · 0.0%`），
  不是用户要的番茄式**全书连续页码** `1074/2559`（无百分比、无段号、跨章不重置）。困难在于：
  - 恢复 T9 的后台全书分页会把 10MB/372 章整本排完（6.4–6.6s 后台 CPU、~11.2MB 页表堆、首屏被拖到 1.07–1.63s，被 T25 取代的原因）；
  - 用户明确要求「修复的同时不要影响速度」。

## 候选方案

1. **恢复全书页表（T9 方案）**：精确，但重新引入 6.6s 后台分页与页对象常驻内存，首屏/翻页路径回到旧问题。否决。
2. **纯按字符比例估算虚拟页码**：O(1)、零后台成本，但总页数不等于真实分页结果，跨章/目录/滑块定位后页码会漂移，到最后也收敛不到真实值。否决。
3. **段页数账本 + 估算兜底 + 空闲渐进统计（采纳）**：把全书分页段表里每段只记一个整数「页数」（`-1` 未知，10MB 大书 372 段 ≈ 1.5KB，不持有页对象）。
   - 当前窗口（当前段 ± 1 段，整段分页）里的段直接写入实测页数；
   - 其余未知段先按打开时首屏窗口实测的「每页字符数」估算总页数；
   - 首屏第一帧之后，后台逐段**只分页取页数**（丢弃页对象）替换估算值；翻页动画/拖动/面板打开时让路，每段后等一帧；
   - 首屏与翻页主路径仍只做原有的「当前段 ± 1 段」分页。

## 决定

1. **`reader/BookPageIndex.kt`（新，纯函数可单测）**：
   - `PAGE_COUNT_UNKNOWN = -1`；`segmentChars(segment) = (endOffset - startOffset).coerceAtLeast(0)`。
   - `estimateCharsPerPage(segments, pages)`：用窗口里整段已分页、字符 > 0 的段算 `总字符 / 总页数`；无样本（纯图片书）返回 0。
   - `recordWindowPages(pages, known)`：窗口按整段分页、段内页连续，按 `segmentIndex` 连续分组把每段页数写进 `known`，返回是否有变化。
   - `segmentPageCounts(segments, known, charsPerPage)`：已知段用实测（至少 1 页）；未知段 `max(1, ceil(chars / charsPerPage))`；
     `chars <= 0` 或 `charsPerPage <= 0` 时未知段按 1 段 1 页（纯图片固定版式书 2 页 → `1/2`、`2/2`）。
   - `pagePrefixOf(counts)`：长度 = 段数 + 1 的前缀和，`prefix[s]` = 第 s 段之前页数，`prefix.last()` = 全书总页数。
   - `bookPageNumber(prefix, segmentIndex, pageInSegment)`：1 起的全书连续页码，越界安全。
2. **`MainActivity.kt`**：
   - `pageCounts = remember(segments, widthPx, heightPx, settings) { IntArray(segments.size) { PAGE_COUNT_UNKNOWN }.also { recordWindowPages(initialPages, it) } }`，
     `pageStatsVersion`（Int state，账本变更时 +1 触发重算），`charsPerPage = remember(...) { estimateCharsPerPage(segments, initialPages) }`，
     `pagePrefix = remember(pageStatsVersion, segments, pageCounts, charsPerPage) { pagePrefixOf(segmentPageCounts(...)) }`，`totalPages = pagePrefix.last()`。
   - `LaunchedEffect(pages)`：翻页/跳转/重排后新进入窗口的段记入账本（已有变化才 `pageStatsVersion++`）。
   - 后台统计 `LaunchedEffect(segments, widthPx, heightPx, settings)`：先 `withFrameNanos { }` 等首屏第一帧（`first-page` 打点先落）；
     逐段跳过已知段；`while (animJob?.isActive == true || offset != 0f || turnTarget >= 0 || panel != ReaderPanel.NONE) delay(32)` 让路；
     调用 `paginateUnits(listOf(unitOf(s, blocks)), seg).size` 只取页数，写回账本并 `withFrameNanos { }` 等一帧再继续。
   - `LazyChapters.load(index)`（新）：取正文但不写 `cache`（后台统计用，避免把整本 TXT 常驻内存；EPUB 的 loader 本来就返回内存里的章节）。
   - `paginateBatch` 拆出 `unitOf(s, blocks)` / `paginateUnits(units, unitOffset)`，窗口分页行为不变。
   - `bookPageNumberOf(i) = bookPageNumber(pagePrefix, pages[i].segmentIndex, i - segmentSpan(pages, i).first + 1)`。
   - `PageSurface` / `PageFooter`：删除 `bookPercent` / `segmentOrdinal` / `segmentCount` 参数与 `段 n/N · ` 前缀、百分比文案；
     页脚 `reader_page_indicator` 只显示 `"$pageNumber/$pageCount"`（如 `1074/2559`）。
   - 删除不再使用的 `chapterPageNumber` / `chapterPageCount` / `chapterSegmentCounts` / `segmentOrdinals`。
   - 全书字符百分比（`pagePercents`、`bookPercentAt`、`locateProgress`）保留给工具栏 `toolbar_progress_text`、目录书头「已读 %」、书签进度、滑块定位；T32 的零字符图册分支不变。
3. **单测**：`BookPageIndexTest` 11 例（连续段记录与变化检测、图片段不计入密度、无样本返回 0、已知优先/未知估算/向上取整、零密度与零字符兜底 1 页、`known=0` 夹到 1、前缀和、跨段连续页码、越界安全）。

## 后果

- **行为（模拟器 release，`verification/evidence/reader/run-024/`）**：
  - sample.txt（22sp，6 页）：`1/6` → `2/6` → `3/6` → `4/6`（第二章）→ `5/6` → `6/6`（第三章），末页再翻仍 `6/6`；6 页正文去空白 948 字与 fixture 逐字一致。
  - 固定版式图册（2 页）：`1/2`、`2/2`；工具栏 `50.0%` 仍正常。
  - liwachuan.txt（15 页）：`7/15` ↔ `15/15` 连续。
  - large-10mb.txt（372 章）：首屏估算 `1/15754`（另两轮 `141/15830`、`141/15734`）→ 静止约 8–12s 后收敛为精确 `1/15516`；跨章连续：第二章首页 `41/15516`、第一章末页 `40/15516`、第三章首页 `81/15516`、第二章末页 `80/15516`。
  - single-chapter-7mb.txt（单章切 315 段）：`segments=315`、first-page 162ms；初始估算 `1/8280` → ≤8s 收敛 `1/8176`；跨段连续：第 1 段末页 `27/8176` → 第 2 段首页 `28/8176` → prev `27/8176`。
  - 改字号（约 25/26sp）重排后账本随 `settings` 重置：sample 6 页 → `7/7`，恢复 22sp 回 `6/6`。
- **速度（`verification/evidence/benchmarks/run-019/`）**：
  - large-10mb clean `first-page **266ms**`（`parse 102ms`；与 run-016 clean 266ms 持平）；22sp clean 307ms（`parse 97ms`，宿主波动）；首屏日志无 `Skipped frames` / `Davey`；
  - 后台统计完成后 Java Heap 5.8MB（`LazyChapters.load` 未污染缓存）、TOTAL PSS 90,106–94,580KB（与 run-016 的 91,943KB 同量级）；
  - 20 次翻页 gfxinfo：T33 16.23%（p50 22ms / p90 40ms）vs 同机同日 v0.1.18 对照 19.22%（p50 24ms / p90 44ms）；宿主负载 80% 时的 24% 轮次为噪声。
- **代价 / 已知取舍**：
  - 打开/重排后，未统计段先用估算总页数；后台逐段统计收敛期间，总页数（及当前页前的前缀）会小幅跳动，直到全部段实测完成。超长单章（315–450 段）收敛更久（数十秒量级，仍只在空闲时推进）。
  - 估算密度取自首屏窗口（锚点段 ± 1 段）；极端不均匀的书在统计完成前误差偏大。
  - 纯图片固定版式书（所有段 chars = 0）直接按每段 1 页，等于精确值。
  - 后台统计占用空闲帧的 TextMeasurer 时间（每段一次整段分页），翻页动画/拖动/面板打开期间暂停；与 T25 一样，`SuyeBench` 不新增打点。
