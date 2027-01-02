package top.wlv587.suye.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookPageIndexTest {

    private fun page(segment: Int) =
        ReaderPage(chapterIndex = segment, items = emptyList(), segmentIndex = segment)

    private fun segment(chars: Int, start: Int = 0) = PageSegment(
        chapterIndex = 0,
        title = "章",
        startOffset = start,
        endOffset = start + chars,
        showHeading = start == 0,
    )

    @Test
    fun recordWindowPages_recordsEachContiguousSegmentAndReportsChange() {
        // 窗口：段 0 两页 + 段 1 三页（段 2 不在窗口里）
        val pages = listOf(page(0), page(0), page(1), page(1), page(1))
        val known = IntArray(3) { PAGE_COUNT_UNKNOWN }
        assertTrue(recordWindowPages(pages, known))
        assertEquals(listOf(2, 3, -1), known.toList())
        // 同一窗口再记一次：没有变化
        assertFalse(recordWindowPages(pages, known))
        assertEquals(-1, known[2])
    }

    @Test
    fun recordWindowPages_updatesWhenSegmentPageCountChanges() {
        // 重新分页后段 1 页数 3 → 2：账本要跟着改
        val known = intArrayOf(2, 3, -1)
        assertTrue(recordWindowPages(listOf(page(1), page(1)), known))
        assertEquals(listOf(2, 2, -1), known.toList())
    }

    @Test
    fun estimateCharsPerPage_usesCompleteSegmentsWithTextOnly() {
        val segments = listOf(segment(300), segment(200), segment(0))
        // 段 0：3 页 300 字；段 1：2 页 200 字；段 2：图片段 0 字（不计入）
        val pages = listOf(page(0), page(0), page(0), page(1), page(1), page(2))
        assertEquals(100f, estimateCharsPerPage(segments, pages), 0.001f)
    }

    @Test
    fun estimateCharsPerPage_imageOnlyBookReturnsZero() {
        val segments = listOf(segment(0), segment(0))
        val pages = listOf(page(0), page(1))
        assertEquals(0f, estimateCharsPerPage(segments, pages), 0.001f)
        assertEquals(0f, estimateCharsPerPage(segments, emptyList()), 0.001f)
    }

    @Test
    fun segmentPageCounts_knownWinsAndUnknownIsEstimatedFromDensity() {
        // 段 0 已知 2 页（不用估算）；段 1 500 字 / 100 字每页 = 5 页；段 2 图片段 = 1 页
        val segments = listOf(segment(300), segment(500, start = 300), segment(0))
        val known = intArrayOf(2, PAGE_COUNT_UNKNOWN, PAGE_COUNT_UNKNOWN)
        val counts = segmentPageCounts(segments, known, charsPerPage = 100f)
        assertEquals(listOf(2, 5, 1), counts.toList())
    }

    @Test
    fun segmentPageCounts_roundsUpAndNeverBelowOnePage() {
        val segments = listOf(segment(301), segment(1))
        val known = intArrayOf(PAGE_COUNT_UNKNOWN, PAGE_COUNT_UNKNOWN)
        assertEquals(listOf(4, 1), segmentPageCounts(segments, known, charsPerPage = 100f).toList())
    }

    @Test
    fun segmentPageCounts_zeroDensityFallsBackToOnePagePerSegment() {
        // 纯图片固定版式书：两页图册 → 每段 1 页，总计 2 页
        val segments = listOf(segment(0), segment(0))
        val known = intArrayOf(PAGE_COUNT_UNKNOWN, PAGE_COUNT_UNKNOWN)
        assertEquals(listOf(1, 1), segmentPageCounts(segments, known, charsPerPage = 0f).toList())
        // 即使有字符，没有密度样本时也按每段 1 页兜底（至少不出现 0 页段）
        assertEquals(listOf(1), segmentPageCounts(listOf(segment(300)), intArrayOf(-1), 0f).toList())
    }

    @Test
    fun segmentPageCounts_knownZeroClampedToOne() {
        val segments = listOf(segment(300))
        assertEquals(listOf(1), segmentPageCounts(segments, intArrayOf(0), 100f).toList())
    }

    @Test
    fun pagePrefixOf_sumsCumulativeAndTotal() {
        val prefix = pagePrefixOf(intArrayOf(2, 5, 1))
        assertEquals(listOf(0, 2, 7, 8), prefix.toList())
        assertEquals(0, pagePrefixOf(IntArray(0)).single())
    }

    @Test
    fun bookPageNumber_continuousAcrossSegments() {
        // 段页数 [2, 5, 1] → 全书 8 页：段 0 = 1..2，段 1 = 3..7，段 2 = 8
        val prefix = pagePrefixOf(intArrayOf(2, 5, 1))
        assertEquals(1, bookPageNumber(prefix, 0, 1))
        assertEquals(2, bookPageNumber(prefix, 0, 2))
        assertEquals(3, bookPageNumber(prefix, 1, 1))
        assertEquals(7, bookPageNumber(prefix, 1, 5))
        assertEquals(8, bookPageNumber(prefix, 2, 1))
    }

    @Test
    fun bookPageNumber_outOfRangeIsSafe() {
        val prefix = pagePrefixOf(intArrayOf(2, 3))
        // 越界段号：前缀回退为总页数；段内序号至少 1
        assertEquals(6, bookPageNumber(prefix, 9, 1))
        assertEquals(1, bookPageNumber(prefix, 0, 0))
        assertEquals(1, bookPageNumber(IntArray(0), 0, 1))
    }
}
