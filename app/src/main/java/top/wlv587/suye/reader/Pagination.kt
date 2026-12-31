package top.wlv587.suye.reader

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** 正文基样式：宋体 22sp / 行高 35sp / 左对齐；字体、字号、行距、对齐、颜色由设置与主题派生。 */
val ReaderBodyStyle = TextStyle(
    fontFamily = FontFamily.Serif,
    fontSize = 22.sp,
    lineHeight = 35.sp,
    textAlign = TextAlign.Start,
)

/** 段首缩进 2 字（只缩进每段第一行，续行顶格——番茄式）。 */
val ReaderParagraphIndent = TextIndent(firstLine = 2.em)

/** 顶栏书名、页脚页码/时间等辅助文字（颜色由主题派生）。 */
val ReaderMutedStyle = TextStyle(
    fontSize = 13.sp,
)

/** 章节标题基样式：粗体宋体；字体/颜色由设置与主题派生，字号与行高由 headingAnnotated 的 span 决定。 */
val ReaderHeadingStyle = TextStyle(
    fontFamily = FontFamily.Serif,
    fontWeight = FontWeight.Bold,
)

/** 一页里的一个内容项：富文本段落 或 插图。 */
sealed interface PageItem {
    /** `indentFirstLine` 为 true 时首行缩进 2 字（本项是某段的第一行；从段中续到下一页的不缩进）。 */
    data class Text(val text: AnnotatedString, val indentFirstLine: Boolean = false) : PageItem

    /** `widthPx`/`heightPx` 是按版心宽度等比缩放后的显示尺寸（像素）。 */
    data class Image(val src: String, val alt: String, val widthPx: Int, val heightPx: Int) : PageItem
}

/** 一页：来自哪一章 + 本页内容项（含在章节正文中的起始字符偏移，用于进度记忆）；章首页额外带章节标题。 */
data class ReaderPage(
    val chapterIndex: Int,
    val items: List<PageItem>,
    val heading: AnnotatedString? = null,
    val startOffset: Int = 0,
)

private val ChapterHeadingRegex = Regex("^(第[0-9零一二三四五六七八九十百千万两〇]+[章回节卷])\\s*[：:、．.\\-—]?\\s*(\\S.*)$")

/**
 * 「第一章 清晨」→ 小号「第一章」+ 大号「清晨」两行（番茄式标题）；「前言」这类无序号标题整体作大标题。
 * 标题字号跟随正文字号：序号 = 正文 + 2sp，主标题 = 正文 + 10sp（正文 22sp 时为 24sp/32sp）。
 */
fun headingAnnotated(title: String, bodyFontSizeSp: Int = 22): AnnotatedString {
    val prefixSp = bodyFontSizeSp + 2
    val mainSp = bodyFontSizeSp + 10
    val prefixLine = (prefixSp * 1.38f).sp
    val mainLine = (mainSp * 1.35f).sp
    val m = ChapterHeadingRegex.matchEntire(title.trim())
    val prefix = m?.groupValues?.get(1).orEmpty()
    val main = (if (m != null) m.groupValues[2] else title).trim()
    return buildAnnotatedString {
        if (prefix.isNotEmpty()) {
            append(prefix)
            append("\n")
            addStyle(SpanStyle(fontSize = prefixSp.sp), 0, prefix.length)
            addStyle(ParagraphStyle(lineHeight = prefixLine), 0, prefix.length + 1)
            val start = length
            append(main)
            addStyle(SpanStyle(fontSize = mainSp.sp), start, length)
            addStyle(ParagraphStyle(lineHeight = mainLine), start, length)
        } else {
            append(main)
            addStyle(SpanStyle(fontSize = mainSp.sp), 0, length)
            addStyle(ParagraphStyle(lineHeight = mainLine), 0, length)
        }
    }
}

/**
 * 用 Compose 文本栈（TextMeasurer）按可用宽高把全部章节切成页。
 * 章首页先放标题块（占高度）；正文按行切分，行不跨页；插图整块放置，放不下时换页。
 * 页间字符连续，无重复无丢失。每个段落块的首行按 [ReaderParagraphIndent] 缩进 2 字，续行/续页顶格。
 *
 * @param imageSize 返回图片原始像素尺寸（宽, 高）；返回 null 表示图片不可用，跳过。
 * @param chapterOffset 这批章节在全书中的起始序号（分批分页时用，默认 0）。
 * @param paragraphGapPx 段落之间的额外间距（像素）；只加在页内已有内容的段首前，页顶与跨页续段不加。
 */
