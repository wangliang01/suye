package top.wlv587.suye

import android.app.Activity
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import top.wlv587.suye.library.BookMeta
import top.wlv587.suye.library.LibraryStore
import top.wlv587.suye.reader.Bookmark
import top.wlv587.suye.reader.PageItem
import top.wlv587.suye.reader.ReadingProgress
import top.wlv587.suye.reader.ReaderChapter
import top.wlv587.suye.reader.ReaderMutedStyle
import top.wlv587.suye.reader.ReaderPage
import top.wlv587.suye.reader.ReaderParagraphIndent
import top.wlv587.suye.reader.ReaderAlign
import top.wlv587.suye.reader.ReaderFont
import top.wlv587.suye.reader.ReaderTheme
import top.wlv587.suye.reader.TypographySettings
import top.wlv587.suye.reader.bodyStyle
import top.wlv587.suye.reader.headingStyle
import top.wlv587.suye.reader.loadBookmarks
import top.wlv587.suye.reader.loadProgress
import top.wlv587.suye.reader.loadTypography
import top.wlv587.suye.reader.paginateChapters
import top.wlv587.suye.reader.resolvePageIndex
import top.wlv587.suye.reader.saveBookmarks
import top.wlv587.suye.reader.saveProgress
import top.wlv587.suye.reader.saveTypography
import top.wlv587.suye.reader.titleGapDp
import top.wlv587.suye.reader.toReaderChapter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = LibraryStore(applicationContext)
        setContent {
            MaterialTheme {
                SuyeApp(store)
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SuyeApp(store: LibraryStore) {
    var books by remember { mutableStateOf(store.listBooks()) }
    var openBookId by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { store.importBook(uri) }
                .onSuccess { book ->
                    books = store.listBooks()
                    Toast.makeText(context, "已导入：${book.title}", Toast.LENGTH_SHORT).show()
                }
                .onFailure { e ->
                    Toast.makeText(context, "导入失败：${e.message}", Toast.LENGTH_LONG).show()
                }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .semantics { testTagsAsResourceId = true }
    ) {
        val id = openBookId
        val book = books.firstOrNull { it.id == id }
        if (book == null) {
            BookshelfScreen(
                books = books,
                onImportClick = { picker.launch(arrayOf("*/*")) },
                onBookClick = {
                    Log.i("SuyeBench", "click ${it.id.take(8)}")
                    openBookId = it.id
                }
            )
        } else {
            ReaderScreen(
                book = book,
                store = store,
                // 返回时重读书库：打开过程中可能回填了旧书的章节总数（书架显示「N章/总章数章」）。
                onBack = {
                    openBookId = null
                    books = store.listBooks()
                },
            )
        }
    }
}

// 书架配色：与阅读页护眼主题同一套纸墨色；封面用六种低饱和纸色区分书目，朱砂小印是品牌标记。
private val ShelfPaper = Color(0xFFF4F0E3)
private val ShelfInk = Color(0xFF17140D)
private val ShelfMuted = Color(0xFF8C8774)
private val ShelfSeal = Color(0xFFA6402A)
private val CoverTones = listOf(
    Color(0xFFEFE6CE), // 宣纸
    Color(0xFFDCE3D8), // 青瓷
    Color(0xFFDFE6EC), // 月白
    Color(0xFFE9DDE0), // 藕荷
    Color(0xFFE4D5C0), // 栗壳
    Color(0xFFDEE1C8), // 豆绿
)

@Composable
fun BookshelfScreen(
    books: List<BookMeta>,
    onImportClick: () -> Unit,
    onBookClick: (BookMeta) -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ShelfPaper)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.logo_suye),
                contentDescription = null,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("shelf_logo"),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "素页",
                color = ShelfInk,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
            )
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .testTag("import_fab")
                    .clip(RoundedCornerShape(18.dp))
                    .background(ShelfInk)
                    .clickable(onClick = onImportClick)
                    .padding(horizontal = 18.dp, vertical = 9.dp)
            ) {
                Text("导入", color = ShelfPaper, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
        Text(
            text = if (books.isEmpty()) "书架" else "书架 · ${books.size} 本",
            color = ShelfMuted,
            fontSize = 13.sp,
            modifier = Modifier.padding(start = 20.dp, top = 6.dp)
        )
        if (books.isEmpty()) {
            EmptyShelf(Modifier.fillMaxSize())
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("book_list"),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                items(books, key = { it.id }) { book ->
                    val progress = remember(book.id) { loadProgress(context, book.id) }
                    BookTile(book = book, progress = progress, onClick = { onBookClick(book) })
                }
            }
        }
    }
}

@Composable
private fun EmptyShelf(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(bottom = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Canvas(modifier = Modifier.size(width = 96.dp, height = 72.dp)) {
            val stroke = 1.5.dp.toPx()
            val gap = 6.dp.toPx()
            val pageW = (size.width - gap) / 2
            val color = ShelfMuted.copy(alpha = 0.7f)
            val radius = CornerRadius(4.dp.toPx())
            drawRoundRect(color, Offset.Zero, Size(pageW, size.height), radius, style = Stroke(stroke))
            drawRoundRect(color, Offset(pageW + gap, 0f), Size(pageW, size.height), radius, style = Stroke(stroke))
            drawLine(color, Offset(pageW + gap / 2, 10.dp.toPx()), Offset(pageW + gap / 2, size.height - 10.dp.toPx()), stroke)
        }
        Spacer(Modifier.height(20.dp))
        Text("书架空空如也", color = ShelfInk, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
        Spacer(Modifier.height(6.dp))
        Text("导入一本 TXT 或 EPUB 开始阅读", color = ShelfMuted, fontSize = 13.sp)
    }
}

@Composable
private fun BookTile(book: BookMeta, progress: ReadingProgress?, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .testTag("book_item_${book.id}")
            .clickable(onClick = onClick)
    ) {
        BookCover(book)
        Spacer(Modifier.height(8.dp))
        Text(
            text = book.title,
            color = ShelfInk,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        // 底部轻量进度入口：整张卡片可点，点进度文案即继续阅读。
        Text(
            text = shelfProgressLabel(book, progress),
            color = ShelfMuted,
            fontSize = 11.sp,
            maxLines = 1,
        )
    }
}

/**
 * 书架进度：`{当前章}章/{总章数}章`，未读为 `0章/{总章数}章`。
 * 旧版本导入的书没有章节总数（0）时安全降级为「读到第 N 章 / 未读」。
 */
private fun shelfProgressLabel(book: BookMeta, progress: ReadingProgress?): String {
    val total = book.chapterCount
    if (total > 0) {
        val current = ((progress?.chapterIndex ?: -1) + 1).coerceIn(0, total)
        return "${current}章/${total}章"
    }
    return progress?.let { "读到第 ${it.chapterIndex + 1} 章" } ?: "未读"
}

/**
 * 排版封面：一张有实体感的「纸书」——对角线渐变纸底（按书名稳定散色，暗部收口让它从书架背景里浮出来）、
 * 确定性纸纹噪点、角部淡竹影、双线墨框、左缘书脊暗影与折痕高光，宋体书名居中，右下角朱砂「素」印。
 * compact 用于目录头区缩略图（不画噪点/竹影，只留纸底与细框）。
 */
@Composable
private fun BookCover(book: BookMeta, modifier: Modifier = Modifier, compact: Boolean = false) {
    val tone = remember(book.title) { CoverTones[(book.title.hashCode() and 0x7fffffff) % CoverTones.size] }
    val corner = if (compact) 3.dp else 4.dp
    BoxWithConstraints(
        modifier = modifier
            .then(if (compact) Modifier else Modifier.fillMaxWidth())
            .aspectRatio(0.72f)
            .then(if (compact) Modifier else Modifier.shadow(2.dp, RoundedCornerShape(corner)))
            .clip(RoundedCornerShape(corner))
            .background(tone)
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCoverTexture(tone = tone, seed = book.title.hashCode(), compact = compact)
        }
        val titleSize = remember(book.title, maxWidth, compact) {
            if (compact) 8.5f else coverTitleSize(book.title, maxWidth.value - 28f)
        }
        Text(
            text = book.title,
            color = ShelfInk,
            fontSize = titleSize.sp,
            lineHeight = (titleSize * 1.35f).sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Serif,
            textAlign = TextAlign.Center,
            maxLines = if (compact) 2 else 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = if (compact) 5.dp else 14.dp),
        )
        if (!compact) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .size(18.dp)
                    .background(ShelfSeal, RoundedCornerShape(2.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text("素", color = ShelfPaper, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
            }
        }
    }
}

/** 封面底纹：纸底明暗 + 纸纹噪点 + 角部竹影 + 双线墨框 + 书脊暗影，全部画进一张 Canvas。 */
private fun DrawScope.drawCoverTexture(tone: Color, seed: Int, compact: Boolean) {
    val w = size.width
    val h = size.height
    // 1. 纸底：对角线渐变，亮部在书名区，暗部沉进书自身色相的墨色——从书架背景里浮出来但不发脏。
    val inkDark = Color(0xFF3A322A)
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(tone, lerp(tone, inkDark, 0.40f), lerp(tone, inkDark, 0.62f)),
            start = Offset(0f, 0f),
            end = Offset(w * 0.95f, h),
        )
    )
    if (compact) {
        // 缩略图只要纸底 + 一道细框，噪点/竹影/书脊在小尺寸下是脏点。
        drawRect(
            color = ShelfInk.copy(alpha = 0.2f),
            topLeft = Offset(w * 0.055f, w * 0.055f),
            size = Size(w - w * 0.11f, h - w * 0.11f),
            style = Stroke(width = 0.4.dp.toPx()),
        )
        return
    }
    // 2. 纸纹噪点：确定性随机（同书每帧一致），细微但不抖。
    drawPaperGrain(seed = seed, alpha = 0.05f)
    // 3. 角部淡竹影：右上、左下各一丛，收在纸角不碰书名。
    val bamboo = Color(0xFF3E3A35)
    drawBambooCluster(Offset(w * 0.90f, h * 0.08f), baseAngleDeg = 135f, scale = w / 300f, color = bamboo.copy(alpha = 0.13f))
    drawBambooCluster(Offset(w * 0.10f, h * 0.92f), baseAngleDeg = -45f, scale = w / 360f, color = bamboo.copy(alpha = 0.10f))
    // 4. 双线墨框：外粗内细，像册页裱边。
    val frame = Color(0xFF3A322A)
    drawRect(
        color = frame.copy(alpha = 0.45f),
        topLeft = Offset(w * 0.055f, w * 0.055f),
        size = Size(w - w * 0.11f, h - w * 0.11f),
        style = Stroke(width = 1.2.dp.toPx()),
    )
    drawRect(
        color = frame.copy(alpha = 0.30f),
        topLeft = Offset(w * 0.072f, w * 0.072f),
        size = Size(w - w * 0.144f, h - w * 0.144f),
        style = Stroke(width = 0.7.dp.toPx()),
    )
    // 5. 左缘书脊暗影 + 折痕高光：撑出实体封面的厚度。
    val spineWidth = w * 0.075f
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Black.copy(alpha = 0.22f), Color.Black.copy(alpha = 0.07f), Color.Transparent),
            startX = 0f,
            endX = spineWidth,
        ),
        size = Size(spineWidth, h),
    )
    drawLine(
        color = Color.White.copy(alpha = 0.20f),
        start = Offset(spineWidth * 0.78f, 0f),
        end = Offset(spineWidth * 0.78f, h),
        strokeWidth = 0.8.dp.toPx(),
    )
}

/** 纸纹噪点：确定性随机小点，数量与点径随封面尺寸缩放（参考实现按 360dp 宽设计，小封面等比缩小，避免成霉斑）。 */
private fun DrawScope.drawPaperGrain(seed: Int, alpha: Float) {
    val scale = size.width / 360.dp.toPx()
    val rng = Random(seed)
    val color = Color(0xFF4A3F35).copy(alpha = alpha)
    repeat((260 * scale).toInt().coerceIn(40, 260)) {
        drawCircle(
            color = color,
            radius = ((0.6f + rng.nextFloat() * 1.4f) * scale * 0.6f).dp.toPx(),
            center = Offset(rng.nextFloat() * size.width, rng.nextFloat() * size.height),
        )
    }
}

