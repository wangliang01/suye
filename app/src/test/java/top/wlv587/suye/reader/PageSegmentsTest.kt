package top.wlv587.suye.reader

import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PageSegmentsTest {

    private fun para(text: String) = ReaderBlock.Paragraph(AnnotatedString(text))

    private fun textOf(segments: List<PageSegment>): String =
        segments.flatMap { it.blocks.orEmpty() }
            .joinToString("") { (it as ReaderBlock.Paragraph).text.text }

    @Test
    fun normalChaptersStayWholeWithoutLoadingBlocks() {
        var loaded = 0
        val segs = buildPageSegments(listOf("第一章", "第二章"), intArrayOf(100, 200)) {
            loaded++
            error("普通章不应取正文")
        }
        assertEquals(2, segs.size)
        assertEquals(0, loaded)
        assertEquals(PageSegment(0, "第一章", 0, 100, showHeading = true), segs[0])
        assertEquals(PageSegment(1, "第二章", 0, 200, showHeading = true), segs[1])
        assertNull(segs[0].blocks)
    }

    @Test
    fun thresholdBoundaryOnlySplitsOversizedChapter() {
        val atThreshold = buildPageSegments(listOf("a"), intArrayOf(SEGMENT_THRESHOLD_CHARS)) { error("不应切段") }
        assertEquals(1, atThreshold.size)
        val blocks = List(SEGMENT_THRESHOLD_CHARS + 1) { para("字") }
        val over = buildPageSegments(listOf("a"), intArrayOf(SEGMENT_THRESHOLD_CHARS + 1)) { blocks }
        assertTrue(over.size > 1)
        assertEquals(blocks.size, textOf(over).length)
    }

    @Test
    fun oversizedChapterSplitsAtParagraphBoundary() {
        // 每段 1,000 字 × 30 段 = 30,000 字 → 按 8,000 字目标切成 8/8/8/6 段的 4 个分页段
        val paragraphs = List(30) { i -> i.toString().padStart(3, '0') + "字".repeat(997) }
        val blocks = paragraphs.map { para(it) }
        val segs = buildPageSegments(listOf("长章"), intArrayOf(30_000)) { blocks }
        assertEquals(4, segs.size)
        assertEquals(listOf(0, 8_000, 16_000, 24_000), segs.map { it.startOffset })
        assertEquals(listOf(8_000, 16_000, 24_000, 30_000), segs.map { it.endOffset })
        assertEquals(listOf(true, false, false, false), segs.map { it.showHeading })
        assertEquals(listOf(8, 8, 8, 6), segs.map { it.blocks!!.size })
        assertTrue(segs.all { it.chapterIndex == 0 && it.title == "长章" && !it.firstBlockContinues })
        assertEquals(paragraphs.joinToString(""), textOf(segs))
    }

    @Test
    fun giantParagraphIsSplitByCharactersWithoutBreakingSurrogates() {
        // 单个 20,000 字的段落（整本没有换行的 TXT）：按 8,000 字切片，续片首行不缩进
        val text = "字".repeat(20_000)
        val segs = buildPageSegments(listOf("正文"), intArrayOf(20_000)) { listOf(para(text)) }
        assertEquals(3, segs.size)
        assertEquals(listOf(0, 8_000, 16_000), segs.map { it.startOffset })
        assertEquals(listOf(8_000, 16_000, 20_000), segs.map { it.endOffset })
        assertEquals(listOf(true, false, false), segs.map { it.showHeading })
        assertEquals(listOf(false, true, true), segs.map { it.firstBlockContinues })
        assertEquals(text, textOf(segs))

        // 代理对不被切开：8,000 位置落在 emoji 的高位代理上时退一位
        val withEmoji = "a".repeat(7_999) + "\uD83D\uDE00" + "b".repeat(9_000)
        val split = buildPageSegments(listOf("正文"), intArrayOf(withEmoji.length)) { listOf(para(withEmoji)) }
        assertEquals(withEmoji, textOf(split))
        assertFalse((split[0].blocks!![0] as ReaderBlock.Paragraph).text.text.last().isHighSurrogate())
        assertTrue(split[1].firstBlockContinues)
    }

    @Test
    fun hideHeading_marksImageOnlyPagesWithoutTakingBlocks() {
        // 固定版式图册（T31）：纯图片页不显示章首标题，且不取正文（跟普通章一样零解析）。
        val segs = buildPageSegments(listOf("图页", "文字页"), intArrayOf(0, 100), hideHeading = { it == 0 }) {
            error("普通章不应取正文")
        }
        assertEquals(listOf(false, true), segs.map { it.showHeading })
    }

    @Test
    fun buildTocEntries_plainBookKeepsOneRowPerChapter() {
        val segs = buildPageSegments(listOf("第一章", "第二章"), intArrayOf(100, 200)) { error("不应切段") }
        val entries = buildTocEntries(listOf("第一章", "第二章"), segs)
        assertEquals(2, entries.size)
        assertEquals(listOf(0, 1), entries.map { it.chapterIndex })
        assertEquals(listOf("第一章", "第二章"), entries.map { it.title })
        assertEquals(listOf(false, false), entries.map { it.isSegmentRow })
        assertEquals(listOf(0, 1), entries.map { it.segmentIndex })
        assertEquals(listOf(1, 1), entries.map { it.segmentCount })
        assertEquals(0, entries[0].target.chapterIndex)
        assertEquals(0, entries[0].target.offset)
        assertEquals(1, entries[1].target.chapterIndex)
        assertTrue(buildTocEntries(emptyList(), emptyList()).isEmpty())
    }

    @Test
    fun buildTocEntries_expandsOversizedChapterIntoHeaderAndSegmentRows() {
        val blocks = List(20) { para("字".repeat(1_000)) } // 20,000 字 → 3 段（0 / 8,000 / 16,000）
        val titles = listOf("甲", "超长", "乙")
        val segs = buildPageSegments(titles, intArrayOf(100, 20_000, 50)) { blocks }
        assertEquals(5, segs.size)
        val entries = buildTocEntries(titles, segs)
        // 甲（1 条）+ 超长（章头 + 3 段）+ 乙（1 条）
        assertEquals(6, entries.size)
        assertEquals(listOf("甲", "超长", "第 1 段", "第 2 段", "第 3 段", "乙"), entries.map { it.title })
        assertEquals(listOf(false, false, true, true, true, false), entries.map { it.isSegmentRow })
        assertEquals(listOf(0, 1, 1, 1, 1, 2), entries.map { it.chapterIndex })
        assertEquals(listOf(1, 3, 3, 3, 3, 1), entries.map { it.segmentCount })
        assertEquals(listOf(1, 1, 1, 2, 3, 1), entries.map { it.ordinal })
        // 章头行跳章首；段行跳对应段的起始偏移（段字符偏移口径）
        assertEquals(0, entries[1].target.offset)
        assertEquals(0, entries[2].target.offset)
        assertEquals(8_000, entries[3].target.offset)
        assertEquals(16_000, entries[4].target.offset)
        // 段行的 segmentIndex 是全书段表下标：甲=0、超长三段=1/2/3、乙=4
        assertEquals(listOf(0, 1, 1, 2, 3, 4), entries.map { it.segmentIndex })
    }

    @Test
    fun segmentIndexAt_mapsProgressToSegment() {
        val blocks = List(20) { para("字".repeat(1_000)) } // 20,000 字 → 3 段：0..8000 / 8000..16000 / 16000..20000
        val segs = buildPageSegments(listOf("甲", "超长", "乙"), intArrayOf(100, 20_000, 50)) { blocks }
        assertEquals(5, segs.size) // 甲 / 超长×3 / 乙
        assertEquals(0, segmentIndexAt(segs, ReadingProgress(0, 0)))
        assertEquals(0, segmentIndexAt(segs, ReadingProgress(0, 99)))
        assertEquals(1, segmentIndexAt(segs, ReadingProgress(1, 0)))
        assertEquals(1, segmentIndexAt(segs, ReadingProgress(1, 7_999)))
        assertEquals(2, segmentIndexAt(segs, ReadingProgress(1, 8_000)))
        assertEquals(2, segmentIndexAt(segs, ReadingProgress(1, 15_999)))
        assertEquals(3, segmentIndexAt(segs, ReadingProgress(1, 16_000)))
        assertEquals(3, segmentIndexAt(segs, ReadingProgress(1, 19_999)))
        assertEquals(3, segmentIndexAt(segs, ReadingProgress(1, 99_999)))
        assertEquals(4, segmentIndexAt(segs, ReadingProgress(2, 0)))
        assertEquals(4, segmentIndexAt(segs, ReadingProgress(2, 49)))
        // 越界夹到首/末段
        assertEquals(4, segmentIndexAt(segs, ReadingProgress(9, 0)))
        assertEquals(0, segmentIndexAt(segs, ReadingProgress(-1, 0)))
        assertEquals(0, segmentIndexAt(emptyList(), ReadingProgress(3, 3)))
    }
}
