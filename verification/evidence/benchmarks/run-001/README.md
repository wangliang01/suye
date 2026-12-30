# 基准测试 run-001（T9，2026-12-31）

环境：release APK（`versionName 0.1.0`，签名 `CN=SuYe`，16,384,301 bytes / 15.6MB，sha256 `74d4d943…`，详见 `apk.txt`），
模拟器 `suye_api33`（Android 13 / API 33 / x86_64 / 4 核 / 1080×2400 / swiftshader 软件渲染，无硬件加速）。
**模拟器不是中端真机**：数值只代表本模拟器，真机实测后可校准（Q12「中端机实测，可校准」）。

## 汇总（验收硬指标对照）

| 指标 | 目标 | 实测（release / 模拟器） | 结果 | 证据 |
|---|---|---|---|---|
| 冷启动 | < 1s | 693 / 631 / 600 ms（中位数 631ms） | 达标 | `cold-start.txt` |
| 阅读页 PSS | < 150MB | sample 61,470 KB（~60MB）；10MB TXT 119,467 KB（~117MB） | 达标 | `pss-reader.txt` / `pss-10mb-reader.txt` |
| 翻页 60fps | 60fps | 20 次翻页：915 帧，Janky 36（3.93%），p50 17ms / p90 24ms / p95 27ms / p99 46ms | 达标（模拟器软件渲染） | `gfxinfo-release.txt` |
| APK 体积 | < 20MB | 16,384,301 bytes（15.6MB） | 达标 | `apk.txt` |
| 打开 10MB TXT | < 1s | 点击→首屏：冷进程 377ms、同进程重开 321ms；点击→全书分页完成 3083ms / 3045ms | 首屏达标；全书分页约 3s 在后台补齐 | `open-10mb-cold.txt` / `open-10mb-warm.txt` |
| 同机同书对标 ReadEra | 记录 | **未测**：模拟器 x86_64 装不上（ReadEra 仅 arm64-v8a 原生库） | 待真机补测 | `readera-attempt.txt` |

## 方法

- 冷启动：`adb shell am start -W -n top.wlv587.suye/.MainActivity`，每次先 `am force-stop`；取 `TotalTime`。
- PSS：`adb shell dumpsys meminfo top.wlv587.suye` 的 `TOTAL PSS`；sample 与 10MB 均在全新进程（force-stop 后 launch）打开书后测。
- 翻页：`dumpsys gfxinfo top.wlv587.suye reset` 后在 10MB 书上连续 20 次 `tap-id reader_next`（每次间隔 0.8s），再读 `dumpsys gfxinfo`。
- 打开 10MB TXT：`scripts/make-large-txt.py` 生成 `build/fixtures/large-10mb.txt`（12,914,880 bytes、372 章、sha256 `aacc8d75…`，未入库），推到 `/sdcard/Download/` 用应用内「导入」导入；
  用 `adb logcat -v epoch -s SuyeBench` 的 `click`（点书架书名）/ `parse` / `first-page`（首屏已组合）/ `paged`（全书分页完成）打点算耗时（设备与主机同一时钟）。测前用目录跳到第一章，保证从第 1 页开始（`1/27801`）。
- 旧记录 `open-10mb-ms=48549` 作废：当时用 `wait-ui "1/"` 等待，但 `wait-ui` 只精确匹配 `text="..."`，永远匹配不到 `1/27381`，耗时含 15s 超时与 uiautomator dump 开销。

## 10MB TXT 打开耗时明细（epoch 秒）

```
cold（force-stop → launch → 点 large-10mb）:
  click 1798653340.091 → parse 1798653340.276（+185ms）→ first-page 1798653340.468（+377ms）→ paged 1798653343.174（+3083ms）
warm（返回书架再点开）:
  click 1798653364.113 → parse 1798653364.285（+172ms）→ first-page 1798653364.434（+321ms）→ paged 1798653367.158（+3045ms）
```

T9 为此改了分页策略（见 `docs/adr/0003-incremental-pagination.md`）：首章同步分页、其余章节每批 16 章后台补齐（批间 `yield`），页表只追加，已显示页号不变。
10MB / 372 章 / 27,801 页：首章分完即可见首屏（< 0.4s），约 3.1s 补齐全部页（页码 `1/27801` 在补齐后稳定）。

## 文件

- `apk.txt` — release APK 大小 / sha256 / 签名证书 / 设备信息 / 10MB 样例信息
- `cold-start.txt` — 冷启动 3 次 `am start -W`
- `open-10mb-cold.txt`、`open-10mb-warm.txt` — 10MB 打开打点（logcat epoch）
- `open-10mb-first-page.png` — 10MB 书首屏截图（`1/27801`）
- `pss-reader.txt`、`pss-10mb-reader.txt` — 阅读页 PSS
- `gfxinfo-release.txt` — 20 次翻页后的 release gfxinfo
- `readera-attempt.txt` — ReadEra 安装尝试与失败原因
