# 书架与导入

书架是应用入口页：显示书架上的书；空书架显示空态；通过右下角「导入」按钮把本地 TXT 加入书架；点击书打开阅读页。

## Sub-features

- `shelf-empty` 空书架显示空态文案「书架空空如也」和提示「导入一本 TXT 或 EPUB 开始阅读」。
- `shelf-import-entry` 点右下角「导入」浮动按钮（resource-id `import_fab`）打开系统文件选择器。
- `shelf-import` 导入本地 TXT 文件：解析成功后出现在书架（已实现，T1）；EPUB 待 T7。
- `shelf-list` 书架列出已导入的书（书名 = 文件名去扩展名）。
- `shelf-open` 点击书架上的书进入阅读页。

## How to get to it (user POV)

- 冷启动应用，直接进入书架页（标题「素页」）。
- 点右下角「导入」按钮 → 系统文件选择器（DocumentsUI）→ 选 TXT 文件。
- 点书架上的书名 → 进入阅读页。

## Driving it with adb

Preconditions:

- 模拟器在线，`suye-verify.sh doctor` 输出 `doctor: PASS`。
- 应用数据干净（空书架）：`adb -s emulator-5554 shell pm clear top.wlv587.suye`。
- 样例书已推到设备：`MSYS_NO_PATHCONV=1 adb -s emulator-5554 push verification/fixtures/sample.txt /sdcard/Download/sample.txt`。

- **空态。** 冷启动进入书架。运行 `suye-verify.sh launch`。UI 树出现 `text="素页"`、`text="书架空空如也"`、`text="导入一本 TXT 或 EPUB 开始阅读"`，且 `resource-id="import_fab"` 存在。
- **导入 TXT。** 运行 `suye-verify.sh tap-id import_fab` 打开系统文件选择器（package `com.google.android.documentsui`）；然后 `suye-verify.sh tap-desc "Show roots"` → `suye-verify.sh tap-text Downloads` → `suye-verify.sh tap-text sample.txt`。回到素页后：`suye-verify.sh toast-text` 输出 `text=已导入：sample`；书架出现 `text="sample"` 与 `resource-id="book_list"`，空态文案消失。
- **打开书。** `suye-verify.sh tap-text sample`。期望：进入阅读页（`resource-id="reader_content"`，出现第一章正文）。
- **持久化。** `adb -s emulator-5554 shell am force-stop top.wlv587.suye` → `suye-verify.sh launch` → 书架仍有 `sample`。
- **Proof。** `suye-verify.sh evidence bookshelf-import run-002`（书架有书）与 `run-001`（骨架阶段空态 + 占位 Toast）。`ui.xml` 含 `book_list` / `sample`，`screenshot.png` 为书架页。

## Gotchas

- `run-001` 是 2026-12-30 骨架阶段的证据（空态 + 导入按钮占位 Toast）；同日 T1 已实现 TXT 导入/书架/打开，`run-002` 为 T1 证据。EPUB 导入（T7）未实现。
- Toast 不出现在 `uiautomator dump` 里；用 `suye-verify.sh toast-text`（`dumpsys notification` 的 Toast Queue）确认，且要在点击后约 2 秒内执行。
- 文件选择器是系统 DocumentsUI（package `com.google.android.documentsui`），不是素页界面；Recent 视图可能不显示刚 push 的文件，需走 `Show roots` → `Downloads`。
- `adb push` 到设备路径在 Git Bash 下必须 `MSYS_NO_PATHCONV=1`，否则 `/sdcard/...` 被转成 Windows 路径。
- `testTag` 只有在根节点设置 `testTagsAsResourceId = true` 时才暴露成 `resource-id`（当前已设置）。
- `pm clear` 会删除书库（filesDir/library）；清空后要重新 `suye-verify.sh launch`。
