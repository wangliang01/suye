package top.wlv587.suye.reader

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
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
    /**
     * `indentFirstLine` 为 true 时首行缩进 2 字（本项是某段的第一行；从段中续到下一页的不缩进）。
     * `justify` 非空表示两端对齐需按行补字距；字距不预先写进 [text] 的 span，绘制当前页时才拼。
     */
    data class Text(
        val text: AnnotatedString,
        val indentFirstLine: Boolean = false,
        val justify: JustifySpec? = null,
    ) : PageItem

    /** `widthPx`/`heightPx` 是按版心宽度等比缩放后的显示尺寸（像素）。 */
    data class Image(val src: String, val alt: String, val widthPx: Int, val heightPx: Int) : PageItem
}

/**
 * 两端对齐的逐行字距：[ranges] 每两个一组（start, end，相对本切片），[spacings] 与之一一对应（sp）。
 * 用原始数组存，每行 16 字节；替代「每行一个 SpanStyle + Range」的对象图。
 */
class JustifySpec(val ranges: IntArray, val spacings: FloatArray) {
    val size: Int get() = spacings.size
}

/** 一页：来自哪一章 + 本页内容项（含在章节正文中的起始字符偏移，用于进度记忆）；章首页额外带章节标题。 */
data class ReaderPage(
    val chapterIndex: Int,
    val items: List<PageItem>,
    val heading: AnnotatedString? = null,
    val startOffset: Int = 0,
    /** 本页所属分页段序号（T29，[PagingUnit] 在全书段表里的下标）；普通章 1 章 = 1 段。 */
    val segmentIndex: Int = 0,
)

/**
 * 一个分页单元（T29）：通常是一整章；超长章被切成多段，续段不带章首标题、[startOffset] 接在章内，
 * [firstBlockContinues] 为 true 表示首块是上一段切开的段落续片（首行不缩进）。
 */