fun paginateChapters(
    chapters: List<ReaderChapter>,
    measurer: TextMeasurer,
    widthPx: Int,
    heightPx: Int,
    bodyStyle: TextStyle = ReaderBodyStyle,
    headingStyle: TextStyle = ReaderHeadingStyle,
    titleGapPx: Int = 0,
    bodyFontSizeSp: Int = 22,
    imageSize: (String) -> Pair<Int, Int>? = { null },
    chapterOffset: Int = 0,
    paragraphGapPx: Int = 0,
): List<ReaderPage> {
    if (widthPx <= 0 || heightPx <= 0) return emptyList()
    val pages = mutableListOf<ReaderPage>()
    val textWidthPx = widthPx
    // 每个块都是「一段」：测量时首行缩进 2 字；续页切片（line > 0）渲染时不再缩进，断行结果不受影响。
    val indentedBodyStyle = bodyStyle.copy(textIndent = ReaderParagraphIndent)

    chapters.forEachIndexed { i, chapter ->
        val chapterIndex = i + chapterOffset
        val heading = headingAnnotated(chapter.title, bodyFontSizeSp)
        val headingHeight = measurer.measure(
            heading, headingStyle, constraints = Constraints(maxWidth = widthPx)
        ).size.height

        var items = mutableListOf<PageItem>()
        var usedHeight = 0
        var headingPending = true
        var charOffset = 0
        var pageStartOffset = 0
        var emitted = false

        fun availableHeight(): Int {
            val head = if (headingPending) headingHeight + titleGapPx else 0
            return heightPx - head - usedHeight
        }

        fun flushPage() {
            if (items.isEmpty()) return
            pages += ReaderPage(
                chapterIndex = chapterIndex,
                items = items.toList(),
                heading = if (headingPending) heading else null,
                startOffset = pageStartOffset,
            )
            items = mutableListOf()
            usedHeight = 0
            headingPending = false
            pageStartOffset = charOffset
            emitted = true
        }

        fun addText(text: AnnotatedString) {
            if (text.isEmpty()) return
            val layout = measurer.measure(
                text, indentedBodyStyle, constraints = Constraints(maxWidth = textWidthPx)
            )
            var line = 0
            // 段间距只加在「本页已有内容」的段首前；页顶不缩进，跨页续段也不加。
            var gap = if (items.isNotEmpty() && !headingPending) paragraphGapPx else 0
            while (line < layout.lineCount) {
                val top = layout.getLineTop(line)
                var end = line
                val avail = availableHeight() - gap
                while (end < layout.lineCount && layout.getLineBottom(end) - top <= avail) end++
                if (end == line) {
                    if (items.isNotEmpty() || !headingPending) {
                        flushPage()
                        gap = 0
                        continue
                    }
                    end = line + 1 // 空页也要至少放一行，避免死循环
                }
                val consumed = layout.getLineEnd(end - 1) - layout.getLineStart(line)
                val slice = text
                    .subSequence(layout.getLineStart(line), layout.getLineEnd(end - 1))
                    .trimEndNewlines()
                if (slice.isNotEmpty()) {
                    items += PageItem.Text(slice, indentFirstLine = line == 0)
                    usedHeight += gap + (layout.getLineBottom(end - 1) - top).toInt()
                    gap = 0
                }
                charOffset += consumed
                line = end
            }
        }

        fun addImage(src: String, alt: String) {
            val (origW, origH) = imageSize(src) ?: return
            if (origW <= 0 || origH <= 0) return
            var h = (widthPx.toDouble() * origH / origW).toInt().coerceAtMost(heightPx)
            var w = (h.toDouble() * origW / origH).toInt()
            if (usedHeight + h > availableHeight()) {
                if (items.isNotEmpty() || !headingPending) flushPage()
                val availH = availableHeight()
                if (h > availH) {
                    h = availH.coerceAtLeast(1)
                    w = (h.toDouble() * origW / origH).toInt().coerceAtLeast(1)
                }
            }
            items += PageItem.Image(src, alt, w, h)
            usedHeight += h
        }

        chapter.blocks.forEach { block ->
            when (block) {
                is ReaderBlock.Paragraph -> addText(block.text)
                is ReaderBlock.Image -> addImage(block.src, block.alt)
            }
        }
        flushPage()
        if (!emitted) {
            // 空章节：只放标题
            pages += ReaderPage(chapterIndex, listOf(PageItem.Text(AnnotatedString(""))), heading, 0)
        }
    }
    return pages
}

private fun AnnotatedString.trimEndNewlines(): AnnotatedString {
    var end = length
    while (end > 0 && this[end - 1] == '\n') end--
    return if (end == length) this else subSequence(0, end)
}
