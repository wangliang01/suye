# 排版设置

阅读页内的排版设置面板：字体、字号、行距、边距、对齐，修改后正文立即重排并持久化。

## Sub-features

- `typo-font` 字体切换。
- `typo-size` 字号增减。
- `typo-lineheight` 行距调整。
- `typo-margin` 页边距调整。
- `typo-align` 对齐方式（两端对齐/左对齐等）。
- `typo-persist` 设置持久化：重启应用后保留。

## How to get to it (user POV)

- 阅读页 → 点中间调出菜单 → 排版设置。

## Driving it with adb

Preconditions:

- 已打开一本书进入阅读页。
- `suye-verify.sh doctor` 输出 `doctor: PASS`。

- **打开设置面板。** 点阅读页中间区域（或菜单按钮）→ `suye-verify.sh dump-ui` 出现设置项（如 `text="字号"`）。
- **改字号。** `suye-verify.sh tap-id <字号+>` → 正文文本尺寸变化（前后截图对比）。
- **改对齐/行距/边距/字体。** 各点一次，截图对比。
- **持久化。** `adb -s emulator-5554 shell am force-stop top.wlv587.suye` → `suye-verify.sh launch` → 重新打开书 → 设置仍生效。
- **Proof。** 设置前/后截图 + 重启后截图，放 `verification/evidence/typography/`。

## Gotchas

- 未实现（2026-12-30 骨架阶段）。
- 设置项要暴露 `testTag`（如 `typo_size_inc`）以便 adb 定位。
- 截图对比要用同一本书同一页，否则文本变化无法归因。