/** 一丛竹影：一截竹枝 + 四片柳叶（叶沿枝身分布、向外展开），收在纸角。 */
private fun DrawScope.drawBambooCluster(anchor: Offset, baseAngleDeg: Float, scale: Float, color: Color) {
    val stemEnd = Offset(
        anchor.x + cos(baseAngleDeg * PI / 180.0).toFloat() * 90f * scale,
        anchor.y + sin(baseAngleDeg * PI / 180.0).toFloat() * 90f * scale,
    )
    drawLine(color = color, start = anchor, end = stemEnd, strokeWidth = (2.2f * scale).coerceAtLeast(1f), cap = StrokeCap.Round)
    listOf(-28f, -10f, 12f, 30f).forEachIndexed { idx, delta ->
        val t = 0.35f + idx * 0.18f
        val pivot = Offset(anchor.x + (stemEnd.x - anchor.x) * t, anchor.y + (stemEnd.y - anchor.y) * t)
        rotate(degrees = baseAngleDeg + delta, pivot = pivot) {
            val len = (46f - idx * 5f) * scale
            val halfW = 7.5f * scale
            val leaf = Path().apply {
                moveTo(pivot.x, pivot.y)
                quadraticTo(pivot.x + len * 0.45f, pivot.y - halfW, pivot.x + len, pivot.y)
                quadraticTo(pivot.x + len * 0.45f, pivot.y + halfW, pivot.x, pivot.y)
                close()
            }
            drawPath(leaf, color)
        }
    }
}

/**
 * 封面书名最大字号：书名里最长的一个词（不含空格）要放得进内框宽度，放不下就按比例缩小（下限 11sp），
 * 避免像「large-10mb」这样的英文书名被从单词中间断开。中文按 1 字宽、西文按 0.62 字宽估算。
 */
private fun coverTitleSize(title: String, availableDp: Float): Float {
    val longest = title.trim().split(Regex("\\s+")).maxOfOrNull { word ->
        word.sumOf { c -> if (c.code > 0x2E80) 1.0 else 0.62 }
    } ?: 1.0
    return minOf(16f, availableDp / longest.toFloat()).coerceAtLeast(11f)
}

/** 阅读页顶栏显示用书名：去掉【…】这类宣传副标题，只留主书名；仍超长时由单行省略截断。 */
private fun displayTitle(title: String): String =
    title.substringBefore("【").trim().ifEmpty { title }

private enum class ReaderPanel { NONE, TOOLBAR, SETTINGS, TOC }
private enum class SettingsSubPage { MAIN, SPACING, CUSTOM_BG, MORE }
private enum class MainBarTab { NONE, TOC, SETTINGS }

