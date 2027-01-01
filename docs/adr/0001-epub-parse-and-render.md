# ADR 0001：EPUB 解析放 Rust core、渲染走现有分页模型

- 状态：已采纳（2026-12-30，T7 / issue #8）
- 背景：T7 要求导入本地 EPUB，按章节阅读，内联样式、图片、ruby 正常显示；复杂 CSS / 固定版式明确不支持。

## 决定

1. **解析在 Rust core（`suye-core/src/epub.rs`）**：
   - 容器/元数据/spine：`rbook 0.7.13`（`Epub::read(Cursor)`，`epub.reader()` 按 spine 顺序给出各 XHTML，`read_resource_bytes(href)` 取图片）。
   - XHTML → 块：`scraper 0.29`（html5ever DOM）。输出公开 API：
     - `parse_epub(bytes) -> EpubBook { title, chapters: [{ title, blocks: [Paragraph{runs: [InlineRun{text,bold,italic,underline,ruby}]} | Image{src,alt}] }] }`
     - `read_epub_image(bytes, href) -> Vec<u8>`
     - 错误枚举扩展：`Empty` / `InvalidEpub` / `UnsupportedFixedLayout` / `ResourceNotFound`。
   - 块规则：`p/div/section/li/h1..h6/blockquote/...` 是块边界；`b/strong`、`i/em`、`u/ins` 为内联样式；`br` 为换行；`ruby` 拆成「基字 + `<rt>` 注音」；`script/style/head/rp/rt` 丢弃；空白只折叠 ASCII 空白（保留全角空格缩进）。
   - 章节标题取首个 `h1..h6`；若首段文本与标题相同则去掉首段（避免阅读页标题重复）。没有标题时用「第N节」。
   - 图片 `src` 解析为相对 zip 根（rbook 的 `manifest_entry.href()` 是 `/OEBPS/...` 绝对路径，所以结果也带前导 `/`）。
   - 固定版式检测：读 `/META-INF/container.xml` 找 OPF 路径，再读 OPF；内容含 `pre-paginated` 或 `fixed-layout` 即返回 `UnsupportedFixedLayout`。其余复杂 CSS 一律忽略（降级为纯语义排版），不报错。
2. **Kotlin 侧**：
   - `LibraryStore.importBook(uri)` 按文件名扩展名分派（`.epub` → `parseEpub`，其余 → `parseTxt`）；解析失败抛 `IllegalStateException`，UI 用 Toast 报错且不入库。
   - `reader/Document.kt`：`ReaderChapter { title, blocks }`，`ReaderBlock.Paragraph(AnnotatedString) | Image(src, alt)`；TXT 章节转成单个 `Paragraph`（行为不变）；EPUB 段落 run → `AnnotatedString`，粗体/斜体/下划线用 `SpanStyle`，ruby 注音以 `0.55 × 正文字号` 的 `BaselineShift.Superscript` 小字紧随基字。
   - `Pagination.kt` 重写为内容项模型：`ReaderPage(chapterIndex, items: List<PageItem>, heading, startOffset)`，`PageItem.Text | PageItem.Image(widthPx, heightPx)`。图片按版心宽等比缩放、上限为版心高；放不下时换页。`imageSize` 回调由 `LibraryStore.epubImageSize`（`BitmapFactory` 只读头）提供。
   - `ReaderScreen` 渲染 `PageItem.Image` 用 `EpubImage`：IO 线程读字节、解码、按 src 缓存 `ImageBitmap`；解码前显示占位（alt 文本）。
3. **素材**：`scripts/make-epub-fixtures.py` 生成 `verification/fixtures/sample.epub`（两章、b/i/u/ruby、480×270 PNG）与 `fixed-layout.epub`；cargo 测试 `suye-core/tests/epub_parse.rs` 4 个用例（解析/读图/拒绝固定版式/空与非法输入）。

## 后果

- 好处：EPUB 与 TXT 共用同一分页/翻页/主题/进度/书签栈；Rust 测试可直接对结构化输出断言；固定版式明确报错。
- 代价 / 已知限制：
  - ruby 不是真正的双行注音排版（Compose 文本栈没有 ruby 支持），v1 用上标小字降级；复杂 CSS、表格、竖排、嵌套 ruby 不还原。
  - EPUB 内图片按版心宽缩放，超出整页高度时按整页高缩放（可能变形或变窄）。
  - 封面页等非 HTML spine 项跳过；章节按 spine 顺序，不读 NCX/nav 目录（目录由章节标题生成）。
  - T27（2027-01-01）起 SVG `<image href / xlink:href>` 与 `<img src>` 同样解析为 `EpubBlock::Image`（部分书的封面页用 `<svg><image>` 包图）；T26 起解析/读图改走 `*_from_path`（见 ADR 0009）。
  - 解析在 `LibraryStore.readEpubBook` 主线程调用（样例书很小）；大 EPUB 需在后续票里移到 IO 线程。
- 验证：`cargo test` 8 个用例（6 TXT + 4 EPUB 中的 EPUB 4 个）；模拟器证据 `verification/evidence/bookshelf-import/run-003/` 与 `verification/evidence/reader/run-005/`（含 TXT 8 页回归与 T2 证据逐字一致）。
