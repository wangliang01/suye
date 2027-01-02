package top.wlv587.suye.reader

/**
 * 分页单元（T29）：普通章 = 整章 1 段；超长章（正文超过 [SEGMENT_THRESHOLD_CHARS] 字）按段落边界切成多段，
 * 每段约 [SEGMENT_TARGET_CHARS] 字（约 25–30 页）。视窗懒分页的窗口 = 当前段 ± 1 段，
 * 打开超长单章（如 7MB 无章节标记 TXT）时只分 3 段而不是整章 8,000+ 页，首屏从数秒降到百毫秒级。
 *
 * [chapterIndex]/[startOffset]/[endOffset] 都是「原始章」口径：进度、书签、全书百分比仍按原始章存。
 * [blocks] 为 null 表示整章（分页时按章懒取正文）；非 null 是切段时已经取出的块切片。
 */
data class PageSegment(
    val chapterIndex: Int,
    val title: String,
    val startOffset: Int,
    val endOffset: Int,
    val showHeading: Boolean,
    val blocks: List<ReaderBlock>? = null,
    val firstBlockContinues: Boolean = false,
)

/** 章正文超过此字数才切段（large-10mb 每章约 12,700 字，保持「1 章 = 1 段」不变）。 */
const val SEGMENT_THRESHOLD_CHARS = 16_000

/** 超长章切段的目标段长（约 25–30 页）。 */
const val SEGMENT_TARGET_CHARS = 8_000

/**
 * 按章正文字符数建分页段表：普通章 1 段（不取正文）；超长章调用 [chapterBlocks] 取正文后按段落边界切段。
 * 单段超过 [SEGMENT_TARGET_CHARS] 字（如整本没有换行的 TXT）按字符切片，续片首行不缩进。
 * [hideHeading] 为 true 的章（固定版式图册的纯图片页）不显示章首标题，整页只有图。
 */
fun buildPageSegments(
    titles: List<String>,
    charCounts: IntArray,
    hideHeading: (Int) -> Boolean = { false },
    chapterBlocks: (Int) -> List<ReaderBlock>,
): List<PageSegment> {
    val out = ArrayList<PageSegment>(titles.size)
    for (ch in titles.indices) {
        val count = charCounts.getOrElse(ch) { 0 }
        if (count <= SEGMENT_THRESHOLD_CHARS) {
            out += PageSegment(ch, titles[ch], 0, count, showHeading = !hideHeading(ch))
        } else {
            out += splitChapter(ch, titles[ch], chapterBlocks(ch))
        }
    }
    return out
}

/**
 * 阅读位置（原始章 + 章内偏移）→ 所在分页段序号：同章内 startOffset <= offset 的最后一段。
 * 越界章号/偏移夹到最近一段（首位或末位）。
 */
fun segmentIndexAt(segments: List<PageSegment>, progress: ReadingProgress): Int {
    if (segments.isEmpty()) return 0
    var lo = 0
    var hi = segments.lastIndex
    var ans = 0
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        val s = segments[mid]
        if (s.chapterIndex < progress.chapterIndex ||
            (s.chapterIndex == progress.chapterIndex && s.startOffset <= progress.offset)
        ) {
            ans = mid
            lo = mid + 1
        } else {
            hi = mid - 1
        }
    }
    return ans
}

private class Piece(val block: ReaderBlock, val continues: Boolean)

private fun pieceChars(block: ReaderBlock): Int =
    (block as? ReaderBlock.Paragraph)?.text?.length ?: 0

private fun splitChapter(chapterIndex: Int, title: String, blocks: List<ReaderBlock>): List<PageSegment> {
    // 先把超长段落按字符切片（不拆代理对），再按目标段长把片归段。
    val pieces = ArrayList<Piece>()
    for (b in blocks) {
        if (b is ReaderBlock.Paragraph && b.text.length > SEGMENT_TARGET_CHARS) {
            val t = b.text
            var a = 0
            while (a < t.length) {
                var e = minOf(a + SEGMENT_TARGET_CHARS, t.length)
                if (e < t.length && t[e - 1].isHighSurrogate()) e--
                pieces += Piece(ReaderBlock.Paragraph(t.subSequence(a, e)), continues = a > 0)
                a = e
            }
        } else {
            pieces += Piece(b, continues = false)
        }
    }
    if (pieces.isEmpty()) return listOf(PageSegment(chapterIndex, title, 0, 0, showHeading = true))
    val out = ArrayList<PageSegment>()
    var segStart = 0
    var segStartOffset = 0
    var offset = 0
    fun emit(end: Int) {
        out += PageSegment(
            chapterIndex = chapterIndex,
            title = title,
            startOffset = segStartOffset,
            endOffset = offset,
            showHeading = out.isEmpty(),
            blocks = pieces.subList(segStart, end).map { it.block },
            firstBlockContinues = pieces[segStart].continues,
        )
    }
    for (i in pieces.indices) {
        if (i > segStart && offset - segStartOffset >= SEGMENT_TARGET_CHARS) {
            emit(i)
            segStart = i
            segStartOffset = offset
        }
        offset += pieceChars(pieces[i].block)
    }
    emit(pieces.size)
    return out
}

/**
 * 目录条目（T31）：超长章在目录里展开成可跳转的段条目。
 * 普通章只有一条（[isSegmentRow] = false，[title] 是章名）；切段章先一条章头（点击跳章首），
 * 再每段一条（[title] = 「第 N 段」）。[target] 是块内偏移口径的阅读位置。
 */
data class TocEntry(
    val chapterIndex: Int,
    val segmentIndex: Int,
    val title: String,
    val isSegmentRow: Boolean,
    val target: ReadingProgress,
    val ordinal: Int,
    val segmentCount: Int,
)

/** 目录条目列表：章的头行 + 切段章的段行，顺序与正文一致（[segments] 已经是阅读顺序）。 */
fun buildTocEntries(titles: List<String>, segments: List<PageSegment>): List<TocEntry> {
    if (segments.isEmpty()) return emptyList()
    // 每章的段数与前缀：段在全书段表里的起止位置（折叠成一章一条时取第一条）。
    val counts = IntArray(titles.size)
    for (s in segments) if (s.chapterIndex in counts.indices) counts[s.chapterIndex]++
    val out = ArrayList<TocEntry>(segments.size)
    var seen = 0
    while (seen < segments.size) {
        val first = seen
        val chapter = segments[first].chapterIndex
        val count = counts.getOrElse(chapter) { 1 }
        val title = titles.getOrElse(chapter) { segments[first].title }
        out += TocEntry(
            chapterIndex = chapter,
            segmentIndex = first,
            title = title,
            isSegmentRow = false,
            target = ReadingProgress(chapter, 0),
            ordinal = 1,
            segmentCount = count,
        )
        if (count > 1) {
            for (i in 0 until count) {
                val seg = segments[first + i]
                out += TocEntry(
                    chapterIndex = chapter,
                    segmentIndex = first + i,
                    title = "第 ${i + 1} 段",
                    isSegmentRow = true,
                    target = ReadingProgress(chapter, seg.startOffset),
                    ordinal = i + 1,
                    segmentCount = count,
                )
            }
        }
        seen = first + count.coerceAtLeast(1)
    }
    return out
}
