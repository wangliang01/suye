package top.wlv587.suye.reader

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import uniffi.suye_core.Chapter
import uniffi.suye_core.EpubBlock
import uniffi.suye_core.EpubChapter
import uniffi.suye_core.InlineRun

/** 章节内容块：富文本段落 或 插图。 */
sealed interface ReaderBlock {
    data class Paragraph(val text: AnnotatedString) : ReaderBlock
    data class Image(val src: String, val alt: String) : ReaderBlock
}

data class ReaderChapter(val title: String, val blocks: List<ReaderBlock>)

/** TXT 章节 → 单段纯文本（段落以 \n 连接，与既有排版一致）。 */
fun Chapter.toReaderChapter(): ReaderChapter =
    ReaderChapter(
        title,
        listOf(ReaderBlock.Paragraph(AnnotatedString(paragraphs.joinToString("\n") { it.text })))
    )

/**
 * EPUB 内联 run → AnnotatedString。
 * 粗体/斜体/下划线映射为 SpanStyle；ruby 注音以小号上标紧随基字
 * （Compose 无原生 ruby 排版，v1 用上标降级，保证注音可读）。
 */
fun EpubChapter.toReaderChapter(rubyFontSizeSp: Float): ReaderChapter =
    ReaderChapter(
        title,
        blocks.map { block ->
            when (block) {
                is EpubBlock.Paragraph -> ReaderBlock.Paragraph(epubRunsToText(block.runs, rubyFontSizeSp))
                is EpubBlock.Image -> ReaderBlock.Image(block.src, block.alt)
            }
        }
    )

private fun epubRunsToText(runs: List<InlineRun>, rubyFontSizeSp: Float): AnnotatedString =
    buildAnnotatedString {
        runs.forEach { run ->
            withStyle(
                SpanStyle(
                    fontWeight = if (run.bold) FontWeight.Bold else null,
                    fontStyle = if (run.italic) FontStyle.Italic else null,
                    textDecoration = if (run.underline) TextDecoration.Underline else null,
                )
            ) {
                append(run.text)
            }
            run.ruby?.let { rt ->
                withStyle(
                    SpanStyle(
                        fontSize = rubyFontSizeSp.sp,
                        baselineShift = BaselineShift.Superscript,
                    )
                ) {
                    append(rt)
                }
            }
        }
    }
