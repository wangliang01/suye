# v0.1.17（T29 超长单章按段懒分页）release 冒烟 — run-017

- 构建：`build/suye-0.1.17.apk`（`versionCode=18`, `versionName=0.1.17`，release 非 debuggable，V2 `CN=SuYe`）
- 体积：17,025,670 bytes（16.2 MB）
- SHA-256：`b852d99ac2746739907770cf3cf1e12f204cdb9eb20d6204b513133d21ce7658`
- 代码：v0.1.16 + T29（分页单位改为分页段），与 `run-016` 的 after 包（versionCode 17）代码相同，仅 versionCode/versionName 不同
- 设备：模拟器 `suye_api33`（emulator-5554，1080×2400，420dpi，x86_64，swiftshader）
- 安装：在 T29 最终包（versionCode 17）上 `adb install -r` 覆盖安装，书库与进度保留（书架 8 本）

## 说明（先看）

本次冒烟采集时宿主同时运行另一台模拟器 `quickjot_api33`（emulator-5556），持续占用约 73% CPU（`suye_api33` 本身约 34%），
耗时整体膨胀 3–5×：连未改动的 372 章大书首屏也 992ms（`run-016` clean run 为 266ms）、sample.txt 首屏 239ms
（`run-015` 为 43ms）、`parse` 89–261ms（clean 2–58ms）。本目录的耗时只作冒烟记录（版本可启动、可打开、页数 / 进度正确），
**不作性能结论**；性能结论见 `../run-016/README.md`（04:32 clean run + 04:22–04:28 warm run）。

未重采冷启动 8 次与 20 次翻页 gfxinfo：T29 未改启动路径与翻页动画，宿主争用下重采无意义；沿用 v0.1.16 同代码数据
`../run-015/`（冷启动中位 772ms、20 次翻页 10MB 11.50% / 彩绘 11.56%）。

## 冒烟结果

| 项 | 结果 | 文件 |
| --- | --- | --- |
| 版本 | `versionCode=18` / `versionName=0.1.17`；设备上 APK 17,025,670 bytes | `apk.txt` |
| 书架 | 8 本 | `smoke-shelf.png` / `.xml` |
| 7MB 无章节标记单章 | 打开 `25/26 · 48.7%`（上次进度）；`parse 89ms / segments 215ms segments=315 / first-page 1124ms`（宿主争用）；PSS 94,371KB | `open-single-7mb.txt`、`pss-single-7mb.txt`、`raw-single-7mb-indicator.txt` |
| 10MB 无章节标记单章 | `1/27 · 0.0%`；`parse 166ms / segments 321ms segments=450 / first-page 1026ms`；PSS 119,547KB | `open-single-10mb.txt`、`pss-single-10mb.txt`、`raw-single-10mb-indicator.txt` |
| 372 章大书（对照） | `3/42 · 53.7%`；无 `segments` 行；`parse 261ms / first-page 992ms`；PSS 88,110KB | `open-large-372ch.txt`、`pss-large-372ch.txt`、`raw-large-372ch-indicator.txt` |
| sample.txt 翻页 | `1/1 · 100.0%` 第三章 → 上一页 `2/2 · 89.6%` → `1/2 · 79.2%` 第二章 午后 → `3/3 · 57.0%` | `smoke-sample-prev.txt`、`smoke-sample-page.png` / `.xml` |
| sample.txt 打开 | `parse 36ms / first-page 239ms`（宿主争用）；PSS 69,285KB | `open-sample-txt.txt`、`pss-sample-txt.txt` |
| 崩溃 / ANR | logcat `FATAL EXCEPTION` / `ANR in top.wlv587.suye` 0 行 | `smoke-logcat-fatal-anr.txt` |

## 文件清单

- `apk.txt`：版本 / 体积 / SHA-256 / 签名
- `open-*.txt`：SuyeBench 打点（click / parse / segments / first-page）+ Skipped 行
- `pss-*.txt`：`dumpsys meminfo` 的 Java Heap / Native Heap / TOTAL PSS / TOTAL RSS
- `raw-*-indicator.txt`：打开后页脚指示
- `smoke-shelf.png/.xml`、`smoke-sample-page.png/.xml`、`smoke-sample-prev.txt`、`smoke-logcat-fatal-anr.txt`
