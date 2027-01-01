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
    val fontSizeSp: Int = 22,
    val lineHeightTenths: Int = 16,
    val marginDp: Int = 16,
    val align: ReaderAlign = ReaderAlign.JUSTIFY,
) {
    fun stepSize(delta: Int) = copy(fontSizeSp = (fontSizeSp + delta * 2).coerceIn(16, 32))
    fun stepLineHeight(delta: Int) = copy(lineHeightTenths = (lineHeightTenths + delta).coerceIn(14, 24))
    fun stepMargin(delta: Int) = copy(marginDp = (marginDp + delta * 4).coerceIn(12, 40))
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

/** 章节标题与正文之间的留白。 */
fun TypographySettings.titleGapDp() = (fontSizeSp * 2).dp

private const val PREFS = "reader_typography"
private const val DEFAULTS_VERSION = 3

fun loadTypography(context: Context): TypographySettings {
    val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun <T> read(key: String, default: T, parse: (String) -> T?): T =
        p.getString(key, null)?.let(parse) ?: default
    var s = TypographySettings(
        font = read("font", ReaderFont.SERIF) { v -> ReaderFont.entries.firstOrNull { it.name == v } },
        fontSizeSp = read("fontSizeSp", 22) { it.toIntOrNull() },
        lineHeightTenths = read("lineHeightTenths", 16) { it.toIntOrNull() },
        marginDp = read("marginDp", 16) { it.toIntOrNull() },
        align = read("align", ReaderAlign.START) { v -> ReaderAlign.entries.firstOrNull { it.name == v } },
    )
    // 旧版默认值（24sp / 2.0 / 28dp）收紧为番茄式默认（22sp / 1.6 / 16dp）：
    // 只替换仍停在旧默认值的项，用户手动改过的值保持不动。
    if (read("defaultsVersion", 1) { it.toIntOrNull() } < DEFAULTS_VERSION) {
        if (s.fontSizeSp == 24) s = s.copy(fontSizeSp = 22)
        if (s.lineHeightTenths == 20) s = s.copy(lineHeightTenths = 16)
        if (s.marginDp == 28) s = s.copy(marginDp = 16)
        // v3：旧默认「左对齐」下，中文按字宽断行，每行右缘会自然留 0.2–0.7 字宽的空隙，
        // 字宽/版心比例越大（低 dpi、窄屏）空隙越宽，视觉上就是「正文偏左、右边留白过大」；
        // 默认改为两端对齐（T19 已按行补字距，段尾行仍保持自然留白）。手选过左对齐的会在下次保存后固定。
        if (s.align == ReaderAlign.START) s = s.copy(align = ReaderAlign.JUSTIFY)
        saveTypography(context, s)
    }
    return s
}

fun saveTypography(context: Context, s: TypographySettings) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        .putString("font", s.font.name)
        .putString("fontSizeSp", s.fontSizeSp.toString())
        .putString("lineHeightTenths", s.lineHeightTenths.toString())
        .putString("marginDp", s.marginDp.toString())
        .putString("align", s.align.name)
        .putString("defaultsVersion", DEFAULTS_VERSION.toString())
        .apply()
}
