---
name: verify-suye
description: 验证素页（SuYe）Android 阅读器：用 adb 驱动 suye_api33 模拟器里的真实 APK，走用户路径并采集截图/UI 树/logcat/指标作为证据。当需要验证素页功能、跑回归、或按验收指标采集证据时使用。
---

# 素页验证技能（verify-suye）

素页（SuYe）是 Android 原生电子书阅读器（Kotlin + Jetpack Compose；Rust 核心后续接入）。

- 包名：`top.wlv587.suye`
- 入口 Activity：`top.wlv587.suye/.MainActivity`
- 工程：仓库根（`./gradlew :app:assembleDebug`，产物 `app/build/outputs/apk/debug/app-debug.apk`）
- 驱动面：只有 adb（无 Web UI、无 CLI）；观察面：截图、UI 树、logcat、dumpsys 指标
- Helper：`.agent/skills/verify-suye/scripts/suye-verify.sh`（可执行，下面所有 `suye-verify.sh ...` 都指它）

环境（2026-12-30 核实）：

- Android SDK：`$ANDROID_HOME`（`C:\Users\Administrator\AppData\Local\Android\Sdk`），platform `android-37.2`、build-tools `37.0.0`、JDK 17
- AVD：`suye_api33`（Pixel 6，Android 13 / API 33，x86_64，1080×2400），WHPX 加速可用
- 约定 serial：`emulator-5554`（可用环境变量 `SUYE_SERIAL` 覆盖）
- Git Bash 下 `adb shell` 里的设备路径必须加 `MSYS_NO_PATHCONV=1`（helper 已处理；手工跑 adb 时注意）

## Launch

从空数据目录启动到可用状态：

1. 启动模拟器（headless；已在线则直接跳过）：
   `.agent/skills/verify-suye/scripts/suye-verify.sh emulator-start`
   等价于后台执行 `$ANDROID_HOME/emulator/emulator.exe -avd suye_api33 -no-snapshot -no-boot-anim -no-audio -no-window -gpu swiftshader_indirect`，再等 `adb wait-for-device` + `sys.boot_completed=1`（实测约 26s）。
2. 构建 debug APK：`suye-verify.sh build`（即 `./gradlew :app:assembleDebug --console=plain`）。
3. 安装：`suye-verify.sh install`（`adb -s emulator-5554 install -r <apk>`）。
4. 启动并等就绪：`suye-verify.sh launch` —— `am start -W -n top.wlv587.suye/.MainActivity` 会打印 `Status: ok` / `TotalTime`；随后轮询 UI 树直到出现 `text="素页"`。
5. Teardown：`suye-verify.sh cleanup`（`adb -s emulator-5554 emu kill`，只关这个 serial 的模拟器）。

## Doctor

只读检查，任何 FAIL 先按提示修复再驱动：

```
.agent/skills/verify-suye/scripts/suye-verify.sh doctor
```

检查项：设备在线 → `ro.boot.qemu.avd_name` → `sys.boot_completed=1` → `pm path top.wlv587.suye` 非空 → `versionName` → 前台 Activity → 截图可抓。全部 OK 打印 `doctor: PASS`。

## Drive

定位优先用稳定句柄，不用固定坐标：

- Compose 的 `Modifier.testTag("...")` 在根节点设置 `testTagsAsResourceId = true` 后，会以 `resource-id` 出现在 UI 树里（书架：`import_fab`、`book_list`、`book_item_<uuid>`；阅读页：`reader_*`、`typo_*`、`toc_*`、`bookmark_*`）。
- 文本节点用 `text`（中文文案：`素页`、`书架`、`书架空空如也`、`导入一本 TXT 或 EPUB 开始阅读`、`导入`、`TXT · 未读`）。

命令：

- `suye-verify.sh tap-id import_fab` —— dump UI 树，取该节点 bounds 中心，`input tap`
- `suye-verify.sh tap-text 导入` —— 同上，按 `text` 定位
- `suye-verify.sh tap-desc "Show roots"` —— 同上，按 `content-desc` 定位（系统 DocumentsUI 等没有 resource-id/text 的按钮）
- `suye-verify.sh dump-ui` —— 打印当前 UI 树 XML（判断当前状态）
- `suye-verify.sh wait-ui 素页` —— 轮询直到 UI 树出现该文本
- `suye-verify.sh toast-text` —— 打印当前 Toast 文本（Toast 不在 UI 树里，用 `dumpsys notification` 的 Toast Queue；点击后约 2 秒内执行）
- 自由手势：`adb -s emulator-5554 shell input swipe 540 1800 540 600 300`

节点不存在时 `tap-id` / `tap-text` 会返回非零并打印 `FAIL: no node with ...`。

## Evidence

- 证据目录：`verification/evidence/<feature>/<run-id>/`（run-id 自拟，如 `run-001`）
- 采集：`suye-verify.sh evidence <feature> <run-id>` → `screenshot.png`、`ui.xml`、`logcat.txt`、`metrics.txt`（APK 大小、versionName、`dumpsys meminfo` 的 TOTAL、`dumpsys gfxinfo` 的帧数与 percentile）。
- 证明标准：
  - 走真实用户路径（启动 → 操作 → 观察），不用测试专用接口或内部 setter。
  - 同时抓「动作」和「动作后的状态」：操作前 dump-ui / 截图，操作后 dump-ui / 截图 / toast-text。
  - 可见状态与副作用一起验（如导入后书架出现书名，同时文件已落盘）。
  - 清理只删实例和临时状态，证据永远保留在 `verification/evidence/`。
  - 验收硬指标（交接文件 Q12）：冷启动 < 1s、阅读页 PSS < 150MB、翻页 60fps、APK < 20MB、打开 10MB TXT < 1s —— 以 release 构建、中端真机为准；模拟器 debug 的 `metrics.txt` 只作趋势参考（2026-12-30 骨架实测：debug APK 12.2MB，模拟器冷启动 TotalTime 1992ms）。release 基准与配方见 `features/benchmarks.md` 和 `verification/evidence/benchmarks/run-001/`（2026-12-31）。

## Cleanup

- `suye-verify.sh cleanup` —— `adb -s emulator-5554 emu kill` 并等设备消失。不要按进程名杀 emulator。
- 清空应用数据：`adb -s emulator-5554 shell pm clear top.wlv587.suye`（helper 未封装）。
- 清理后确认 `verification/evidence/` 仍在（证据不随 teardown 删除）。

## Helpers

- `.agent/skills/verify-suye/scripts/suye-verify.sh`（可执行）
- 子命令：`doctor`、`emulator-start`、`build`、`install`、`launch`、`wait-ui <text>`、`dump-ui`、`screenshot <path>`、`tap-id <id>`、`tap-text <text>`、`tap-desc <desc>`、`toast-text`、`evidence <feature> <run-id>`、`cleanup`；无参数运行打印用法。
- 功能地图：`.agent/skills/verify-suye/features/README.md`（先读索引再驱动）。