@Composable
fun ReaderScreen(book: BookMeta, store: LibraryStore, onBack: () -> Unit) {
    val context = LocalContext.current
    val measurer = rememberTextMeasurer()
    val format = remember(book.id) { store.bookFormat(book.id) }
    // 基准打点（SuyeBench）：打开书 → 首屏可见 → 全书分页完成的耗时，供 verification/evidence/benchmarks 采集。
    val benchStart = remember(book.id) { System.nanoTime() }
    var pageIndex by remember(book.id) { mutableIntStateOf(-1) }
    val savedProgress = remember(book.id) { loadProgress(context, book.id) }
    // 当前阅读位置的锚点：重新分页（改字号/行距/边距等）后按它定位，不依赖旧页号。
    var anchor by remember(book.id) { mutableStateOf(savedProgress) }
    var bookmarks by remember(book.id) { mutableStateOf(loadBookmarks(context, book.id)) }
    var settings by remember { mutableStateOf(loadTypography(context)) }
    var theme by remember { mutableStateOf(ReaderTheme.load(context)) }
    var customPaperArgb by remember { mutableStateOf(ReaderTheme.loadCustomPaper(context)) }
    var bambooTexture by remember { mutableStateOf(ReaderTheme.loadBambooTexture(context)) }
    var brightness by remember { mutableFloatStateOf(ReaderTheme.loadBrightness(context)) }
    var keepScreenOn by remember { mutableStateOf(ReaderTheme.loadKeepScreenOn(context)) }
    // 记住切到夜间前的明亮主题，点「夜间/护眼」一键切回原来的明亮底色。
    var lastLightTheme by remember { mutableStateOf(if (theme.isDark) ReaderTheme.EYE else theme) }
    var panel by remember { mutableStateOf(ReaderPanel.NONE) }
    var tocTab by remember { mutableIntStateOf(0) }
    var tocRequestSearchFocus by remember { mutableStateOf(false) }
    var settingsSubPage by remember { mutableStateOf(SettingsSubPage.MAIN) }
    val paperColor = theme.effectivePaper(customPaperArgb)
    val pillColor = theme.effectivePill(customPaperArgb)
    val activePillColor = theme.effectiveActivePill(customPaperArgb)
    val dividerColor = theme.effectiveDivider(customPaperArgb)
    // 翻页（T14，番茄「覆盖」）：一次手势只翻一页，手指不松可以一直拖到这一页的尽头。
    // offset = 这一页的过渡进度，单位「页」：0 停在 index；负 = 向左滑（当前页滑出、下一页原地露出），正 = 向右滑（上一页从左侧盖入）。
    // 拖动 1:1 跟手；松手按位置/速度落定或弹回；点击/动画中再拖再点会从当前帧接管并改目标，快速连点不丢响应。
    // 动画到站才提交 pageIndex（进度此时落盘）。
    val scope = rememberCoroutineScope()
    var offset by remember { mutableFloatStateOf(0f) }
    var turnTarget by remember { mutableIntStateOf(-1) } // 正在动画到的页；-1 表示空闲
    var animJob by remember { mutableStateOf<Job?>(null) }
    val imageCache = remember(book.id) { mutableStateMapOf<String, ImageBitmap>() }
    val chapters: List<ReaderChapter> = remember(book.id, format, settings.fontSizeSp) {
        val result = when (format) {
            "epub" -> runCatching { store.readEpubBook(book.id) }.getOrNull()
                ?.chapters
                ?.map { it.toReaderChapter(rubyFontSizeSp = settings.fontSizeSp * 0.55f) }
                ?: emptyList()
            else -> runCatching { store.readChapters(book.id) }.getOrNull()
                ?.map { it.toReaderChapter() }
                ?: emptyList()
        }
        Log.i("SuyeBench", "parse ${book.id.take(8)} ${(System.nanoTime() - benchStart) / 1_000_000}ms chapters=${result.size}")
        result
    }
    // 旧版本导入的书没有章节总数：解析完成后补写 meta.json，返回书架后即可显示「N章/总章数章」。
    LaunchedEffect(book.id, chapters.size) {
        if (chapters.isNotEmpty() && chapters.size != book.chapterCount) {
            store.updateChapterCount(book.id, chapters.size)
        }
    }
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            window?.let { w ->
                w.attributes = w.attributes.apply {
                    screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
                w.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }
    LaunchedEffect(brightness) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        window.attributes = window.attributes.apply {
            screenBrightness = if (brightness < 0f) WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE else brightness.coerceIn(0.03f, 1f)
        }
    }
    LaunchedEffect(keepScreenOn) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        if (keepScreenOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
    // 沉浸态隐藏系统栏；呼出工具栏或子面板时平滑恢复状态栏，并按主题同步浅色/深色状态栏图标。
    LaunchedEffect(panel, theme) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !theme.isDark
        if (panel == ReaderPanel.NONE) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            settingsSubPage = SettingsSubPage.MAIN
            tocRequestSearchFocus = false
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
    }
    BackHandler(enabled = panel != ReaderPanel.NONE) {
        if (panel == ReaderPanel.SETTINGS && settingsSubPage != SettingsSubPage.MAIN) {
            settingsSubPage = SettingsSubPage.MAIN
        } else {
            panel = ReaderPanel.NONE
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(paperColor)
            .testTag("reader_root")
    ) {
        val topHeaderHeight = 80.dp
        val density = LocalDensity.current
        val bodyStyle = settings.bodyStyle(theme)
        val headingStyle = settings.headingStyle(theme)
        val titleGap = settings.titleGapDp()
        val contentTop = 24.dp
        val contentBottom = 44.dp
        // 左右对称：页边距 = 设置边距（默认 16dp）+ 2dp，给两端对齐/字形的侧边留一点余量，
        // 保证最左和最右的字离屏幕边缘一样远（原来左 16dp、右只剩字内边距，肉眼看着右边空）。
        val sideInset = (settings.marginDp + 2).dp
        val widthPx = constraints.maxWidth - with(density) { (sideInset * 2).roundToPx() }
        val heightPx = constraints.maxHeight - with(density) { (topHeaderHeight + contentTop + contentBottom).roundToPx() }
        // 段间距 1em（一个字高）：番茄正文实测段间空白约为字号的 1.7 倍，而本应用行高 1.6 比番茄紧，
        // 需要 1em 额外间距才能达到接近的段落分隔观感。分页与渲染用同一个值。
            val paragraphGapDp = settings.fontSizeSp.dp
            val paragraphGapPx = with(density) { paragraphGapDp.roundToPx() }
            val dimCache = remember(book.id) { HashMap<String, Pair<Int, Int>>() }
            val imageSize: (String) -> Pair<Int, Int>? = { src ->
                dimCache[src] ?: store.epubImageSize(book.id, src)?.also { dimCache[src] = it }
            }
            // 分批分页：打开时同步分「锚点所在章」（首屏就是上次读到的页，不再先闪第 1 页），其余章节每批 16 章、批间 yield。
            // 10MB / 372 章的书：首屏在锚点章分完时可见，约 1.3 万页后台补齐（页表只追加，已显示的页号不变）。
            fun paginateBatch(from: Int, to: Int): List<ReaderPage> = paginateChapters(
                chapters = chapters.subList(from, to),
                measurer = measurer,
                widthPx = widthPx,
                heightPx = heightPx,
                bodyStyle = bodyStyle,
                headingStyle = headingStyle,
                titleGapPx = with(density) { titleGap.roundToPx() },
                bodyFontSizeSp = settings.fontSizeSp,
                imageSize = imageSize,
                chapterOffset = from,
                paragraphGapPx = paragraphGapPx,
                density = density,
            )
            val startChapter = anchor?.chapterIndex?.coerceIn(0, (chapters.size - 1).coerceAtLeast(0)) ?: 0
            val firstPages = remember(chapters, widthPx, heightPx, settings) {
                if (chapters.isEmpty()) emptyList() else paginateBatch(startChapter, startChapter + 1)
            }
            var pages by remember(chapters, widthPx, heightPx, settings) { mutableStateOf(firstPages) }
            var pagesComplete by remember(chapters, widthPx, heightPx, settings) {
                mutableStateOf(chapters.size <= 1)
            }
            LaunchedEffect(chapters, widthPx, heightPx, settings) {
                pageIndex = -1 // 重新分页后按 anchor（当前阅读位置）定位
                if (chapters.size > 1) {
                    // 锚点章两侧交替补齐（先后面再前面），读完当前位置后相邻章节最先可用。
                    var acc = firstPages.toMutableList()
                    var lo = startChapter
                    var hi = startChapter
                    var complete = false
                    while (!complete) {
                        val nextHi = minOf(hi + 16, chapters.size)
                        if (nextHi > hi) {
                            acc += paginateBatch(hi + 1, nextHi)
                            hi = nextHi - 1
                        }
                        val nextLo = maxOf(lo - 16, 0)
                        if (nextLo < lo) {
                            val front = paginateBatch(nextLo, lo)
                            acc = (front + acc).toMutableList()
                            lo = nextLo
                            // 向前补页会整体后移页号：把已翻到的绝对页号右移，否则当前页会突然变成前面章节的内容。
                            // 动画直接放弃（取消并停在当前页），避免半路指向旧页号。
                            if (front.isNotEmpty()) {
                                if (pageIndex >= 0) pageIndex += front.size
                                animJob?.cancel()
                                turnTarget = -1
                                offset = 0f
                            }
                        }
                        pages = acc.toList()
                        complete = hi >= chapters.size - 1 && lo <= 0
                        if (complete) pagesComplete = true
                        yield()
                    }
                }
                Log.i("SuyeBench", "paged ${book.id.take(8)} ${(System.nanoTime() - benchStart) / 1_000_000}ms pages=${pages.size}")
            }
            LaunchedEffect(pages.isNotEmpty()) {
                if (pages.isNotEmpty()) {
                    Log.i("SuyeBench", "first-page ${book.id.take(8)} ${(System.nanoTime() - benchStart) / 1_000_000}ms")
                }
            }
            val index = if (pages.isEmpty()) 0 else {
                val raw = if (pageIndex < 0) resolvePageIndex(pages, anchor) else pageIndex
                raw.coerceIn(0, pages.lastIndex)
            }
            LaunchedEffect(pages, index) {
                // 分页未完成时只用锚点定位、不写回进度，避免部分页表把已保存进度覆盖成第 1 页
                if (pages.isNotEmpty() && (pagesComplete || pageIndex >= 0)) {
                    val page = pages[index]
                    saveProgress(context, book.id, ReadingProgress(page.chapterIndex, page.startOffset))
                }
            }
            val turnWidthPx = constraints.maxWidth
            // 松手判定：位移 ≥ 屏宽 12% 或轻甩速度 ≥ 600dp/s 即翻页。
            val dragThresholdPx = turnWidthPx * 0.12f
            val flingVelocityPx = with(density) { 600.dp.toPx() }
            val turnDurationMs = 230
            // 手势 lambda 的 key 不含 index（否则每次 commit 翻页都会重启 pointerInput，快速连滑落在
            // 重启窗口里的新手势会被吞掉，3 连滑只翻 1 页）；手势内读最新页号用 curIndex()。
            val latestIndex = rememberUpdatedState(index)
            fun curIndex(): Int =
                if (pageIndex >= 0) pageIndex.coerceIn(0, pages.lastIndex) else latestIndex.value

            // 覆盖式翻页（T14）：一次手势只翻一页，手不松可以一直拖到这一页的尽头。
            // offset 是这一页的过渡进度（单位「页」，一次手势只在 [-1, 1] 内）：
            // 向左滑为负：当前页向左滑出去，下一页原地不动露出来；
            // 向右滑为正：上一页从左侧滑进来，盖在当前页上。
            fun commitTurn(target: Int) {
                pageIndex = target
                anchor = ReadingProgress(pages[target].chapterIndex, pages[target].startOffset)
                offset = 0f
            }
            // 翻到 targetPage：一页一腿的 tween（230ms），到站才提交页码（连点/被打断后接着翻就是一腿接一腿）。
            // 目标就是当前页时只把 offset 弹回 0。
            fun settleTo(targetPage: Int) {
                val clamped = targetPage.coerceIn(0, pages.lastIndex)
                val start = curIndex()
                turnTarget = if (clamped == start) -1 else clamped
                animJob?.cancel()
                if (clamped == start) {
                    val from = offset
                    if (from == 0f) return
                    animJob = scope.launch {
                        val ms = (turnDurationMs * abs(from)).toInt().coerceAtLeast(80)
                        animate(from, 0f, animationSpec = tween(durationMillis = ms, easing = FastOutSlowInEasing)) { value, _ -> offset = value }
                        offset = 0f
                    }
                    return
                }
                animJob = scope.launch {
                    var cur = start
                    while (cur != clamped) {
                        val dir = if (clamped > cur) -1f else 1f
                        // 拖动半途松手 / 动画被打断后接着翻：同方向就从当前 offset 续滑，否则从 0 起步。
                        val from = if (offset * dir > 0f) offset.coerceIn(-1f, 1f) else 0f
                        if (offset != from) offset = from
                        val ms = (turnDurationMs * abs(dir - from)).toInt().coerceAtLeast(80)
                        animate(from, dir, animationSpec = tween(durationMillis = ms, easing = FastOutSlowInEasing)) { value, _ -> offset = value }
                        cur += if (dir < 0f) 1 else -1
                        commitTurn(cur)
                    }
                    offset = 0f
                    turnTarget = -1
                }
            }
            val turnTo: (Int) -> Unit = { target ->
                if (pages.isNotEmpty()) settleTo(target)
            }
            // 拖动：1:1 跟手，只在 [-1, 1] 这一页内（到 ±1 就到底，再拖不动）；
            // 首页往右 / 末页往左没有纸可露，给 0.3 橡皮筋阻尼（最多 0.35 页）。
            fun dragBy(deltaPx: Float) {
                animJob?.cancel()
                val raw = offset + deltaPx / turnWidthPx
                val cur = curIndex()
                offset = when {
                    cur == 0 && raw > 0f -> (raw * 0.3f).coerceAtMost(0.35f)
                    cur == pages.lastIndex && raw < 0f -> (raw * 0.3f).coerceAtLeast(-0.35f)
                    else -> raw.coerceIn(-1f, 1f)
                }
            }
            // 粗略速度追踪：最近一次拖动增量的 px/s，用于轻甩翻页。
            var lastDragNanos = 0L
            var dragVelocity = 0f
            fun trackDrag(deltaPx: Float) {
                val now = System.nanoTime()
                val dt = (now - lastDragNanos) / 1e9f
                if (dt > 0f && dt < 0.1f) dragVelocity = deltaPx / dt
                lastDragNanos = now
            }
            fun releaseTurn(velocityPx: Float) {
                // delta 是要翻的页数：-1 下一页、+1 上一页、0 弹回本页；速度够快直接翻，否则看位移是否过 12% 屏宽。
                val delta = when {
                    velocityPx <= -flingVelocityPx -> -1
                    velocityPx >= flingVelocityPx -> 1
                    offset <= -dragThresholdPx / turnWidthPx -> -1
                    offset >= dragThresholdPx / turnWidthPx -> 1
                    else -> 0
                }
                settleTo(curIndex() - delta)
            }

            val currentChapter = if (pages.isEmpty()) -1 else pages[index].chapterIndex
            val isCurrentBookmarked = pages.isNotEmpty() && bookmarks.any {
                resolvePageIndex(pages, ReadingProgress(it.chapterIndex, it.offset)) == index
            }
            fun toggleCurrentBookmark() {
                val page = pages.getOrNull(index) ?: return
                val existing = bookmarks.indexOfFirst {
                    resolvePageIndex(pages, ReadingProgress(it.chapterIndex, it.offset)) == index
                }
                val updated = if (existing >= 0) {
                    bookmarks.filterIndexed { i, _ -> i != existing }
                } else {
                    (bookmarks + Bookmark(page.chapterIndex, page.startOffset))
                        .sortedWith(compareBy({ it.chapterIndex }, { it.offset }))
                }
                bookmarks = updated
                saveBookmarks(context, book.id, updated)
            }
            fun jumpToPage(targetPage: Int) {
                if (pages.isEmpty()) return
                val target = targetPage.coerceIn(0, pages.lastIndex)
                animJob?.cancel()
                turnTarget = -1
                offset = 0f
                pageIndex = target
                anchor = ReadingProgress(pages[target].chapterIndex, pages[target].startOffset)
            }
            fun jumpToChapter(chapterIdx: Int) {
                if (chapters.isEmpty()) return
                val clamped = chapterIdx.coerceIn(0, chapters.lastIndex)
                val target = pages.indexOfFirst { it.chapterIndex == clamped }
                if (target >= 0) {
                    jumpToPage(target)
                } else {
                    // 分页还没补到这一章：记下锚点，补到后自动定位过去
                    animJob?.cancel()
                    turnTarget = -1
                    offset = 0f
                    pageIndex = -1
                    anchor = ReadingProgress(clamped, 0)
                }
            }

            val clockText = rememberClockText()
            val batteryLevel = rememberBatteryLevel()
            val contentTopOffset = topHeaderHeight + contentTop

            if (pages.isNotEmpty()) {
                // 覆盖式翻页（T14）+ 整页跟手（T17）：图层从下到上 = 下一页 → 当前页 → 上一页，每次只动一张纸。
                // 每一页都是完整纸页（页眉 + 正文 + 页脚），跨章时邻页各自带自己的章名、页码、时间与电量滑进滑出。
                // 位移与投影 alpha 只在 graphicsLayer 里读 offset（拖动帧不重组）。
                val shadowW = with(density) { 16.dp.toPx() }
                // 夜间纸底很暗，黑色投影要更重才看得见层次；浅色主题保持 16% 纸缘投影。
                val pageShadow = Color.Black.copy(alpha = if (theme.isDark) 0.45f else 0.16f)
                if (index < pages.lastIndex) {
                    val nextPage = pages[index + 1]
                    key(index + 1) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { translationX = if (offset < 0f) 0f else turnWidthPx.toFloat() }
                        ) {
                            PageSurface(
                                page = nextPage,
                                pageNumber = index + 2,
                                pageCount = pages.size,
                                chapterTitle = chapters.getOrNull(nextPage.chapterIndex)?.title ?: displayTitle(book.title),
                                book = book,
                                store = store,
                                bodyStyle = bodyStyle,
                                headingStyle = headingStyle,
                                titleGap = titleGap,
                                paragraphGap = paragraphGapDp,
                                theme = theme,
                                paperColor = paperColor,
                                bambooTexture = bambooTexture && !theme.isDark,
                                imageCache = imageCache,
                                sideInset = sideInset,
                                contentTop = contentTopOffset,
                                contentBottom = contentBottom,
                                clockText = clockText,
                                batteryLevel = batteryLevel,
                                onBack = onBack,
                            )
                        }
                    }
                }
                key(index) {
                    val page = pages[index]
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { translationX = offset.coerceAtMost(0f) * turnWidthPx }
                    ) {
                        PageSurface(
                            page = page,
                            pageNumber = index + 1,
                            pageCount = pages.size,
                            chapterTitle = chapters.getOrNull(page.chapterIndex)?.title ?: displayTitle(book.title),
                            book = book,
                            store = store,
                            bodyStyle = bodyStyle,
                            headingStyle = headingStyle,
                            titleGap = titleGap,
                            paragraphGap = paragraphGapDp,
                            theme = theme,
                            paperColor = paperColor,
                            bambooTexture = bambooTexture && !theme.isDark,
                            imageCache = imageCache,
                            sideInset = sideInset,
                            contentTop = contentTopOffset,
                            contentBottom = contentBottom,
                            clockText = clockText,
                            batteryLevel = batteryLevel,
                            onBack = onBack,
                        )
                        // 右缘投影：向左滑出时投在下层下一页上（贴边黑 16% → 外侧透明）；覆盖整页高度。
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .width(16.dp)
                                .graphicsLayer {
                                    translationX = shadowW
                                    alpha = (-offset).coerceIn(0f, 1f)
                                }
                                .background(Brush.horizontalGradient(listOf(pageShadow, Color.Transparent)))
                        )
                    }
                }
                if (index > 0) {
                    val prevPage = pages[index - 1]
                    key(index - 1) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    translationX = if (offset > 0f) (offset - 1f) * turnWidthPx else -turnWidthPx.toFloat()
                                }
                        ) {
                            PageSurface(
                                page = prevPage,
                                pageNumber = index,
                                pageCount = pages.size,
                                chapterTitle = chapters.getOrNull(prevPage.chapterIndex)?.title ?: displayTitle(book.title),
                                book = book,
                                store = store,
                                bodyStyle = bodyStyle,
                                headingStyle = headingStyle,
                                titleGap = titleGap,
                                paragraphGap = paragraphGapDp,
                                theme = theme,
                                paperColor = paperColor,
                                bambooTexture = bambooTexture && !theme.isDark,
                                imageCache = imageCache,
                                sideInset = sideInset,
                                contentTop = contentTopOffset,
                                contentBottom = contentBottom,
                                clockText = clockText,
                                batteryLevel = batteryLevel,
                                onBack = onBack,
                            )
                            // 右缘投影：盖入时投在当前页上。
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .fillMaxHeight()
                                    .width(16.dp)
                                    .graphicsLayer {
                                        translationX = shadowW
                                        alpha = offset.coerceIn(0f, 1f)
                                    }
                                    .background(Brush.horizontalGradient(listOf(pageShadow, Color.Transparent)))
                            )
                        }
                    }
                }
            }

            // 手势层（固定锚定）：保留内容区几何，左右 1/3 点击与横向拖动都在这里；纸张层在它下面整页位移（页眉/页脚在内容区外，仍可直接点）。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = sideInset, end = sideInset, top = contentTopOffset, bottom = contentBottom)
                    .testTag("reader_content")
                    .pointerInput(pages.size, widthPx, heightPx, settings) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                animJob?.cancel()
                                // 快速连滑时上一腿动画还没走完：直接落到目标页，新手势从目标页开始滑。
                                // （T14 的 offset 只在 [-1,1] 内，不像 T13 能越过 -1 累积；不落定的话
                                //   连续 3 次快滑都从同一页算，只翻 1 页。）
                                val interrupted = turnTarget
                                if (interrupted >= 0 && interrupted != curIndex()) commitTurn(interrupted)
                                turnTarget = -1
                                lastDragNanos = 0L; dragVelocity = 0f
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                dragBy(dragAmount)
                                trackDrag(dragAmount)
                            },
                            onDragEnd = {
                                releaseTurn(if (System.nanoTime() - lastDragNanos < 120_000_000L) dragVelocity else 0f)
                            },
                            onDragCancel = { releaseTurn(0f) },
                        )
                    }
            ) {
                if (pages.isEmpty()) {
                    Text("没有可显示的内容", style = bodyStyle)
                } else {
                    Row(modifier = Modifier.matchParentSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("reader_prev")
                                .clickable(interactionSource = null, indication = null) {
                                    // 动画中再点：在当前目标上继续翻一页
                                    turnTo(if (turnTarget >= 0) turnTarget - 1 else index - 1)
                                }
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("reader_menu")
                                .pointerInput(Unit) { detectTapGestures { panel = ReaderPanel.TOOLBAR } }
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("reader_next")
                                .clickable(interactionSource = null, indication = null) {
                                    turnTo(if (turnTarget >= 0) turnTarget + 1 else index + 1)
                                }
                        )
                    }
                }
            }

            val overlayVisible = panel != ReaderPanel.NONE
            val showTopBar = panel == ReaderPanel.TOOLBAR || panel == ReaderPanel.SETTINGS

            // 纯垂直滑动骨架：顶栏从上方滑入/滑出，底部工具栏与面板从下方滑入/滑出；无 fade，240ms 无过冲曲线，可中途打断。
            val topEnter = slideInVertically(
                initialOffsetY = { fullHeight -> -fullHeight },
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
            )
            val topExit = slideOutVertically(
                targetOffsetY = { fullHeight -> -fullHeight },
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
            )

            val bottomEnter = slideInVertically(
                initialOffsetY = { fullHeight -> fullHeight },
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
            )
            val bottomExit = slideOutVertically(
                targetOffsetY = { fullHeight -> fullHeight },
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
            )

            // 透明空白收起区：零遮罩、零暗色渐变，仅用于在面板打开时拦截空白点击收起面板；阅读态不入树。
            if (overlayVisible) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(
                            interactionSource = null,
                            indication = null,
                        ) { panel = ReaderPanel.NONE }
                        .testTag("typo_scrim")
                )
            }

            AnimatedVisibility(
                visible = showTopBar,
                enter = topEnter,
                exit = topExit,
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                ReaderTopOverlayBar(
                    theme = theme,
                    paperColor = paperColor,
                    bookmarked = isCurrentBookmarked,
                    onBack = onBack,
                    onSearch = {
                        tocTab = 0
                        tocRequestSearchFocus = true
                        panel = ReaderPanel.TOC
                    },
                    onToggleBookmark = { toggleCurrentBookmark() },
                    onOpenBookmarks = {
                        tocTab = 1
                        tocRequestSearchFocus = false
                        panel = ReaderPanel.TOC
                    },
                )
            }

            AnimatedVisibility(
                visible = panel == ReaderPanel.TOOLBAR,
                enter = bottomEnter,
                exit = bottomExit,
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                ReaderToolbar(
                    chapters = chapters,
                    pages = pages,
                    pageIndex = index,
                    currentChapter = currentChapter,
                    theme = theme,
                    paperColor = paperColor,
                    pillColor = pillColor,
                    lastLightTheme = lastLightTheme,
                    onPrevChapter = { jumpToChapter(currentChapter - 1) },
                    onNextChapter = { jumpToChapter(currentChapter + 1) },
                    onJumpPage = { jumpToPage(it) },
                    onOpenToc = {
                        tocTab = 0
                        tocRequestSearchFocus = false
                        panel = ReaderPanel.TOC
                    },
                    onToggleNight = {
                        val updated = if (theme.isDark) lastLightTheme else ReaderTheme.NIGHT
                        theme = updated
                        ReaderTheme.save(context, updated)
                    },
                    onOpenSettings = {
                        settingsSubPage = SettingsSubPage.MAIN
                        panel = ReaderPanel.SETTINGS
                    },
                )
            }

            AnimatedVisibility(
                visible = panel == ReaderPanel.SETTINGS,
                enter = bottomEnter,
                exit = bottomExit,
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                TypographyPanel(
                    settings = settings,
                    theme = theme,
                    paperColor = paperColor,
                    pillColor = pillColor,
                    activePillColor = activePillColor,
                    dividerColor = dividerColor,
                    customPaperArgb = customPaperArgb,
                    bambooTexture = bambooTexture,
                    brightness = brightness,
                    keepScreenOn = keepScreenOn,
                    lastLightTheme = lastLightTheme,
                    subPage = settingsSubPage,
                    onSubPageChange = { settingsSubPage = it },
                    onChange = { updated ->
                        settings = updated
                        saveTypography(context, updated)
                    },
                    onThemeChange = { updated ->
                        theme = updated
                        if (!updated.isDark) lastLightTheme = updated
                        customPaperArgb = null
                        ReaderTheme.saveCustomPaper(context, null)
                        ReaderTheme.save(context, updated)
                    },
                    onCustomPaperChange = { argb, targetLightTheme, bamboo ->
                        if (theme.isDark && targetLightTheme != null) {
                            theme = targetLightTheme
                            lastLightTheme = targetLightTheme
                            ReaderTheme.save(context, targetLightTheme)
                        }
                        customPaperArgb = argb
                        ReaderTheme.saveCustomPaper(context, argb)
                        if (bamboo != null) {
                            bambooTexture = bamboo
                            ReaderTheme.saveBambooTexture(context, bamboo)
                        }
                    },
                    onBambooChange = { enabled ->
                        bambooTexture = enabled
                        ReaderTheme.saveBambooTexture(context, enabled)
                    },
                    onBrightnessChange = { value ->
                        brightness = value
                        ReaderTheme.saveBrightness(context, value)
                    },
                    onKeepScreenOnChange = { enabled ->
                        keepScreenOn = enabled
                        ReaderTheme.saveKeepScreenOn(context, enabled)
                    },
                    onResetDefaults = {
                        val def = TypographySettings()
                        settings = def
                        saveTypography(context, def)
                        theme = ReaderTheme.EYE
                        lastLightTheme = ReaderTheme.EYE
                        ReaderTheme.save(context, ReaderTheme.EYE)
                        customPaperArgb = null
                        ReaderTheme.saveCustomPaper(context, null)
                        bambooTexture = false
                        ReaderTheme.saveBambooTexture(context, false)
                        brightness = -1f
                        ReaderTheme.saveBrightness(context, -1f)
                        keepScreenOn = false
                        ReaderTheme.saveKeepScreenOn(context, false)
                    },
                    onOpenToc = {
                        tocTab = 0
                        tocRequestSearchFocus = false
                        panel = ReaderPanel.TOC
                    },
                    onToggleNight = {
                        val updated = if (theme.isDark) lastLightTheme else ReaderTheme.NIGHT
                        theme = updated
                        ReaderTheme.save(context, updated)
                    },
                    onClose = { panel = ReaderPanel.NONE },
                )
            }

            AnimatedVisibility(
                visible = panel == ReaderPanel.TOC,
                enter = bottomEnter,
                exit = bottomExit,
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                TocPanel(
                    book = book,
                    format = format,
                    chapters = chapters,
                    pages = pages,
                    pageIndex = index,
                    currentChapter = currentChapter,
                    bookmarks = bookmarks,
                    activeTab = tocTab,
                    requestSearchFocus = tocRequestSearchFocus,
                    theme = theme,
                    lastLightTheme = lastLightTheme,
                    paperColor = paperColor,
                    pillColor = pillColor,
                    dividerColor = dividerColor,
                    onTabChange = { tocTab = it },
                    onSearchFocusConsumed = { tocRequestSearchFocus = false },
                    onSelectChapter = { chapterIdx ->
                        jumpToChapter(chapterIdx)
                        panel = ReaderPanel.NONE
                    },
                    onToggleCurrentBookmark = { toggleCurrentBookmark() },
                    onSelectBookmark = { mark ->
                        animJob?.cancel()
                        turnTarget = -1
                        offset = 0f
                        pageIndex = -1
                        anchor = ReadingProgress(mark.chapterIndex, mark.offset)
                        panel = ReaderPanel.NONE
                    },
                    onDeleteBookmark = { i ->
                        val updated = bookmarks.filterIndexed { j, _ -> j != i }
                        bookmarks = updated
                        saveBookmarks(context, book.id, updated)
                    },
                    onToggleNight = {
                        val updated = if (theme.isDark) lastLightTheme else ReaderTheme.NIGHT
                        theme = updated
                        ReaderTheme.save(context, updated)
                    },
                    onOpenSettings = {
                        settingsSubPage = SettingsSubPage.MAIN
                        panel = ReaderPanel.SETTINGS
                    },
                )
            }
        }
}

