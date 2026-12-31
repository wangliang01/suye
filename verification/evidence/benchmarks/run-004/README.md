# 基准测试 run-004（v0.1.4 连续跟手翻页 + 段间距后的全量复测，2026-12-31）

v0.1.4（T13：三页常驻的连续跟手覆盖翻页、锚点章首屏同步、段间距、排版面板重做）改了翻页状态机与分页内容高度，
因此冷启动、阅读页 PSS、翻页 gfxinfo、打开 10MB TXT 全部在本版本上重新测量。

环境同 run-003：模拟器 `suye_api33`（Android 13 / API 33 / x86_64 / 4 核 / 1080×2400 / swiftshader 软件渲染），release 签名 APK `CN=SuYe`，
16,535,345 bytes（约 15.8MB），sha256 `a09c1c38ab9ab1bb4baf5c40bfc6731ff900d1b97c5272a01dd18d032f2c7f3d`（详见 `apk.txt`）。

## 汇总（验收硬指标对照）

| 指标 | 目标 | 实测（release / 模拟器） | 结果 | 证据 |
|---|---|---|---|---|
| 冷启动 | < 1s | 8 次：633 / 579 / 518 / 539 / 589 / 617 / 637 / 559 ms，中位 584ms | 达标 | `cold-start.txt` |
| 阅读页 PSS | < 150MB | sample 63,104 KB（~62MB）；10MB TXT 97,113 KB（~95MB） | 达标 | `pss-reader.txt` / `pss-10mb-reader.txt` |
| 翻页 60fps | 60fps | 20 次翻页：308 帧，Janky 39（12.66%），p50 17ms / p90 34ms / p95 44ms / p99 57ms | 模拟器软件渲染下未达 60fps 理想线；绝对 janky 帧数与 run-003 相当 | `gfxinfo-release.txt` |
| APK 体积 | < 20MB | 16,535,345 bytes（15.8MB） | 达标 | `apk.txt` |
| 打开 10MB TXT | < 1s | 点击→首屏：冷进程 674ms / 同进程重开 361ms；全书 14,499 页后台补齐 5.2s / 3.9s | 首屏达标；全书分页后台补齐 | `open-10mb-cold.txt` / `open-10mb-warm.txt` |
| 同机同书对标 ReadEra | 记录 | **未测**：模拟器 x86_64 装不上（ReadEra 仅 arm64-v8a 原生库） | 待真机补测 | run-001 `readera-attempt.txt` |

## 翻页帧率说明（与 run-003 对比）

T13 把单次翻页动画从 spring（约 470ms/次）改成 tween 230ms（FastOutSlowInEasing），并让当前页 + 前后邻页三页常驻。
20 次翻页的 gfxinfo 总帧数由 938 降到 308（每次动画约 15 帧，符合 230ms × 60Hz），
但 Janky 帧绝对数几乎不变（38 → 39），所以百分比从 4.05% 升到 12.66%：
**动画变短使分母缩小是主因，不是每帧突然多了 3 倍卡顿**。p50 仍为 17ms，p90/p95 由 27/31ms 升到 34/44ms。
三页常驻在 swiftshader 软件渲染的模拟器上有代价，是否影响真机 60fps 需真机复测（issue「真机基准校准与 ReadEra 同机对比」）。

## 10MB TXT 打开耗时明细（epoch 秒）

```
cold（force-stop → launch → 点 large-10mb）:
  click 1798698083.567 → parse 1798698083.744（+167ms）→ first-page 1798698084.250（+674ms）→ paged 1798698088.778（+5202ms，pages=14499）
warm（返回书架再点开）:
  click 1798698173.007 → parse 1798698173.175（+166ms）→ first-page 1798698173.371（+361ms）→ paged 1798698176.896（+3887ms，pages=14499）
```

与 run-003（v0.1.2）对比：段间距 0.5em 使每页少装一点，13,656 → 14,499 页（+6.2%）；
冷开首屏 645 → 674ms、重开 311 → 361ms、全书后台补齐 4.6 → 5.2s，均仍在线内。
首屏现在同步分「锚点章」而非固定第 1 章，重开有进度的大书不再先显示第 1 页。

## PSS 测量说明

首次安装后立即测会拿到 GC 前的高水位（sample 95,119KB、10MB 124,173KB，Dalvik Heap 34–42MB）。
force-stop 重启或切后台再回前台后回落到稳定值（sample 63,104KB、10MB 97,113KB），与 run-003 的
66,206KB / 101,950KB 同一量级。**本 README 与 README.md 表格采用稳定值**；高水位只作为测量波动记录在此。

## 冷启动（`cold-start.txt`）

| 轮次 | TotalTime |
|---|---|
| 1 | 633 ms |
| 2 | 579 ms |
| 3 | 518 ms |
| 4 | 539 ms |
| 5 | 589 ms |
| 6 | 617 ms |
| 7 | 637 ms |
| 8 | 559 ms |
| 中位数 | 584 ms |

方法同 run-001（`am force-stop` → `am start -W` 取 `TotalTime`）。第 1 轮是安装后首次启动；启动路径（书架页）未改。

## release 行为抽查

- 进度恢复：1/6 → 连点右 1/3 三次 → 4/6 → force-stop 重开 → 直接 4/6（无第 1 页闪现）。
- 面板默认：宋体 / 22 / 1.6 / 16 / 左对齐（`release-panel.png` / `release-panel.xml`）。
- 阅读页截图与 UI 树：`release-reader.png` / `release-reader.xml`。

## 文件

- `apk.txt` — v0.1.4 release APK 大小 / sha256 / 签名 / versionName / 设备 / 10MB 样例
- `cold-start.txt` — 冷启动 8 次原始输出
- `open-10mb-cold.txt`、`open-10mb-warm.txt` — 10MB 打开打点（logcat epoch）
- `open-10mb-first-page.png` / `open-10mb-first-page.xml` — 10MB 书首屏（`1/14499`）
- `pss-reader.txt`、`pss-10mb-reader.txt` — 阅读页 PSS 稳定值
- `gfxinfo-release.txt` — 20 次翻页后的 release gfxinfo
- `release-panel.png/xml`、`release-reader.png/xml` — release 构建面板与阅读页抽查
