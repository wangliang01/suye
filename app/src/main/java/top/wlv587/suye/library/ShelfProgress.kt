package top.wlv587.suye.library

import top.wlv587.suye.reader.ReadingProgress

/** 书架统计：全书章节数 + 正文字符数（未知时为 0；只读、不落盘）。 */
data class BookStats(val chapterCount: Int, val totalChars: Int)

/**
 * 书架卡片底部进度文案（纯函数）。
 * - 有章节结构（章节数 > 1）：`{当前章}章/{总章数}章`，未读为 `0章/{总章数}章`；
 *   当前章索引越界时夹紧到 `0..总章数`。
 * - 无章节结构（单章整本 / 未切章，章节数 <= 1）：`已读 {percent}%`，
 *   percent = 章内字符偏移 / 全书正文字符数（向下取整，夹紧 0..100）；
 *   没有进度或总字符数 <= 0 时兜底 `已读 0%`。
 */
fun shelfProgressLabel(chapterCount: Int, totalChars: Int, progress: ReadingProgress?): String {
    if (chapterCount > 1) {
        val current = ((progress?.chapterIndex ?: -1) + 1).coerceIn(0, chapterCount)
        return "${current}章/${chapterCount}章"
    }
    if (progress == null || totalChars <= 0) return "已读 0%"
    val percent = (progress.offset.coerceAtLeast(0).toLong() * 100 / totalChars).coerceIn(0L, 100L)
    return "已读 $percent%"
}