/** 菜单态覆层顶栏：与阅读页同底色、零描边/零阴影；左高对比纯 ‹ + 右本地轻量图标（搜索 / 书签切换 / 书签列表）。 */
@Composable
private fun ReaderTopOverlayBar(
    theme: ReaderTheme,
    paperColor: Color,
    bookmarked: Boolean,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenBookmarks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(paperColor)
            .clickable(interactionSource = null, indication = null) {}
            .testTag("reader_top_toolbar"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(44.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 46.dp, height = 42.dp)
                    .clickable(interactionSource = null, indication = null, onClick = onBack)
                    .semantics { contentDescription = "返回书架" }
                    .testTag("reader_back"),
                contentAlignment = Alignment.Center,
            ) {
                ChevronLeftIcon(color = theme.ink, strokeWidth = 2.dp)
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(width = 42.dp, height = 42.dp)
                    .clickable(interactionSource = null, indication = null, onClick = onSearch)
                    .semantics { contentDescription = "搜索章节" }
                    .testTag("toolbar_search"),
                contentAlignment = Alignment.Center,
            ) {
                SearchIcon(color = theme.ink, size = 18.dp)
            }
            Box(
                modifier = Modifier
                    .size(width = 42.dp, height = 42.dp)
                    .clickable(interactionSource = null, indication = null, onClick = onToggleBookmark)
                    .semantics {
                        contentDescription = if (bookmarked) "取消当前页书签" else "添加当前页书签"
                        selected = bookmarked
                    }
                    .testTag("toolbar_bookmark_toggle"),
                contentAlignment = Alignment.Center,
            ) {
                BookmarkRibbonIcon(
                    color = if (bookmarked) ShelfSeal else theme.ink,
                    filled = bookmarked,
                )
            }
            Box(
                modifier = Modifier
                    .size(width = 42.dp, height = 42.dp)
                    .clickable(interactionSource = null, indication = null, onClick = onOpenBookmarks)
                    .semantics { contentDescription = "书签列表" }
                    .testTag("toolbar_bookmarks"),
                contentAlignment = Alignment.Center,
            ) {
                BookmarkListIcon(color = theme.ink)
            }
        }
    }
}

