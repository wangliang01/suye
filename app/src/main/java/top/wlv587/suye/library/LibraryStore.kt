package top.wlv587.suye.library

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONObject
import top.wlv587.suye.reader.charCount
import uniffi.suye_core.Chapter
import uniffi.suye_core.EpubBook
import uniffi.suye_core.ParseException
import uniffi.suye_core.TxtIndex
import uniffi.suye_core.epubCoverHrefFromPath
import uniffi.suye_core.parseEpubFromPath
import uniffi.suye_core.parseTxtChapterFromPath
import uniffi.suye_core.parseTxtIndexFromPath
import uniffi.suye_core.readEpubImageFromPath
import uniffi.suye_core.readEpubImageHeadFromPath
import java.io.File
import java.util.UUID

data class BookMeta(
    val id: String,
    val title: String,
    val fileName: String,
    val format: String,
    /** 全书章节数（导入时记录；旧版本导入的书为 0，打开过一次后回填）。 */
    val chapterCount: Int = 0,
)

/**
 * 书库：每本书一个目录 filesDir/library/<id>/，含 source.bin（原始字节）与 meta.json。
 * TXT 解析与 EPUB 解析都通过 Rust core（uniffi.suye_core）完成。
 */
class LibraryStore(private val context: Context) {
    private val root = File(context.filesDir, "library")

    fun listBooks(): List<BookMeta> {
        val dirs = root.listFiles()?.filter { it.isDirectory } ?: return emptyList()
        return dirs.mapNotNull { dir ->
            val metaFile = File(dir, "meta.json")
            if (!metaFile.exists()) return@mapNotNull null
            runCatching {
                val json = JSONObject(metaFile.readText())
                BookMeta(
                    id = json.getString("id"),
                    title = json.getString("title"),
                    fileName = json.getString("fileName"),
                    format = json.getString("format"),
                    chapterCount = json.optInt("chapterCount", 0),
                )
            }.getOrNull()
        }.sortedBy { it.title }
    }

    /** 按扩展名分派：`.epub` → EPUB（Rust 解析），其余 → TXT。解析失败抛异常，导入中止。 */
    fun importBook(uri: Uri): BookMeta {
        val fileName = displayName(uri) ?: "book"
        val isEpub = fileName.endsWith(".epub", ignoreCase = true)
        val id = UUID.randomUUID().toString()
        val dir = File(root, id).apply { mkdirs() }
        val source = File(dir, "source.bin")
        try {
            // 流式落盘（8KB 缓冲），避免 readBytes() 把几百 MB 的 EPUB 整包读进 Java 堆导致 OOM。
            context.contentResolver.openInputStream(uri)?.use { input ->
                source.outputStream().use { output -> input.copyTo(output) }
            } ?: throw IllegalStateException("无法读取文件")
            val title: String
            val format: String
            val chapterCount: Int
            if (isEpub) {
                val book = try {
                    parseEpubFromPath(source.absolutePath)
                } catch (e: ParseException) {
                    throw IllegalStateException(epubErrorMessage(e))
                }
                val fallback = fileName.substringBeforeLast('.').ifBlank { "未命名" }
                title = book.title.ifBlank { fallback }
                format = "epub"
                chapterCount = book.chapters.size
                // 内嵌封面（T31）：抽出来存书目录 cover.img，书架和目录缩略图直接显示；没有封面不影响导入。
                runCatching {
                    fetchCoverBytes(source.absolutePath)?.let { File(dir, COVER_FILE).writeBytes(it) }
                }
            } else {
                val index = try {
                    // 走路径索引（T28）：只在 Rust 里读一次源文件，不把整本 TXT 读进 Java 堆；顺带把索引留在进程缓存里。
                    parseTxtIndexFromPath(source.absolutePath)
                } catch (e: ParseException) {
                    throw IllegalStateException("TXT 解析失败：${e.message ?: "文件为空或无效"}")
                }
                title = fileName.substringBeforeLast('.').ifBlank { "未命名" }
                format = "txt"
                chapterCount = index.chapters.size
            }
            val meta = JSONObject()
                .put("id", id)
                .put("title", title)
                .put("fileName", fileName)
                .put("format", format)
                .put("chapterCount", chapterCount)
            File(dir, "meta.json").writeText(meta.toString())
            return BookMeta(id, title, fileName, format, chapterCount)
        } catch (e: Throwable) {
            dir.deleteRecursively()
            throw e
        }
    }

    /** 旧版本导入的书没有 chapterCount：打开后把解析出的章节数补写回 meta.json。 */
    fun updateChapterCount(bookId: String, count: Int) {
        if (count <= 0) return
        val metaFile = File(File(root, bookId), "meta.json")
        if (!metaFile.exists()) return
        runCatching {
            val json = JSONObject(metaFile.readText())
            if (json.optInt("chapterCount", 0) == count) return
            metaFile.writeText(json.put("chapterCount", count).toString())
        }
    }

    /**
     * 批量删除（T30）：移除书库条目目录 filesDir/library/<id>/（source.bin + meta.json），
     * 返回实际删掉的 id（不存在的 id 忽略）。进度 / 书签记录由调用方清理。
     */
    fun deleteBooks(bookIds: Collection<String>): List<String> = bookIds.filter { id ->
        // 空 id 会让 File(root, "") 指向书库根目录，必须挡掉。
        if (id.isBlank()) return@filter false
        val dir = File(root, id)
        dir.exists() && dir.deleteRecursively()
    }

    fun bookFormat(bookId: String): String = runCatching {
        JSONObject(File(File(root, bookId), "meta.json").readText()).getString("format")
    }.getOrDefault("txt")

