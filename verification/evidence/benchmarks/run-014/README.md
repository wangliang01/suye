# T28 基准 A/B（P0-1 TXT 索引 + 懒解析 / P0-2 图片尺寸只读文件头）— run-014

- 日期：2027-01-01
- 设备：模拟器 `suye_api33`（1080×2400，420dpi，x86_64，swiftshader），同一台机器连续采集
- before：v0.1.15 release `build/suye-0.1.15.apk`，16,919,666 bytes，sha256 `bc2a0276…`（= run-013 的包）
- after：T28 最终 release `app/build/outputs/apk/release/app-release.apk`，17,025,674 bytes，
  sha256 `188e3c5e69c00de27c9d6ae392b548dbfd5c6614e88df8003cc078421e2019f7`
  （versionCode 16 / 0.1.15 未改，**未发版**）
- 书：`large-10mb.txt`（372 章 / 12.9MB，uid 31387298）、`sample.txt`（c808e466）、`sample.epub`（d3250266）、
  `jiangmo.epub`（373MB，173b2a05，`verification/fixtures/local-books/`，不入库）

## 方法

`clean` 法（`build/t28_bench_clean.py`，无轮询干扰）：`am force-stop` → `am start` 冷启动进书架 →
等书架稳定 → 按书本封面坐标 `input tap` → 等 3.5s → 读 `SuyeBench` 打点（click / parse / first-page）+ `dumpsys meminfo`。
每轮一个全新进程（每行一个 run），3–5 轮看中位。`raw/clean-*.txt` 是原始输出。

> 轮询法（`build/t28_bench_collect.py`：每 200ms dump UI 找 `reader_page`）会拖慢首屏（大书 first-page 262–340ms
> vs clean 206–216ms），只作参考，文件为 `raw/cold-*.txt`。**下表一律用 clean 法。**

## A/B 汇总（clean 法）

| 书 | 指标 | before（v0.1.15） | after（T28） | 变化 |
| --- | --- | --- | --- | --- |
| large-10mb（372 章，锚点第 201 章） | `parse` | 122 / 125 / 168 ms（中位 125） | 44 / 45 / 44 / 46 / 47 ms（中位 45） | **2.8×** |
| | `first-page`（相对 click） | 320 / 351 / 359 ms（中位 351） | 206 / 206 / 213 / 215 / 216 ms（中位 213） | **1.65×** |
| | Java Heap | 16,388–23,656 KB | 8,028–8,044 KB（安装后首跑 15,304） | −约 8MB（−50%） |
| | TOTAL PSS | 97,116–99,641 KB | 87,315–87,564 KB（首跑 93,421） | −约 10MB |
| | TOTAL RSS | 184,852–187,504 KB | 174,520–174,836 KB | −约 10MB |
| sample.txt（3 章） | parse / first-page | 1–2 ms / 40–48 ms | 1–2 ms / 40–42 ms | 持平 |
| | TOTAL PSS | 67,559–67,938 KB | 68,042–68,357 KB | 持平（+约 0.4MB 噪声级） |
| sample.epub | parse / first-page | 2–4 ms / 46–50 ms | 2 ms / 41–46 ms | 持平 |
| | TOTAL PSS | 68,298–68,398 KB | 68,653–68,806 KB | 持平 |
| jiangmo.epub（373MB，304 章） | parse / first-page | 20–21 ms / 63–65 ms | 20–21 ms / 63–67 ms | 持平 |
| | TOTAL PSS | 77,862–78,546 KB | 77,943–78,235 KB | 持平 |

最终包（`clean-final-large.txt`）2 轮：parse 49 / 46ms、first-page 211 / 219ms、PSS 93,620（安装后首跑）/ 87,085 KB。

结论：小书（sample / EPUB）本来就走整本解析，或本来量就小，T28 对它们不增不减；收益集中在大 TXT：
解析 2.8×、首屏 1.65×、Java 堆减半、PSS −10MB。

## 首屏耗时分布（一次性插桩，已撤掉）

在 `paginateBatch` 里临时加 `SuyeBench: paginate` 打点采到的 10MB 大书冷开（中间构建，阅读路径与最终包一致）：

```
click 31387298
parse 31387298 45ms chapters=372
paginate 199..202 resolve=1ms measure=118ms pages=126 total=171ms
first-page 31387298 206ms
```

- 45ms：Rust 建索引（单遍扫描全书）
- 1ms：按窗口切 3 章正文（`parse_txt_chapter_from_path`，命中 Rust 进程内缓存，不读盘）
- 118ms：Compose `TextMeasurer` 对窗口 3 章分页（126 页）
- 约 35ms：首次组合 / 首帧

旧版同一时刻 = Rust 全量解析 125ms + Kotlin 全量转 `ReaderChapter`（372 章 / 5.8 万段 → `AnnotatedString`）
+ 同样 118ms 分页 + 35ms 组合 = 351ms。剩余大头在「窗口 3 章全部分页」，不在 P0-1 范围（后续可只分锚点章、邻章后台补）。

## 图片头微基准（P0-2，主机 release）

`raw/img-head-host-bench.txt` / `img-head-host-bench.txt`：对 `jiangmo.epub` 全部 302 张图逐个取尺寸：

```
images: 302
full: 1.4115137s total (391430003 bytes, avg 4.67ms/img)
head: 380.4296ms total (19791872 bytes, avg 1.26ms/img)
speedup: 3.7x
```

`epubImageSize` 旧实现整图解压再 `inJustDecodeBounds`；新实现 `read_epub_image_head_from_path(path, href, 64KB)`
只解压头部字节。读取字节 391MB → 19.8MB（19.8× 减少）；302 张图的 JPEG SOF 最大偏移 158 字节，全部在 64KB 内。
剩余 1.26ms/img 主要是每次 `Epub::open(path)` 读 zip 中央目录，未缓存。

## 文件清单（raw/）

| 文件 | 说明 |
| --- | --- |
| `clean-large-before.txt` / `clean-large-after.txt` | 10MB 大书 A/B（clean 法） |
| `clean-sample-txt-before.txt` / `clean-sample-txt-after.txt` | sample.txt A/B |
| `clean-sample-epub-before.txt` / `clean-sample-epub-after.txt` | sample.epub A/B |
| `clean-jiangmo-before.txt` / `clean-jiangmo-after.txt` | jiangmo.epub A/B |
| `clean-final-large.txt` | T28 最终包（`188e3c5e…`）2 轮复测 |
| `clean-large.txt` | after 首次 clean 采集（5 轮，早于最终包，数值与 after 一致） |
| `clean-large-instr.txt` | 带 `paginate` 插桩的中间构建 2 轮（仅作耗时拆分佐证） |
| `cold-*.txt` | 轮询法采集（会被 UI dump 拖慢，只作参考） |
| `warm-large-warm.txt` | 同进程内返回书架再开 10MB 大书 3 次：parse 0ms（Rust 缓存命中）、first-page 83 / 75 / 73ms |
| `img-head-host-bench.txt`（上一级目录） | P0-2 主机微基准 |
