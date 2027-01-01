# ADR 0010：TXT 索引 + 按章懒解析，EPUB 图片尺寸只读文件头

- 状态：已采纳（2027-01-01，T28）
- 背景：「能力提升 100 倍」探索（只读）实测发现两处浪费：
  1. 打开 TXT 时 Rust `parse_txt` 全量解析整本（372 章 / 5.8 万段），经 UniFFI 把全部段落传给 Kotlin，再全量转成 `ReaderChapter` / `AnnotatedString`，而视窗懒分页（ADR 0008）只用得到「当前章 ± 1 章」。10MB 大书 `parse` 打点 125ms、首屏 351ms，Java 堆 16–24MB。
  2. `LibraryStore.epubImageSize` 为了量插图宽高把整张图（373MB 版 302 张共 391,430,003 bytes，平均 1.3MB/张）解压进内存再 `inJustDecodeBounds`；其实宽高只在图片头部几十字节（JPEG SOF 实测 302 张图最大偏移 158 字节，PNG IHDR 在 24 字节内）。

## 候选方案

1. 只做缓存（已解析的 `ReaderChapter` 复用）：治标，首次打开仍要全量解析。
2. **TXT 索引入 Rust + 按章懒解析（采纳）**：Rust 单遍扫描建轻量索引（标题 + 字符数 + 字节区间），整本正文缓存在 Rust 进程内，Kotlin 只拿索引，分页窗口要哪章才取哪章。
3. 索引也只在 Kotlin 侧切：仍要把整本规范化文本跨 FFI 传一次（10MB+ 拷贝），不如留在 Rust。
4. 图片尺寸另建索引文件落盘：要改存储格式、导入多一遍扫描；只读 64KB 头已够，且零落盘。

## 决定

1. **Rust `suye-core/src/lib.rs`**：
   - 新类型 `TxtChapterIndex { title, char_count, start, end }`、`TxtIndex { chapters }`；`ParseError` 增 `Io`（「file could not be read」）。
   - 新导出：`parse_txt_index(bytes)`、`parse_txt_index_from_path(path)`、`parse_txt_chapter_from_path(path, index)`、`parse_txt_chapter(normalized, title, start, end)`。
   - `TXT_CACHE: Mutex<Option<TxtCache>>` 只留最近一本（path + 文件大小 + mtime 校验）：存规范化全文、版面模式、章节索引；`parse_txt_chapter_from_path` 命中时只在内存切片，不读盘、不重扫全书。
   - `char_count` 用 `encode_utf16().count()` 累计（含续行中英文交界补的空格），与 Kotlin `String.length` / 分页 `startOffset` 同口径。
   - `parse_txt` 保留 = `scan_txt` + 逐章 `parse_chapter_text`，输出与旧实现一致（测试逐章对照）。
2. **EPUB 图片头（`suye-core/src/epub.rs`）**：`read_epub_image_head_from_path(path, href, max_bytes)`——`rbook` 的 `copy_resource` 写进限长 `HeadWriter`（写满返回 `io::Error` 让解压停下，已写字节保留），写出为空 → `ResourceNotFound`。`lib.rs` `pub use` 导出并重生成 UniFFI 绑定。
3. **Kotlin `LibraryStore`**：
   - `importBook` 的 TXT 分支改 `parseTxtIndexFromPath(source.absolutePath)`（不再 `readBytes()` 进 Java 堆），`chapterCount = index.chapters.size`；删 `readChapters`；新增 `readTxtIndex(bookId)` / `readTxtChapter(bookId, index)`；`readBookStats` 的 TXT 分支走索引。
   - `epubImageSize` 先 `readEpubImageHeadFromPath(path, href, 64KB)` → `BitmapFactory.inJustDecodeBounds`；量不出（头部异常 / 少见格式）回退整图 `readEpubImage`，行为与旧实现一致。
4. **Kotlin `MainActivity`**：`LazyChapters(titles, charCounts, loader)`（`HashMap` 按章缓存）；`ReaderScreen` 分页窗口用 `chapters.resolve(from, to)` 按章取正文，目录 / 工具栏 / 书签 / 页脚只用 titles / charCounts；EPUB 仍整本解析后包进 `LazyChapters`。

## 后果

- **收益（模拟器 release A/B，同机同法，`verification/evidence/benchmarks/run-014/`）**：
  - 10MB / 372 章 TXT：`parse` 中位 125 → 45ms（2.8×）；首屏 351 → 213ms（1.65×）；Java 堆 16–24 → 8.0MB；TOTAL PSS 97–100 → 87MB。
  - sample.txt / sample.epub / 373MB 彩绘 EPUB：首屏与 PSS 持平（它们不受影响）。
  - 图片尺寸：主机 release 微基准 302 张图 4.67 → 1.26ms/张（3.7×），读取字节 391MB → 19.8MB；设备上彩绘封面 / 插图页与 run-019 逐像素一致。
  - 同进程返回书架再开：`parse 0ms`（Rust 缓存命中），首屏 73–83ms。
- **代价 / 已知限制**：
  - 首屏剩余 213ms 里仍是窗口 3 章（126 页）的 `TextMeasurer` 分页 118ms + 首次组合约 35ms（插桩实测），不在本 ADR 范围；后续可只分锚点章、邻章后台补。
  - `TXT_CACHE` 只留最近一本；返回书架时旧书（`chapterCount=0`）的 `readBookStats` 会换出当前书（一次性）。
  - 图片头读取每次仍 `Epub::open` 读 zip 中央目录（1.26ms/张的大头），未缓存。
  - `parse_txt` 仍保留（单测与整本对照用），Kotlin 不再调用。
