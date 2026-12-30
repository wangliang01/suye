# 基准与发布

release 构建的验收基准：冷启动、阅读页 PSS、翻页帧率、APK 体积、打开 10MB TXT 耗时；发布物是 GitHub Release 上的签名 APK（`suye-0.1.1.apk`；`suye-0.1.0.apk` 为书架改版前的首个发布）。

## Sub-features

- `bench-cold-start` 冷启动：`am start -W` 的 `TotalTime`。
- `bench-pss` 阅读页内存：`dumpsys meminfo top.wlv587.suye` 的 `TOTAL PSS`。
- `bench-gfxinfo` 翻页帧率：`dumpsys gfxinfo top.wlv587.suye`（先 reset，再连续 20 次翻页）。
- `bench-open-10mb` 打开 10MB TXT：logcat `SuyeBench` 打点 `click` → `parse` → `first-page`（首屏）→ `paged`（全书分页完成）。
- `release-apk` 签名 release APK：`app/build/outputs/apk/release/app-release.apk`，GitHub Release 附件 `suye-0.1.1.apk`。

## How to get to it (user POV)

- 用户从 GitHub Releases 下载 `suye-0.1.1.apk` 安装，冷启动直接进书架。
- 导入 10MB TXT 后点书名：首屏立刻可见，页码 `1/<已分页数>` 在后台补齐后稳定为 `1/总页数`。

## Driving it with adb

Preconditions:

- `./gradlew :app:assembleRelease` 已构建；先卸载 debug（签名不同）：`adb -s emulator-5554 uninstall top.wlv587.suye`，再 `adb -s emulator-5554 install -r app/build/outputs/apk/release/app-release.apk`。
- `py scripts/make-large-txt.py build/fixtures/large-10mb.txt`（12,914,880 bytes、372 章），push 到 `/sdcard/Download/` 并在应用里导入。

- **APK 体积 / 签名。** `ls -l app/build/outputs/apk/release/app-release.apk`（v0.1.1：16,400,685 bytes；v0.1.0：16,384,301 bytes）；`apksigner verify --print-certs <apk>`（V2，`CN=SuYe`）。
- **冷启动。** am force-stop → am start -W，取 TotalTime（v0.1.1 书架改版后 3 次：530 / 571 / 544 ms，中位 544ms；v0.1.0 为 693 / 631 / 600 ms）。
- **阅读页 PSS。** force-stop → launch → 点书 → `dumpsys meminfo top.wlv587.suye | grep TOTAL`（sample 61,470 KB；10MB 书 119,467 KB）。
- **翻页帧率。** 打开 10MB 书 → `dumpsys gfxinfo top.wlv587.suye reset` → 20 次 `tap-id reader_next`（间隔 0.8s）→ `dumpsys gfxinfo top.wlv587.suye`（915 帧，Janky 3.93%，p50 17ms）。
- **打开 10MB TXT。** `adb logcat -c` → `tap-text large-10mb` → `adb logcat -d -v epoch -s SuyeBench`：`click` 到 `first-page` 冷进程 377ms / 重开 321ms；`paged` 约 3.1s（27,801 页）。
- **Proof。** `verification/evidence/benchmarks/run-001/`（v0.1.0 全量）：`README.md`（汇总 + 方法）、`apk.txt`、`cold-start.txt`、`open-10mb-cold.txt`、`open-10mb-warm.txt`、`open-10mb-first-page.png`、`pss-reader.txt`、`pss-10mb-reader.txt`、`gfxinfo-release.txt`、`readera-attempt.txt`；`run-002/`（v0.1.1 书架改版后复测冷启动与 APK）：`README.md`、`apk.txt`、`cold-start.txt`。

## Gotchas

- release 构建 `run-as` 不可用（非 debuggable）；改 release 的 SharedPreferences 只能 `pm clear` 或卸载重装。
- `wait-ui <text>` 只精确匹配 UI 树的 `text="..."`：`1/` 永远匹配不到 `1/27801`，测打开耗时不要用它，用 `SuyeBench` 的 logcat epoch 打点（设备与主机同一时钟）。
- `SuyeBench` 打点是相对进入阅读页时刻（`benchStart`）的累计毫秒；改字号触发重新分页时 `parse` 打点仍按 `benchStart` 累计（数值很大，不代表真实解析耗时）。
- 10MB 书首屏可见后，后台分页期间页码总数会从已分页数增长到 27,801；`pages` 只追加，已显示页号不变（`docs/adr/0003-incremental-pagination.md`）。
- gfxinfo 统计的是 reset 之后的帧；翻页前先 reset，翻页间隔 ≥ 0.8s 以免动画叠加。
- 模拟器 x86_64（无 ARM 转译）装不上 ReadEra（只有 arm64-v8a 原生库，`INSTALL_FAILED_NO_MATCHING_ABIS`），同机同书对比未测；尝试记录在 `readera-attempt.txt`，待真机补测。
- 模拟器是 swiftshader 软件渲染，数值只代表本模拟器，不是中端真机。
