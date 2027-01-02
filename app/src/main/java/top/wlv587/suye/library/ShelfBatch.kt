package top.wlv587.suye.library

/**
 * 书架多选批量操作（T30）：选择状态机 + 重置进度 / 批量删除时「哪些记录该保留」的纯函数。
 * 不依赖 Android API，便于 JVM 单测；SharedPreferences 与书库目录的读写由调用方按这里的结果落盘。
 */

/** 勾选切换：不在多选态（null）→ 进入多选并选中该书；已在多选态 → 切换勾选（可取消到空集）。 */
fun shelfToggleSelection(current: Set<String>?, bookId: String): Set<String> = when {
    current == null -> setOf(bookId)
    bookId in current -> current - bookId
    else -> current + bookId
}

/** 是否已全选（空书库不算全选）。 */
fun shelfAllSelected(selected: Set<String>, allIds: Collection<String>): Boolean =
    allIds.isNotEmpty() && selected.containsAll(allIds)

/** 全选 / 取消全选：已全选则清空，否则选中全部。 */
fun shelfToggleSelectAll(selected: Set<String>, allIds: Collection<String>): Set<String> =
    if (shelfAllSelected(selected, allIds)) emptySet() else allIds.toSet()

/** 批量操作的有效目标：与当前书库求交（清理后残留的旧 id 不算，空选 / 全失效时为空集）。 */
fun shelfEffectiveSelection(selected: Set<String>, allIds: Collection<String>): Set<String> =
    selected.filterTo(LinkedHashSet()) { it in allIds }

/** 重置进度后的进度表：删掉所选书的进度记录（回到未读 / 起点），其他书原样保留。 */
fun shelfResetProgress(progress: Map<String, String>, ids: Collection<String>): Map<String, String> =
    shelfDropRecords(progress, ids)

/** 批量删除后的书签表：删掉所选书的书签记录，其他书原样保留。 */
fun shelfDeleteBookmarks(bookmarks: Map<String, String>, ids: Collection<String>): Map<String, String> =
    shelfDropRecords(bookmarks, ids)

private fun shelfDropRecords(records: Map<String, String>, ids: Collection<String>): Map<String, String> =
    if (ids.isEmpty()) records else records.filterKeys { it !in ids }
