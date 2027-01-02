package top.wlv587.suye.reader

import android.content.Context
import top.wlv587.suye.library.shelfResetProgress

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
 * 批量重置进度（T30）：删除所选书在 reader_progress 的记录（等价于回到未读 / 起点，下次打开从第一页开始），
 * 其他书不动；只清进度、不碰书签。应删哪些 key 由纯函数 [shelfResetProgress] 决定。
 */
fun clearProgress(context: Context, bookIds: Collection<String>) {
    if (bookIds.isEmpty()) return
    val prefs = context.getSharedPreferences(PROGRESS_PREFS, Context.MODE_PRIVATE)
    val before = prefs.all.mapNotNull { (key, value) -> (value as? String)?.let { key to it } }.toMap()
    val removed = before.keys - shelfResetProgress(before, bookIds).keys
    if (removed.isEmpty()) return
    val editor = prefs.edit()
    for (key in removed) editor.remove(key)
    editor.apply()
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

/** 每章正文字符数 → 章起点前缀和（长度 = counts.size + 1，末项 = 全书总字符数）。 */
fun chapterOffsetsOf(chapterCharCounts: IntArray): IntArray {
    val offsets = IntArray(chapterCharCounts.size + 1)
    for (i in chapterCharCounts.indices) offsets[i + 1] = offsets[i] + chapterCharCounts[i]
    return offsets
}

/**
 * 全书阅读百分比（0..100，页尾口径）：(本章之前字符 + 章内页尾偏移) / 全书总字符 * 100。
 * 翻到全书最后一页的页尾恰为 100%；总字符 <= 0 或章号越界兜底 0。
 */
fun bookPercentAt(
    chapterOffsets: IntArray,
    chapterCharCounts: IntArray,
    chapterIndex: Int,
    endOffsetInChapter: Int,
): Float {
    val total = chapterOffsets.lastOrNull() ?: 0
    if (total <= 0) {
        val chapterCount = chapterCharCounts.size
        if (chapterCount > 0 && chapterIndex in chapterCharCounts.indices) {
            return ((chapterIndex + 1) * 100f / chapterCount).coerceIn(0f, 100f)
        }
        return 0f
    }
    if (chapterIndex !in chapterCharCounts.indices || chapterIndex + 1 >= chapterOffsets.size) return 0f
    val end = endOffsetInChapter.coerceIn(0, chapterCharCounts[chapterIndex])
    return ((chapterOffsets[chapterIndex].toLong() + end) * 100f / total).coerceIn(0f, 100f)
}

/**
 * 窗口内每一页的章内页尾偏移：同章下一页的 startOffset（分页 charOffset 连续，跨分页段也连续）；
 * 否则取本页所在分页段的结束偏移（[segmentEnds] 按分页段序号索引；整章段 = 该章总字符数）。
 */
fun pageEndOffsets(pages: List<ReaderPage>, segmentEnds: IntArray): IntArray {
    val ends = IntArray(pages.size)
    for (i in pages.indices) {
        val page = pages[i]
        val next = pages.getOrNull(i + 1)
        ends[i] = if (next != null && next.chapterIndex == page.chapterIndex) next.startOffset
        else segmentEnds.getOrElse(page.segmentIndex) { 0 }
    }
    return ends
}

/**
 * 窗口内第 index 页所在分页段在窗口里的页范围（按 `segmentIndex` 分组）。
 * 普通章 1 章 = 1 段，窗口含整章时即该章全部页；超长章切段后为段内全部页（章内页码 = index - first + 1）。
 */
fun segmentSpan(pages: List<ReaderPage>, index: Int): IntRange {
    if (index !in pages.indices) return IntRange.EMPTY
    val segment = pages[index].segmentIndex
    var first = index
    while (first > 0 && pages[first - 1].segmentIndex == segment) first--
    var last = index
    while (last < pages.lastIndex && pages[last + 1].segmentIndex == segment) last++
    return first..last
}

/**
 * 全书进度比例（0..1）→ 对应的章节与章内字符偏移（工具栏滑块松手跳转用）。
 * 落在某章内（跳过 0 字符的空章）；比例 1 落在最后一页附近；总字符 <= 0 回 (0, 0)。
 */
fun locateProgress(chapterOffsets: IntArray, fraction: Float): ReadingProgress {
    val chapterCount = chapterOffsets.size - 1
    if (chapterCount <= 0) return ReadingProgress(0, 0)
    val clamped = if (fraction.isNaN()) 0f else fraction.coerceIn(0f, 1f)
    val total = chapterOffsets.last()
    if (total <= 0) {
        // 无字图册按「页尾百分比」分桶：第 i 章占 ((i-1)/N, i/N]，与 bookPercentAt 的 (i+1)/N 对齐
        val target = (kotlin.math.ceil(clamped * chapterCount).toInt() - 1).coerceIn(0, chapterCount - 1)
        return ReadingProgress(target, 0)
    }
    val target = (clamped * total).toInt().coerceIn(0, total - 1)
    var lo = 0
    var hi = chapterCount - 1
    while (lo < hi) {
        val mid = (lo + hi + 1) / 2
        if (chapterOffsets[mid] <= target) lo = mid else hi = mid - 1
    }
    return ReadingProgress(lo, target - chapterOffsets[lo])
}