/** 底部常驻三段式主栏（目录 / 夜间·浅色 / 设置），供工具栏、目录、设置面板共用，底色始终同主题纸底。 */
@Composable
private fun ReaderBottomMainBar(
    theme: ReaderTheme,
    lastLightTheme: ReaderTheme,
    paperColor: Color,
    activeTab: MainBarTab,
    onOpenToc: () -> Unit,
    onToggleNight: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val nightLabel = if (theme.isDark) lastLightTheme.label else "夜间"
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(paperColor)
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        ToolbarActionItem(
            label = "目录",
            tag = "toolbar_toc",
            color = if (activeTab == MainBarTab.TOC) theme.ink else theme.ink.copy(alpha = 0.85f),
            selected = activeTab == MainBarTab.TOC,
            onClick = onOpenToc,
        ) {
            TocBookIcon(color = theme.ink, filled = activeTab == MainBarTab.TOC, bgColor = paperColor)
        }
        ToolbarActionItem(
            label = nightLabel,
            tag = "toolbar_night_toggle",
            color = theme.ink.copy(alpha = 0.88f),
            selected = false,
            onClick = onToggleNight,
        ) {
            if (theme.isDark) SunIcon(color = theme.ink) else MoonIcon(color = theme.ink)
        }
        ToolbarActionItem(
            label = "设置",
            tag = "toolbar_settings",
            color = if (activeTab == MainBarTab.SETTINGS) theme.ink else theme.ink.copy(alpha = 0.85f),
            selected = activeTab == MainBarTab.SETTINGS,
            onClick = onOpenSettings,
        ) {
            SettingsGearIcon(color = theme.ink, filled = activeTab == MainBarTab.SETTINGS, bgColor = paperColor)
        }
    }
}

/** 菜单态底部三段式工具栏：进度行 → 上一章/进度滑块/下一章 → 常驻主栏（目录/夜间/设置），与正文同底色零描边。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderToolbar(
    chapters: List<ReaderChapter>,
    pages: List<ReaderPage>,
    pageIndex: Int,
    currentChapter: Int,
    theme: ReaderTheme,
    paperColor: Color,
    pillColor: Color,
    lastLightTheme: ReaderTheme,
    onPrevChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onJumpPage: (Int) -> Unit,
    onOpenToc: () -> Unit,
    onToggleNight: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var draggingFraction by remember { mutableStateOf<Float?>(null) }
    val curFraction = if (pages.size <= 1) 0f else pageIndex.toFloat() / pages.lastIndex
    val activeFraction = draggingFraction ?: curFraction
    val previewPage = if (pages.isEmpty()) 0 else (activeFraction * pages.lastIndex).roundToInt().coerceIn(0, pages.lastIndex)
    val previewChapter = pages.getOrNull(previewPage)?.chapterIndex ?: currentChapter
    val previewChapterTitle = chapters.getOrNull(previewChapter)?.title ?: ""
    val percent = if (pages.isEmpty()) 0f else (previewPage + 1) * 100f / pages.size
    val canPrevChapter = currentChapter > 0
    val canNextChapter = currentChapter >= 0 && currentChapter < chapters.lastIndex

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(paperColor)
            .clickable(interactionSource = null, indication = null) {}
            .navigationBarsPadding()
            .testTag("reader_toolbar"),
    ) {
        Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = previewChapterTitle,
                    color = theme.ink,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = if (pages.isEmpty()) "0/0 · 0.0%" else "${previewPage + 1}/${pages.size} · ${String.format(Locale.US, "%.1f%%", percent)}",
                    color = theme.muted,
                    fontSize = 12.sp,
                    modifier = Modifier.testTag("toolbar_progress_text"),
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "上一章",
                    color = if (canPrevChapter) theme.ink else theme.muted.copy(alpha = 0.45f),
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            enabled = canPrevChapter,
                            interactionSource = null,
                            indication = null,
                            onClick = onPrevChapter,
                        )
                        .padding(end = 10.dp, top = 10.dp, bottom = 10.dp)
                        .testTag("toolbar_prev_chapter"),
                )
                val sliderState = remember(pages.size) {
                    SliderState(value = activeFraction.coerceIn(0f, 1f))
                }
                LaunchedEffect(activeFraction) {
                    if (draggingFraction == null) sliderState.value = activeFraction.coerceIn(0f, 1f)
                }
                Slider(
                    state = sliderState,
                    onValueChange = {
                        draggingFraction = it
                        sliderState.value = it
                    },
                    onValueChangeFinished = {
                        draggingFraction?.let { frac ->
                            if (pages.size > 1) {
                                onJumpPage((frac * pages.lastIndex).roundToInt())
                            }
                        }
                        draggingFraction = null
                    },
                    enabled = pages.size > 1,
                    colors = SliderDefaults.colors(
                        thumbColor = theme.ink,
                        activeTrackColor = theme.ink,
                        inactiveTrackColor = pillColor,
                        disabledThumbColor = theme.muted.copy(alpha = 0.4f),
                        disabledActiveTrackColor = theme.muted.copy(alpha = 0.25f),
                        disabledInactiveTrackColor = pillColor,
                    ),
                    thumb = {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (pages.size > 1) theme.ink else theme.muted.copy(alpha = 0.4f))
                        )
                    },
                    track = { state ->
                        val frac = state.value.coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(pillColor),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .fillMaxHeight()
                                    .background(if (pages.size > 1) theme.ink else theme.muted.copy(alpha = 0.25f))
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                        .testTag("toolbar_slider"),
                )
                Text(
                    text = "下一章",
                    color = if (canNextChapter) theme.ink else theme.muted.copy(alpha = 0.45f),
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            enabled = canNextChapter,
                            interactionSource = null,
                            indication = null,
                            onClick = onNextChapter,
                        )
                        .padding(start = 10.dp, top = 10.dp, bottom = 10.dp)
                        .testTag("toolbar_next_chapter"),
                )
            }
        }
        ReaderBottomMainBar(
            theme = theme,
            lastLightTheme = lastLightTheme,
            paperColor = paperColor,
            activeTab = MainBarTab.NONE,
            onOpenToc = onOpenToc,
            onToggleNight = onToggleNight,
            onOpenSettings = onOpenSettings,
        )
    }
}

@Composable
private fun RowScope.ToolbarActionItem(
    label: String,
    tag: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(10.dp))
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .padding(vertical = 8.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.height(22.dp), contentAlignment = Alignment.Center) { icon() }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = color,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun ChevronLeftIcon(color: Color, strokeWidth: Dp) {
    Canvas(modifier = Modifier.size(width = 8.dp, height = 14.dp)) {
        val stroke = strokeWidth.toPx()
        val tip = Offset(0f, size.height * 0.5f)
        drawLine(color, Offset(size.width, size.height * 0.1f), tip, strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, tip, Offset(size.width, size.height * 0.9f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
private fun SearchIcon(color: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = 1.6.dp.toPx()
        val r = this.size.minDimension * 0.30f
        val center = Offset(this.size.width * 0.42f, this.size.height * 0.42f)
        drawCircle(color = color, radius = r, center = center, style = Stroke(width = stroke))
        val d = r * 0.72f
        drawLine(
            color = color,
            start = Offset(center.x + d, center.y + d),
            end = Offset(this.size.width * 0.88f, this.size.height * 0.88f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun BookmarkRibbonIcon(color: Color, filled: Boolean) {
    Canvas(modifier = Modifier.size(width = 16.dp, height = 20.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.12f, size.height * 0.08f)
            lineTo(size.width * 0.88f, size.height * 0.08f)
            lineTo(size.width * 0.88f, size.height * 0.94f)
            lineTo(size.width * 0.50f, size.height * 0.70f)
            lineTo(size.width * 0.12f, size.height * 0.94f)
            close()
        }
        if (filled) {
            drawPath(path, color = color)
        } else {
            drawPath(path, color = color, style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun BookmarkListIcon(color: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val stroke = 1.7.dp.toPx()
        listOf(0.22f, 0.50f, 0.78f).forEach { frac ->
            val y = size.height * frac
            drawCircle(color = color, radius = 1.2.dp.toPx(), center = Offset(size.width * 0.12f, y))
            drawLine(
                color = color,
                start = Offset(size.width * 0.34f, y),
                end = Offset(size.width * 0.92f, y),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun TocBookIcon(color: Color, filled: Boolean, bgColor: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val stroke = 1.6.dp.toPx()
        val left = size.width * 0.16f
        val top = size.height * 0.12f
        val w = size.width * 0.68f
        val h = size.height * 0.76f
        val r = CornerRadius(2.5.dp.toPx())
        if (filled) {
            drawRoundRect(color = color, topLeft = Offset(left, top), size = Size(w, h), cornerRadius = r)
        } else {
            drawRoundRect(color = color, topLeft = Offset(left, top), size = Size(w, h), cornerRadius = r, style = Stroke(width = stroke))
        }
        val lineColor = if (filled) bgColor else color
        listOf(0.34f, 0.52f, 0.70f).forEach { yFrac ->
            drawLine(
                color = lineColor,
                start = Offset(left + w * 0.20f, size.height * yFrac),
                end = Offset(left + w * if (yFrac > 0.6f) 0.62f else 0.80f, size.height * yFrac),
                strokeWidth = stroke * 0.85f,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun SettingsGearIcon(color: Color, filled: Boolean, bgColor: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val stroke = 1.6.dp.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = size.minDimension * 0.44f
        val rootR = size.minDimension * 0.31f
        val holeR = size.minDimension * 0.13f
        val toothW = size.minDimension * 0.16f
        val c = Offset(cx, cy)
        for (i in 0 until 8) {
            val angle = (i * 45.0 - 90.0) * Math.PI / 180.0
            val cos = kotlin.math.cos(angle).toFloat()
            val sin = kotlin.math.sin(angle).toFloat()
            drawLine(
                color = color,
                start = Offset(cx + rootR * 0.8f * cos, cy + rootR * 0.8f * sin),
                end = Offset(cx + outerR * cos, cy + outerR * sin),
                strokeWidth = toothW,
                cap = StrokeCap.Round,
            )
        }
        if (filled) {
            drawCircle(color = color, radius = rootR + toothW * 0.15f, center = c)
            drawCircle(color = bgColor, radius = holeR, center = c)
        } else {
            drawCircle(color = color, radius = rootR, center = c, style = Stroke(width = stroke))
            drawCircle(color = color, radius = holeR, center = c, style = Stroke(width = stroke))
        }
    }
}

@Composable
private fun EyeCareIcon(color: Color) {
    Canvas(modifier = Modifier.size(width = 16.dp, height = 12.dp)) {
        val stroke = 1.3.dp.toPx()
        val path = Path().apply {
            moveTo(0f, size.height * 0.5f)
            quadraticTo(size.width * 0.5f, -size.height * 0.15f, size.width, size.height * 0.5f)
            quadraticTo(size.width * 0.5f, size.height * 1.15f, 0f, size.height * 0.5f)
            close()
        }
        drawPath(path, color = color, style = Stroke(width = stroke, join = StrokeJoin.Round))
        drawCircle(color = color, radius = 2.dp.toPx(), center = Offset(size.width * 0.5f, size.height * 0.5f))
    }
}

@Composable
private fun TargetChapterIcon(color: Color) {
    Canvas(modifier = Modifier.size(13.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(color = color, radius = size.minDimension * 0.44f, center = c, style = Stroke(width = 1.3.dp.toPx()))
        drawCircle(color = color, radius = size.minDimension * 0.20f, center = c)
    }
}

@Composable
private fun SortOrderIcon(color: Color, reversed: Boolean) {
    Canvas(modifier = Modifier.size(13.dp)) {
        val stroke = 1.3.dp.toPx()
        val topX = size.width * 0.35f
        val botX = size.width * 0.68f
        if (!reversed) {
            drawLine(color, Offset(topX, size.height * 0.16f), Offset(topX, size.height * 0.84f), stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(topX, size.height * 0.16f), Offset(topX - 2.5.dp.toPx(), size.height * 0.38f), stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(botX, size.height * 0.16f), Offset(botX, size.height * 0.84f), stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(botX, size.height * 0.84f), Offset(botX + 2.5.dp.toPx(), size.height * 0.62f), stroke, cap = StrokeCap.Round)
        } else {
            drawLine(color, Offset(topX, size.height * 0.16f), Offset(topX, size.height * 0.84f), stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(topX, size.height * 0.84f), Offset(topX - 2.5.dp.toPx(), size.height * 0.62f), stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(botX, size.height * 0.16f), Offset(botX, size.height * 0.84f), stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(botX, size.height * 0.16f), Offset(botX + 2.5.dp.toPx(), size.height * 0.38f), stroke, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun MoonIcon(color: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val stroke = 1.7.dp.toPx()
        val path = Path().apply {
            moveTo(size.width * 0.62f, size.height * 0.12f)
            cubicTo(size.width * 0.25f, size.height * 0.14f, size.width * 0.10f, size.height * 0.45f, size.width * 0.20f, size.height * 0.70f)
            cubicTo(size.width * 0.32f, size.height * 0.94f, size.width * 0.66f, size.height * 0.96f, size.width * 0.84f, size.height * 0.72f)
            cubicTo(size.width * 0.60f, size.height * 0.76f, size.width * 0.42f, size.height * 0.56f, size.width * 0.46f, size.height * 0.34f)
            cubicTo(size.width * 0.48f, size.height * 0.24f, size.width * 0.54f, size.height * 0.17f, size.width * 0.62f, size.height * 0.12f)
            close()
        }
        drawPath(path, color = color, style = Stroke(width = stroke, join = StrokeJoin.Round))
    }
}

@Composable
private fun SunIcon(color: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val stroke = 1.6.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(color = color, radius = size.minDimension * 0.22f, center = center, style = Stroke(width = stroke))
        val inner = size.minDimension * 0.36f
        val outer = size.minDimension * 0.47f
        for (i in 0 until 8) {
            val angle = i * Math.PI / 4.0
            val cos = kotlin.math.cos(angle).toFloat()
            val sin = kotlin.math.sin(angle).toFloat()
            drawLine(
                color = color,
                start = Offset(center.x + inner * cos, center.y + inner * sin),
                end = Offset(center.x + outer * cos, center.y + outer * sin),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

private data class PaperPreset(
    val id: String,
    val label: String,
    val color: Color,
    val targetTheme: ReaderTheme,
    val bamboo: Boolean,
)

private val PaperPresets = listOf(
    PaperPreset("eye", "护眼", Color(0xFFE8E3CF), ReaderTheme.EYE, false),
    PaperPreset("warm", "暖宣", Color(0xFFF2E5C9), ReaderTheme.EYE, false),
    PaperPreset("bamboo", "竹影", Color(0xFFE2ECD9), ReaderTheme.GREEN, true),
    PaperPreset("linen", "素麻", Color(0xFFF4F3EF), ReaderTheme.DAY, false),
)

private val CustomPaperPalette = listOf(
    Color(0xFFE8E3CF),
    Color(0xFFF5F1E6),
    Color(0xFFF2E5C9),
    Color(0xFFE5D4B3),
    Color(0xFFE4F0D8),
    Color(0xFFD7E5F2),
    Color(0xFFF4F3EF),
    Color(0xFFE8E6E1),
)

/**
 * 设置面板（对齐番茄图 3 骨架，纯本地实功能）：
 * 同色纸底 + 零描边/零阴影；
 * 主页：亮度（真调屏亮 + 护眼模式）→ 字号/字体 → 颜色圆点 → 背景卡片/+自定义 → 翻页（覆盖高亮）→ 其他（间距设置 / 更多>）→ 底部常驻主栏。
 */
