# v0.1.13（T22 目录去格式标签 + T23 两端对齐内存优化）release 基准 — run-009

- 构建：`build/suye-0.1.13.apk`（`versionCode=14`, `versionName=0.1.13`）
- 体积：16,687,386 bytes（15.9 MB）
- SHA-256：`7f9f428c258566e86f5ed032d80481dff830fd75e4b4ba94c5e7cbe46f784844`
- 签名：V2，`CN=SuYe`
- 设备：模拟器 `suye_api33`（1080×2400，420dpi，x86_64，swiftshader 软件渲染）
- 宿主：Windows 11，测量时可用物理内存约 4.7 GB / 32 GB（偏紧）
- 书：`sample.txt`（3 章 6 页）、`large-10mb.txt`（372 章 / 12.9MB / 15,516 页）

## 汇总

| 指标 | 验收线 | v0.1.13 |
| --- | --- | --- |
| APK 体积 | < 20 MB | 16,687,386 bytes（15.9 MB） |
| 冷启动（中位，5 次） | < 1 s | **1,179 ms**（1,047 / 1,130 / 1,179 / 1,286 / 1,430） |
| 阅读页 PSS（sample，干净进程） | < 150 MB | 71,122 KB |
| 阅读页 PSS（10MB 大书，全书分页完成） | < 150 MB | 131,537 KB |
| 20 次翻页（sample） | 60 fps | 306 帧 / Janky 52（16.99%）/ p50 21 / p90 36 / p95 44 ms |
| 20 次翻页（10MB 大书） | 60 fps | 307 帧 / Janky 48（15.64%）/ p50 18 / p90 36 / p95 48 ms |
| 打开 10MB TXT 首屏 | < 1 s | click → first-page 808 ms（解析 183 ms） |
| 10MB 全书分页 | — | 6,916 ms（15,516 页，后台分批） |

**冷启动本项未达标，如实记录**：同一模拟器 v0.1.4 曾测得中位 584 ms，v0.1.7 起随宿主内存收紧升到 0.9–1.4 s。软件渲染模拟器不代表真机。
**翻页帧率只作趋势参考**：模拟器 Janky 历史波动 8%–29%（同一天对照 v0.1.6 出现过 9.72% 与 29.28%）。

## T23：两端对齐的逐行字距不再全书写入页表

### 问题

T21 把默认对齐改为两端对齐后，`Pagination.justifiedSlice` 在分页时就把每行的 `SpanStyle(letterSpacing)` 写进切片的
`AnnotatedString`。10MB 大书 15,516 页、每页多行，整本页表因此多持有一份 SpanStyle + Range 对象图。

### 修法

- `Pagination` 新增 `JustifySpec(ranges: IntArray, spacings: FloatArray)`，每行只存 (start, end) 两个 Int + 一个 sp Float（共 16 字节）；
  切片仍是纯文本 `AnnotatedString`。
- `MainActivity.PageItem.Text.justifiedText()` 只在**当前显示的页**绘制时拼 span，并用 `remember(item)` 避免重组重建。
- 分页宽度、断行、字距算法、绘制对齐方式全部不变。

### A/B 实测（10MB 大书，debug 包，同样操作：开书 → 等全书分页完成 → 读 PSS）

| 版本 | 对齐 | Java Heap PSS | TOTAL PSS |
| --- | --- | --- | --- |
| 修复前 | 左对齐 START | 38,776 KB | 139,179 KB |
| 修复前 | 两端对齐 JUSTIFY | 72,860 KB | 170,516 KB |
| 修复后 | 两端对齐 JUSTIFY | 42,912 KB | 142,675 KB |

两端对齐相对左对齐的额外内存从 **+31.3 MB 降到 +3.5 MB**（已接近左对齐水平）。
release 同场景：v0.1.12 149,776 KB → v0.1.13 131,537 KB（不同构建不能直接相减，只说明量级）。

### 逐像素回归

同一页（10MB 大书第 4/15516 页）修复前后截图对比：正文区 1080×2011 像素 **0 个差异像素**（最大通道差 0）；
UI 树 `reader_page` 5 个文本块 303 字**逐字一致**。说明此优化不改变渲染结果。

## 文件清单

- `apk.txt`：版本 / 体积 / SHA-256 / 签名
- `cold-start.txt`：5 次冷启动 TotalTime
- `gfxinfo-release.txt`：10MB 大书 20 次翻页
- `gfxinfo-sample.txt`：sample 20 次翻页
- `meminfo-10mb.txt` / `mem-ab-start.txt` / `mem-ab-justify.txt` / `mem-after-fix.txt`：T23 内存 A/B
- `pss-sample.txt`：sample 阅读页 PSS
- `open-10mb-cold.txt`：click / parse / first-page / paged 打点
- `open-10mb-first-page.png`：10MB 大书首屏截图
- `gfxinfo-release-20turns.txt`：中途一次无效采集（进程已回书架，0 帧），保留以示未采用

## 对比历史

| 指标 | v0.1.7 | v0.1.8 | v0.1.13 |
| --- | --- | --- | --- |
| APK | 16,568,109 | 16,617,265 | 16,687,386 |
| 冷启动中位 | 928 ms | 967 ms | 1,179 ms |
| 阅读页 PSS | 61,299 KB（TXT sample） | 71,593 KB（EPUB sample） | 71,122 KB（sample）/ 131,537 KB（10MB） |
| 20 次翻页 Janky | 7 轮中位 19.33% | 31（10.00%） | 52（16.99%）sample / 48（15.64%）10MB |

三列不可严格对比：宿主内存状态、书、测量时机都不同；只用于看量级与趋势。
