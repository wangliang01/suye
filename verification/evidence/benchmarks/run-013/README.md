# v0.1.15（SVG `<image>` 封面解析 + 真正的 release 基准）release 基准 — run-013

- 构建：`build/suye-0.1.15.apk`（`versionCode=16`, `versionName=0.1.15`，release 非 debuggable，V2 `CN=SuYe`）
- 体积：16,919,666 bytes（16.1 MB）
- SHA-256：`bc2a0276262f7ca475242e97202856fa498e1ce2ee3c40eb9acfd84aefca506f`
- 设备：模拟器 `suye_api33`（1080×2400，420dpi，x86_64，swiftshader 软件渲染）
- 安装方式：`adb uninstall top.wlv587.suye`（旧 debug 包）→ `adb install suye-0.1.15.apk` → 重新导入 sample.txt / large-10mb.txt / sample.epub / jiangmo.epub
- 书：`sample.txt`（3 章）、`large-10mb.txt`（372 章 / 12.9MB）、`sample.epub`、`jiangmo.epub`（373MB，`verification/fixtures/local-books/`，不入库）

> **为什么有 run-013**：`run-012` 是在 v0.1.14 发布时用 `suye-verify.sh install`（装的是 **debug** APK）采集的，
> 不是 release 数据；该目录已加更正说明并保留。本目录是卸载 debug 包、安装真正 release APK 后的复测。

## 汇总

| 指标 | 验收线 | v0.1.15 release | run-012（实为 debug） |
| --- | --- | --- | --- |
| APK 体积 | < 20 MB | 16,919,666 bytes（16.1 MB） | 16,918,850 |
| 冷启动（中位，8 次） | < 1 s | **801 ms**（754 / 759 / 797 / 799 / 802 / 812 / 846 / 856） | 1,315 ms |
| 阅读页 PSS（sample.txt） | < 150 MB | 73,077 KB | 105,841 KB |
| 阅读页 PSS（sample.epub，插图页） | < 150 MB | 83,136 KB | 104,979 KB |
| 阅读页 PSS（10MB 大书，打开后） | < 150 MB | 126,757 KB（翻 20 页后 101,863 KB） | 139,032–142,612 KB |
| 阅读页 PSS（373MB 彩绘，封面页） | < 150 MB | 82,151 KB | — |
| 阅读页 PSS（373MB 彩绘，插图页） | < 150 MB | 96,468 KB | 124,752 KB |
| 彩绘 20 次翻页后 PSS | — | 151,442 KB（静置 8s 后 124,031 KB） | — |
| 20 次翻页（10MB 大书） | 60 fps | 305 帧 / Janky 45（14.75%）/ p50 17 / p90 34 / p95 48 ms | 310 帧 / 43（13.87%）/ 16 / 32 / 38 ms |
| 20 次翻页（373MB 彩绘） | 60 fps | 329 帧 / Janky 35（10.64%）/ p50 18 / p90 32 / p95 34 ms | — |
| 打开 10MB TXT 首屏 | < 1 s | click → first-page **289 ms**（解析 135 ms） | 500 ms |
| 打开 373MB 彩绘首屏 | — | click → first-page **70 ms**（解析 25 ms），封面页 `reader_image` [375,510][704,1917] | 129 ms |

说明：

- 冷启动达标（中位 801 ms）。同一模拟器 debug 包（run-012）为 1,315 ms，debug 明显更慢。
- 373MB 彩绘 20 次翻页后瞬时 PSS 151,442 KB（Native Heap 85,236 KB，翻页中解码缓冲 + 32MB 插图缓存），
  静置 8 s 后回落到 124,031 KB；插图缓存上限 32MB 生效，不再随翻页单调上涨（见 `../reader/run-018/`）。
- 翻页帧率模拟器噪声大（历史 8%–29%），只作趋势参考。

## 文件清单

- `apk.txt`：版本 / 体积 / SHA-256 / 签名
- `cold-start.txt`：8 次冷启动 TotalTime
- `open-sample-txt.txt` / `open-sample-epub.txt` / `open-10mb-cold.txt` / `open-jiangmo.txt`：SuyeBench 打点（无 `paged` 行）
- `pss-*.txt`：各场景 `dumpsys meminfo`（Java Heap / Native Heap / TOTAL PSS / TOTAL RSS）
- `gfxinfo-10mb.txt` / `gfxinfo-jiangmo.txt`：20 次翻页 gfxinfo
