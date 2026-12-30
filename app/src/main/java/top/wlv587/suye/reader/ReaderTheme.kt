package top.wlv587.suye.reader

import android.content.Context
import androidx.compose.ui.graphics.Color

/** 阅读主题：护眼（默认，参照番茄阅读页实测配色）、日间（白底）、夜间（深色）。 */
enum class ReaderTheme(
    val label: String,
    val paper: Color,
    val ink: Color,
    val muted: Color,
    val panel: Color,
    val button: Color,
) {
    EYE("护眼", Color(0xFFE8E3CF), Color(0xFF17140D), Color(0xFF8C8774), Color(0xFFF6F1DE), Color(0xFFE7E0C8)),
    DAY("日间", Color(0xFFFFFFFF), Color(0xFF1A1A1A), Color(0xFF9A968C), Color(0xFFF6F6F3), Color(0xFFE9E9E4)),
    NIGHT("夜间", Color(0xFF141312), Color(0xFFB3AFA6), Color(0xFF6F6B64), Color(0xFF23221F), Color(0xFF32302B));

    companion object {
        private const val PREFS = "reader_theme"
        private const val KEY = "theme"

        fun load(context: Context): ReaderTheme {
            val name = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            return entries.firstOrNull { it.name == name } ?: EYE
        }

        fun save(context: Context, theme: ReaderTheme) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, theme.name).apply()
        }
    }
}
