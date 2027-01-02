# T29 超长单章按段懒分页 A/B（7MB / 10MB 无章节标记 TXT）— run-016

- 构建：`app/build/outputs/apk/release/app-release.apk`（代码 = v0.1.16 + T29；`versionCode=17` / `versionName=0.1.16` 未 bump、未发版）
- 体积 / SHA-256：17,025,674 bytes / `f9e7cfee7bbc03b9e962609f5b24d08b575ab4a4ea58327ff18660d424e52145`
- 设备：模拟器 `suye_api33`（emulator-5554，1080×2400，420dpi，x86_64，swiftshader 软件渲染）
- 方法（before / after 相同）：`am force-stop` → `am start -W` → 等书架出现 `book_list` → `logcat -c` → 点 `book_item_<uid>` → 等 3–4 s → 读 `SuyeBench` 打点（`click` / `parse` / `segments` / `first-page`）+ `dumpsys meminfo` + `uiautomator dump` 的 `reader_page_indicator`
- 书：
  - `single-chapter-7mb.txt`：7,000,107 bytes，32,662 段，无章节标记（1 章「正文」）
  - `single-chapter-10mb.txt`：10,000,005 bytes，46,615 段，无章节标记（1 章「正文」）
  - `large-10mb.txt`：12.9MB / 372 章（对照，每章约 12,738 字，不触发切段）

## 汇总

| 书 | 指标 | before（v0.1.16 release） | after（T29，同机同法） |
| --- | --- | --- | --- |
| single-chapter-7mb | 首屏 `first-page` | **4,159 ms**（`parse 7ms`，整章 8,087 页同步分页） | clean（04:32）**207 ms**（`parse 2ms` / `segments 61ms`）；warm（04:22–04:24）312 / 319 ms |
| | 主线程 | `Skipped 248 frames`、`Davey! duration=4554ms` | click 后无长帧阻塞（warm run logcat hits: none；clean run 的 `Skipped 48 frames` 早于 `SuyeBench click`，属冷启动阶段） |
| | 页脚 | `1/8087 · 0.0%` | `1/27 · 0.0%`（段内页码） |
| | PSS / Java Heap | 111,410 / 27,208 KB | clean 110,449 / 23,476 KB；warm 94,718–113,970 / 13,392–13,740 KB |
| | 分页段数 | —（整章 1 段） | `segments=315`（每段约 8,000 字 ≈ 26–27 页） |
| single-chapter-10mb | 首屏 `first-page` | **5,106 ms**（`parse 2ms`，整章 11,575 页同步分页） | clean（04:32）**269 ms**（`parse 43ms` / `segments 81ms`）；warm 164 / 243 ms |
| | 主线程 | `Skipped 305 frames` | click 后无长帧阻塞（warm run logcat hits: none；clean run 的 `Skipped 43 frames` 早于 `SuyeBench click`，属冷启动阶段） |
| | 页脚 | `1/11575 · 0.0%` | `1/27 · 0.0%` |
| | PSS / Java Heap | 118,305 / 29,072 KB | clean 123,242 / 29,668 KB |
| | 分页段数 | —（整章 1 段） | `segments=450` |
| large-10mb（372 章，对照） | 首屏 `first-page` | 216 ms（run-015，`parse 43ms`） | clean 266 ms（`parse 58ms`）/ warm 196 ms（`parse 106ms`） |
| | 页脚 | `5/42 · 53.5%`（run-015 采样时进度） | `3/42 · 53.7%`（未切段，章内 42 页不变） |
| | PSS / Java Heap | 89,619 / 8,384 KB（run-015） | clean 91,943 / 8,692 KB |
| | `segments` 打点 | — | 无（章节字数 ≤ 16,000，不切段） |

说明：

- before 的 `parse` 只有 7 ms / 2 ms，是 T28 的 Rust 索引缓存命中；4.1–5.1 s 全部花在 `first-page` 里对整章做 `TextMeasurer` 分页（`Pagination` 一次性排出 8,087 / 11,575 页）。
- after 的首屏只剩：`parse`（T28 索引，2–43 ms）+ `segments`（读锚点章并按段切分，61–81 ms）+ `first-page`（窗口 = 当前段 ± 1 段，约 26–27 页 × 3 段）。
- large-10mb 对照证明普通多章书路径未变：不切段、页数不变、首屏同量级（同日 warm 196 ms，clean 266 ms；run-015 前一日 release 216 ms）。
- 宿主 CPU 争用（噪声，不作为结论）：04:37–04:40 与 04:41–04:42 两次复测时宿主 CPU load 77%，连未改动的 large-372ch 也从 196–266 ms 涨到 911–2,083 ms、`parse` 58 → 171–493 ms，属环境争用而非 T29 回归。原始记录保留在 `raw/noisy-host-load/` 与 `../reader/run-021/clean-bench-2.txt`。
- clean run（04:32）的 7mb 页脚是 `25/26 · 48.7%`：那是前一次回归留下的阅读进度（非首页），不是基准差异。
- 10MB before 的原始 logcat 文件已被 after 运行覆盖，4 行打点引自运行记录，见 `raw/before-single-10mb-summary.txt`。
- 模拟器数据只作趋势与量级参考，真机为准（见 README 基准边界）。

## 文件清单

- `raw/before-single-7mb-logcat.txt`：before 7mb 的 SuyeBench / Choreographer / Davey 行（自 `build/t30/logcat-tail-7mb.txt` 过滤）
- `raw/before-single-7mb-summary.txt`、`raw/before-single-10mb-summary.txt`：before 打点 + indicator + meminfo
- `raw/before-single-7mb-page1.png` / `.xml`：before 7mb 打开后的首屏（`1/8087 · 0.0%`）
- `raw/before-large-372ch-run-015-logcat.txt`、`-pss.txt`：run-015 的 372 章对照
- `raw/after-clean-bench.txt`：after clean（04:32）三本书的打点 + meminfo + indicator（同 `../reader/run-021/clean-bench.txt`）
- `raw/after-warm-single-7mb.txt`、`raw/after-warm-single-10mb-0422.txt`、`raw/after-warm-single-10mb-and-large-372ch.txt`：after warm 运行记录（其中 10mb 的 04:22 run 自 `build/t30/logcat-tail.txt` 过滤）
- `raw/noisy-host-load/`：宿主 load 77% 时的噪声复测（04:37 汇总、04:41 原始 logcat）
