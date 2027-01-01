# ADR 0009：EPUB 按路径直读（流式导入）+ 插图缓存上限

- 状态：已采纳（2027-01-01，T26）
- 背景：T25 实测 373MB 的《降魔修心：彩绘西游记》（302 张 JPEG 共 373.30MB）在 `LibraryStore.importBook` 的 `readBytes()` 单次分配 ~391MB 直接 OOM（模拟器 heap growth limit 192MB）。根因是整包读入 Java 堆（Kotlin `readBytes()` → `parseEpub(bytes: Vec<u8>)` 再拷贝进 Rust），读图 `readEpubImage(bytes, href)` 同样要整包传入；与分页架构无关。另外 `ReaderScreen` 的 `imageCache` 无上限，每张 1080×1644 插图解码约 6.8MB，翻几十页就累积上百 MB。

## 候选方案

1. 调大 `largeHeap` / 提高堆上限：治标不治本，373MB 原图 + 解码仍会打爆，且影响所有用户。
2. 导入时解压整本到目录：占双倍磁盘、图片仍要整张解码，导入慢。
3. **按路径直读（`rbook::Epub::open(path)`）+ 流式落盘 + 插图缓存上限**（采纳）：`source.bin` 落盘后一切解析/读图都从磁盘按需读取。

## 决定

1. **Rust（`suye-core/src/epub.rs`）**：
   - 新增 `parse_epub_from_path(path) -> Result<EpubBook, ParseError>`：`Epub::open(&path)`，只读 zip 中央目录 + container/OPF/NCX + 各章 XHTML；大图不读入内存。
   - 新增 `read_epub_image_from_path(path, href) -> Result<Vec<u8>, ParseError>`：每次 `Epub::open`（读 zip 目录，开销小）后 `read_resource_bytes(href)` 只解压指定 entry。
   - `parse_epub(bytes)` / `read_epub_image(bytes)` 保留（单测与生成绑定仍用），主体抽成 `parse_epub_instance(&Epub)`，并去掉原来的 `bytes.clone()`。空路径 → `Empty`；不存在的路径 → `InvalidEpub`（与损坏文件同码）。
   - UniFFI 0.33 重新生成绑定：`parseEpubFromPath` / `readEpubImageFromPath`（`app/src/main/java/uniffi/suye_core/suye_core.kt`），.so 重编（x86_64 / arm64-v8a）。
2. **Kotlin `LibraryStore`**：
   - `importBook(uri)`：`contentResolver.openInputStream(uri)?.use { input -> source.outputStream().use { input.copyTo(it) } }` 流式落盘（8KB 缓冲），不再 `readBytes()`；EPUB 解析走 `parseEpubFromPath(source.absolutePath)`，TXT 不变。
   - `readEpubBook` / `readBookStats`（EPUB 分支）/ `readEpubImage` 全部改走 `*FromPath`；`epubImageSize` 仍只读图片头（经 `readEpubImage`）。
   - 失败时照旧 `dir.deleteRecursively()` 清理。
3. **`MainActivity.kt` 插图缓存 `EpubImageCache`**：
   - `private class EpubImageCache(maxBytes = 32MB)`：底层 `mutableStateMapOf<String, ImageBitmap>()`（Compose 可观察），`ArrayDeque<String>` 记访问顺序；`get` 命中把 src 移到队尾（LRU）；`put` 后按 `width * height * 4` 累计，超过 32MB 从队头淘汰（至少保留 1 张）。
   - `ReaderScreen` 用 `remember(book.id) { EpubImageCache() }`；`PageSurface`/`PageContent`/`EpubImage` 参数类型 `SnapshotStateMap<String, ImageBitmap>` → `EpubImageCache`；`EpubImage` 解码完成后 `cache.put(src, bmp)`。删掉不再使用的 `SnapshotStateMap` import。
4. **测试**：`suye-core/tests/epub_parse.rs` 新增 `parses_epub_from_file_path`（路径解析 `sample.epub` 的 title/章节数/图片 src + 路径读图校验 PNG 头）；`rejects_empty_and_invalid_epub` 补空路径 → `Empty`、不存在路径 → `InvalidEpub`。`scripts/build-rust.sh` 结果：unittests 2 passed / epub_parse 5 passed / txt_parse 9 passed。

## 后果

- **收益（模拟器 debug 实测，`verification/evidence/reader/run-018/`）**：
  - 373MB 彩绘西游记：导入成功（`source.bin` 390,899,371 bytes，无 OOM，导入后 Java Heap 7,076KB / PSS 86,821KB）；打开 `parse 44ms / first-page 218ms`；插图正常显示；滑块 49.0% 跳转、强杀重启恢复 `3/3 · 49.0%`；插图页 PSS 124,207KB。
  - 插图缓存上限：修复前 flip 10/20/30/40 → PSS 156,991 / 188,190 / 207,986 / 237,473KB（单调 +80MB）；修复后 flip 10…80 → 147,677 / 165,027 / 159,340 / 168,531 / 161,084 / 164,133 / 173,563 / 166,110KB（波动，不单调上涨）。
  - 回归：sample.epub（加粗/斜体/下划线/ruby/插图）、fixed-layout 拒绝、sample.txt、single-chapter、我就是你啊、large-10mb 全部通过。
- **代价 / 已知限制**：
  - `readEpubImage` 每次调用 `Epub::open` 重新读 zip 中央目录（几百 KB 级，可接受）；每张图另有一次跨 FFI 拷贝。
  - 按 32MB 解码字节估算淘汰，未按显示尺寸降采样（1080 宽插图仍全尺寸解码，单张 ~6.8MB）；如需更低峰值可后续加 `inSampleSize`。
  - jiangmo `cover_page.xhtml` 用 SVG `<image>` 而非 `<img>`，解析器不识别 → 首页空「第1节」（既有解析限制，未在本次修）。
  - 本次为 debug 包实测，release 基准未重跑。
- **历史 ADR 关系**：ADR 0008「后果」中「373MB 彩绘西游记 OOM 待后续按随机访问/懒解压处理」由本 ADR 落实；ADR 0001 中「`parse_epub(bytes)` / `read_epub_image(bytes)` 整包传入」的 Kotlin 调用路径已被 `*FromPath` 取代，Rust 函数保留。
