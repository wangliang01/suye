# v0.1.7（T16 unslop + T17 整页跟手）release 基准 — run-007

- 构建：`app/build/outputs/apk/release/app-release.apk`（`versionCode=8`, `versionName=0.1.7`）
- 体积：16,568,109 bytes（15.8 MB）
- SHA-256：`fbdec95265b288b05318c68a0e21130bce47fd5a894f8d05f5707309b3067fac`
- 签名：V2，`CN=SuYe`
- 设备：模拟器 `suye_api33`（1080×2400，420dpi，x86_64，swiftshader）
- 安装：先 `adb uninstall top.wlv587.suye` 卸 debug，再装 release；`/sdcard/Download` 的 sample.txt 与 large-10mb.txt 经系统文件选择器重新导入

## 汇总与对比（vs v0.1.6 run-006）

| 指标 | v0.1.6 (run-006) | v0.1.7 (run-007) | 验收线 |
| --- | --- | --- | --- |
| APK 体积 | 16,551,725 bytes | 16,568,109 bytes | < 20 MB |
| 冷启动（中位，8 次） | 926 ms* | 928 ms*（898–1001） | < 1 s |
| 阅读页 PSS（sample） | 63,856 KB | 61,299 KB | < 150 MB |
| 阅读页 PSS（10MB TXT） | 103,480 KB | 114,036 KB（后续会话 109,064–118,827） | < 150 MB |
| 10MB 首屏（冷进程） | 663 ms | 733 ms（15,516 页） | < 1 s |
| 10MB 首屏（同进程重开） | 325 ms | 406 ms | < 1 s |
| 10MB 全书后台分页（冷/热） | 4.49s / 3.58s | 4.79s / 4.36s | — |
| 20 次翻页 gfxinfo | 309 帧 / Janky 35 (11.33%) / p50 17 / p90 28 / p95 34 / p99 61 ms | 7 轮中位 19.33%（范围 7.81–27.05%）、p50 18–27 / p90 26–57 ms；同日 v0.1.6 对照 3 轮中位 12.62%（9.72–29.28%），见 `gfxinfo-rounds.txt` | 真机 60fps |

\* 冷启动仍受本机环境偏慢影响（同环境 v0.1.4 曾测得中位 1115 ms）；本轮从卸载 debug → 全新安装 release 后测。
\* 本轮宿主内存偏紧（2 GB 主机长期使用），同一 APK 的 gfxinfo Janky 可从 7.81% 摆到 29.28%，版本间差异被噪声放大；
  `gfxinfo-release.txt` 与 `gfxinfo-v017-2..7.txt`、`gfxinfo-v016-1..3.txt` 为全部原始数据，不做挑选。
  debug 模拟器对照（sample，20 次交替点击）：T17 3 轮 9.38–10.34% vs T16 单次 8.15%（`../reader/run-012/results.txt`）。
  10MB 首屏/全书分页较 v0.1.6 慢 70–90 ms / 约 0.3–0.8 s，同属宿主变慢的量级（v0.1.7 未改分页与解析）。

## release 抽查（T16/T17）

- `release-reader.png/xml`：sample `1/6`，阅读态 `reader_header_title`「第一章 清晨」、`reader_footer`、`reader_page_indicator` `1/6`（bounds 与 debug 证据一致）
- `release-toolbar.png/xml`：点中间 1/3 → `reader_top_toolbar` + `reader_toolbar`，`toolbar_progress_text` = `1/6 · 16.7%`
- T17 整页跟手（release）：翻到 `3/6` 后慢拖中帧 `release-mid-drag.png/xml` —— 下层静止的下一页带自己的页眉「第二章 午后」[79,133][257,182] 与页脚 4/6 [63,2318][1017,2358]，当前页页脚左移到 [0,2318][748,2358]；拖回取消仍 `3/6`「第一章 清晨」
- `reader_back` 返回书架 → 重开 large-10mb 回到上次进度（进度持久化）
- `open-10mb-first-page.png/xml`：`1/15516`

## 文件清单

- `apk.txt` / `cold-start.txt` / `pss-reader.txt` / `pss-10mb-reader.txt`
- `open-10mb-cold.txt`：parse 195ms / first-page 733ms / paged 4788ms pages=15516
- `open-10mb-warm.txt`：parse 180ms / first-page 406ms / paged 4362ms pages=15516
- `open-10mb-first-page.{png,xml}`
- `gfxinfo-release.txt`、`gfxinfo-v017-2..7.txt`、`gfxinfo-v016-1..3.txt`、`gfxinfo-rounds.txt`
- `release-reader.{png,xml}` / `release-toolbar.{png,xml}` / `release-mid-drag.{png,xml}`
