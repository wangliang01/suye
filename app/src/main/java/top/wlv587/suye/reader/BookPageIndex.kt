package top.wlv587.suye.reader

/**
 * 全书连续页码账本（T33）：把全书分页段表里每段只记一个整数「页数」（[PAGE_COUNT_UNKNOWN] = 还没统计），
 * 页脚显示番茄式 `n/N`：n = 前面各段页数之和 + 段内第几页，N = 全书各段页数之和。
 * 账本只有每段 4 字节（10MB 大书 372 章 ≈ 1.5KB），不持有页对象，不改视窗懒分页的首屏/翻页路径：
 * 当前窗口内的段直接记精确页数，其余段先按打开时窗口实测的「每页字符数」估算，后台逐段实测后替换。
 */

/** 账本里表示「该段页数还没实测」。 */
const val PAGE_COUNT_UNKNOWN = -1

/** 段字符数（与分页 charOffset 同口径：endOffset - startOffset；纯图片页/空章为 0）。 */
fun segmentChars(segment: PageSegment): Int = (segment.endOffset - segment.startOffset).coerceAtLeast(0)

/**
 * 估算密度（字符/页）：[pages] 里整段已分页的段，总字符 / 总页数（只算有字符的段，图片段不计）。
 * 没有可用样本（例如纯图片固定版式书）返回 0，此时未知段按每段 1 页估算。
 */
fun estimateCharsPerPage(segments: List<PageSegment>, pages: List<ReaderPage>): Float {
    var chars = 0
    var pageCount = 0
    var i = 0
    while (i < pages.size) {
        val seg = pages[i].segmentIndex
        var j = i
        while (j < pages.size && pages[j].segmentIndex == seg) j++
        val s = segments.getOrNull(seg)
        if (s != null) {
            val c = segmentChars(s)
            if (c > 0) {
                chars += c
                pageCount += j - i
            }
        }
        i = j
    }
    return if (pageCount > 0) chars.toFloat() / pageCount else 0f
}

/**
 * 把窗口里每段的页数记进 [known]（长度 = 段数，-1 为未知）。
 * 窗口按整段分页（当前段 ± 1 段），段内页在窗口里连续，所以连续同 segmentIndex 的页数就是该段页数。
 * 返回是否有变化；不在窗口里的段保持原值。
 */
fun recordWindowPages(pages: List<ReaderPage>, known: IntArray): Boolean {
    var changed = false
    var i = 0
    while (i < pages.size) {
        val seg = pages[i].segmentIndex
        var j = i
        while (j < pages.size && pages[j].segmentIndex == seg) j++
        if (seg in known.indices && known[seg] != j - i) {
            known[seg] = j - i
            changed = true
        }
        i = j
    }
    return changed
}

/**
 * 每段页数：已知段用实测值（至少 1 页）；未知段按 chars / [charsPerPage] 向上取整（至少 1 页）。
 * 段字符 <= 0 或 [charsPerPage] <= 0（纯图片固定版式书）时，未知段按 1 段 1 页估算。
 */
fun segmentPageCounts(segments: List<PageSegment>, known: IntArray, charsPerPage: Float): IntArray =
    IntArray(segments.size) { i ->
        val k = known.getOrElse(i) { PAGE_COUNT_UNKNOWN }
        if (k >= 0) {
            k.coerceAtLeast(1)
        } else {
            val chars = segmentChars(segments[i])
            if (chars <= 0 || charsPerPage <= 0f) 1
            else maxOf(1, kotlin.math.ceil(chars / charsPerPage).toInt())
        }
    }

/** 段页数前缀和：prefix[s] = 第 s 段之前的总页数，prefix.last() = 全书总页数。长度 = 段数 + 1。 */
fun pagePrefixOf(segmentPages: IntArray): IntArray {
    val prefix = IntArray(segmentPages.size + 1)
    for (i in segmentPages.indices) prefix[i + 1] = prefix[i] + segmentPages[i]
    return prefix
}

/** 全书连续页码（1 起）：第 [segmentIndex] 段内第 [pageInSegment] 页 = 前面段页数和 + 段内序号。 */
fun bookPageNumber(prefix: IntArray, segmentIndex: Int, pageInSegment: Int): Int {
    val before = prefix.getOrElse(segmentIndex.coerceAtLeast(0)) { prefix.lastOrNull() ?: 0 }
    return before + pageInSegment.coerceAtLeast(1)
}
