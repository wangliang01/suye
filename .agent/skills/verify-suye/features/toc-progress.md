# 目录与进度

阅读页的目录（TOC）与进度记忆：从目录跳到章节；退出后再次打开同一本书，回到上次阅读位置。

## Sub-features

- `toc-open` 阅读页打开目录。
- `toc-jump` 点目录条目跳到对应章节。
- `progress-save` 翻页后进度保存。
- `progress-resume` 杀进程重启后重新打开书，回到上次位置。

## How to get to it (user POV)

- 阅读页 → 菜单 → 目录 → 点章节。
- 阅读中退出应用 → 再次打开同一本书。

## Driving it with adb

Preconditions:

- 已导入含多章节的样例书（`verification/fixtures/sample.txt` 含三章）。
- 已进入阅读页。

- **打开目录。** 阅读页菜单 → `suye-verify.sh tap-id toc_button`（或 `tap-text 目录`）。期望：出现章节列表（「第一章 …」等）。
- **跳转章节。** `suye-verify.sh tap-text 第二章`。期望：正文显示第二章文本。
- **进度记忆。** 翻到第 N 页 → `adb -s emulator-5554 shell am force-stop top.wlv587.suye` → `suye-verify.sh launch` → 打开同一本书 → 正文回到第 N 页（`ui.xml` 文本与退出前一致）。
- **Proof。** 退出前 `ui.xml` + 重启后 `ui.xml` 放 `verification/evidence/toc-progress/`。

## Gotchas

- 未实现（2026-12-30 骨架阶段）。
- 进度记忆必须用 `am force-stop` 后冷启动验证，不能只切后台。
- 目录条目文本要能稳定匹配（章节标题）。
