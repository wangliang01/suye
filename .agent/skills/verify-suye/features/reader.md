# 阅读页

阅读页是素页的核心：打开一本书后显示按屏幕尺寸分页的正文，支持点击/滑动翻页（翻页动画、主题、进度记忆尚未实现）。

## Sub-features

- `reader-open` 从书架点击一本书进入阅读页（T1 已实现）。
- `reader-content` 正文按章节/段落排版并按屏幕可用宽高分页（T1 显示整章滚动；T2 起分页；EPUB T7）。
- `reader-turn` 点击左右区域或左右滑动翻到上一页/下一页，可跨章（T2 已实现）。
- `reader-pageanim` 翻页动画（T8，未实现）。
- `reader-theme` 阅读主题切换（T4，未实现）。

## How to get to it (user POV)

- 书架点击一本书 → 阅读页。
- 阅读页点击屏幕右侧 1/3 → 下一页；点击左侧 1/3 → 上一页；左右滑动 → 翻页。
- 阅读页菜单 → 主题（未实现）。

## Driving it with adb

Preconditions:

- 书架上已有一本已导入的书（先完成 bookshelf-import 的 `shelf-import`；样例书 `verification/fixtures/sample.txt` 共 3 章、排成 4 页，第一章跨 2 页）。
- `suye-verify.sh doctor` 输出 `doctor: PASS`。

- **打开书。** `suye-verify.sh tap-text sample`。期望：进入阅读页，UI 树出现 `reader_content`、`reader_page`、`reader_next`、`reader_prev`、`reader_back`；`reader_page` 的 text 以「第一章 清晨」开头。
- **下一页（点击）。** `suye-verify.sh tap-id reader_next`。期望：`reader_page` 的 text 变为下一页（第一页结尾「老朋」→ 第二页开头「友慢慢说话」，首尾衔接）。
- **上一页（点击）。** `suye-verify.sh tap-id reader_prev`。期望：`reader_page` 的 text 回到上一页原文。
- **下一页（滑动）。** `adb -s emulator-5554 shell input swipe 900 1200 180 1200 200`。期望：`reader_page` 的 text 变为下一页。
- **上一页（滑动）。** `adb -s emulator-5554 shell input swipe 180 1200 900 1200 200`。期望：回到上一页。
- **短滑动不翻页。** `adb -s emulator-5554 shell input swipe 540 1200 440 1200 200`（100px，小于 56dp 阈值）。期望：`reader_page` 文本不变。
- **跨章。** 在第一页连续 `tap-id reader_next` 三次。期望：第三页 `reader_page` 的 text 以「第二章 午后」开头；第四次为「第三章 夜晚」；再翻不变（全书最后一页）。
- **返回书架。** `suye-verify.sh tap-id reader_back`。期望：回到书架（`import_fab` 可见）。
- **Proof。** `verification/evidence/reader/run-002/`：
  - `page-01.xml`…`page-04.xml` 为连续四次 `reader_next` 的 UI 树；四页 `reader_page` 文本去掉换行后拼接 = sample.txt 按章节排版后的全文（998 字，逐字一致、无重复无丢失）；`page-05.xml` 证明最后一页再翻不变。
  - `prev-1.xml`/`prev-2.xml`（点击上一页及跨章回退）、`swipe-next.xml`/`swipe-prev.xml`/`swipe-prev-2.xml`（滑动）、`prev-at-first.xml`（首页再往前不变）、`short-swipe.xml`（短滑动不翻页）。
  - `screenshot-01.png`（第一页）、`screenshot-02.png`（第二页，段中续页）、`ui.xml`/`screenshot.png`（标准证据，第一页）、`logcat.txt`、`metrics.txt`。
- **翻页帧率（未实现，T8）。** 连续翻页后 `suye-verify.sh evidence reader run-XXX`，看 `metrics.txt` 的 gfxinfo。

## Gotchas

- T2（2026-12-30）实现分页与点击/滑动翻页：正文用 Compose `TextMeasurer` 按可用宽高逐行切页（`reader/Pagination.kt`），章节标题是该章第一页的第一行（居中加粗），正文每段首行缩进两个全角空格（所以 ui.xml 文本比 sample.txt 多出段首的「　　」）。T1 的 `reader_chapter_title` 句柄已移除（标题在 `reader_page` 文本里）。
- 阅读页稳定句柄：`reader_content`（阅读区域）、`reader_page`（当前页正文）、`reader_next`（右侧 1/3 点击区）、`reader_prev`（左侧 1/3 点击区）、`reader_back`。
- `reader_page` 在 ui.xml 里的 bounds 可能只显示中间 1/3（Compose 语义节点 bounds 现象），实际渲染占满 `reader_content` 全宽；不要用它点按。
- 中间 1/3 点击暂无操作（留给后续菜单）；滑动阈值 56dp。
- 进度恢复要用 `adb -s emulator-5554 shell am force-stop top.wlv587.suye` 后 `suye-verify.sh launch` 验证（T5 才做进度持久化，T2 重进书从第一页开始）。
- 帧率以 release 构建真机数据为准；模拟器 debug 的 gfxinfo 只作趋势参考。
