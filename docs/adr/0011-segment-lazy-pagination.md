# ADR 0011：超长单章按段懒分页（分页段取代章作为视窗单位）

- 状态：已采纳（2027-01-02，T29）
- 背景：视窗懒分页（ADR 0008）以「章」为最小单位，窗口 = 当前章 ± 1 章。对正常章节（几百到一万多字）这已经够快，但
  **超长单章**会让整个窗口退化成整本：没有章节标记的 TXT（用户从网上下的整本小说常见，7–10MB 一个「正文」章）
  打开时 `first-page` 要同步分完整个「章」：
  - 7MB 单章（32,662 段）：`first-page` **4,159ms**、`Skipped 248 frames`、`Davey! duration=4554ms`、8,087 页、PSS 111,410KB；
  - 10MB 单章（46,615 段）：`first-page` **5,106ms**、`Skipped 305 frames`、11,575 页、PSS 118,305KB。
  - 用户贴出的 ReadEra 商店差评里也有「单章大 TXT 打开卡 4–5 秒」类反馈（我们对照实测确认同样存在）。
  - T28 的 TXT 索引 + 懒解析已经把 `parse` 降到 2–7ms，剩下的 4–5 秒全在 `first-page` 里对整章做 `TextMeasurer` 分页。

## 候选方案

1. **只分锚点章、邻章后台补**：首屏只排当前章的前若干页，翻到后面再续排。需要把「章内页表」改成可续排的分块结构，翻页/进度/滑块/书签/目录的页号口径都要改，改动面最大。
2. **后台线程分页 + 首屏占位**：首屏先显示「加载中」，后台排完再切。首屏体感取决于整章排完时间（仍是秒级），且要处理占位→正文的跳变与竞态。
3. **超长章按段落切成多个「分页段」，视窗单位从章改为段（采纳）**：只在 `charCount > 16,000` 的章节上切；每段约 8,000 字（≈ 26–27 页，与普通章页数同量级）。窗口 = 当前段 ± 1 段，首屏只排 3 段；进度 / 书签 / 全书百分比仍按「原始章 + 章内字符偏移」存，存储格式零变更；普通章（≤ 16,000 字）1 章 = 1 段，行为与 T25 完全一致。

## 决定

1. **`reader/PageSegments.kt`（新，纯 Kotlin）**：
   - `PageSegment(chapterIndex, title, startOffset, endOffset, showHeading, blocks: List<ReaderBlock>? = null, firstBlockContinues = false)`；`blocks = null` 表示整章不预取，分页时再向 `LazyChapters` 取。
   - `SEGMENT_THRESHOLD_CHARS = 16_000`、`SEGMENT_TARGET_CHARS = 8_000`：`charCounts[i] <= 16_000` → 整章一段（`showHeading = true`，不读 blocks）；否则 `splitChapter` 按段落边界归段（累计 ≥ 8,000 字就开新段）。
   - 单个 `Paragraph` 超过 8,000 字（整本无换行的 TXT）按字符 `subSequence` 切片，不拆 UTF-16 代理对（`if (e < t.length && t[e - 1].isHighSurrogate()) e--`）；续片 `firstBlockContinues = true`。
   - `showHeading` 只在每章第一段为 true（章首标题只出现一次）；`firstBlockContinues` 让续段首页首行不缩进（段首缩进只属于真正的段首）。
   - `segmentIndexAt(segments, progress)`：二分找同章内 `startOffset <= progress.offset` 的最后一段（越界夹首/末段）。
2. **`reader/Pagination.kt`**：
   - `ReaderPage` 增 `segmentIndex: Int = 0`（放最后，默认值兼容旧测试）；`chapterIndex` 仍是原始章号，`startOffset` 仍是章内字符偏移。
   - 新增 `PagingUnit(chapterIndex, title, blocks, startOffset = 0, showHeading = true, firstBlockContinues = false)`；`paginateChapters(units, ..., unitOffset)` 取代按 `ReaderChapter` 列表分页：`segmentIndex = i + unitOffset`；`showHeading = false` 时不量标题高度、不挂 `headingPending`；块首 `firstBlockContinues` 时用 `measureStyle`（不缩进）测量与绘制。
