# v0.1.6（T15）release 基准 — run-006

- 构建：`app/build/outputs/apk/release/app-release.apk`（`versionCode=7`, `versionName=0.1.6`）
- 体积：16,551,725 bytes（15.8 MB）
- SHA-256：`bf29fc8724e04dc3420a7352c904c6b3442cd4ca815a9f60fe89a40c928ec1e0`
- 签名：V2，`CN=SuYe`
- 设备：模拟器 `suye_api33`（1080×2400，420dpi，x86_64，swiftshader）

## 汇总与对比（vs v0.1.5 run-005）

| 指标 | v0.1.5 (run-005) | v0.1.6 (run-006) | 验收线 |
| --- | --- | --- | --- |
| APK 体积 | 16,535,345 bytes | 16,551,725 bytes | < 20 MB |
| 冷启动（中位，8 次） | 1010 ms* | 926 ms*（872–1034） | < 1 s |
| 阅读页 PSS（sample） | 63,157 KB | 63,856 KB | < 150 MB |
| 阅读页 PSS（10MB TXT） | 99,417 KB | 103,480 KB | < 150 MB |
| 10MB 首屏（冷进程） | 714 ms | 663 ms（15,516 页） | < 1 s |
| 10MB 首屏（重开） | 355 ms | 325 ms | < 1 s |
| 10MB 全书后台分页（冷/热） | 4.72s / 3.97s | 4.49s / 3.58s | — |
| 20 次翻页 gfxinfo | 308 帧 / Janky 33 (10.71%) / p50 17 / p90 28 / p95 32 / p99 53 ms | 309 帧 / Janky 35 (11.33%) / p50 17 / p90 28 / p95 34 / p99 61 ms | 真机 60fps |

\* 冷启动仍受本机环境偏慢影响（同环境 v0.1.4 对照曾测得中位 1115 ms，见 `run-005/env-note.txt`）；冷启动路径本轮未改（书架页），参考基线取 `run-004` 干净环境的 584 ms。

## release 抽查（T15 工具栏）

- `sample` 打开 `1/6`；`release-reader.png/xml`（阅读态：弱化「‹ 第一章 清晨」、无状态栏）
- 点中间 1/3 → `release-toolbar.png/xml`（菜单态：`reader_top_toolbar` + `reader_toolbar`，`toolbar_progress_text` = `1/6 · 16.7%`，状态栏出现）
- 返回键收起 → 50ms 连滑 3 次 → `4/6` → force-stop 重启 → `4/6` → 点中间 → 工具栏 `4/6 · 66.7%`
- `open-10mb-first-page.png/xml`（`1/15516`）

## 文件清单

- `apk.txt` / `cold-start.txt`
- `open-10mb-cold.txt` / `open-10mb-warm.txt` / `open-10mb-first-page.{png,xml}`
- `pss-reader.txt` / `pss-10mb-reader.txt` / `gfxinfo-release.txt`
- `release-reader.{png,xml}` / `release-toolbar.{png,xml}`
