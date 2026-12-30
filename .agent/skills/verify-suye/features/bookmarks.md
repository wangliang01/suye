# 书签

在阅读页添加/删除书签，并在书签列表里跳回书签位置。

## Sub-features

- `bookmark-add` 当前页添加书签。
- `bookmark-list` 打开书签列表。
- `bookmark-jump` 点书签跳到对应位置。
- `bookmark-remove` 删除书签。

## How to get to it (user POV)

- 阅读页 → 菜单 → 添加书签 / 书签列表。

## Driving it with adb

Preconditions:

- 已导入样例书并进入阅读页。

- **添加书签。** 阅读页菜单 → `suye-verify.sh tap-id bookmark_add`。期望：出现「已添加书签」提示或书签标记。
- **书签列表。** `suye-verify.sh tap-id bookmark_list`。期望：列表出现该书签条目（章节/位置/摘要）。
- **跳转。** 翻到别页 → 打开书签列表 → `suye-verify.sh tap-text <书签条目>` → 正文回到书签页。
- **删除。** 书签列表删除该书签 → 条目消失。
- **Proof。** 书签列表截图 + `ui.xml` 放 `verification/evidence/bookmarks/`。

## Gotchas

- 未实现（2026-12-30 骨架阶段）。
- 书签跳转后要核对正文文本与添加时一致。
