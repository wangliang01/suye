# T25 视窗懒分页（第一版）10MB 大书基准 — run-011

- 设备：模拟器 `suye_api33`（1080×2400，420dpi，x86_64，swiftshader）
- 构建：debug 包（与 run-010 同构建口经对比；绝对值不代表 release）
- 书：`large-10mb.txt` 12,914,880 bytes / 372 章（第 184 章约 42 页）

## 1. 打开耗时（SuyeBench，ms）

| 场景 | click→parse | parse→first-page | first-page→paged（后台全书分页） | 首屏总耗时 |
|---|---|---|---|---|
| 改动前基线（run-010，3 次） | 205–291 | 861–1,342 | 6,446–6,636（15,516 页） | 1,066–1,633 |
| 改动后冷进程开第 184 章（`open-10mb-cold-1.txt`） | 256 | 354 | **0（无 `paged` 行）** | **610** |
| 改动后热开第 184 章（`open-10mb-warm-1.txt`） | 209 | 218 | **0（无 `paged` 行）** | **427** |

- 另测一次同构建打开第 1 章首屏 `474ms`（parse 286ms）、冷开第 184 章 `828ms`（parse 288ms，受宿主负载波动影响）。
- **结论**：后台全书分页 6.4–6.6s 已归零；首屏从 1.07–1.63s 降至 0.43–0.83s（约 **2–3×**，受制于当前约 210–290ms 的整书 TXT 解析耗时，未达 100×）。

## 2. 内存（`dumpsys meminfo`，debug 构建）

| 状态 | Java Heap (KB) | TOTAL PSS (KB) | 文件 |
|---|---|---|---|
| 改动前全书页表（run-010） | 35,064 | 137,497–141,231 | `../run-010/meminfo-baseline-full-settled.txt` |
| 翻 20 页后充分静置（GC 后） | **24,292** | **122,737** | `meminfo-10mb-after-flips.txt` |
| 回前台静置采样（GC 未触发前） | 37,184 | 131,496 | `meminfo-10mb-settled.txt` |

- 前一轮刚实现时冷开静置采样同样录得 Java Heap `24,668 KB / TOTAL PSS 121,183 KB`、翻页静置 `23,836 KB / 113,613 KB`。
- 未下降的 ~24MB Java Heap 主要来自仍在堆里的 372 章解析字符串（约 30MB，属后续「零拷贝索引」范围）。

## 3. 20 次同章连续翻页 gfxinfo（`gfxinfo-20flips-samechapter.txt`）

- Total frames rendered: **317**
- Janky frames: **48 (15.14%)**
- 50th / 90th / 95th / 99th percentile: **19ms / 36ms / 46ms / 65ms**
- 对照同模拟器 debug 基线（T18 run-013）：316 帧 47 janky (14.87%) p50 17 / p90 34 / p95 46ms —— 基本持平。
- 另有一次含跨章 recenter 的 20 次翻页录得 302 帧 67 janky (22.19%) p50 21 / p90 48 / p95 57ms（仅作趋势记录，release 真机为准）。
