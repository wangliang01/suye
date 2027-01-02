package top.wlv587.suye.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import top.wlv587.suye.reader.ReadingProgress
import top.wlv587.suye.reader.ReaderPage
import top.wlv587.suye.reader.resolvePageIndex

class ShelfBatchTest {

    private val library = listOf("a", "b", "c")

    // ---- 空选 ----

    @Test
    fun longPress_entersSelectionWithThatBook() {
        // 普通态（null）长按任意卡片 → 进入多选并自动勾选该书
        assertEquals(setOf("b"), shelfToggleSelection(null, "b"))
    }

    @Test
    fun deselectLastBook_staysInSelectionModeAsEmptySet() {
        // 唯一勾选再点一次 → 空集（仍处于多选态，不是 null），底栏两项应置灰
        val empty = shelfToggleSelection(setOf("b"), "b")
        assertNotNull(empty)
        assertTrue(empty!!.isEmpty())
        assertFalse(shelfAllSelected(empty, library))
        assertTrue(shelfEffectiveSelection(empty, library).isEmpty())
    }

    @Test
    fun emptySelection_selectAllSelectsEverything() {
        // 空选时点「全选」→ 全部选中（不是「取消全选」）
        assertFalse(shelfAllSelected(emptySet(), library))
        assertEquals(library.toSet(), shelfToggleSelectAll(emptySet(), library))
    }

    @Test
    fun emptyLibrary_neverAllSelected() {
        // 空书架：不算全选，全选仍是空集
        assertFalse(shelfAllSelected(emptySet(), emptyList()))
        assertTrue(shelfToggleSelectAll(emptySet(), emptyList()).isEmpty())
        // 清理后残留的旧 id 也不算全选
        assertFalse(shelfAllSelected(setOf("gone"), library))
    }

    // ---- 全选 ----

    @Test
    fun selectAll_togglesBetweenAllAndEmpty() {
        val all = shelfToggleSelectAll(setOf("a"), library)
        assertEquals(setOf("a", "b", "c"), all)
        assertTrue(shelfAllSelected(all, library))
        // 已全选时左侧显示「取消全选」，再点一次清空
        val cleared = shelfToggleSelectAll(all, library)
        assertTrue(cleared.isEmpty())
        assertFalse(shelfAllSelected(cleared, library))
    }

    // ---- 重置进度 ----

    @Test
    fun resetProgress_dropsSelectedRecordsOnly() {
        val progress = mapOf("a" to "4:1200", "b" to "0:596", "c" to "0:0")
        val after = shelfResetProgress(progress, setOf("a", "b"))
        assertEquals(mapOf("c" to "0:0"), after)
        // 不存在的 id / 空选都是 no-op
        assertEquals(progress, shelfResetProgress(progress, emptySet()))
        assertEquals(progress, shelfResetProgress(progress, setOf("zzz")))
    }

    @Test
    fun resetProgress_shelfLabelsBackToStart() {
        // 有章节的书：重置后回到未读「0章/N章」；无章节的单章书：「已读 0%」
        val chaptered = shelfResetProgress(mapOf("a" to "4:1200"), setOf("a"))["a"]
        assertNull(chaptered)
        assertEquals("0章/986章", shelfProgressLabel(986, 0, null))
        assertEquals("已读 0%", shelfProgressLabel(1, 1079, null))
    }

    @Test
    fun resetProgress_reopenStartsFromFirstPage() {
        // 清理后重进边界：进度记录没了 → resolvePageIndex 回第一页（章节 0 / 偏移 0）
        val pages = listOf(
            ReaderPage(chapterIndex = 0, items = emptyList(), startOffset = 0),
            ReaderPage(chapterIndex = 0, items = emptyList(), startOffset = 300),
            ReaderPage(chapterIndex = 1, items = emptyList(), startOffset = 0),
        )
        val progress = mapOf("a" to "1:0")
        val cleared = shelfResetProgress(progress, setOf("a"))
        assertNull(cleared["a"])
        assertEquals(0, resolvePageIndex(pages, null))
        // 对照：没重置时仍定位到第 2 章第一页
        assertEquals(2, resolvePageIndex(pages, ReadingProgress(1, 0)))
    }

    // ---- 批量删除 ----

    @Test
    fun deleteBooks_dropsProgressAndBookmarksOfDeletedOnly() {
        val progress = mapOf("a" to "4:1200", "b" to "0:596", "c" to "0:0")
        val bookmarks = mapOf("a" to "1:40;3:80", "b" to "0:12")
        val deleting = setOf("a", "c")
        // 删除会清进度 + 书签；没选中的 b 两条记录都保留
        assertEquals(mapOf("b" to "0:596"), shelfResetProgress(progress, deleting))
        assertEquals(mapOf("b" to "0:12"), shelfDeleteBookmarks(bookmarks, deleting))
        // 没书签的书删除时书签表原样；空选 no-op
        assertEquals(bookmarks, shelfDeleteBookmarks(bookmarks, emptySet()))
        assertEquals(bookmarks, shelfDeleteBookmarks(bookmarks, setOf("zzz")))
    }

    @Test
    fun deleteBooks_effectiveSelectionIgnoresStaleIds() {
        // 弹窗确认前书库变了（或重复确认）：只剩仍存在的 id 参与删除
        assertEquals(setOf("b"), shelfEffectiveSelection(setOf("b", "gone"), library))
        assertTrue(shelfEffectiveSelection(setOf("gone"), library).isEmpty())
    }

    // ---- 清理后重进边界 ----

    @Test
    fun afterDeletingEverything_remainingSelectionIsInert() {
        // 全删后书库为空：残留的勾选集对任何批量操作都是空目标（不删不重置、不崩）
        val remainingIds = emptyList<String>()
        val staleSelection = setOf("a", "b", "c")
        val effective = shelfEffectiveSelection(staleSelection, remainingIds)
        assertTrue(effective.isEmpty())
        assertEquals(mapOf("x" to "0:1"), shelfResetProgress(mapOf("x" to "0:1"), effective))
        assertFalse(shelfAllSelected(staleSelection, remainingIds))
        // 空书架时全选 / 取消全选都回到空集
        assertTrue(shelfToggleSelectAll(staleSelection, remainingIds).isEmpty())
    }

    @Test
    fun afterPartialDelete_selectionKeepsOnlySurvivors() {
        // 删掉 a 后书库剩 b、c：勾选里只剩仍存在的 b（退出多选前不会把已删的 a 算进计数）
        assertEquals(setOf("b"), shelfEffectiveSelection(setOf("a", "b"), listOf("b", "c")))
    }
}
