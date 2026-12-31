# ADR 0004：段首首行缩进 2 字 + 硬换行 TXT/EPUB 合并 + 收紧默认排版

- 状态：已采纳（2026-12-31，T11 / issue #13）
- 背景：用户真机反馈三件事：① 顶部返回标签不明显，长书名（含【…】副标题）折成 4–5 行；② 正文两边太空、不紧凑（旧默认边距 28dp + 正文块整块左缩进 48dp = 左侧 76dp，行高 2.0，顶部留白 84dp）；③ 要求参考番茄排版并用 `/impeccable` 诊断。诊断确认：整块左缩进不是中文的「首行缩进」；公版书 TXT/EPUB（Project Gutenberg）按固定宽度硬换行，TXT 每行一段、EPUB 整章一个 `<p>`，排版会碎/糊成一段。

## 候选方案

1. **保持整块缩进、只把数值调小**：左右仍不对称，且段落没有「首行空两格」的书籍感，不选。
2. **首行缩进用全角空格 `　　` 拼进文本**：会污染正文（复制/搜索带空格）、与标点禁则冲突，不选。
3. **Compose `TextIndent(firstLine = 2.em)` + 每段一个内容块**（采纳）。
4. **硬换行判断用固定行宽（如 35–40 字）**：各家公版书行宽 33–38 字不等，且一行一段的 TXT 也可能行宽一致，不选；改用「续行占比」判定（采纳）。

## 决定

- 排版默认值：22sp / 行高 1.6 / 边距 16dp（`TypographySettings`，边距范围 12–40dp）。`loadTypography` 加 `defaultsVersion = 2`：旧 prefs 中仍等于旧默认（24 / 20 / 28）的项迁移为新默认，用户手动改过的值保留。
- 缩进：删除 `bodyInsetDp` 整块左缩进；`Pagination.kt` 定义 `ReaderParagraphIndent = TextIndent(firstLine = 2.em)`，测量与渲染都用带缩进的样式；`PageItem.Text(text, indentFirstLine)` 记录「本项是某段第一行」，续页切片（line > 0）不缩进。
- TXT 每段一个 `ReaderBlock.Paragraph`（`Document.kt` 的 `toReaderChapter`），EPUB 原本就是每段一块。
- 硬换行检测（`suye-core/src/lib.rs` 的 `detect_layout`）：非缩进行紧跟在不以句末标点结尾、≥8 字的行之后即计为续行；续行占非空行 ≥30% 且非空行 ≥4 判为硬换行。有 ≥2 行缩进标记（全角空格/两个半角空格/制表符）→ `HardWrapIndent`（缩进行或空行另起一段）；否则 `HardWrapBlank`（空行分段）。续行并回上一段，中英文交界（两边都是 ASCII 字母数字）补一个空格。实测公版书 69%–95%，一行一段的 TXT 0%–1%。
- EPUB 复用同一规则（`hard_wrapped_paragraphs`）：文本节点含换行且被判为硬换行时，按 TXT 规则拆回多个段落块（Gutenberg EPUB 整章单 `<p>`）。
- 顶栏：返回标签改为胶囊（`theme.ink` 9% 底 + 2dp 圆头 chevron + 14sp 墨色书名，`maxLines = 1` 省略，`displayTitle` 先去掉【…】副标题）；内容区顶部留白 84dp → 24dp，`heightPx` 同步。
- `ChapterHeadingRegex` 在序号与主标题间吞掉 `：:、．.-—`（「第一回：宴桃園…」不再出现前导冒号）。

## 后果

- 10MB TXT：页数 27,801 → 13,656；冷开首屏 645ms（首章 156 段逐段测量）、重开 311ms、后台补齐 4.6s；PSS 101,950KB。首屏仍 < 1s，全书分页更慢但仍在后台。
- sample.txt 8 页 → 5 页（963 字逐字一致）；sample.epub 3 页 → 2 页；三国演义.txt 4,213 页 → 1,831 页。
- 已知限制：无缩进标记的硬换行文本（如 Gutenberg《李娃传》）整篇并成一段（原文没有段落边界）；`楔子`/`序` 这类非「第 X 章」标题仍不切章。
- 验证：`verification/evidence/reader/run-007/`（用户截图三本 before/after）、`run-008/`（sample 全文一致、排版面板/主题/目录/书签/进度回归、迁移、EPUB、情变.txt）、`verification/evidence/benchmarks/run-003/`。
