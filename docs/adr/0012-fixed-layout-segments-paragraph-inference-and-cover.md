# ADR 0012：固定版式按页渲染 + 分段显式化 + 段落推断 + 内嵌封面

- 状态：已采纳（2027-01-02，T31）
- 背景：用户读完 README「已知限制」后要求先修完四条再收尾：①固定版式 EPUB 直接拒绝；②超长单章切段后表现为「页脚页码莫名重置、目录只有 1 章」；③公版书整篇硬换行被并成一整段、「楔子 / 序」不切章；④EPUB 内嵌封面未解析、所有书统一内置默认封面。固定版式的处理范围经确认取「只支持图片型固定版式，文字型退回正文流」。

## 决定

### 1. 固定版式（pre-paginated / fixed-layout）

- 不再返回错误。`EpubBook.fixed_layout` 记录 `is_fixed_layout(epub)`，导入照常成功；`ParseError::UnsupportedFixedLayout` 变体删除。
- 按书脊顺序「一项 = 一页」：每 spine item 仍走 `parse_chapter`，固定版式且无标题时页名取 `<title>` 文本，兜底「第 N 页」（可重排 EPUB 仍用「第 N 节」）。
- 整页是图（`<svg><image>` 或 `<img>`）的页：Kotlin 侧 `LazyChapters.noHeading` 标记该章为「图页」，`buildPageSegments(hideHeading = …)` 不生成章首标题块 → 一页一图、等比缩放、不加「第 N 页」标题。
- 文字型或图文混排的固定版式：内容照常按正文流排版（复杂 CSS 本来就不解析）。
- 进度适配：图片型书字符数为 0 时，全书百分比与滑块跳转自动按章节（页）序号及总章数折算（例如 2 页图册第 1 页 50.0%、第 2 页 100.0%），不再死板返回 0.0%。

### 2. 超长单章切段显式化

- 页脚在章被切成多段时显示 `段 12/450 · 2/27 · 5.2%`，普通章仍为 `1/3 · 21.8%`（`PageSurface`/`PageFooter` 新增 `segmentOrdinal`/`segmentCount`）。
- 目录把超过阈值的章展开：先一条章头行（`toc_item_<chapterIndex>`），再每段一条「第 N 段」（`toc_segment_<segIndex>`），点击跳转、当前段高亮、搜索能搜到段行；`buildTocEntries` 为纯函数。
- 书架章数仍按原始章；不做全书连续页码（跨段跳转按「章 + 字符偏移」定位，与既有进度模型一致）。
- 「单段超过 8,000 字且全文无换行时按字符切、续段首页首行不缩进」是有意排版：续段接的是同一段落的中间，本就该顶格。

### 3. 段落推断 + 独立标题切章

- `strip_gutenberg_boilerplate`：`scan_txt` 规范化后剥掉 `*** START/END OF THE PROJECT GUTENBERG EBOOK ... ***` 许可头尾（含无空格 `***START` 写法）。
- `HardWrapBlank` 版面下若正文行之间**没有**空行（`has_blank_paragraph_breaks` 为假，跳过章节标题行），改用 `join_hard_wrapped_lines` 把硬换行接成流，再按句末标点（。！？… 及 `”’」』` 等尾随符）切句、相邻句子并到约 120 字一段（`sentence_paragraphs`）。只改段落边界，不增删字符。EPUB 的 `hard_wrapped_paragraphs` 复用同一路径（Gutenberg EPUB 整章单 `<p>`）。
- `is_chapter_title` 拆为「编号章标题」+「独立标题词」：楔子 / 序 / 序言 / 自序 / 序章 / 引子 / 引言 / 前言 / 后记 / 尾声 / 跋 / 番外 / 番外篇 / 附录，整行 ≤ 20 字、不以句末标点结尾、等于关键词或关键词后跟空白或 `：:、．.-—·•` 才认。

### 4. EPUB 内嵌封面

- Rust `epub_cover_href_from_path`：优先 `manifest().cover_image()`（rbook 同时覆盖 EPUB3 `properties="cover-image"` 与 EPUB2 `<meta name="cover">`）；没有时把书脊第一项当纯图片页取首图兜底。
- 导入时 `LibraryStore.fetchCoverBytes` 抽出字节存 `<书目录>/cover.img`；取不到不写（或写 0 字节否定缓存）。
- `LibraryStore.loadCoverBitmap` 用 `inJustDecodeBounds` + 2 的幂 `inSampleSize` 解码到最大边 ≤ 540px；`ShelfCoverCache`（`ConcurrentHashMap` + 缺失负缓存）供书架与目录缩略图共用。
- `BookCover` 有真实封面 → 整张 `Crop` 铺满、**不叠书名**；没有 → 内置宣纸竹影底图 + 宋体书名（行为不变）。真实封面节点句柄 `book_cover_image_<id>`。

## 后果

- 新增/变更句柄：`toc_segment_<segIndex>`、`book_cover_image_<id>`；页脚文案在切段章多出 `段 n/N · ` 前缀。
- 新增 fixture：`sample.epub` 之外的 `fixed-layout.epub`（文字型固定版式）、`fixed-layout-image.epub`（图片型 + EPUB3 封面）、`cover.epub`（EPUB2 meta cover），由 `scripts/make-epub-fixtures.py` 生成。
- 测试：Rust `cargo test` 28 passed（txt_parse 16、epub_parse 6、unittests 3）；Kotlin `:app:testDebugUnitTest` 38/38（新增 `PageSegmentsTest` 的 hideHeading / buildTocEntries 3 例）。
- 验证证据：`verification/evidence/reader/run-022/`（李娃传段落推断与 Gutenberg 剥离、7MB 分段页脚 / 目录段条目 / 搜索 / 跳转 / 跨段 / 重启恢复、固定版式图册与文字版、sample.txt 与 372 章回归）、`verification/evidence/bookshelf-import/run-009/`（内嵌封面像素比对、无封面回退、书架回归）。
