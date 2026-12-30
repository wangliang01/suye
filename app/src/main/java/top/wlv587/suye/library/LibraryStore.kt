package top.wlv587.suye.library

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONObject
import uniffi.suye_core.Chapter
import uniffi.suye_core.parseTxt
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
 * 解析通过 Rust core（uniffi.suye_core.parseTxt）完成。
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

    fun importTxt(uri: Uri): BookMeta {
        val fileName = displayName(uri) ?: "book.txt"
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("无法读取文件")
        parseTxt(bytes) // 解析失败会抛异常，导入中止
        val id = UUID.randomUUID().toString()
        val dir = File(root, id).apply { mkdirs() }
        File(dir, "source.bin").writeBytes(bytes)
        val title = fileName.removeSuffix(".txt").removeSuffix(".TXT").ifBlank { "未命名" }
        val meta = JSONObject()
            .put("id", id)
            .put("title", title)
            .put("fileName", fileName)
            .put("format", "txt")
        File(dir, "meta.json").writeText(meta.toString())
        return BookMeta(id, title, fileName, "txt")
    }

    fun readChapters(bookId: String): List<Chapter> {
        val bytes = File(File(root, bookId), "source.bin").readBytes()
        return parseTxt(bytes)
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
