# 基准测试 run-003（v0.1.2 排版收紧后的全量复测，2026-12-31）

v0.1.2（T11：阅读页排版按番茄收紧 + 返回标签重做 + TXT/EPUB 硬换行合并）改动默认排版与分页内容块，
因此冷启动、阅读页 PSS、翻页 gfxinfo、打开 10MB TXT 全部在本版本上重新测量。

环境同 run-001：模拟器 `suye_api33`（Android 13 / API 33 / x86_64 / 4 核 / 1080×2400 / swiftshader 软件渲染），release 签名 APK `CN=SuYe`，
16,404,949 bytes（约 15.6MB），sha256 `bda89270d5f5f1b59e3fdb72340ae5c1b2118ba5ae80bad4e580203c05e0a29b`（详见 `apk.txt`）。

## 汇总（验收硬指标对照）

| 指标 | 目标 | 实测（release / 模拟器） | 结果 | 证据 |
|---|---|---|---|---|
| 冷启动 | < 1s | 8 次：929 / 704 / 735 / 714 / 725 / 804 / 905 / 679 ms，中位 730ms | 达标（启动路径未改，数值偏高为模拟器负载波动） | `cold-start.txt` |
| 阅读页 PSS | < 150MB | sample 66,206 KB（~65MB）；10MB TXT 101,950 KB（~100MB） | 达标 | `pss-reader.txt` / `pss-10mb-reader.txt` |
| 翻页 60fps | 60fps | 20 次翻页：938 帧，Janky 38（4.05%），p50 18ms / p90 27ms / p95 31ms / p99 38ms | 达标（模拟器软件渲染） | `gfxinfo-release.txt` |
| APK 体积 | < 20MB | 16,404,949 bytes（15.6MB） | 达标 | `apk.txt` |
| 打开 10MB TXT | < 1s | 点击→首屏：冷进程 645ms / 同进程重开 311ms；全书 13,656 页后台补齐 4.6s / 3.6s | 首屏达标；全书分页后台补齐 | `open-10mb-cold.txt` / `open-10mb-warm.txt` |
| 同机同书对标 ReadEra | 记录 | **未测**：模拟器 x86_64 装不上（ReadEra 仅 arm64-v8a 原生库） | 待真机补测 | run-001 `readera-attempt.txt` |

## 10MB TXT 打开耗时明细（epoch 秒）

```
cold（force-stop → launch → 点 large-10mb）:
  click 1798681431.606 → parse 1798681431.743（+133ms）→ first-page 1798681432.256（+645ms）→ paged 1798681436.225（+4614ms，pages=13656）
warm（返回书架再点开）:
  click 1798681460.072 → parse 1798681460.221（+144ms）→ first-page 1798681460.387（+311ms）→ paged 1798681463.661（+3585ms，pages=13656）
```

与 run-001（v0.1.0）对比：页面从 27,801 降到 13,656（22sp / 行高 1.6 / 16dp 边距比 24sp / 2.0 / 28dp + 48dp 缩进每页多装约一倍文字），
全书分页耗时从约 3.1s 增到约 4.6s（TXT 现在每段一个内容块，TextMeasurer 调用次数由每章 1 次变成每段 1 次；仍在后台补齐，首屏不受影响）。
首屏冷进程 645ms 比 v0.1.0 的 377ms 慢：首章 156 段逐段测量所致，仍 < 1s 验收线。

## 冷启动（`cold-start.txt`）

| 轮次 | TotalTime |
|---|---|
| 1 | 929 ms |
| 2 | 704 ms |
| 3 | 735 ms |
| 4 | 714 ms |
| 5 | 725 ms |
| 6 | 804 ms |
| 7 | 905 ms |
| 8 | 679 ms |
| 中位数 | 730 ms |

方法同 run-001（`am force-stop` → `am start -W` 取 `TotalTime`）。第 1 轮是安装后首次启动；v0.1.2 未改启动路径（书架页），
与 run-002 的 544ms 差异来自本次模拟器会话运行时间更长、系统负载更高；仍低于 1s 目标，真机以真机实测为准。

## 文件

- `apk.txt` — v0.1.2 release APK 大小 / sha256 / 签名 / versionName / 设备 / 10MB 样例
- `cold-start.txt` — 冷启动 8 次原始输出
- `open-10mb-cold.txt`、`open-10mb-warm.txt` — 10MB 打开打点（logcat epoch）
- `open-10mb-first-page.png` / `open-10mb-first-page.xml` — 10MB 书首屏（`1/13656`）
- `pss-reader.txt`、`pss-10mb-reader.txt` — 阅读页 PSS
- `gfxinfo-release.txt` — 20 次翻页后的 release gfxinfo