3. **`reader/Progress.kt`**：
   - `pageEndOffsets(pages, segmentEnds)`（原 `(pages, chapterCharCounts)`）：同章下一页 → 下一页 `startOffset`，否则 `segmentEnds[page.segmentIndex]`（整章段 = 章总字数）。
   - `chapterSpan` 改名 `segmentSpan(pages, index)`：按 `segmentIndex` 分组 → 页脚 `n/N` 是**段内页码**。
4. **`MainActivity.kt`**：
   - `segments = remember(chapters) { buildPageSegments(chapters.titles, chapters.charCounts) { chapters.get(it).blocks } }`；仅在发生切段时打 `SuyeBench segments <id8> <ms>ms segments=<N>`。
   - 视窗 / `recenter` / `commitTurn` / `jumpTo` / `windowBounds` / `initialPages` 全部改用 `segments` 与 `segmentIndex`（窗口 = 当前段 ± 1 段；`buildWindowPages` 按 `segmentIndex` 复用旧页）。
   - 目录 / 搜索 / 上一章·下一章 / 书架章节数仍用原始章（`LazyChapters.titles` / `charCounts` 未变）；`ReadingProgress(chapterIndex, offset)` 存储未变，旧进度 / 书签直接可用（`jumpTo` 用 `segmentIndexAt` 定位到段）。
   - `LazyChapters.resolve(from, to)` 删除（孤儿代码）。
5. **单测**：`BookProgressTest` 增 segment 边界与 `segmentSpan` 分组用例（共 11 例）；新增 `PageSegmentsTest`（5 例：不超阈值不取 blocks、阈值边界、30×1000 字按段切 4 段、20,000 字单段按字符切且不拆代理对、`segmentIndexAt` 映射）。

## 后果

- **收益（模拟器 release A/B，同机同法，`verification/evidence/benchmarks/run-016/`）**：
  - 7MB 单章：`first-page` **4,159 → 207ms**（clean，04:32；`parse 2ms` / `segments 61ms`）/ 312–319ms（warm）；`Skipped 248 frames` → click 后 0 长帧；页脚 `1/8087` → `1/27`；PSS 110,449KB（clean，与之前 111,410KB 持平）。
  - 10MB 单章：`first-page` **5,106 → 269ms**（clean；`parse 43ms` / `segments 81ms`）/ 164–243ms（warm）；`Skipped 305 frames` → click 后 0 长帧；PSS 123,242KB（之前 118,305KB）。
  - 对照 large-10mb（372 章，每章约 12,738 字）：不切段（无 `segments` 打点），章内 42 页不变，首屏 196ms（warm）/ 266ms（clean），与 run-015 的 216ms 同量级。
  - 回归（`verification/evidence/reader/run-021/`）：sample.txt 6 页 948 字逐字一致；7MB 跨段翻页（27/27 → 1/27 → 27/27）、重启恢复、滑块 48.7%、书签跳回、改字号重排 25/26 → 30/32 → 25/26、目录「共 1 章」；无换行单段 60k 字符按字符切 8 段、续段首行不缩进；sample.epub、书架进度正常。
- **代价 / 已知限制**：
  - 超长章切段后页脚 `n/N` 是**段内页码**（每段约 26–27 页后从 1 重新计），全书百分比连续；普通章页码口径不变。
  - 目录 / 搜索 / 上一章·下一章 / 书架章节数仍按原始章：7MB 单章书目录「共 1 章」、书架「已读 48%」。
  - 阈值 16,000 字（约 50 页）意味着 16,000–32,000 字的章节会被切成 2 段；段边界按段落切，单段超过 8,000 字的整本无换行 TXT 按字符切，续段首页首行不缩进（续段中间页本来就不缩进）。
  - 基准受宿主 CPU 争用影响大：04:37 之后宿主 load 77%，连未改动的 large-372ch 也从 196–266ms 涨到 911–2,083ms；噪声 run 保留在 `run-016/raw/noisy-host-load/`，结论取 04:32 clean run 与 04:22–04:28 warm run。
- **与 ADR 0008 的关系**：窗口单位由「章」改为「分页段」；其余（页身份 `ReadingProgress`、全书字符百分比、滑块二分定位、书签按进度命中）不变。
