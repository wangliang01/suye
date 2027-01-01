package top.wlv587.suye.library

import org.junit.Assert.assertEquals
import org.junit.Test
import top.wlv587.suye.reader.ReadingProgress

class ShelfProgressTest {

    @Test
    fun chapteredBook_showsChapterFraction() {
        assertEquals("5章/986章", shelfProgressLabel(986, 0, ReadingProgress(4, 0)))
        // 越界夹紧到 0..总章数
        assertEquals("986章/986章", shelfProgressLabel(986, 0, ReadingProgress(5000, 0)))
        assertEquals("0章/986章", shelfProgressLabel(986, 0, ReadingProgress(-3, 0)))
    }

    @Test
    fun chapteredBook_unreadShowsZero() {
        assertEquals("0章/986章", shelfProgressLabel(986, 0, null))
    }

    @Test
    fun singleChapter_showsPercent() {
        assertEquals("已读 2%", shelfProgressLabel(1, 1000, ReadingProgress(0, 20)))
        assertEquals("已读 50%", shelfProgressLabel(1, 1000, ReadingProgress(0, 500)))
    }

    @Test
    fun singleChapter_zeroBoundary() {
        // 未读 / 停在开头都是 0%
        assertEquals("已读 0%", shelfProgressLabel(1, 1000, null))
        assertEquals("已读 0%", shelfProgressLabel(1, 1000, ReadingProgress(0, 0)))
        assertEquals("已读 0%", shelfProgressLabel(1, 1000, ReadingProgress(0, -5)))
    }

    @Test
    fun singleChapter_clampsTo100() {
        assertEquals("已读 100%", shelfProgressLabel(1, 1000, ReadingProgress(0, 1000)))
        // 旧进度偏移大于当前字符数（如重新导入过同 id 的旧数据）也夹紧在 100%
        assertEquals("已读 100%", shelfProgressLabel(1, 1000, ReadingProgress(0, 2500)))
    }

    @Test
    fun zeroTotalChars_fallsBackToZeroPercent() {
        // 总字符数为 0（统计未完成 / 解析失败 / 空书）：安全兜底 0%，不除零
        assertEquals("已读 0%", shelfProgressLabel(0, 0, ReadingProgress(0, 50)))
        assertEquals("已读 0%", shelfProgressLabel(1, 0, ReadingProgress(0, 50)))
        assertEquals("已读 0%", shelfProgressLabel(1, -1, ReadingProgress(0, 50)))
    }

    @Test
    fun zeroChaptersWithProgress_usesPercent() {
        // 旧书（meta 未回填 chapterCount=0）还没解析到章节数时也走百分比分支
        assertEquals("已读 5%", shelfProgressLabel(0, 1000, ReadingProgress(0, 50)))
    }
}