data class PagingUnit(
    val chapterIndex: Int,
    val title: String,
    val blocks: List<ReaderBlock>,
    val startOffset: Int = 0,
    val showHeading: Boolean = true,
    val firstBlockContinues: Boolean = false,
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
 * @param unitOffset 这批分页单元在全书段表里的起始序号（写进 `ReaderPage.segmentIndex`，默认 0）。
 * @param paragraphGapPx 段落之间的额外间距（像素）；只加在页内已有内容的段首前（章首标题后的第一段与页顶/跨页续段不加）。
 */
fun paginateChapters(
    units: List<PagingUnit>,
    measurer: TextMeasurer,
    widthPx: Int,
    heightPx: Int,
    bodyStyle: TextStyle = ReaderBodyStyle,
    headingStyle: TextStyle = ReaderHeadingStyle,
    titleGapPx: Int = 0,
    bodyFontSizeSp: Int = 22,
    imageSize: (String) -> Pair<Int, Int>? = { null },
    unitOffset: Int = 0,
    paragraphGapPx: Int = 0,
    density: Density,
): List<ReaderPage> {
    if (widthPx <= 0 || heightPx <= 0) return emptyList()
    val pages = mutableListOf<ReaderPage>()
    val textWidthPx = widthPx
    // 两端对齐（Justify）在 Android 上只拉伸词间空格：纯中文行没有空格可拉，等于左对齐、右缘参差。
    // 所以测量与绘制统一按 Start 断行，Justify 模式改由 justifiedSlice 按行补 letterSpacing。
    val justify = bodyStyle.textAlign == TextAlign.Justify
    val measureStyle = if (justify) bodyStyle.copy(textAlign = TextAlign.Start) else bodyStyle
    // 每个块都是「一段」：测量时首行缩进 2 字；续页切片（line > 0）渲染时不再缩进，断行结果不受影响。
    val indentedBodyStyle = measureStyle.copy(textIndent = ReaderParagraphIndent)
    val fontSizePx = with(density) { bodyStyle.fontSize.toPx() }

    units.forEachIndexed { i, unit ->
        val chapterIndex = unit.chapterIndex
        val segmentIndex = i + unitOffset
        val heading = headingAnnotated(unit.title, bodyFontSizeSp)
        val headingHeight = if (unit.showHeading) {
            measurer.measure(heading, headingStyle, constraints = Constraints(maxWidth = widthPx)).size.height
        } else {
            0
        }

        var items = mutableListOf<PageItem>()
        var usedHeight = 0
        var headingPending = unit.showHeading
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
                startOffset = unit.startOffset + pageStartOffset,
                segmentIndex = segmentIndex,
            )
            items = mutableListOf()
            usedHeight = 0
            headingPending = false
            pageStartOffset = charOffset
            emitted = true
        }

        fun addText(text: AnnotatedString, indentFirst: Boolean) {
            if (text.isEmpty()) return
            val layout = measurer.measure(
                text, if (indentFirst) indentedBodyStyle else measureStyle, constraints = Constraints(maxWidth = textWidthPx)
            )
            var line = 0
            // 段间距只加在「本页已有内容」的段首前；页顶、跨页续段、章首标题后的第一段不加。
            var gap = if (items.isNotEmpty()) paragraphGapPx else 0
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
                val sliceStart = layout.getLineStart(line)
                val slice = text.subSequence(sliceStart, layout.getLineEnd(end - 1)).trimEndNewlines()
                // 两端对齐的逐行字距只记 (start, end) + sp，不把 span 写进切片：
                // 15,000 页的大书按行存 SpanStyle/Range 会多占约 34MB Java 堆（T23）。
                val justifySpec = if (justify) {
                    justifySpec(
                        source = text,
                        layout = layout,
                        firstLine = line,
                        lastLineExclusive = end,
                        sliceStart = sliceStart,
                        raw = slice,
                        widthPx = textWidthPx,
                        density = density,
                        fontSizePx = fontSizePx,
                    )
                } else {
                    null
                }
                if (slice.isNotEmpty()) {
                    items += PageItem.Text(slice, indentFirstLine = indentFirst && line == 0, justify = justifySpec)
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

        unit.blocks.forEachIndexed { bi, block ->
            when (block) {
                is ReaderBlock.Paragraph -> addText(block.text, indentFirst = !(bi == 0 && unit.firstBlockContinues))
                is ReaderBlock.Image -> addImage(block.src, block.alt)
            }
        }
        flushPage()
        if (!emitted) {
            // 空章节：只放标题
            pages += ReaderPage(
                chapterIndex = chapterIndex,
                items = listOf(PageItem.Text(AnnotatedString(""))),
                heading = if (unit.showHeading) heading else null,
                startOffset = unit.startOffset,
                segmentIndex = segmentIndex,
            )
        }
    }
    return pages
}

/**
 * Justify 模式：把段内非末行的右侧余量均摊成字距（最多 0.25em），让纯中文行也贴齐版心。
 * 平台把每个切片的最后一行当段尾、不在词间空格上拉伸，所以字距由这里算、绘制侧拼 span
 * （见 MainActivity 的 PageContent），避免平台再按空格拉伸一次。
 * 余量只留 2px：绘制与测量用同一个 widthPx（同一 sideInset 换算），取整误差是 1px 级；
 * 原来留 8px 会让每个满行的墨迹右缘比版心再缩进约 3dp，叠加字的右侧留白后
 * 视觉上仍是「正文偏左、右边空一大截」（T21）。
 *
 * 只返回 (start, end, sp) 三组原始数据，不在这里建 AnnotatedString.Builder：
 * 整本书每页都存一份 span 对象图（SpanStyle + Range）实测多占约 34MB Java 堆（T23）。
 */
private fun justifySpec(
    source: AnnotatedString,
    layout: TextLayoutResult,
    firstLine: Int,
    lastLineExclusive: Int,
    sliceStart: Int,
    raw: AnnotatedString,
    widthPx: Int,
    density: Density,
    fontSizePx: Float,
): JustifySpec? {
    if (fontSizePx <= 0f) return null
    val ranges = ArrayList<Int>()
    val spacings = ArrayList<Float>()
    for (l in firstLine until lastLineExclusive) {
        // 整段最后一行是段尾行，保持左对齐；页尾切开的中途行仍算满行，需要拉伸。
        if (l >= layout.lineCount - 1) continue
        val lineStart = layout.getLineStart(l)
        // 行尾空白/换行不参与拉伸，字符数按实际可见内容算。
        var contentEnd = layout.getLineEnd(l)
        while (contentEnd > lineStart && source[contentEnd - 1].isWhitespace()) contentEnd--
        val count = contentEnd - lineStart
        if (count <= 1) continue
        val remaining = widthPx - layout.getLineRight(l)
        if (remaining <= 2f) continue
        val spacingPx = ((remaining - 2f) / count).coerceAtMost(fontSizePx * 0.25f)
        val start = (lineStart - sliceStart).coerceIn(0, raw.length)
        val end = (contentEnd - sliceStart).coerceIn(start, raw.length)
        if (end - start <= 1) continue
        ranges.add(start)
        ranges.add(end)
        spacings.add(with(density) { spacingPx.toSp().value })
    }
    if (spacings.isEmpty()) return null
    return JustifySpec(ranges.toIntArray(), spacings.toFloatArray())
}

private fun AnnotatedString.trimEndNewlines(): AnnotatedString {
    var end = length
    while (end > 0 && this[end - 1] == '\n') end--
    return if (end == length) this else subSequence(0, end)
}