@Composable
private fun TypographyPanel(
    settings: TypographySettings,
    theme: ReaderTheme,
    paperColor: Color,
    pillColor: Color,
    activePillColor: Color,
    dividerColor: Color,
    customPaperArgb: Int?,
    bambooTexture: Boolean,
    brightness: Float,
    keepScreenOn: Boolean,
    lastLightTheme: ReaderTheme,
    subPage: SettingsSubPage,
    onSubPageChange: (SettingsSubPage) -> Unit,
    onChange: (TypographySettings) -> Unit,
    onThemeChange: (ReaderTheme) -> Unit,
    onCustomPaperChange: (argb: Int?, targetLightTheme: ReaderTheme?, bamboo: Boolean?) -> Unit,
    onBambooChange: (Boolean) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onResetDefaults: () -> Unit,
    onOpenToc: () -> Unit,
    onToggleNight: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val initialSysBrightness = remember {
        runCatching {
            android.provider.Settings.System.getInt(
                context.contentResolver,
                android.provider.Settings.System.SCREEN_BRIGHTNESS,
                140
            ).coerceIn(10, 255) / 255f
        }.getOrDefault(0.55f)
    }
    val sliderBrightness = if (brightness < 0f) initialSysBrightness else brightness

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(paperColor)
            .clickable(interactionSource = null, indication = null) {}
            .navigationBarsPadding()
            .testTag("typography_panel"),
    ) {
        when (subPage) {
            SettingsSubPage.MAIN -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // 1. 亮度行：左标签 + 粗圆角胶囊亮度条 + 右侧「护眼模式」开关胶囊
                    SettingRow(label = "亮度", theme = theme) {
                        CapsuleSlider(
                            value = sliderBrightness,
                            onValueChange = onBrightnessChange,
                            pillColor = pillColor,
                            activeColor = lerp(pillColor, theme.ink, 0.14f),
                            knobColor = if (theme.isDark) Color(0xFFB3AFA6) else Color(0xFFFAF6E8),
                            tag = "typo_brightness_slider",
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(10.dp))
                        val eyeCareActive = theme == ReaderTheme.EYE && customPaperArgb == null
                        Row(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (eyeCareActive) activePillColor else pillColor)
                                .clickable(interactionSource = null, indication = null) {
                                    if (theme == ReaderTheme.EYE) {
                                        onThemeChange(ReaderTheme.DAY)
                                    } else {
                                        onThemeChange(ReaderTheme.EYE)
                                    }
                                }
                                .semantics { selected = eyeCareActive }
                                .padding(horizontal = 10.dp)
                                .testTag("typo_eyecare_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            EyeCareIcon(color = if (eyeCareActive) theme.accent else theme.ink)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "护眼",
                                color = if (eyeCareActive) theme.accent else theme.ink,
                                fontSize = 12.sp,
                                fontWeight = if (eyeCareActive) FontWeight.Medium else FontWeight.Normal,
                            )
                        }
                    }

                    // 2. 字号行：左标签 + A- / 当前字号 / A+ 胶囊 + 右侧「宋体 | 黑体」分段胶囊
                    SettingRow(label = "字号", theme = theme) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CapsuleButton("A-", "typo_size_dec", theme, pillColor) {
                                onChange(settings.stepSize(-1))
                            }
                            Text(
                                text = settings.fontSizeSp.toString(),
                                color = theme.ink,
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .width(34.dp)
                                    .testTag("typo_size_value"),
                            )
                            CapsuleButton("A+", "typo_size_inc", theme, pillColor) {
                                onChange(settings.stepSize(1))
                            }
                        }
                        Row(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(pillColor)
                                .padding(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ReaderFont.entries.forEach { f ->
                                val active = f == settings.font
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (active) activePillColor else Color.Transparent)
                                        .clickable(interactionSource = null, indication = null) {
                                            onChange(settings.copy(font = f))
                                        }
                                        .semantics { selected = active }
                                        .padding(horizontal = 12.dp)
                                        .testTag("typo_font_${f.name.lowercase()}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = f.label,
                                        color = theme.ink,
                                        fontSize = 13.sp,
                                        fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                                    )
                                }
                            }
                        }
                    }

                    // 3. 颜色行：日间白 / 护眼米黄 / 豆绿 / 青蓝 / 夜间黑，选中带细描边环
                    SettingRow(label = "颜色", theme = theme) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ReaderTheme.swatchOrder.forEach { t ->
                                val isSelected = (t == theme) && (customPaperArgb == null || t.isDark)
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (isSelected) Modifier.border(1.5.dp, theme.ink, CircleShape)
                                            else Modifier
                                        )
                                        .padding(if (isSelected) 2.5.dp else 0.dp)
                                        .clip(CircleShape)
                                        .background(t.paper)
                                        .border(
                                            width = 0.75.dp,
                                            color = theme.ink.copy(alpha = if (t == ReaderTheme.DAY) 0.16f else 0.08f),
                                            shape = CircleShape,
                                        )
                                        .clickable(interactionSource = null, indication = null) {
                                            onThemeChange(t)
                                        }
                                        .semantics {
                                            contentDescription = t.label
                                            selected = isSelected
                                        }
                                        .testTag("theme_${t.name.lowercase()}"),
                                )
                            }
                        }
                    }

                    // 4. 背景行：4 张真实纸底风格卡 + 「+ 自定义」真调色入口
                    SettingRow(label = "背景", theme = theme) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PaperPresets.forEach { preset ->
                                val isSelected = !theme.isDark && (
                                    (preset.id == "eye" && customPaperArgb == null && theme == ReaderTheme.EYE && !bambooTexture) ||
                                        (customPaperArgb == preset.color.toArgb() && bambooTexture == preset.bamboo)
                                    )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(preset.color)
                                        .border(
                                            width = if (isSelected) 1.5.dp else 0.75.dp,
                                            color = if (isSelected) theme.ink else theme.ink.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(8.dp),
                                        )
                                        .clickable(interactionSource = null, indication = null) {
                                            if (preset.id == "eye") {
                                                onThemeChange(ReaderTheme.EYE)
                                                onBambooChange(false)
                                            } else {
                                                onCustomPaperChange(preset.color.toArgb(), preset.targetTheme, preset.bamboo)
                                            }
                                        }
                                        .semantics {
                                            contentDescription = preset.label
                                            selected = isSelected
                                        }
                                        .testTag("typo_bg_${preset.id}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (preset.bamboo) {
                                        Canvas(modifier = Modifier.matchParentSize()) {
                                            val leafColor = Color(0xFF466B3D).copy(alpha = 0.25f)
                                            drawLine(leafColor, Offset(size.width * 0.75f, size.height * 0.2f), Offset(size.width * 0.92f, size.height * 0.65f), 1.3.dp.toPx(), cap = StrokeCap.Round)
                                            drawLine(leafColor, Offset(size.width * 0.64f, size.height * 0.42f), Offset(size.width * 0.85f, size.height * 0.82f), 1.1.dp.toPx(), cap = StrokeCap.Round)
                                        }
                                    }
                                    Text(
                                        text = preset.label,
                                        color = Color(0xFF2C2A24).copy(alpha = 0.65f),
                                        fontSize = 10.sp,
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1.15f)
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(pillColor)
                                    .clickable(interactionSource = null, indication = null) {
                                        onSubPageChange(SettingsSubPage.CUSTOM_BG)
                                    }
                                    .testTag("typo_bg_custom"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "+ 自定义",
                                    color = theme.ink,
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }

                    // 5. 翻页行：只展示当前真实支持的「覆盖」高亮胶囊（不塞假动画）
                    SettingRow(label = "翻页", theme = theme) {
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(pillColor)
                                .padding(2.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(activePillColor)
                                    .semantics { selected = true }
                                    .padding(horizontal = 22.dp)
                                    .testTag("typo_turn_cover"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("覆盖", color = theme.ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    // 6. 其他行：轻量胶囊快捷项（间距设置 / 更多 >）
                    SettingRow(label = "其他", theme = theme) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(17.dp))
                                    .background(pillColor)
                                    .clickable(interactionSource = null, indication = null) {
                                        onSubPageChange(SettingsSubPage.SPACING)
                                    }
                                    .testTag("typo_spacing_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("间距设置", color = theme.ink, fontSize = 13.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(17.dp))
                                    .background(pillColor)
                                    .clickable(interactionSource = null, indication = null) {
                                        onSubPageChange(SettingsSubPage.MORE)
                                    }
                                    .testTag("typo_more_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("更多 ›", color = theme.ink, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            SettingsSubPage.SPACING -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SubPageHeader(
                        title = "间距与版式",
                        actionLabel = "完成",
                        actionTag = "typo_close",
                        theme = theme,
                        pillColor = pillColor,
                        onBack = { onSubPageChange(SettingsSubPage.MAIN) },
                        onAction = onClose,
                    )
                    TypographyPreview(settings = settings, theme = theme, paperColor = paperColor, pillColor = pillColor)
                    SettingRow(label = "行距", theme = theme) {
                        CapsuleButton("−", "typo_lineheight_dec", theme, pillColor) { onChange(settings.stepLineHeight(-1)) }
                        PanelValue(settings.lineHeightLabel, "typo_lineheight_value", theme)
                        CapsuleButton("+", "typo_lineheight_inc", theme, pillColor) { onChange(settings.stepLineHeight(1)) }
                    }
                    SettingRow(label = "边距", theme = theme) {
                        CapsuleButton("−", "typo_margin_dec", theme, pillColor) { onChange(settings.stepMargin(-1)) }
                        PanelValue(settings.marginDp.toString(), "typo_margin_value", theme)
                        CapsuleButton("+", "typo_margin_inc", theme, pillColor) { onChange(settings.stepMargin(1)) }
                    }
                    SettingRow(label = "对齐", theme = theme) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReaderAlign.entries.forEach { a ->
                                val active = a == settings.align
                                Box(
                                    modifier = Modifier
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (active) activePillColor else pillColor)
                                        .clickable(interactionSource = null, indication = null) {
                                            onChange(settings.copy(align = a))
                                        }
                                        .semantics { selected = active }
                                        .padding(horizontal = 16.dp)
                                        .testTag("typo_align_${a.name.lowercase()}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(a.label, color = theme.ink, fontSize = 13.sp, fontWeight = if (active) FontWeight.Medium else FontWeight.Normal)
                                }
                            }
                        }
                    }
                }
            }

            SettingsSubPage.CUSTOM_BG -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SubPageHeader(
                        title = "自定义纸底",
                        actionLabel = "恢复默认",
                        actionTag = "typo_bg_reset",
                        theme = theme,
                        pillColor = pillColor,
                        onBack = { onSubPageChange(SettingsSubPage.MAIN) },
                        onAction = {
                            onThemeChange(ReaderTheme.EYE)
                            onBambooChange(false)
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        CustomPaperPalette.forEach { c ->
                            val argb = c.toArgb()
                            val active = !theme.isDark && (customPaperArgb == argb || (customPaperArgb == null && theme.paper == c))
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .then(if (active) Modifier.border(1.5.dp, theme.ink, CircleShape) else Modifier)
                                    .padding(if (active) 2.5.dp else 0.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(0.75.dp, theme.ink.copy(alpha = 0.14f), CircleShape)
                                    .clickable(interactionSource = null, indication = null) {
                                        onCustomPaperChange(argb, if (theme.isDark) lastLightTheme else null, null)
                                    },
                            )
                        }
                    }
                    SettingRow(label = "暗纹", theme = theme) {
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (bambooTexture) activePillColor else pillColor)
                                .clickable(interactionSource = null, indication = null) {
                                    onBambooChange(!bambooTexture)
                                }
                                .semantics { selected = bambooTexture }
                                .padding(horizontal = 16.dp)
                                .testTag("typo_bamboo_toggle"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (bambooTexture) "竹影角纹 · 已开" else "竹影角纹 · 关",
                                color = theme.ink,
                                fontSize = 13.sp,
                            )
                        }
                    }
                    SettingRow(label = "明暗", theme = theme) {
                        val base = if (theme.isDark) ReaderTheme.EYE.paper else Color(customPaperArgb ?: theme.paper.toArgb())
                        var tone by remember { mutableFloatStateOf(0.5f) }
                        CapsuleSlider(
                            value = tone,
                            onValueChange = { v ->
                                tone = v
                                val adjusted = if (v >= 0.5f) {
                                    lerp(base, Color.White, (v - 0.5f) * 0.45f)
                                } else {
                                    lerp(base, Color(0xFFD6C9AA), (0.5f - v) * 0.45f)
                                }
                                onCustomPaperChange(adjusted.toArgb(), if (theme.isDark) lastLightTheme else null, null)
                            },
                            pillColor = pillColor,
                            activeColor = lerp(pillColor, theme.ink, 0.14f),
                            knobColor = if (theme.isDark) Color(0xFFB3AFA6) else Color(0xFFFAF6E8),
                            tag = "typo_bg_tone_slider",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            SettingsSubPage.MORE -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SubPageHeader(
                        title = "更多阅读设置",
                        actionLabel = "完成",
                        actionTag = "typo_close",
                        theme = theme,
                        pillColor = pillColor,
                        onBack = { onSubPageChange(SettingsSubPage.MAIN) },
                        onAction = onClose,
                    )
                    SettingRow(label = "屏幕", theme = theme) {
                        Box(
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(17.dp))
                                .background(if (keepScreenOn) activePillColor else pillColor)
                                .clickable(interactionSource = null, indication = null) {
                                    onKeepScreenOnChange(!keepScreenOn)
                                }
                                .semantics { selected = keepScreenOn }
                                .padding(horizontal = 16.dp)
                                .testTag("typo_keep_screen_toggle"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (keepScreenOn) "阅读时常亮 · 已开" else "阅读时常亮 · 关",
                                color = theme.ink,
                                fontSize = 13.sp,
                            )
                        }
                    }
                    SettingRow(label = "重置", theme = theme) {
                        Box(
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(17.dp))
                                .background(pillColor)
                                .clickable(interactionSource = null, indication = null, onClick = onResetDefaults)
                                .padding(horizontal = 16.dp)
                                .testTag("typo_reset_defaults"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("恢复默认排版与主题", color = theme.ink, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(dividerColor))
        ReaderBottomMainBar(
            theme = theme,
            lastLightTheme = lastLightTheme,
            paperColor = paperColor,
            activeTab = MainBarTab.SETTINGS,
            onOpenToc = onOpenToc,
            onToggleNight = onToggleNight,
            onOpenSettings = { onSubPageChange(SettingsSubPage.MAIN) },
        )
    }
}

@Composable
private fun SubPageHeader(
    title: String,
    actionLabel: String,
    actionTag: String,
    theme: ReaderTheme,
    pillColor: Color,
    onBack: () -> Unit,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable(interactionSource = null, indication = null, onClick = onBack)
                .padding(end = 10.dp, top = 4.dp, bottom = 4.dp)
                .testTag("typo_sub_back"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChevronLeftIcon(color = theme.ink, strokeWidth = 1.6.dp)
            Spacer(Modifier.width(6.dp))
            Text(title, color = theme.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .height(30.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(pillColor)
                .clickable(interactionSource = null, indication = null, onClick = onAction)
                .padding(horizontal = 14.dp)
                .testTag(actionTag),
            contentAlignment = Alignment.Center,
        ) {
            Text(actionLabel, color = theme.ink, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SettingRow(label: String, theme: ReaderTheme, controls: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 34.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = theme.muted,
            fontSize = 13.sp,
            modifier = Modifier.width(44.dp),
        )
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            content = controls,
        )
    }
}

@Composable
private fun CapsuleButton(
    label: String,
    tag: String,
    theme: ReaderTheme,
    pillColor: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(pillColor)
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = theme.ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

/** 番茄式粗圆角胶囊连续滑块（30dp 高胶囊槽 + 亮色圆滑块手柄）。 */
@Composable
private fun CapsuleSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    pillColor: Color,
    activeColor: Color,
    knobColor: Color,
    tag: String,
    modifier: Modifier = Modifier,
) {
    val latestOnChange = rememberUpdatedState(onValueChange)
    val clamped = value.coerceIn(0.03f, 1f)
    BoxWithConstraints(
        modifier = modifier
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(pillColor)
            .testTag(tag)
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    latestOnChange.value((pos.x / w).coerceIn(0.03f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    latestOnChange.value((change.position.x / w).coerceIn(0.03f, 1f))
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val trackW = maxWidth
        val knobSize = 24.dp
        val maxOffset = (trackW - knobSize - 6.dp).coerceAtLeast(0.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .fillMaxHeight()
                .background(activeColor)
        )
        Box(
            modifier = Modifier
                .padding(start = 3.dp + maxOffset * clamped)
                .size(knobSize)
                .clip(CircleShape)
                .background(knobColor)
        )
    }
}

/** 排版设置面板预览卡：无硬边框，随字体/字号/行距/边距/对齐/纸底实时渲染。 */
@Composable
private fun TypographyPreview(
    settings: TypographySettings,
    theme: ReaderTheme,
    paperColor: Color,
    pillColor: Color,
) {
    val previewStyle = settings.bodyStyle(theme)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(lerp(paperColor, pillColor, 0.45f))
            .padding(horizontal = settings.marginDp.dp, vertical = 10.dp)
    ) {
        Text(
            text = "字里行间，安静地读一本书。",
            style = previewStyle.copy(textIndent = ReaderParagraphIndent),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height((settings.fontSizeSp * 0.5f).dp))
        Text(
            text = "纸页微黄，翻页如风。",
            style = previewStyle.copy(textIndent = ReaderParagraphIndent),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 目录与书签双 Tab 面板（对齐番茄图 2 骨架）：
 * 占屏约 89% 高，与正文同底色、零额外遮罩与描边；
 * 顶部抓手 → 本地章名搜索框 → 缩略封面+书名信息 → 目录/书签 Tab → 统计与正/倒序 → 宽松细线列表（当前章暖强调色小靶心）→ 底部常驻主栏。
 */
@Composable
private fun TocPanel(
    book: BookMeta,
    format: String,
    chapters: List<ReaderChapter>,
    pages: List<ReaderPage>,
    pageIndex: Int,
    currentChapter: Int,
    bookmarks: List<Bookmark>,
    activeTab: Int,
    requestSearchFocus: Boolean,
    theme: ReaderTheme,
    lastLightTheme: ReaderTheme,
    paperColor: Color,
    pillColor: Color,
    dividerColor: Color,
    onTabChange: (Int) -> Unit,
    onSearchFocusConsumed: () -> Unit,
    onSelectChapter: (Int) -> Unit,
    onToggleCurrentBookmark: () -> Unit,
    onSelectBookmark: (Bookmark) -> Unit,
    onDeleteBookmark: (Int) -> Unit,
    onToggleNight: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    var searchQuery by remember { mutableStateOf("") }
    var reversedOrder by remember { mutableStateOf(false) }
    val searchFocus = remember { FocusRequester() }

    val indexedChapters = remember(chapters, searchQuery, reversedOrder) {
        val q = searchQuery.trim()
        val matched = chapters.withIndex().filter { (_, ch) ->
            q.isEmpty() || ch.title.contains(q, ignoreCase = true)
        }
        if (reversedOrder) matched.reversed() else matched
    }

    LaunchedEffect(activeTab, currentChapter, chapters.size, reversedOrder) {
        if (activeTab == 0 && searchQuery.isEmpty() && indexedChapters.isNotEmpty()) {
            val pos = indexedChapters.indexOfFirst { it.index == currentChapter }
            if (pos >= 0) listState.animateScrollToItem(pos)
        }
    }
    LaunchedEffect(requestSearchFocus) {
        if (requestSearchFocus) {
            onTabChange(0)
            delay(120)
            runCatching { searchFocus.requestFocus() }
            onSearchFocusConsumed()
        }
    }

    val marked = bookmarks.any {
        resolvePageIndex(pages, ReadingProgress(it.chapterIndex, it.offset)) == pageIndex
    }
    val progressPct = if (pages.isEmpty()) 0f else (pageIndex + 1) * 100f / pages.size

    Column(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight(0.89f)
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(paperColor)
            .clickable(interactionSource = null, indication = null) {}
            .navigationBarsPadding()
            .testTag("toc_panel"),
    ) {
        // 顶部居中圆角抓手
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(theme.ink.copy(alpha = 0.16f))
            )
        }

        // 本地章节搜索框（实时按章名过滤）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(38.dp)
                .clip(RoundedCornerShape(19.dp))
                .background(pillColor)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchIcon(color = theme.muted, size = 15.dp)
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "搜索章节名称",
                        color = theme.muted,
                        fontSize = 13.sp,
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(color = theme.ink, fontSize = 13.sp),
                    cursorBrush = SolidColor(theme.ink),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(searchFocus)
                        .testTag("toc_search_input"),
                )
            }
            if (searchQuery.isNotEmpty()) {
                Text(
                    text = "✕",
                    color = theme.muted,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(interactionSource = null, indication = null) { searchQuery = "" }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("toc_search_clear"),
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // 书籍头区：缩略封面 + 书名 + 本地格式与章数 + 阅读进度
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookCover(
                book = book,
                compact = true,
                modifier = Modifier.width(48.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle(book.title),
                    color = theme.ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${format.uppercase()} · 共 ${chapters.size} 章",
                    color = theme.muted,
                    fontSize = 12.sp,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "已读 ${String.format(Locale.US, "%.1f%%", progressPct)}",
                color = theme.muted,
                fontSize = 12.sp,
            )
        }

        Spacer(Modifier.height(14.dp))

        // Tab 栏（仅保留本地有的 目录 / 书签）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            val tocSelected = activeTab == 0
            Text(
                text = "目录",
                color = if (tocSelected) theme.ink else theme.muted,
                fontSize = if (tocSelected) 16.sp else 15.sp,
                fontWeight = if (tocSelected) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier
                    .clickable(interactionSource = null, indication = null) { onTabChange(0) }
                    .padding(vertical = 4.dp)
                    .testTag("toc_tab_chapters"),
            )
            val bmSelected = activeTab == 1
            Text(
                text = if (bookmarks.isEmpty()) "书签" else "书签 ${bookmarks.size}",
                color = if (bmSelected) theme.ink else theme.muted,
                fontSize = if (bmSelected) 16.sp else 15.sp,
                fontWeight = if (bmSelected) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier
                    .clickable(interactionSource = null, indication = null) { onTabChange(1) }
                    .padding(vertical = 4.dp)
                    .testTag("toc_tab_bookmarks"),
            )
        }

        Spacer(Modifier.height(6.dp))
        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(dividerColor))

        if (activeTab == 0) {
            // 统计与排序行
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (searchQuery.isBlank()) "共 ${chapters.size} 章" else "匹配 ${indexedChapters.size} / ${chapters.size} 章",
                    color = theme.muted,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(interactionSource = null, indication = null) { reversedOrder = !reversedOrder }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("toc_sort_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SortOrderIcon(color = theme.muted, reversed = reversedOrder)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (reversedOrder) "正序" else "倒序",
                        color = theme.muted,
                        fontSize = 12.sp,
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(dividerColor))

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 20.dp),
            ) {
                itemsIndexed(indexedChapters, key = { _, item -> item.index }) { _, entry ->
                    val originalIdx = entry.index
                    val chapter = entry.value
                    val isCurrent = originalIdx == currentChapter
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(interactionSource = null, indication = null) {
                                onSelectChapter(originalIdx)
                            }
                            .testTag("toc_item_$originalIdx"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (isCurrent) {
                                TargetChapterIcon(color = theme.accent)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = chapter.title,
                                color = if (isCurrent) theme.accent else theme.ink,
                                fontSize = 15.sp,
                                fontWeight = if (isCurrent) FontWeight.Medium else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(dividerColor))
                    }
                }
            }
        } else {
            // 书签 Tab
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "共 ${bookmarks.size} 条书签",
                    color = theme.muted,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(pillColor)
                        .clickable(interactionSource = null, indication = null, onClick = onToggleCurrentBookmark)
                        .padding(horizontal = 12.dp)
                        .testTag("bookmark_toggle"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (marked) "取消当前页" else "添加当前页",
                        color = theme.ink,
                        fontSize = 12.sp,
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(dividerColor))

            if (bookmarks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("还没有书签", color = theme.muted, fontSize = 14.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 20.dp),
                ) {
                    itemsIndexed(bookmarks) { i, mark ->
                        val target = resolvePageIndex(pages, ReadingProgress(mark.chapterIndex, mark.offset))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(interactionSource = null, indication = null) { onSelectBookmark(mark) }
                                .testTag("bookmark_item_$i"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 13.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = chapters.getOrNull(mark.chapterIndex)?.title ?: "",
                                        color = theme.ink,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "第 ${target + 1} 页",
                                        color = theme.muted,
                                        fontSize = 12.sp,
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Box(
                                    modifier = Modifier
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(pillColor)
                                        .clickable(interactionSource = null, indication = null) { onDeleteBookmark(i) }
                                        .padding(horizontal = 12.dp)
                                        .testTag("bookmark_delete_$i"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("删除", color = theme.ink, fontSize = 12.sp)
                                }
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(dividerColor))
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(dividerColor))
        ReaderBottomMainBar(
            theme = theme,
            lastLightTheme = lastLightTheme,
            paperColor = paperColor,
            activeTab = MainBarTab.TOC,
            onOpenToc = { onTabChange(0) },
            onToggleNight = onToggleNight,
            onOpenSettings = onOpenSettings,
        )
    }
}

@Composable
private fun PanelValue(value: String, tag: String, theme: ReaderTheme) {
    Text(
        text = value,
        color = theme.ink,
        fontSize = 15.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .width(40.dp)
            .testTag(tag)
    )
}

@Composable
private fun rememberClockText(): String {
    val format = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val text by produceState(initialValue = format.format(Date())) {
        while (true) {
            value = format.format(Date())
            delay(20_000)
        }
    }
    return text
}

@Composable
private fun rememberBatteryLevel(): Int {
    val context = LocalContext.current
    return remember {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        if (level < 0 || scale <= 0) 100 else level * 100 / scale
    }
}

@Composable
private fun BatteryIcon(level: Int, color: Color) {
    Canvas(modifier = Modifier.size(width = 22.dp, height = 11.dp)) {
        val stroke = 1.dp.toPx()
        val capWidth = 2.dp.toPx()
        val bodyWidth = size.width - capWidth
        drawRoundRect(
            color = color,
            topLeft = Offset.Zero,
            size = Size(bodyWidth, size.height),
            cornerRadius = CornerRadius(2.dp.toPx()),
            style = Stroke(stroke)
        )
        drawRect(
            color = color,
            topLeft = Offset(bodyWidth, size.height * 0.3f),
            size = Size(capWidth, size.height * 0.4f)
        )
        val inset = stroke * 1.8f
        val fillWidth = (bodyWidth - inset * 2) * (level.coerceIn(0, 100) / 100f)
        if (fillWidth > 0f) {
            drawRect(
                color = color,
                topLeft = Offset(inset, inset),
                size = Size(fillWidth, size.height - inset * 2)
            )
        }
    }
}

/** 一张完整的纸页（T17）：顶部页眉安全区 + 正文内容区 + 底部页脚安全区，整页随翻页手势一起位移。 */
@Composable
private fun PageSurface(
    page: ReaderPage,
    pageNumber: Int,
    pageCount: Int,
    chapterTitle: String,
    book: BookMeta,
    store: LibraryStore,
    bodyStyle: TextStyle,
    headingStyle: TextStyle,
    titleGap: Dp,
    paragraphGap: Dp,
    theme: ReaderTheme,
    paperColor: Color,
    bambooTexture: Boolean,
    imageCache: SnapshotStateMap<String, ImageBitmap>,
    sideInset: Dp,
    contentTop: Dp,
    contentBottom: Dp,
    clockText: String,
    batteryLevel: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 不透明纸色底：覆盖式翻页时上层页要能盖住下层页（否则两页文字透明叠在一起）。
    Box(modifier = modifier.fillMaxSize().background(paperColor)) {
        if (bambooTexture) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val leaf = theme.ink.copy(alpha = 0.045f)
                val stroke = 2.dp.toPx()
                drawLine(leaf, Offset(size.width * 0.84f, 0f), Offset(size.width * 0.96f, size.height * 0.14f), stroke, cap = StrokeCap.Round)
                drawLine(leaf, Offset(size.width * 0.77f, size.height * 0.02f), Offset(size.width * 0.89f, size.height * 0.10f), stroke * 0.8f, cap = StrokeCap.Round)
                drawLine(leaf, Offset(size.width * 0.80f, size.height * 0.96f), Offset(size.width * 0.96f, size.height * 0.84f), stroke, cap = StrokeCap.Round)
            }
        }
        // 顶部页眉（番茄沉浸态）：弱化色细箭头 + 本页所属章节标题，纯文字无胶囊；随本页一起滑走/滑入。
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 24.dp, top = 40.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .heightIn(min = 40.dp)
                    .clickable(interactionSource = null, indication = null, onClick = onBack)
                    .padding(end = 12.dp, top = 9.dp, bottom = 9.dp)
                    .testTag("reader_back"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChevronLeftIcon(color = theme.muted, strokeWidth = 1.6.dp)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = chapterTitle,
                    style = ReaderMutedStyle.copy(color = theme.muted, fontSize = 13.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("reader_header_title"),
                )
            }
        }
        // 正文内容区：与分页用同一套边距盒（左右 sideInset，上 topHeaderHeight+contentTop，下 contentBottom）。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = sideInset, end = sideInset, top = contentTop, bottom = contentBottom)
        ) {
            PageContent(
                page = page,
                book = book,
                store = store,
                bodyStyle = bodyStyle,
                headingStyle = headingStyle,
                titleGap = titleGap,
                paragraphGap = paragraphGap,
                theme = theme,
                paperColor = paperColor,
                imageCache = imageCache,
            )
        }
        // 底部页脚：本页页码 + 当前时间 + 电量；随本页一起滑走/滑入（跨章时邻页带自己的页码）。
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp)
                .testTag("reader_footer"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val mutedStyle = ReaderMutedStyle.copy(color = theme.muted)
            Text(
                text = "$pageNumber/$pageCount",
                style = mutedStyle,
                modifier = Modifier.testTag("reader_page_indicator")
            )
            Spacer(Modifier.weight(1f))
            Text(text = clockText, style = mutedStyle)
            Spacer(Modifier.width(6.dp))
            BatteryIcon(level = batteryLevel, color = theme.muted)
        }
    }
}

