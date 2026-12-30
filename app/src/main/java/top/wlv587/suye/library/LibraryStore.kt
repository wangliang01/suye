package top.wlv587.suye.library

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONObject
import uniffi.suye_core.Chapter
import uniffi.suye_core.EpubBook
import uniffi.suye_core.ParseException
import uniffi.suye_core.parseEpub
import uniffi.suye_core.parseTxt
import uniffi.suye_core.readEpubImage
import java.io.File
import java.util.UUID

data class BookMeta(
    val id: String,
    val title: String,
    val fileName: String,
    val format: String,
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
                )
            }.getOrNull()
        }.sortedBy { it.title }
    }

    /** 按扩展名分派：`.epub` → EPUB（Rust 解析），其余 → TXT。解析失败抛异常，导入中止。 */
    fun importBook(uri: Uri): BookMeta {
        val fileName = displayName(uri) ?: "book"
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("无法读取文件")
        val isEpub = fileName.endsWith(".epub", ignoreCase = true)
        val title: String
        val format: String
        if (isEpub) {
            val book = try {
                parseEpub(bytes)
            } catch (e: ParseException) {
                throw IllegalStateException(epubErrorMessage(e))
            }
            val fallback = fileName.substringBeforeLast('.').ifBlank { "未命名" }
            title = book.title.ifBlank { fallback }
            format = "epub"
        } else {
            try {
                parseTxt(bytes)
            } catch (e: ParseException) {
                throw IllegalStateException("TXT 解析失败：${e.message ?: "文件为空或无效"}")
            }
            title = fileName.substringBeforeLast('.').ifBlank { "未命名" }
            format = "txt"
        }
        val id = UUID.randomUUID().toString()
        val dir = File(root, id).apply { mkdirs() }
        File(dir, "source.bin").writeBytes(bytes)
        val meta = JSONObject()
            .put("id", id)
            .put("title", title)
            .put("fileName", fileName)
            .put("format", format)
        File(dir, "meta.json").writeText(meta.toString())
        return BookMeta(id, title, fileName, format)
    }

    fun bookFormat(bookId: String): String = runCatching {
        JSONObject(File(File(root, bookId), "meta.json").readText()).getString("format")
    }.getOrDefault("txt")

    fun readChapters(bookId: String): List<Chapter> {
        val bytes = File(File(root, bookId), "source.bin").readBytes()
        return parseTxt(bytes)
    }

    fun readEpubBook(bookId: String): EpubBook {
        val bytes = File(File(root, bookId), "source.bin").readBytes()
        return parseEpub(bytes)
    }

    /** 读取 EPUB 内的图片字节（href 为 parseEpub 输出的 src）。 */
    fun readEpubImage(bookId: String, href: String): ByteArray? = runCatching {
        val bytes = File(File(root, bookId), "source.bin").readBytes()
        readEpubImage(bytes, href)
    }.getOrNull()

    /** 图片原始像素尺寸（不解码整图），用于排版等比缩放。 */
    fun epubImageSize(bookId: String, href: String): Pair<Int, Int>? {
        val data = readEpubImage(bookId, href) ?: return null
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, opts)
        return if (opts.outWidth > 0 && opts.outHeight > 0) opts.outWidth to opts.outHeight else null
    }

    private fun epubErrorMessage(e: ParseException): String = when (e) {
        is ParseException.UnsupportedFixedLayout -> "不支持固定版式 EPUB"
        is ParseException.InvalidEpub -> "EPUB 文件无效或已损坏"
        is ParseException.ResourceNotFound -> "EPUB 资源缺失"
        is ParseException.Empty -> "文件为空"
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
