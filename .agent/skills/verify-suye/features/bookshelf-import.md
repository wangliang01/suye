# 书架与导入

书架是应用入口页：显示书架上的书；空书架显示空态；通过右下角「导入」按钮把本地 TXT/EPUB 加入书架；点击书打开阅读页。

## Sub-features

- `shelf-empty` 空书架显示空态文案「书架空空如也」和提示「导入一本 TXT 或 EPUB 开始阅读」。
- `shelf-import-entry` 点右下角「导入」浮动按钮（resource-id `import_fab`）打开导入入口。
- `shelf-import` 导入本地 TXT 或 EPUB 文件，解析成功后出现在书架。
- `shelf-list` 书架列出已导入的书（书名/封面）。
- `shelf-open` 点击书架上的书进入阅读页。

## How to get to it (user POV)

- 冷启动应用，直接进入书架页（标题「素页」）。
- 点右下角「导入」按钮 → 选择 TXT/EPUB 文件。
- 点书架上的书名 → 进入阅读页。

## Driving it with adb

Preconditions:

- 模拟器在线，`suye-verify.sh doctor` 输出 `doctor: PASS`。
- 应用数据干净（空书架）：`adb -s emulator-5554 shell pm clear top.wlv587.suye`。

- **空态。** 冷启动进入书架。运行 `suye-verify.sh launch`。`am start -W` 打印 `Status: ok`，UI 树出现 `text="素页"`、`text="书架空空如也"`、`text="导入一本 TXT 或 EPUB 开始阅读"`，且 `resource-id="import_fab"` 存在。
- **导入入口（当前骨架：占位 Toast）。** 点「导入」按钮。运行 `suye-verify.sh tap-id import_fab`，立刻运行 `suye-verify.sh toast-text`。当前骨架出现 `text=导入功能开发中`。
- **导入 TXT（未实现）。** 推样例书 `adb -s emulator-5554 push verification/fixtures/sample.txt /sdcard/Download/sample.txt`，点 `import_fab`，在系统文件选择器（package `com.google.android.documentsui`）里选 `sample.txt`。期望：回到书架后出现 `sample` 书名，空态文案消失。
- **打开书（未实现）。** `suye-verify.sh tap-text sample`。期望：进入阅读页，UI 树出现正文文本。
- **Proof。** `suye-verify.sh evidence bookshelf-import run-001`。`ui.xml` 含 `书架空空如也` 与 `import_fab`，`screenshot.png` 为书架页。

## Gotchas

- 骨架阶段（2026-12-30）只实现了空态 + 导入按钮占位：点 `import_fab` 弹 Toast「导入功能开发中」。`shelf-import` / `shelf-list` / `shelf-open` 的 journey 尚未实现，跑到这里失败是预期——实现后更新本文件。
- Toast 不出现在 `uiautomator dump` 里（uiautomator 只 dump 应用窗口）；用 `suye-verify.sh toast-text`（`dumpsys notification` 的 Toast Queue）确认，且要在点击后约 2 秒内执行。
- 文件选择器是系统 DocumentsUI，不是素页界面；选文件后系统返回素页。
- `testTag` 只有在根节点设置 `testTagsAsResourceId = true` 时才暴露成 `resource-id`（当前已设置）。
- `pm clear` 之后要重新 `suye-verify.sh launch`。
