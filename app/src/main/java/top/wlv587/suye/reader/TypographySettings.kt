package top.wlv587.suye.reader

import android.content.Context
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class ReaderFont(val label: String, val family: FontFamily) {
    SERIF("宋体", FontFamily.Serif),
    SANS("黑体", FontFamily.SansSerif),
}

enum class ReaderAlign(val label: String, val textAlign: TextAlign) {
    START("左对齐", TextAlign.Start),
    JUSTIFY("两端对齐", TextAlign.Justify),
}

/** 阅读排版设置（全局，SharedPreferences 持久化）。行距用十分之一为单位存整数，避免浮点漂移。 */
data class TypographySettings(
    val font: ReaderFont = ReaderFont.SERIF,
    val fontSizeSp: Int = 24,
    val lineHeightTenths: Int = 20,
    val marginDp: Int = 28,
    val align: ReaderAlign = ReaderAlign.START,
) {
    fun nextFont() = copy(font = if (font == ReaderFont.SERIF) ReaderFont.SANS else ReaderFont.SERIF)
    fun nextAlign() = copy(align = if (align == ReaderAlign.START) ReaderAlign.JUSTIFY else ReaderAlign.START)
    fun stepSize(delta: Int) = copy(fontSizeSp = (fontSizeSp + delta * 2).coerceIn(16, 32))
    fun stepLineHeight(delta: Int) = copy(lineHeightTenths = (lineHeightTenths + delta).coerceIn(14, 24))
    fun stepMargin(delta: Int) = copy(marginDp = (marginDp + delta * 4).coerceIn(16, 40))
    val lineHeightLabel: String get() = "%.1f".format(lineHeightTenths / 10f)
}

fun TypographySettings.bodyStyle(theme: ReaderTheme): TextStyle = ReaderBodyStyle.copy(
    fontFamily = font.family,
    fontSize = fontSizeSp.sp,
    lineHeight = (fontSizeSp * lineHeightTenths / 10f).sp,
    textAlign = align.textAlign,
    color = theme.ink,
)

fun TypographySettings.headingStyle(theme: ReaderTheme): TextStyle = ReaderHeadingStyle.copy(
    fontFamily = font.family,
    color = theme.ink,
)

/** 正文块相对标题左缩进 2 个字符。 */
fun TypographySettings.bodyInsetDp() = (fontSizeSp * 2).dp

/** 章节标题与正文之间的留白。 */
fun TypographySettings.titleGapDp() = (fontSizeSp * 2).dp

private const val PREFS = "reader_typography"

fun loadTypography(context: Context): TypographySettings {
    val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun <T> read(key: String, default: T, parse: (String) -> T?): T =
        p.getString(key, null)?.let(parse) ?: default
    return TypographySettings(
        font = read("font", ReaderFont.SERIF) { v -> ReaderFont.entries.firstOrNull { it.name == v } },
        fontSizeSp = read("fontSizeSp", 24) { it.toIntOrNull() },
        lineHeightTenths = read("lineHeightTenths", 20) { it.toIntOrNull() },
        marginDp = read("marginDp", 28) { it.toIntOrNull() },
        align = read("align", ReaderAlign.START) { v -> ReaderAlign.entries.firstOrNull { it.name == v } },
    )
}

fun saveTypography(context: Context, s: TypographySettings) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        .putString("font", s.font.name)
        .putString("fontSizeSp", s.fontSizeSp.toString())
        .putString("lineHeightTenths", s.lineHeightTenths.toString())
        .putString("marginDp", s.marginDp.toString())
        .putString("align", s.align.name)
        .apply()
}
