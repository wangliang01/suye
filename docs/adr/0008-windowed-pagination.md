# ADR 0008：视窗懒分页（当前章 ± 1 章）与整书字符百分比

- 状态：已采纳（2027-01-01，T25，取代 ADR 0003 的后台全书分页）
- 背景：实测（`verification/evidence/benchmarks/run-010/`）表明，10MB / 372 章大书即便采用 T9/T13 的后台分批分页：
  1. 后台仍需连续执行 **6.4–6.6 秒**全书分页（15,516 页，每批 16 章 ≈ 280ms 在主线程跑完才 `yield`），反过来把首屏 `first-page` 拖到 **1.07–1.63s**；改字号/行距同样触发 6s+ 全书重排。
  2. 15,516 页的 `ReaderPage` 页表常驻占用 **~11.2MB Java Heap / 20–27MB TOTAL PSS**（T23 剥离 `JustifySpec` 后仍需上万个页对象）。
  3. 当书继续变大（百 MB 级）时，O(全书页数) 分页时间和页表内存线性膨胀不可接受。

## 候选方案

1. **继续保留后台全书分页，只缩短每批章数（如 16 → 2）**：只缓解卡顿不省 CPU 与内存，大书依然要全量测量所有章。
2. **仅保留当前 1 章**：翻到章首/章尾时三页缓冲（`prev/cur/next`）需要相邻章真实内容做覆盖预览，单章会露白屏或强行等待同步分页卡住手势。
3. **视窗懒分页（当前章 ± 1 章）+ 章内页码与全书字符百分比**（采纳）。

## 决定

1. **三章视窗（`windowCenter ± 1`）**：
   - `MainActivity.kt` 中 `ReaderScreen` 只持有 `windowCenter` 与对应窗口（`[center-1 .. center+1] ∩ chapters.indices`）的 `pages`。
   - 彻底移除后台全书分页循环、`pagesComplete` 与 `SuyeBench` `paged` 打点；进书首屏只同步分初始三章，改字号/行距也只重排当前窗口。
   - 跨章翻页落定后由 `commitTurn` 调用 `recenter(page.chapterIndex, id)` 平移窗口：`buildWindowPages` 通过 `pages.groupBy { it.chapterIndex }` 整章复用仍在窗口内的旧页，最多补分 1 个新进邻章（10MB 大书单章约 17ms）。
2. **页身份与窗口平移安全**：
   - `settleTo` 与 `findPage` 改用页身份 `ReadingProgress(chapterIndex, startOffset)` 追踪目标，不再在跨章动画循环里持固定整型下标；`recenter` 同时重映射 `turnTarget`。
   - 手势层 `.pointerInput(widthPx, heightPx, settings)` 移除 `pages.size` key，避免窗口平移重排导致手势中断。
3. **脱离全局页号的进度与导航口径**（`reader/Document.kt`、`reader/Progress.kt`）：
   - `ReaderChapter.charCount()` 统计章节段落文本总字符数（插图不计，与 `Chapter.charCount` 同口径）。
   - `chapterOffsetsOf` 预计算整书字符前缀和；页脚显示 `章内页码/章内总页数 · 全书百分比%`（`chapterSpan` + `bookPercentAt`，按页尾字符位置计算，例如 `1/3 · 21.8%`）。
   - 工具栏 `toolbar_progress_text` 显示全书百分比 `xx.x%`；进度滑块 `toolbar_slider` 用 `locateProgress(chapterOffsets, fraction)` 按字符比例二分定位到 `(chapterIndex, offset)`；跳转统一经 `jumpTo(ReadingProgress)`（若跨出当前 `windowCenter` 先平移窗口再 `resolvePageIndex`）。
   - 书签 Tab 条目由「第 N 页」改为「进度 xx.x%」，当前页命中检测 `bookmarkHitsPage(mark, page)` 在同章页里按 `startOffset <= mark.offset` 精确匹配。
4. **单测护栏**：`app/src/test/java/top/wlv587/suye/reader/BookProgressTest.kt`（9 个单测覆盖前缀和、页尾百分比、章内页范围与二分定位）。

## 后果

- **收益（10MB / 372 章 debug 实测，见 `verification/evidence/benchmarks/run-011/`）**：
  - 后台分页 6.4–6.6s → **0**（无 `paged` 阶段）；首屏 `first-page` 从 1,066–1,633ms 降至 **427–610ms**（约 2–3×）。
  - GC 后稳定内存：Java Heap **35,064 → 24,292 KB**（约 −10.8MB），TOTAL PSS **137–141MB → 122.7MB**（约 −15~−19MB）。
  - 同章 20 次翻页 gfxinfo：317 帧 Janky 48（15.14%），与 T18 基线（14.87%）持平。
  - `sample.txt` 6 页逐字回归（948 字正文一致）、真实 EPUB《我就是你啊》（764KB / 68 章，首屏 156ms）与大书 183/184 章跨章/滑块/重启恢复全部通过（`verification/evidence/reader/run-017/`）。
- **边界与待续**：
  - 首屏尚未达到 100× 级跃迁，剩余大头是约 210–290ms 的整书 TXT 解析和常驻堆里的 372 章字符串（~24MB Java Heap）。
  - 大体量图文 EPUB（实测《降魔修心：彩绘西游记》373MB）在 `LibraryStore.importBook` 的 `readBytes()` 即 OOM（单次分配 ~391MB 超出模拟器 192MB heap growth limit），属于导入/存储层的整包读写瓶颈，非分页架构导致，需后续按随机访问/懒解压处理。
- **历史 ADR 关系**：ADR 0003 中的 `pagesComplete`、`paged` 打点与全局总页数展示自本 ADR 起退役，该文档仅保留作历史记录。
