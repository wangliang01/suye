package top.wlv587.suye.reader

import android.content.Context

/** 一本书的阅读位置：章节序号 + 章节正文起始字符偏移。重新分页后仍能定位到最接近的页。 */
data class ReadingProgress(val chapterIndex: Int, val offset: Int)

private const val PROGRESS_PREFS = "reader_progress"

fun loadProgress(context: Context, bookId: String): ReadingProgress? {
    val raw = context.getSharedPreferences(PROGRESS_PREFS, Context.MODE_PRIVATE).getString(bookId, null) ?: return null
    val parts = raw.split(":")
    if (parts.size != 2) return null
    val chapter = parts[0].toIntOrNull() ?: return null
    val offset = parts[1].toIntOrNull() ?: return null
    return ReadingProgress(chapter, offset)
}

fun saveProgress(context: Context, bookId: String, progress: ReadingProgress) {
    context.getSharedPreferences(PROGRESS_PREFS, Context.MODE_PRIVATE).edit()
        .putString(bookId, "${progress.chapterIndex}:${progress.offset}")
        .apply()
}

/**
 * 在重新分页后的页列表里找保存进度对应的页：
 * 同章内起始偏移不超过保存值的最后一页；该章没有更早的页时取该章第一页；章节不存在则回第一页。
 */
fun resolvePageIndex(pages: List<ReaderPage>, progress: ReadingProgress?): Int {
    if (progress == null) return 0
    var best = -1
    var firstInChapter = -1
    pages.forEachIndexed { i, page ->
        if (page.chapterIndex == progress.chapterIndex) {
            if (firstInChapter < 0) firstInChapter = i
            if (page.startOffset <= progress.offset) best = i
        }
    }
    return when {
        best >= 0 -> best
        firstInChapter >= 0 -> firstInChapter
        else -> 0
    }
}
