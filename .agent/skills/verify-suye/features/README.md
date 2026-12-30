# 素页验证地图

本目录是素页（SuYe）用户可见行为的维护型验证来源。驱动前先读本索引，再用对应的功能文件当配方。

## Baseline preconditions

- 模拟器 `suye_api33` 在线（serial `emulator-5554`），否则先 `suye-verify.sh emulator-start`。
- 最新 debug APK 已构建并安装：`suye-verify.sh build && suye-verify.sh install`。
- 应用数据干净：首次安装，或 `adb -s emulator-5554 shell pm clear top.wlv587.suye`。
- 样例书：`verification/fixtures/sample.txt`（三章中文文本），需要时推到设备：
  `adb -s emulator-5554 push verification/fixtures/sample.txt /sdcard/Download/sample.txt`
- `suye-verify.sh doctor` 输出 `doctor: PASS`。
- 只驱动本次验证启动的模拟器实例（serial 固定 `emulator-5554`）。

## Driving conventions

- 每条配方从 baseline 状态开始，除非它的 Preconditions 另有说明。
- 优先用稳定句柄：Compose `testTag` 暴露的 `resource-id`、中文文案 `text`。不用固定坐标。
- 命令按字面执行，保留引号与中文。
- 用 `.agent/skills/verify-suye/scripts/suye-verify.sh` 驱动；手工 `adb shell` 时设备路径要加 `MSYS_NO_PATHCONV=1`。
- 变更数据后恢复 seed 状态；清理不删证据。

## Proof and skip reporting

- 抓「用户动作」和「动作后的状态」，不只抓最终画面。
- UI 证据 = 截图 + UI 树（`ui.xml`）。
- 指标证据 = `metrics.txt`（APK 大小、versionName、PSS、gfxinfo）。
- 记录功能 ID 与入口。
- 路径不可达时报告尝试过的命令和未满足的前置条件。
- 不要把跳过的入口（未实现）说成已验证。

## Feature entry contract

每个功能文件以 H1 标题和一段描述开头，然后依次恰好四个 H2：

1. `Sub-features`
2. `How to get to it (user POV)`
3. `Driving it with adb`
4. `Gotchas`

## Features

- [书架与导入](./bookshelf-import.md) —— 空态、导入入口、封面网格与进度、导入 TXT/EPUB、打开书。
- [阅读页](./reader.md) —— 打开书、正文显示、翻页、翻页动画、主题。
- [排版设置](./typography.md) —— 字体、字号、行距、边距、对齐与持久化。
- [目录与进度](./toc-progress.md) —— 目录、章节跳转、进度保存与恢复。
- [书签](./bookmarks.md) —— 添加、列表、跳转、删除。
- [基准与发布](./benchmarks.md) —— release 基准（冷启动/PSS/翻页帧率/APK 体积/打开 10MB TXT）与 GitHub Release。
