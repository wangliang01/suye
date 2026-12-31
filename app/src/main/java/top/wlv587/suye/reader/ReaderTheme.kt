package top.wlv587.suye.reader

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * 阅读主题：护眼（默认，参照番茄阅读页实测配色）、日间、豆绿、青蓝、夜间。
 * 既有枚举名 EYE / DAY / NIGHT 保持不变，确保升级后既有 reader_theme 偏好兼容。
 */
enum class ReaderTheme(
    val label: String,
    val paper: Color,
    val ink: Color,
    val muted: Color,
    val panel: Color,
    val button: Color,
    val pill: Color,
    val activePill: Color,
    val divider: Color,
    val accent: Color,
    val isDark: Boolean = false,
) {
    EYE(
        label = "护眼",
        paper = Color(0xFFE8E3CF),
        ink = Color(0xFF17140D),
        muted = Color(0xFF8C8774),
        panel = Color(0xFFF6F1DE),
        button = Color(0xFFE7E0C8),
        pill = Color(0xFFDBD6C2),
        activePill = Color(0xFFFAF2DF),
        divider = Color(0xFFD3CEBA),
        accent = Color(0xFFB57C22),
    ),
    DAY(
        label = "日间",
        paper = Color(0xFFFFFFFF),
        ink = Color(0xFF1A1A1A),
        muted = Color(0xFF9A968C),
        panel = Color(0xFFF6F6F3),
        button = Color(0xFFE9E9E4),
        pill = Color(0xFFF1F1EE),
        activePill = Color(0xFFFFFFFF),
        divider = Color(0xFFEAEAE5),
        accent = Color(0xFFB57C22),
    ),
    GREEN(
        label = "豆绿",
        paper = Color(0xFFE4F0D8),
        ink = Color(0xFF1A2418),
        muted = Color(0xFF778772),
        panel = Color(0xFFEDF6E4),
        button = Color(0xFFD5E4C8),
        pill = Color(0xFFD6E4CA),
        activePill = Color(0xFFF4FAEE),
        divider = Color(0xFFCEDEC0),
        accent = Color(0xFF3E7A4A),
    ),
    SKY(
        label = "青蓝",
        paper = Color(0xFFD7E5F2),
        ink = Color(0xFF16202A),
        muted = Color(0xFF718293),
        panel = Color(0xFFE5EFF8),
        button = Color(0xFFC6D8E8),
        pill = Color(0xFFC8D8E7),
        activePill = Color(0xFFEEF5FB),
        divider = Color(0xFFC0D1E1),
        accent = Color(0xFF326796),
    ),
    NIGHT(
        label = "夜间",
        paper = Color(0xFF141312),
        ink = Color(0xFFB3AFA6),
        muted = Color(0xFF6F6B64),
        panel = Color(0xFF23221F),
        button = Color(0xFF32302B),
        pill = Color(0xFF24221F),
        activePill = Color(0xFF36332E),
        divider = Color(0xFF252320),
        accent = Color(0xFFD9A44B),
        isDark = true,
    );

    /**
     * 解析实际渲染纸底与衍生语义色：
     * 浅色主题下允许自定义背景纸色（与主题色共用同色系墨色与混合胶囊色）；夜间始终保持深色底。
     */
    fun effectivePaper(customPaperArgb: Int?): Color =
        if (!isDark && customPaperArgb != null) Color(customPaperArgb) else paper

    fun effectivePill(customPaperArgb: Int?): Color {
        if (isDark || customPaperArgb == null) return pill
        return lerp(Color(customPaperArgb), ink, 0.065f)
    }

    fun effectiveActivePill(customPaperArgb: Int?): Color {
        if (isDark || customPaperArgb == null) return activePill
        return lerp(Color(customPaperArgb), Color.White, 0.55f)
    }

    fun effectiveDivider(customPaperArgb: Int?): Color {
        if (isDark || customPaperArgb == null) return divider
        return lerp(Color(customPaperArgb), ink, 0.09f)
    }

    companion object {
        private const val PREFS = "reader_theme"
        private const val KEY = "theme"
        private const val KEY_CUSTOM_PAPER = "custom_paper_argb"
        private const val KEY_BAMBOO_TEXTURE = "bamboo_texture"
        private const val KEY_BRIGHTNESS = "screen_brightness"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"

        /** 设置面板「颜色」圆点展示顺序（对齐番茄：白 / 护眼 / 豆绿 / 青蓝 / 夜间）。 */
        val swatchOrder: List<ReaderTheme> = listOf(DAY, EYE, GREEN, SKY, NIGHT)

        fun load(context: Context): ReaderTheme {
            val name = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            return entries.firstOrNull { it.name == name } ?: EYE
        }

        fun save(context: Context, theme: ReaderTheme) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, theme.name).apply()
        }

        fun loadCustomPaper(context: Context): Int? {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return if (prefs.contains(KEY_CUSTOM_PAPER)) prefs.getInt(KEY_CUSTOM_PAPER, 0) else null
        }

        fun saveCustomPaper(context: Context, argb: Int?) {
            val editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            if (argb == null) editor.remove(KEY_CUSTOM_PAPER) else editor.putInt(KEY_CUSTOM_PAPER, argb)
            editor.apply()
        }

        fun loadBambooTexture(context: Context): Boolean =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_BAMBOO_TEXTURE, false)

        fun saveBambooTexture(context: Context, enabled: Boolean) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_BAMBOO_TEXTURE, enabled).apply()
        }

        fun loadBrightness(context: Context): Float =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getFloat(KEY_BRIGHTNESS, -1f)

        fun saveBrightness(context: Context, value: Float) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putFloat(KEY_BRIGHTNESS, value).apply()
        }

        fun loadKeepScreenOn(context: Context): Boolean =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_KEEP_SCREEN_ON, false)

        fun saveKeepScreenOn(context: Context, enabled: Boolean) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_KEEP_SCREEN_ON, enabled).apply()
        }
    }
}
