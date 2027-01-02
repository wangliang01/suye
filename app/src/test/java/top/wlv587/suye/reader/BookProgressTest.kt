package top.wlv587.suye.reader

import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Test

class BookProgressTest {

    private fun page(chapter: Int, offset: Int, segment: Int = chapter) =
        ReaderPage(chapterIndex = chapter, items = emptyList(), startOffset = offset, segmentIndex = segment)

    @Test
    fun chapterOffsets_prefixSums() {
        assertEquals(listOf(0, 3, 7, 7, 12), chapterOffsetsOf(intArrayOf(3, 4, 0, 5)).toList())
        assertEquals(listOf(0), chapterOffsetsOf(intArrayOf()).toList())
    }

    @Test
    fun bookPercentAt_endOfPagePercent() {
        val counts = intArrayOf(100, 200)
        val offsets = chapterOffsetsOf(counts)
        // 第 1 章页尾 100/300、第 2 章页尾 (100+200)/300 = 100%
        assertEquals(100f / 3f, bookPercentAt(offsets, counts, 0, 100), 0.01f)
        assertEquals(100f, bookPercentAt(offsets, counts, 1, 200), 0.01f)
        assertEquals(0f, bookPercentAt(offsets, counts, 0, 0), 0.01f)
    }

    @Test
    fun bookPercentAt_clampsAndFallsBack() {
        val counts = intArrayOf(100, 200)
        val offsets = chapterOffsetsOf(counts)
        // 页尾偏移超界夹紧到章字符数，百分比不超过 100
        assertEquals(100f / 3f, bookPercentAt(offsets, counts, 0, 9999), 0.01f)
        assertEquals(0f, bookPercentAt(offsets, counts, 0, -5), 0.01f)
        // 越界章节兜底 0
        assertEquals(0f, bookPercentAt(offsets, counts, 5, 10), 0.01f)
        assertEquals(0f, bookPercentAt(offsets, counts, -1, 10), 0.01f)
        assertEquals(0f, bookPercentAt(IntArray(0), IntArray(0), 0, 0), 0.01f)
    }

    @Test
    fun bookPercentAt_imageBookWithZeroCharsFallsBackToChapterFraction() {
        // 固定版式图册/纯图片 EPUB：全书 0 字符但有多章，按第几章/页算百分比
        val counts = intArrayOf(0, 0)
        val offsets = chapterOffsetsOf(counts)
        assertEquals(50f, bookPercentAt(offsets, counts, 0, 0), 0.01f)
        assertEquals(100f, bookPercentAt(offsets, counts, 1, 0), 0.01f)
        // 越界章号兜底 0
        assertEquals(0f, bookPercentAt(offsets, counts, -1, 0), 0.01f)
        assertEquals(0f, bookPercentAt(offsets, counts, 2, 0), 0.01f)
    }

    @Test
    fun pageEndOffsets_nextPageStartOrSegmentEnd() {
        val pages = listOf(page(0, 0), page(0, 50), page(1, 0))
        val ends = pageEndOffsets(pages, intArrayOf(100, 80))
        assertEquals(listOf(50, 100, 80), ends.toList())
    }

    @Test
    fun pageEndOffsets_segmentBoundaryWithinChapter() {
        // 超长章切成两段（段 0: 0..100，段 1: 100..200）：跨段仍按下一页 startOffset 连续，窗口末页取段尾
        val pages = listOf(page(0, 0, 0), page(0, 40, 0), page(0, 100, 1), page(0, 150, 1))
        val ends = pageEndOffsets(pages, intArrayOf(100, 200))
        assertEquals(listOf(40, 100, 150, 200), ends.toList())
    }

    @Test
    fun segmentSpan_contiguousPagesOfSameSegment() {
        val pages = listOf(page(0, 0), page(0, 50), page(1, 0), page(1, 30))
        assertEquals(0..1, segmentSpan(pages, 0))
        assertEquals(0..1, segmentSpan(pages, 1))
        assertEquals(2..3, segmentSpan(pages, 2))
        assertEquals(2..3, segmentSpan(pages, 3))
        assertEquals(IntRange.EMPTY, segmentSpan(pages, 9))
    }

    @Test
    fun segmentSpan_chunkedChapterGroupsBySegment() {
        // 同一原始章的两段：段内页码各自从 1 开始
        val pages = listOf(page(0, 0, 0), page(0, 40, 0), page(0, 100, 1), page(0, 150, 1))
        assertEquals(0..1, segmentSpan(pages, 1))
        assertEquals(2..3, segmentSpan(pages, 2))
    }

    @Test
    fun locateProgress_mapsFractionToChapterAndOffset() {
        val offsets = chapterOffsetsOf(intArrayOf(100, 200))
        assertEquals(ReadingProgress(0, 0), locateProgress(offsets, 0f))
        assertEquals(ReadingProgress(1, 50), locateProgress(offsets, 0.5f))
        assertEquals(ReadingProgress(1, 199), locateProgress(offsets, 1f))
        assertEquals(ReadingProgress(0, 30), locateProgress(offsets, 0.1f))
        // NaN / 越界比例夹紧
        assertEquals(ReadingProgress(0, 0), locateProgress(offsets, Float.NaN))
        assertEquals(ReadingProgress(0, 0), locateProgress(offsets, -1f))
        assertEquals(ReadingProgress(1, 199), locateProgress(offsets, 2f))
    }

    @Test
    fun locateProgress_skipsEmptyChapter() {
        // 第 2 章 0 字符：0.5 → target = 100 恰好是空章起点，应落到下一章开头
        val offsets = chapterOffsetsOf(intArrayOf(100, 0, 100))
        assertEquals(ReadingProgress(2, 0), locateProgress(offsets, 0.5f))
        assertEquals(ReadingProgress(0, 99), locateProgress(offsets, 0.4999f))
    }

    @Test
    fun locateProgress_singleChapterAndDegenerate() {
        assertEquals(ReadingProgress(0, 25), locateProgress(chapterOffsetsOf(intArrayOf(50)), 0.5f))
        assertEquals(ReadingProgress(0, 0), locateProgress(chapterOffsetsOf(intArrayOf(0)), 0.5f))
        assertEquals(ReadingProgress(0, 0), locateProgress(IntArray(0), 0.5f))
        assertEquals(ReadingProgress(0, 0), locateProgress(intArrayOf(0), 0.5f))
    }

    @Test
    fun locateProgress_imageBookWithZeroCharsBucketsByChapter() {
        // 两页图册（全书 0 字符，两章）：按页尾百分比分桶，第 1 页占 (0, 0.5]、第 2 页占 (0.5, 1]
        val offsets = chapterOffsetsOf(intArrayOf(0, 0))
        assertEquals(ReadingProgress(0, 0), locateProgress(offsets, 0f))
        assertEquals(ReadingProgress(0, 0), locateProgress(offsets, 0.25f))
        assertEquals(ReadingProgress(0, 0), locateProgress(offsets, 0.5f))
        assertEquals(ReadingProgress(1, 0), locateProgress(offsets, 0.5001f))
        assertEquals(ReadingProgress(1, 0), locateProgress(offsets, 1f))
    }

    @Test
    fun readerChapterCharCount_paragraphsOnly() {
        val chapter = ReaderChapter(
            title = "第一章",
            blocks = listOf(
                ReaderBlock.Paragraph(AnnotatedString("今天天气很好")),
                ReaderBlock.Image("img.png", "插图"),
                ReaderBlock.Paragraph(AnnotatedString("嗯")),
            ),
        )
        assertEquals(7, chapter.charCount())
    }
}
