# ADR 0003：大书分批分页（首章同步 + 后台补齐）

- 状态：已采纳（2026-12-31，T9 / issue #10）
- 背景：打开 10MB TXT（372 章、约 27,800 页）时，一次性 `paginateChapters` 全部分页在模拟器 release 上要 1.8–3.1s（解析只需约 0.2s），首屏可见远超「打开 10MB TXT < 1s」。瓶颈是 Compose `TextMeasurer` 对全部章节文本的一次性测量。

## 候选方案

1. **一次性分页（原状）**：首屏 2–3s 后才可见，不达标。
2. **多线程并行分页**：`TextMeasurer` 的 `TextLayoutCache`（`androidx.collection.LruCache`）没有同步，多线程并发 `measure` 有数据竞争，不选。
3. **按章懒分页**：总页数未知，`n/总` 页码与书签「第 N 页」语义被破坏，不选。
4. **首章同步 + 其余后台分批**（采纳）。

## 决定

- `paginateChapters` 增加 `chapterOffset: Int = 0`：分批分页时 `ReaderPage.chapterIndex` 仍是全书章节序号。
- `ReaderScreen`：
  - `remember(chapters, widthPx, heightPx, settings)` 里同步分第 1 章得到 `firstPages`，`pages` 初始值即它——首屏第一帧就有内容。
  - `LaunchedEffect` 里其余章节每批 16 章在主线程分批分页（`TextMeasurer` 只在主线程用），批间 `yield()` 让出帧与输入；`pages` 只追加（`acc += batch; pages = acc.toList()`），已显示页号不变；`pagesComplete` 标记全书补齐。
  - 进度：分页未完成时只用锚点定位、不写回 `reader_progress`（避免部分页表把已保存进度覆盖成第 1 页）；补齐后或用户翻页（`pageIndex >= 0`）才写。
  - 重新分页（改字号/行距/边距/尺寸）后按 `anchor: ReadingProgress`（当前页的章节 + 字符偏移）定位，不依赖旧页号；翻页、目录、书签跳转都会更新 anchor；目标章还没分到就先记 anchor，补到后自动定位。
  - 打点：`Log.i("SuyeBench", ...)` 的 `click` / `parse` / `first-page` / `paged`，供基准证据采集（`adb logcat -v epoch -s SuyeBench`）。
- 没有新增依赖，也没有改 `ReaderPage`/分页算法本身。

## 后果

- 10MB / 372 章：点击→首屏 377ms（冷进程）/ 321ms（同进程重开），27,801 页在约 3.1s 补齐；补齐期间页码从 `1/<已分页数>` 增长到 `1/27801`。
- 已知限制：单章 10MB TXT（无章节标记）仍是整章一次性测量，不在此优化范围；超大字号的重新分页同样按首章优先。
- 验证：`verification/evidence/benchmarks/run-001/`（cold-start / open-10mb / pss / gfxinfo）；小书 8 页回归见 `verification/evidence/reader/run-005/` 等 T2–T8 证据（分页结果不变）。