    private fun sourceFile(bookId: String): File = File(File(root, bookId), "source.bin")

    /**
     * 书架 / 目录缩略图用的 EPUB 内嵌封面（T31）：按 [maxSizePx] 上限降采样解码，没有封面返回 null。
     * 旧版本导入的书没有 cover.img，首次调用时从 source.bin 抽一次并写回（抽不到也落一个空文件做负缓存，
     * 避免每次回书架都重新打开整包 zip）；TXT 书没有内嵌封面。
     */
    fun loadCoverBitmap(bookId: String, maxSizePx: Int = 540): Bitmap? = runCatching {
        val dir = File(root, bookId)
        if (!dir.isDirectory) return@runCatching null
        val file = File(dir, COVER_FILE)
        if (!file.exists()) {
            if (bookFormat(bookId) != "epub") return@runCatching null
            val bytes = runCatching { fetchCoverBytes(sourceFile(bookId).absolutePath) }.getOrNull()
            runCatching { file.writeBytes(bytes ?: ByteArray(0)) }
            if (bytes == null) return@runCatching null
        }
        decodeCover(file, maxSizePx)
    }.getOrNull()

    /** 内嵌封面字节：manifest 的 cover-image / EPUB2 meta cover，兜底书脊首项纯图片页（Rust 侧实现）。 */
    private fun fetchCoverBytes(epubPath: String): ByteArray? {
        val href = epubCoverHrefFromPath(epubPath) ?: return null
        return readEpubImageFromPath(epubPath, href)
    }

    /** 只解到最大边 ≤ maxSizePx（2 的幂采样），封面缩略图不需要原图分辨率。 */
    private fun decodeCover(file: File, maxSizePx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSizePx) sample *= 2
        return BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    /**
     * TXT 全书索引（T28）：Rust 侧只读一次源文件并缓存规范化全文，返回每章标题/正文字符数/字节范围。
     * 不产出段落文本，10MB 大书也只返回几百条记录。
     */
    fun readTxtIndex(bookId: String): TxtIndex = parseTxtIndexFromPath(sourceFile(bookId).absolutePath)

    /** 解析 TXT 索引里的单章（0 起）：命中 Rust 进程内缓存时只在内存里切片，不读盘。 */
    fun readTxtChapter(bookId: String, index: Int): Chapter =
        parseTxtChapterFromPath(sourceFile(bookId).absolutePath, index.toUInt())

    /** 基于文件路径解析 EPUB：只读 zip 目录与章节 XHTML，大图不整包读入内存。 */
    fun readEpubBook(bookId: String): EpubBook = parseEpubFromPath(sourceFile(bookId).absolutePath)

    /**
     * 只读统计：全书章节数 + 首章正文字符数（与阅读页分页 startOffset 同口径），不写 meta.json。
     * 书架给「无章节结构（单章/未切章）」的书算百分比、以及识别旧书的章节数时用；解析失败返回 null。
     * TXT 走索引（不产出段落）；EPUB 仍需解析全书（章节标题在 XHTML 里）。
     */
    fun readBookStats(bookId: String): BookStats? = runCatching {
        val source = sourceFile(bookId)
        if (bookFormat(bookId) == "epub") {
            val chapters = parseEpubFromPath(source.absolutePath).chapters
            BookStats(chapters.size, chapters.firstOrNull()?.charCount() ?: 0)
        } else {
            val chapters = parseTxtIndexFromPath(source.absolutePath).chapters
            BookStats(chapters.size, chapters.firstOrNull()?.charCount ?: 0)
        }
    }.getOrNull()

    /** 读取 EPUB 内的图片字节（href 为 parseEpub 输出的 src）。按路径按需解压单张，不整包读入内存。 */
    fun readEpubImage(bookId: String, href: String): ByteArray? = runCatching {
        readEpubImageFromPath(sourceFile(bookId).absolutePath, href)
    }.getOrNull()

    /** 图片原始像素尺寸（不解码整图），用于排版等比缩放。 */
    fun epubImageSize(bookId: String, href: String): Pair<Int, Int>? {
        // T28 P0-2：先只读图片头（JPEG SOF / PNG IHDR 都在前几十字节内），不再为量宽高解压整张图；
        // 头部解不出宽高（少见格式/头部异常）时退回整图解码，保证行为与旧实现一致。
        val path = sourceFile(bookId).absolutePath
        val head = runCatching { readEpubImageHeadFromPath(path, href, IMAGE_HEAD_BYTES.toUInt()) }.getOrNull()
        if (head != null) {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(head, 0, head.size, opts)
            if (opts.outWidth > 0 && opts.outHeight > 0) return opts.outWidth to opts.outHeight
        }
        val data = readEpubImage(bookId, href) ?: return null
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, opts)
        return if (opts.outWidth > 0 && opts.outHeight > 0) opts.outWidth to opts.outHeight else null
    }

    private companion object {
        const val IMAGE_HEAD_BYTES = 64 * 1024
        /** 书目录下抽出的内嵌封面文件名（原始图片字节；没有封面时是 0 字节占位）。 */
        const val COVER_FILE = "cover.img"
    }

    private fun epubErrorMessage(e: ParseException): String = when (e) {
        is ParseException.InvalidEpub -> "EPUB 文件无效或已损坏"
        is ParseException.ResourceNotFound -> "EPUB 资源缺失"
        is ParseException.Empty -> "文件为空"
        is ParseException.Io -> "无法读取文件"
    }

    private fun displayName(uri: Uri): String? {
        var name: String? = null
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) name = cursor.getString(idx)
            }
        }
        return name
    }
}
