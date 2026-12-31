# v0.1.5（T14）release 基准 — run-005

- 构建：`app/build/outputs/apk/release/app-release.apk`（`versionCode=6`, `versionName=0.1.5`）
- 体积：16,535,345 bytes（15.8 MB）
- SHA-256：`69ddb67d9ef7af4efd50a769f5a8f32e61955bfeb0cb731cd27fadb063d3038d`
- 签名：V2，`CN=SuYe`
- 设备：模拟器 `suye_api33`（1080×2400，420dpi，x86_64，swiftshader）

## 汇总与对比（vs v0.1.4 run-004）

| 指标 | v0.1.4 (run-004) | v0.1.5 (run-005) | 验收线 |
| --- | --- | --- | --- |
| APK 体积 | 16,535,345 bytes | 16,535,345 bytes | < 20 MB |
| 冷启动（中位，8 次） | 584 ms | 1010 ms* | < 1 s |
| 阅读页 PSS（sample） | 63,104 KB | 63,157 KB | < 150 MB |
| 阅读页 PSS（10MB TXT） | 97,113 KB | 99,417 KB | < 150 MB |
| 10MB 首屏（冷进程） | 674 ms（14,499 页） | 714 ms（15,516 页） | < 1 s |
| 10MB 首屏（重开） | 361 ms | 355 ms | < 1 s |
| 10MB 全书后台分页（冷/热） | ~5.2s / ~3.9s | 4.72s / 3.97s | — |
| 20 次翻页 gfxinfo | 308 帧 / Janky 39 (12.66%) / p50 17 / p90 34 / p95 44 / p99 57 ms | 308 帧 / Janky 33 (10.71%) / p50 17 / p90 28 / p95 32 / p99 53 ms | 真机 60fps |

\* 环境说明（见 `env-note.txt`）：本次测试期间宿主机与模拟器内存偏紧，同环境下将 v0.1.4 降级安装复测冷启动中位为 1115 ms（3008/1864/1115/1052/1223/1465 ms），v0.1.5 最终包为 1010 ms（1033/904/1020/1097/1068/977/1000/1000 ms），冷启动路径未改、无版本回归；参考基线仍取 run-004 干净环境的 584 ms。

## release 抽查

- `sample` 打开 `1/6` → 快滑 3 次（50ms）`4/6` → 再滑 2 次 `6/6` → `force-stop` 重启恢复 `6/6`
- 截图：`release-reader.png`（段间距 1em）、`release-panel.png`、`open-10mb-first-page.png`（`1/15516`）

## 文件清单

- `apk.txt` / `cold-start.txt` / `env-note.txt`
- `open-10mb-cold.txt` / `open-10mb-warm.txt` / `open-10mb-first-page.{png,xml}`
- `pss-reader.txt` / `pss-10mb-reader.txt` / `gfxinfo-release.txt`
- `release-reader.{png,xml}` / `release-panel.{png,xml}`
