# v0.1.14（T25 视窗懒分页 + T26 大 EPUB 流式按需读取）基准 — run-012

> **更正（2027-01-01 晚）**：本目录数据实际采自 **debug APK**，不是 release。发版时用 `suye-verify.sh install`
> 装的包是 `app/build/outputs/apk/debug/app-debug.apk`（设备上 `flags=[DEBUGGABLE]`、versionName 0.1.13 可证），
> `apk.txt` 里的 v0.1.14 release 哈希只对应上传的发布包，不对应本次测量的包。
> **真正的 release 基准见 `../run-013/`**（v0.1.15，卸载 debug 后全新安装 release APK 复测）。本目录保留作 debug 参考。

- 构建：`build/suye-0.1.14.apk`（`versionCode=15`, `versionName=0.1.14`）
- 体积：16,918,850 bytes（16.1 MB）
- SHA-256：`9f2ff67a59b958c2439ad56ee36892d9f02fe021fcba30df9ee5babf0b0a2a61`
- 签名：V2，`CN=SuYe`
- 设备：模拟器 `suye_api33`（1080×2400，420dpi，x86_64，swiftshader 软件渲染）
- 书：`sample.txt`（3 章）、`large-10mb.txt`（372 章 / 12.9MB）、`verification/fixtures/sample.epub`、`verification/fixtures/local-books/jiangmo.epub`（373MB，不入库）

## 汇总

| 指标 | 验收线 | v0.1.14 | v0.1.13（对照） |
| --- | --- | --- | --- |
| APK 体积 | < 20 MB | 16,918,850 bytes（16.1 MB） | 16,687,386 |
| 冷启动（中位，8 次） | < 1 s | **1,315 ms**（1,248 / 1,281 / 1,284 / 1,302 / 1,319 / 1,349 / 1,399 / 1,523） | 1,179 ms（5 次） |
| 阅读页 PSS（sample.txt） | < 150 MB | 105,841 KB | 71,122 KB（含 10MB 旧数据） |
| 阅读页 PSS（sample.epub，插图页） | < 150 MB | 104,979 KB | — |
| 阅读页 PSS（10MB 大书，静置后） | < 150 MB | 139,032–142,612 KB | 131,537 KB |
| 阅读页 PSS（373MB 彩绘西游记，插图页） | < 150 MB | **124,752 KB** | 导入即 OOM |
| 20 次翻页（sample.txt） | 60 fps | 80 帧 / Janky 9（11.25%）/ p50 18 / p90 32 / p95 44 ms | 306 帧 / 52（16.99%）/ 21 / 36 / 44 ms |
| 20 次翻页（10MB 大书） | 60 fps | 310 帧 / Janky 43（13.87%）/ p50 16 / p90 32 / p95 38 ms | 307 帧 / 48（15.64%）/ 18 / 36 / 48 ms |
| 打开 10MB TXT 首屏 | < 1 s | click → first-page **500 ms**（解析 163 ms） | 808 ms（解析 183 ms） |
| 10MB 后台全书分页 | — | **无（0）** | 6,916 ms / 15,516 页 |
| 打开 373MB 彩绘西游记 | — | 解析 29 ms / 首屏 129 ms，插图正常 | OOM |

说明：

- **冷启动仍未达标**（中位 1,315 ms）：本机宿主内存偏紧，同日 v0.1.13 在 run-009 也是 1,179 ms；软件渲染模拟器不代表真机。T25/T26 没有改动冷启动路径。
- **PSS 与 v0.1.13 的差异不可直接比较**：v0.1.13 的 71,122 KB 是旧「sample」读数口径，本次 sample.txt 105,841 KB / sample.epub 104,979 KB 含更完整的进程（且模拟器已常驻多本大书后测量）；量级都在 150MB 线内。10MB 大书 139–143 MB 略高于 v0.1.13 的 131.5 MB（后台全书分页移除后堆内字符串仍在，见 run-011 分析）。
- **sample.txt 20 次翻页只有 80 帧**：3 章翻完后点击落在末页阻尼区（未再产生新帧），只作趋势参考；以 10MB 大书 310 帧那组为准。
- 翻页帧率模拟器噪声大（历史 8%–29%），真机为准。

## 文件清单

- `apk.txt`：版本 / 体积 / SHA-256 / 签名
- `cold-start.txt`：8 次冷启动 TotalTime
- `open-10mb-cold.txt`：click / parse / first-page 打点（无 `paged` 行）
- `open-jiangmo-release.txt`：373MB 彩绘西游记 release 打点
- `pss-sample-txt.txt` / `pss-sample-epub.txt` / `pss-10mb.txt` / `pss-10mb-settled.txt` / `pss-jiangmo-release.txt`
- `gfxinfo-sample-txt.txt` / `gfxinfo-10mb.txt` / `gfxinfo-sample-epub.txt`（后者仅 6 帧，无效采集，保留以示未采用）
- `10mb-first-page.png/.xml`：10MB 大书首屏（第185章 13/42 · 49.2%）
