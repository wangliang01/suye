package top.wlv587.suye.reader

import android.content.Context

/** 书签位置：章节序号 + 章节正文字符偏移，与进度同一定位方式，重新分页后仍能定位。 */
data class Bookmark(val chapterIndex: Int, val offset: Int)

private const val BOOKMARK_PREFS = "reader_bookmarks"

fun loadBookmarks(context: Context, bookId: String): List<Bookmark> {
    val raw = context.getSharedPreferences(BOOKMARK_PREFS, Context.MODE_PRIVATE).getString(bookId, null)
        ?: return emptyList()
    return raw.split(";").mapNotNull { item ->
        val parts = item.split(":")
        if (parts.size != 2) return@mapNotNull null
        val chapter = parts[0].toIntOrNull() ?: return@mapNotNull null
        val offset = parts[1].toIntOrNull() ?: return@mapNotNull null
        Bookmark(chapter, offset)
    }
}

fun saveBookmarks(context: Context, bookId: String, bookmarks: List<Bookmark>) {
    val value = bookmarks.joinToString(";") { "${it.chapterIndex}:${it.offset}" }
    context.getSharedPreferences(BOOKMARK_PREFS, Context.MODE_PRIVATE).edit()
        .putString(bookId, value)
        .apply()
}
