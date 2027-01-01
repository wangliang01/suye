# T25 探索：视窗懒分页（破局 1）低成本验证 — run-010

目标：动手改架构前，先用真实数据验证「把全书 15,516 页的后台分页砍掉、只保留当前章」的收益上限。
未改任何业务代码（临时实验补丁已 `git checkout` 还原，工作区干净）。

- 设备：模拟器 `suye_api33`（1080×2400，420dpi，x86_64，swiftshader）
- 构建：debug 包（与 v0.1.13 源码一致；debug 数值只用于同构建 A/B 对比，绝对值不代表 release）
- 书：`large-10mb.txt` 12,914,880 bytes / 372 章 / 15,516 页
  - 每章 12,118–12,738 字（均值 12,648，中位 12,738）
  - 锚点章（第 1 章）单独分页 = **40 页**

## 实验结果（同一台模拟器、同一本书、同一 debug 构建）

### 时间（SuyeBench 打点，单位 ms）

| 组 | click→parse | parse→first-page | first-page→paged（后台全书分页） | 最终 paged（总） |
|---|---|---|---|---|
| 现状 A | 279 | 1,036 | 6,446 | 7,761（15,516 页） |
| 现状 B | 205 | 861 | 6,636 | 7,702（15,516 页） |
| 现状 C | 291 | 1,342 | 6,583 | 8,216（15,516 页） |
| 懒分页实验 1 | 394 | 228 | **0** | 622（40 页） |
| 懒分页实验 2 | 249 | 244 | **0** | 493（40 页） |

- 现状后台全书分页 **6.4–6.6 s**（371 章），折算 **~17.4 ms/章**（release 基准 run-009：6,916−808 = 6,108 ms / 371 章 ≈ **16.5 ms/章**）
- 懒分页实验：**后台分页 = 0**；首屏 first-page 从 1,066–1,633 ms 降到 **493–622 ms**（约 2–3 倍）
  - 原因：现状里后台分页循环在首帧前就抢占主线程（每批 16 章 ≈ 280 ms 一整块，批间才 yield），
    `first-page` 被拖到第一批跑完才打出时间
- 附带发现：改排版（字号/行距）走同一个全书分页路径——同样 6.9 s；懒分页后只重排当前章 ≈ 17 ms

### 内存（静置 GC 后 `dumpsys meminfo`，debug 构建）

| 状态 | Java Heap (KB) | TOTAL PSS (KB) |
|---|---|---|
| 现状：全书 15,516 页页表 | 35,064 | 137,497–141,231 |
| 懒分页实验：仅锚点章 40 页 | 23,824–23,956 | 113,877–122,546 |
| 差值（≈ 15,476 页页表） | **−11.2 MB** | **−20 ~ −27 MB** |
| 对照：sample（963 字/6 页）阅读页 | 11,012 | 106,567 |

- 刚分页完那一刻内存更高（160–162 MB），GC 后回落到 137–141 MB；懒分页一开始就接近稳态。
- 注意：解析出的 372 章字符串（约 30 MB Java 堆）**仍在**——那是破局 2「零拷贝索引」要处理的；
  本次只验证了页表部分。

### 功能可行性抽查

- 仅锚点章（40 页）时：`reader_page_indicator` = `1/40`，`tap-id reader_next` → `2/40`，翻页正常。
- `paginateChapters` 本来就按章独立（`chapterOffset` 已经存在，现状的后台循环也是按 16 章一批独立分页）。
- 进度/书签存的是 `chapterIndex:offset`（`Progress.kt`/`Bookmarks.kt`），不依赖全局页号。

## 结论

1. 「视窗懒分页」收益成立且可量化：**打开 10MB 大书的后台工作量从 6.4–6.6 s 降到 0（只留 ~17 ms 的当前章）**，
   首屏快 2–3 倍，稳态内存少 20–27 MB（debug）。
2. 需要跟着改的全局页号依赖（实现时一并处理）：
   - 底栏 `n/总页数` → 改为「章内页码 + 全书百分比」
   - 工具栏进度文案 `n/N · xx.x%` 与整书滑块、`jumpToPage`、`resolvePageIndex`
   - `pointerInput(pages.size, ...)`
   - 邻章窗口边界：当前章首页的上一页 = 上一章末页，当前章末页的下一页 = 下一章首页（覆盖翻页三页缓冲要预取邻章）

## 临时实验补丁（已还原，未入库）

`MainActivity.kt` `LaunchedEffect(chapters, widthPx, heightPx, settings)` 的 `while (!complete)` 循环前临时
`complete = true`，跳过后台全书分页，只保留首屏的锚点章 `firstPages`（实测 40 页），其余行为不变。

## 文件清单

- `open-10mb-cold.txt` / `open-10mb-second-open.txt` / `open-10mb-baseline-full.txt`：现状全书分页三次打点
- `lazy-exploration-open.txt` / `lazy-exploration-open-2.txt`：懒分页实验两次打点（pages=40）
- `lazy-exploration-open.png` / `.xml`：懒分页实验首屏截图与 UI 树（`1/40`）
- `mem-at-first-page.txt` / `mem-after-paged.txt`：现状首次分页中途 vs 分页后（立即）
- `meminfo-10mb-after-paged-full.txt`：现状分页完成后（立即）完整 meminfo
- `meminfo-baseline-full-settled.txt`：现状分页完成静置后完整 meminfo
- `meminfo-lazy-exploration-full.txt` / `meminfo-lazy-exploration-2-full.txt`：懒分页实验静置后完整 meminfo
- `meminfo-sample-debug-full.txt` / `mem-sample-debug.txt`：sample 对照