/** 一页的内容（章首标题 + 文本段落 + 插图），供翻页动画的旧页/新页复用。 */
@Composable
private fun PageContent(
    page: ReaderPage,
    book: BookMeta,
    store: LibraryStore,
    bodyStyle: TextStyle,
    headingStyle: TextStyle,
    titleGap: Dp,
    paragraphGap: Dp,
    theme: ReaderTheme,
    paperColor: Color,
    imageCache: SnapshotStateMap<String, ImageBitmap>,
    modifier: Modifier = Modifier,
) {
    // 透明于纸面纹理，但仍靠外层 PageSurface 的不透明 paperColor 遮住下层页；纯文字不重叠。
    // 两端对齐的字距已由分页按行写进切片 span（Pagination.justifiedSlice）；绘制统一用 Start，
    // 避免平台再把词间空格拉伸一次（切片最后一行会被当成段尾、平台本就不拉伸）。
    val drawStyle = if (bodyStyle.textAlign == TextAlign.Justify) bodyStyle.copy(textAlign = TextAlign.Start) else bodyStyle
    Column(modifier = modifier.fillMaxSize()) {
        page.heading?.let {
            Text(
                text = it,
                style = headingStyle,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reader_heading")
            )
            Spacer(Modifier.height(titleGap))
        }
        page.items.forEachIndexed { i, item ->
            // 与分页的 gap 规则一致：页内已有内容时的段首前加段间距（页顶、标题后的第一段、图片前不加）。
            if (i > 0 && item is PageItem.Text) Spacer(Modifier.height(paragraphGap))
            when (item) {
                is PageItem.Text -> Text(
                    text = item.text,
                    style = if (item.indentFirstLine) drawStyle.copy(textIndent = ReaderParagraphIndent) else drawStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reader_page")
                )
                is PageItem.Image -> EpubImage(
                    book = book,
                    store = store,
                    src = item.src,
                    alt = item.alt,
                    widthPx = item.widthPx,
                    heightPx = item.heightPx,
                    background = lerp(paperColor, theme.ink, 0.06f),
                    contentColor = theme.muted,
                    cache = imageCache,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** EPUB 插图：按排版算好的显示尺寸渲染；解码走 IO 线程并按 src 缓存位图。 */
@Composable
private fun EpubImage(
    book: BookMeta,
    store: LibraryStore,
    src: String,
    alt: String,
    widthPx: Int,
    heightPx: Int,
    background: Color,
    contentColor: Color,
    cache: SnapshotStateMap<String, ImageBitmap>,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val bitmap = cache[src]
    val sizeModifier = with(density) { Modifier.size(widthPx.toDp(), heightPx.toDp()) }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = alt,
                contentScale = ContentScale.Fit,
                modifier = sizeModifier.testTag("reader_image"),
            )
        } else {
            Box(
                modifier = sizeModifier
                    .background(background)
                    .testTag("reader_image_loading"),
                contentAlignment = Alignment.Center,
            ) {
                if (alt.isNotEmpty()) {
                    Text(
                        text = alt,
                        style = ReaderMutedStyle.copy(color = contentColor),
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
            LaunchedEffect(src) {
                val data = withContext(Dispatchers.IO) { store.readEpubImage(book.id, src) }
                val bmp = data?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }?.asImageBitmap()
                if (bmp != null) cache[src] = bmp
            }
        }
    }
}
