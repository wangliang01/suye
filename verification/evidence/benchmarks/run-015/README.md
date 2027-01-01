# v0.1.16（T27 SVG `<image>` 封面 + T28 TXT 索引/懒解析 + 图片头量尺寸）release 基准 — run-015

- 构建：`build/suye-0.1.16.apk`（`versionCode=17`, `versionName=0.1.16`，release 非 debuggable，V2 `CN=SuYe`）
- 体积：17,025,674 bytes（16.2 MB）
- SHA-256：`6a67b39ecef8b55ddfa5e81c4ff5768159886f4585b49593cb15230780db8387`
- 设备：模拟器 `suye_api33`（1080×2400，420dpi，x86_64，swiftshader 软件渲染）
- 安装：在 T28 最终包（versionCode 16，sha256 `188e3c5e…`）上 `adb install -r` 覆盖安装，书库与进度保留
- 书：`sample.txt`（3 章）、`sample.epub`、`large-10mb.txt`（372 章 / 12.9MB，停在 `5/42 · 53.5%` 第 201 章）、
  `jiangmo.epub`（373MB，`verification/fixtures/local-books/`，不入库，停在封面页 `1/1 · 0.0%`）

## 汇总（对比 run-013 = v0.1.15 release，即 T28 之前）

| 指标 | 验收线 | v0.1.15（run-013） | v0.1.16（本次） |
| --- | --- | --- | --- |
| APK 体积 | < 20 MB | 16,919,666 bytes | 17,025,674 bytes（16.2 MB） |
| 冷启动（中位，8 次） | < 1 s | 801 ms | **772 ms**（717 / 764 / 766 / 771 / 772 / 790 / 793 / 954） |
| 阅读页 PSS（sample.txt） | < 150 MB | 73,077 KB | 71,212 KB |
| 阅读页 PSS（sample.epub） | < 150 MB | 83,136 KB | 71,878 KB |
| 阅读页 PSS（10MB 大书） | < 150 MB | 126,757 KB | **89,619 KB**（20 次翻页后 84,377 KB，静置 8s 89,234 KB） |
| 阅读页 PSS（373MB 彩绘封面页） | < 150 MB | 82,151 KB | 81,384 KB（20 次翻页后 133,440 KB，静置 8s 113,601 KB） |
| 20 次翻页（10MB 大书） | 60 fps | 305 帧 / Janky 14.75% / p50 17 / p90 34 / p95 48 ms | 313 帧 / Janky 11.50%（36）/ p50 17 / p90 30 / p95 34 ms |
| 20 次翻页（373MB 彩绘） | 60 fps | 329 帧 / Janky 10.64% / p50 18 / p90 32 / p95 34 ms | 320 帧 / Janky 11.56%（37）/ p50 19 / p90 32 / p95 44 ms |
| 打开 10MB TXT 首屏 | < 1 s | 289 ms（解析 135 ms） | **216 ms**（建索引 43 ms） |
| 打开 sample.txt 首屏 | — | 68 ms（解析 8 ms） | 43 ms（parse 2 ms） |
| 打开 sample.epub 首屏 | — | 51 ms（解析 1 ms） | 53 ms（parse 3 ms） |
| 打开 373MB 彩绘首屏 | — | 70 ms（解析 25 ms） | 63 ms（解析 19 ms），封面页 `1/1 · 0.0%` |

说明：

- 打开耗时是单次冷进程实测（`open-*.txt` 的 SuyeBench 打点）；多次 A/B 的中位数见 `../run-014/README.md`
  （10MB 首屏中位 351 → 213 ms、`parse` 125 → 45 ms、Java 堆 16–24 → 8.0 MB、PSS 97–100 → 87 MB）。
- 10MB 大书 PSS 从 126,757 KB 降到 89,619 KB，主因是 T28 不再把全书解析结果整本留在 Kotlin 堆（Java Heap 8,384 KB）。
- 翻页帧率模拟器噪声大（历史 8%–29%），只作趋势参考；10MB 大书 Janky 11.50% 与 v0.1.15 的 14.75% 同量级。
- 彩绘封面页 20 次翻页后 PSS 133,440 KB（Native Heap 73,748 KB，翻页中解码缓冲 + 32MB 插图缓存），静置 8 s 后回落到 113,601 KB。
- 冷启动中位 772 ms 达标；单次 954 ms 为宿主波动（历史上冷启动在宿主内存紧张时曾到 0.9–1.5 s）。

## 文件清单

- `apk.txt`：版本 / 体积 / SHA-256 / 签名
- `cold-start.txt`：8 次冷启动 TotalTime
- `open-*.txt`：SuyeBench 打点（click / parse / first-page；T28 起 `parse` 为建索引耗时）
- `pss-*.txt`、`pss-*-after-flips.txt`、`pss-*-after-flips-settled.txt`：`dumpsys meminfo` 的 Java Heap / Native Heap / TOTAL PSS / TOTAL RSS
- `gfxinfo-10mb-cold.txt` / `gfxinfo-jiangmo.txt`：20 次翻页 gfxinfo
- `raw/open-*-indicator.txt`：每次打开后所在页（采样时书库进度）
