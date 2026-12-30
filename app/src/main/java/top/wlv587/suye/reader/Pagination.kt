package top.wlv587.suye.reader

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uniffi.suye_core.Chapter

/** 阅读配色：参照番茄小说阅读页实测（米黄纸底 #E8E3CF、近黑墨色、暖灰辅助文字）。 */
object ReaderColors {
    val paper = Color(0xFFE8E3CF)
    val ink = Color(0xFF17140D)
    val muted = Color(0xFF8C8774)
}

/** 正文：宋体、24sp、行高 48sp、左对齐（不强制两端对齐）。 */
val ReaderBodyStyle = TextStyle(
    fontFamily = FontFamily.Serif,
    fontSize = 24.sp,
    lineHeight = 48.sp,
    textAlign = TextAlign.Start,
    color = ReaderColors.ink,
)

/** 顶栏书名、页脚页码/时间等辅助文字。 */
val ReaderMutedStyle = TextStyle(
    fontSize = 13.sp,
    color = ReaderColors.muted,
)

/** 章节标题基样式：粗体宋体；字号与行高由 headingAnnotated 的 span 决定。 */
val ReaderHeadingStyle = TextStyle(
    fontFamily = FontFamily.Serif,
    fontWeight = FontWeight.Bold,
    color = ReaderColors.ink,
)

/** 正文相对页面左边距再缩进 2 个字符（番茄实测：标题在 28dp，正文在 28dp + 2 字）。 */
val ReaderBodyInset = 48.dp

/** 章节标题与正文之间的留白。 */
val ReaderTitleGap = 48.dp

/** 一页：来自哪一章 + 本页正文；章首页额外带章节标题。 */
data class ReaderPage(
    val chapterIndex: Int,
    val text: AnnotatedString,
    val heading: AnnotatedString? = null,
)

private val ChapterHeadingRegex = Regex("^(第[0-9零一二三四五六七八九十百千万两〇]+[章回节卷])\\s*(\\S.*)$")

/** 「第一章 清晨」→ 小号「第一章」+ 大号「清晨」两行（番茄式标题）；「前言」这类无序号标题整体作大标题。 */
fun headingAnnotated(title: String): AnnotatedString {
    val m = ChapterHeadingRegex.matchEntire(title.trim())
    val prefix = m?.groupValues?.get(1).orEmpty()
    val main = (if (m != null) m.groupValues[2] else title).trim()
    return buildAnnotatedString {
        if (prefix.isNotEmpty()) {
            append(prefix)
            append("\n")
            addStyle(SpanStyle(fontSize = 26.sp), 0, prefix.length)
            addStyle(ParagraphStyle(lineHeight = 36.sp), 0, prefix.length + 1)
            val start = length
            append(main)
            addStyle(SpanStyle(fontSize = 34.sp), start, length)
            addStyle(ParagraphStyle(lineHeight = 46.sp), start, length)
        } else {
            append(main)
            addStyle(SpanStyle(fontSize = 34.sp), 0, length)
            addStyle(ParagraphStyle(lineHeight = 46.sp), 0, length)
        }
    }
}

/**
 * 用 Compose 文本栈（TextMeasurer）按可用宽高把全部章节切成页。
 * 章首页先放标题块（占高度），正文每行不跨页；页间字符连续，无重复无丢失。
 */
fun paginateChapters(
    chapters: List<Chapter>,
    measurer: TextMeasurer,
    widthPx: Int,
    heightPx: Int,
    bodyStyle: TextStyle = ReaderBodyStyle,
    headingStyle: TextStyle = ReaderHeadingStyle,
    bodyInsetPx: Int = 0,
    titleGapPx: Int = 0,
): List<ReaderPage> {
    if (widthPx <= 0 || heightPx <= 0) return emptyList()
    val pages = mutableListOf<ReaderPage>()
    chapters.forEachIndexed { chapterIndex, chapter ->
        val heading = headingAnnotated(chapter.title)
        val headingHeight = measurer.measure(
            heading, headingStyle, constraints = Constraints(maxWidth = widthPx)
        ).size.height
        val body = AnnotatedString(chapter.paragraphs.joinToString("\n") { it.text })
        val bodyLayout = measurer.measure(
            body, bodyStyle, constraints = Constraints(maxWidth = (widthPx - bodyInsetPx).coerceAtLeast(1))
        )
        var line = 0
        var first = true
        while (line < bodyLayout.lineCount) {
            val top = bodyLayout.getLineTop(line)
            val available = if (first) heightPx - headingHeight - titleGapPx else heightPx
            var end = line
            while (end < bodyLayout.lineCount && bodyLayout.getLineBottom(end) - top <= available) end++
            if (end == line) end = line + 1
            val slice = body.subSequence(bodyLayout.getLineStart(line), bodyLayout.getLineEnd(end - 1))
            pages += ReaderPage(chapterIndex, slice.trimEndNewlines(), if (first) heading else null)
            first = false
            line = end
        }
        if (bodyLayout.lineCount == 0) pages += ReaderPage(chapterIndex, body, heading)
    }
    return pages
}

private fun AnnotatedString.trimEndNewlines(): AnnotatedString {
    var end = length
    while (end > 0 && this[end - 1] == '\n') end--
    return if (end == length) this else subSequence(0, end)
}
