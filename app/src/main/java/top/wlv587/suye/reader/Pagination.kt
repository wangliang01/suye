package top.wlv587.suye.reader

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import uniffi.suye_core.Chapter

/** 一页正文：来自哪一章 + 本页文本（含章节标题样式、段落首行缩进）。 */
data class ReaderPage(val chapterIndex: Int, val text: AnnotatedString)

val ReaderTextStyle = TextStyle(
    fontSize = 18.sp,
    lineHeight = 30.sp,
    textAlign = TextAlign.Justify,
)

/** 把一章排成一段连续文本：标题独占一行（居中加粗），正文每段首行缩进两个全角空格。 */
fun chapterText(chapter: Chapter): AnnotatedString {
    val title = chapter.title
    val body = chapter.paragraphs.joinToString("\n") { "　　${it.text}" }
    val raw = if (body.isEmpty()) title else "$title\n$body"
    return buildAnnotatedString {
        append(raw)
        addStyle(SpanStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold), 0, title.length)
        addStyle(ParagraphStyle(textAlign = TextAlign.Center), 0, title.length)
    }
}

/**
 * 用 Compose 文本栈（TextMeasurer）按可用宽高把全部章节切成页。
 * 逐行累加实际行高，行不跨页；页间字符连续，无重复无丢失。
 */
fun paginateChapters(
    chapters: List<Chapter>,
    measurer: TextMeasurer,
    widthPx: Int,
    heightPx: Int,
    style: TextStyle = ReaderTextStyle,
): List<ReaderPage> {
    if (widthPx <= 0 || heightPx <= 0) return emptyList()
    val pages = mutableListOf<ReaderPage>()
    chapters.forEachIndexed { chapterIndex, chapter ->
        val full = chapterText(chapter)
        val layout = measurer.measure(full, style, constraints = Constraints(maxWidth = widthPx))
        var line = 0
        while (line < layout.lineCount) {
            val top = layout.getLineTop(line)
            var end = line
            while (end < layout.lineCount && layout.getLineBottom(end) - top <= heightPx) end++
            if (end == line) end = line + 1
            val slice = full.subSequence(layout.getLineStart(line), layout.getLineEnd(end - 1))
            pages += ReaderPage(chapterIndex, slice.trimEndNewlines())
            line = end
        }
        if (layout.lineCount == 0) pages += ReaderPage(chapterIndex, full)
    }
    return pages
}

private fun AnnotatedString.trimEndNewlines(): AnnotatedString {
    var end = length
    while (end > 0 && this[end - 1] == '\n') end--
    return if (end == length) this else subSequence(0, end)
}
