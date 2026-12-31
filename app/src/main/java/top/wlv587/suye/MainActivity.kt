package top.wlv587.suye

import android.app.Activity
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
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
import kotlin.math.floor
import kotlin.math.roundToInt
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
            ReaderScreen(book = book, store = store, onBack = { openBookId = null })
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
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${book.format.uppercase()} · ${progress?.let { "读到第 ${it.chapterIndex + 1} 章" } ?: "未读"}",
            color = ShelfMuted,
            fontSize = 11.sp,
            maxLines = 1,
        )
    }
}

/** 排版封面：纸色由书名稳定散列，宋体书名居中，细线内框 + 右下角朱砂「素」印。 */
@Composable
private fun BookCover(book: BookMeta) {
    val tone = remember(book.title) { CoverTones[(book.title.hashCode() and 0x7fffffff) % CoverTones.size] }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.72f)
            .shadow(3.dp, RoundedCornerShape(6.dp))
            .clip(RoundedCornerShape(6.dp))
            .background(tone)
    ) {
        val titleSize = remember(book.title, maxWidth) { coverTitleSize(book.title, maxWidth.value - 28f) }
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(7.dp)
                .border(1.dp, ShelfInk.copy(alpha = 0.2f), RoundedCornerShape(2.dp))
        )
        Text(
            text = book.title,
            color = ShelfInk,
            fontSize = titleSize.sp,
            lineHeight = (titleSize * 1.4f).sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Serif,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 14.dp),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
                .size(18.dp)
                .background(ShelfSeal, RoundedCornerShape(2.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text("素", color = ShelfPaper, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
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

private enum class ReaderPanel { NONE, TOOLBAR, SETTINGS, TOC, BOOKMARKS }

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
    // 记住切到夜间前的明亮主题，点「日间/护眼」一键切回原来的明亮底色。
    var lastLightTheme by remember { mutableStateOf(if (theme == ReaderTheme.NIGHT) ReaderTheme.EYE else theme) }
    var panel by remember { mutableStateOf(ReaderPanel.NONE) }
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
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
    }
    // 沉浸态隐藏系统栏；呼出工具栏或子面板时平滑恢复状态栏，并按主题同步浅色/深色状态栏图标。
    LaunchedEffect(panel, theme) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = theme != ReaderTheme.NIGHT
        if (panel == ReaderPanel.NONE) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
    }
    BackHandler(enabled = panel != ReaderPanel.NONE) {
        panel = ReaderPanel.NONE
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.paper)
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
                val pageShadow = Color.Black.copy(alpha = if (theme == ReaderTheme.NIGHT) 0.45f else 0.16f)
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

            // 遮罩：按当前主题取墨色（夜间取纯黑），顶部弱、靠近面板处强，做渐变强度曲线；进度与面板位移同一 240ms 曲线。
            val scrimProgress by animateFloatAsState(
                targetValue = if (overlayVisible) 1f else 0f,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                label = "reader_scrim_progress"
            )
            val scrimTint = if (theme == ReaderTheme.NIGHT) Color.Black else theme.ink
            val scrimTop = (if (panel == ReaderPanel.TOOLBAR) 0.05f else 0.08f) * scrimProgress
            val scrimBottom = (if (panel == ReaderPanel.TOOLBAR) 0.10f else 0.18f) * scrimProgress

            // 纯垂直滑动骨架：顶栏（含阅读态标题）从上方滑入/滑出，底部工具栏与面板从下方滑入/滑出；无 fade，240ms 无过冲曲线，可中途打断。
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

            // 只在遮罩可见（含 240ms 收起过程）时进入组合：阅读态不留全屏无障碍节点，避免遮挡正文句柄。
            if (scrimProgress > 0f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    scrimTint.copy(alpha = scrimTop),
                                    scrimTint.copy(alpha = scrimBottom),
                                )
                            )
                        )
                        .clickable(
                            enabled = overlayVisible,
                            interactionSource = null,
                            indication = null
                        ) { panel = ReaderPanel.NONE }
                        .testTag("typo_scrim")
                )
            }

            AnimatedVisibility(
                visible = overlayVisible,
                enter = topEnter,
                exit = topExit,
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                ReaderTopOverlayBar(
                    theme = theme,
                    bookmarked = isCurrentBookmarked,
                    onBack = onBack,
                    onToggleBookmark = { toggleCurrentBookmark() },
                    onOpenBookmarks = { panel = ReaderPanel.BOOKMARKS },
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
                    lastLightTheme = lastLightTheme,
                    onPrevChapter = { jumpToChapter(currentChapter - 1) },
                    onNextChapter = { jumpToChapter(currentChapter + 1) },
                    onJumpPage = { jumpToPage(it) },
                    onOpenToc = { panel = ReaderPanel.TOC },
                    onToggleNight = {
                        val updated = if (theme == ReaderTheme.NIGHT) lastLightTheme else ReaderTheme.NIGHT
                        theme = updated
                        ReaderTheme.save(context, updated)
                    },
                    onOpenSettings = { panel = ReaderPanel.SETTINGS },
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
                    onChange = { updated ->
                        settings = updated
                        saveTypography(context, updated)
                    },
                    onThemeChange = { updated ->
                        theme = updated
                        if (updated != ReaderTheme.NIGHT) lastLightTheme = updated
                        ReaderTheme.save(context, updated)
                    },
                    onOpenToc = { panel = ReaderPanel.TOC },
                    onOpenBookmarks = { panel = ReaderPanel.BOOKMARKS },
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
                    chapters = chapters,
                    currentChapter = currentChapter,
                    theme = theme,
                    onSelect = { chapterIdx ->
                        jumpToChapter(chapterIdx)
                        panel = ReaderPanel.NONE
                    },
                    onClose = { panel = ReaderPanel.NONE },
                )
            }

            AnimatedVisibility(
                visible = panel == ReaderPanel.BOOKMARKS,
                enter = bottomEnter,
                exit = bottomExit,
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                BookmarkPanel(
                    bookmarks = bookmarks,
                    chapters = chapters,
                    pages = pages,
                    pageIndex = index,
                    theme = theme,
                    onToggleCurrent = { toggleCurrentBookmark() },
                    onSelect = { mark ->
                        animJob?.cancel()
                        turnTarget = -1
                        offset = 0f
                        pageIndex = -1
                        anchor = ReadingProgress(mark.chapterIndex, mark.offset)
                        panel = ReaderPanel.NONE
                    },
                    onDelete = { i ->
                        val updated = bookmarks.filterIndexed { j, _ -> j != i }
                        bookmarks = updated
                        saveBookmarks(context, book.id, updated)
                    },
                    onClose = { panel = ReaderPanel.NONE },
                )
            }
        }
}

/** 面板/顶栏与纸底的 1dp 融边描线颜色：同色系墨色低饱和，夜间略提亮以保持轮廓。 */
private fun ReaderTheme.seamColor(): Color =
    ink.copy(alpha = if (this == ReaderTheme.NIGHT) 0.18f else 0.08f)

/** 菜单态覆层顶栏：高对比度纯返回箭头 + 本地图标（切换当前页书签、打开书签列表）。 */
@Composable
private fun ReaderTopOverlayBar(
    theme: ReaderTheme,
    bookmarked: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenBookmarks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("reader_top_toolbar"),
        color = theme.paper,
        shadowElevation = 2.dp,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(42.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 48.dp, height = 42.dp)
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
                        .size(width = 44.dp, height = 42.dp)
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
                        .size(width = 44.dp, height = 42.dp)
                        .clickable(interactionSource = null, indication = null, onClick = onOpenBookmarks)
                        .semantics { contentDescription = "书签列表" }
                        .testTag("toolbar_bookmarks"),
                    contentAlignment = Alignment.Center,
                ) {
                    BookmarkListIcon(color = theme.ink)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(theme.seamColor())
            )
        }
    }
}

/** 菜单态底部三段式工具栏：进度行 → 上一章/进度滑块/下一章 → 目录/夜间/设置。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderToolbar(
    chapters: List<ReaderChapter>,
    pages: List<ReaderPage>,
    pageIndex: Int,
    currentChapter: Int,
    theme: ReaderTheme,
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
    val isNight = theme == ReaderTheme.NIGHT
    val themeToggleLabel = if (isNight) lastLightTheme.label else "夜间"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("reader_toolbar"),
        color = theme.paper,
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(theme.seamColor())
            )
            Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 18.dp)) {
                // 第一段：本地精简进度行（当前章名 + 页数 + 百分比）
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
                // 第二段：上一章 | 进度滑块 | 下一章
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
                            inactiveTrackColor = theme.ink.copy(alpha = 0.16f),
                            disabledThumbColor = theme.muted.copy(alpha = 0.4f),
                            disabledActiveTrackColor = theme.muted.copy(alpha = 0.25f),
                            disabledInactiveTrackColor = theme.ink.copy(alpha = 0.10f),
                        ),
                        thumb = {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(if (pages.size > 1) theme.ink else theme.muted.copy(alpha = 0.4f))
                                    .border(2.dp, theme.panel, CircleShape)
                            )
                        },
                        track = { state ->
                            val frac = state.value.coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(theme.ink.copy(alpha = if (pages.size > 1) 0.16f else 0.10f)),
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
                Spacer(Modifier.height(4.dp))
                // 第三段：目录 / 夜间（或日间·护眼） / 设置
                Row(modifier = Modifier.fillMaxWidth()) {
                    ToolbarActionItem("目录", "toolbar_toc", theme.ink, onOpenToc) {
                        TocMenuIcon(color = theme.ink)
                    }
                    ToolbarActionItem(themeToggleLabel, "toolbar_night_toggle", theme.ink, onToggleNight) {
                        if (isNight) SunIcon(color = theme.ink) else MoonIcon(color = theme.ink)
                    }
                    ToolbarActionItem("设置", "toolbar_settings", theme.ink, onOpenSettings) {
                        Text("Aa", color = theme.ink, fontSize = 17.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.Serif)
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.ToolbarActionItem(
    label: String,
    tag: String,
    color: Color,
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
        Text(text = label, color = color, fontSize = 12.sp)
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
private fun TocMenuIcon(color: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val stroke = 1.7.dp.toPx()
        drawLine(color, Offset(2f, size.height * 0.24f), Offset(size.width - 2f, size.height * 0.24f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(2f, size.height * 0.52f), Offset(size.width - 2f, size.height * 0.52f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(2f, size.height * 0.80f), Offset(size.width * 0.65f, size.height * 0.80f), strokeWidth = stroke, cap = StrokeCap.Round)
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

@Composable
private fun TypographyPanel(
    settings: TypographySettings,
    theme: ReaderTheme,
    onChange: (TypographySettings) -> Unit,
    onThemeChange: (ReaderTheme) -> Unit,
    onOpenToc: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("typography_panel"),
        color = theme.paper,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, theme.seamColor()),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 40.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "排版设置",
                    color = theme.ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                PanelButton("书签", "bookmark_button", theme, onClick = onOpenBookmarks)
                Spacer(Modifier.width(8.dp))
                PanelButton("目录", "toc_button", theme, onClick = onOpenToc)
                Spacer(Modifier.width(8.dp))
                PanelButton("完成", "typo_close", theme, checked = true, onClick = onClose)
            }
            Spacer(Modifier.height(10.dp))
            // 实时预览：当前字体/字号/行距/边距/对齐/主题的组合效果，调哪项都直接看到。
            TypographyPreview(settings = settings, theme = theme)
            Spacer(Modifier.height(8.dp))
            PanelRow("主题", theme) {
                ReaderTheme.entries.forEach { t ->
                    PanelButton(t.label, "theme_${t.name.lowercase()}", theme, checked = t == theme) {
                        onThemeChange(t)
                    }
                }
            }
            PanelRow("字体", theme) {
                ReaderFont.entries.forEach { f ->
                    PanelButton(f.label, "typo_font_${f.name.lowercase()}", theme, checked = f == settings.font) {
                        onChange(settings.copy(font = f))
                    }
                }
            }
            PanelRow("对齐", theme) {
                ReaderAlign.entries.forEach { a ->
                    PanelButton(a.label, "typo_align_${a.name.lowercase()}", theme, checked = a == settings.align) {
                        onChange(settings.copy(align = a))
                    }
                }
            }
            PanelRow("字号", theme) {
                PanelButton("A-", "typo_size_dec", theme) { onChange(settings.stepSize(-1)) }
                PanelValue(settings.fontSizeSp.toString(), "typo_size_value", theme)
                PanelButton("A+", "typo_size_inc", theme) { onChange(settings.stepSize(1)) }
            }
            PanelRow("行距", theme) {
                PanelButton("−", "typo_lineheight_dec", theme) { onChange(settings.stepLineHeight(-1)) }
                PanelValue(settings.lineHeightLabel, "typo_lineheight_value", theme)
                PanelButton("+", "typo_lineheight_inc", theme) { onChange(settings.stepLineHeight(1)) }
            }
            PanelRow("边距", theme) {
                PanelButton("−", "typo_margin_dec", theme) { onChange(settings.stepMargin(-1)) }
                PanelValue(settings.marginDp.toString(), "typo_margin_value", theme)
                PanelButton("+", "typo_margin_inc", theme) { onChange(settings.stepMargin(1)) }
            }

            Spacer(Modifier.height(12.dp))

            // 覆盖式翻页在本地 v1 中是固定实现：这里只做面板结构补齐，其他样式置灰。
            Text(
                text = "翻页/手势",
                color = theme.muted,
                fontSize = 14.sp,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 6.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PanelButton("仿真", "typo_turn_sim", theme, enabled = false) { }
                PanelButton("覆盖", "typo_turn_cover", theme, checked = true, enabled = false) { }
                PanelButton("平移", "typo_turn_slide", theme, enabled = false) { }
                PanelButton("上下", "typo_turn_updown", theme, enabled = false) { }
                PanelButton("无动画", "typo_turn_none", theme, enabled = false) { }
            }
            Text(
                text = "滑动：左右 1/3 切页；中间 1/3 打开工具栏",
                color = theme.muted,
                fontSize = 12.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            )

            PanelRow("自动阅读", theme) {
                PanelButton("本地 v1 暂不启用", "typo_auto_read_disabled", theme, enabled = false) { }
            }
            PanelRow("更多/版面细节", theme) {
                PanelButton("评论设置", "typo_comments_disabled", theme, enabled = false) { }
                PanelButton("更多 >", "typo_more_disabled", theme, enabled = false) { }
            }
        }
    }
}

/** 排版设置面板顶部的实时预览：按当前设置渲染一小段正文（含段首缩进与段间距）。 */
@Composable
private fun TypographyPreview(settings: TypographySettings, theme: ReaderTheme) {
    val previewStyle = settings.bodyStyle(theme)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(theme.panel)
            .border(1.dp, theme.seamColor(), RoundedCornerShape(14.dp))
            .padding(horizontal = settings.marginDp.dp, vertical = 12.dp)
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

@Composable
private fun TocPanel(
    chapters: List<ReaderChapter>,
    currentChapter: Int,
    theme: ReaderTheme,
    onSelect: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(currentChapter, chapters.size) {
        if (chapters.isNotEmpty()) {
            val idx = currentChapter.coerceIn(0, chapters.lastIndex)
            listState.animateScrollToItem(idx)
        }
    }

    val selectedBg = if (theme == ReaderTheme.NIGHT) theme.ink.copy(alpha = 0.16f) else theme.ink.copy(alpha = 0.07f)
    val selectedBar = if (theme == ReaderTheme.NIGHT) theme.ink.copy(alpha = 0.45f) else theme.ink.copy(alpha = 0.28f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("toc_panel"),
        color = theme.paper,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, theme.seamColor()),
    ) {
        Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "目录",
                    color = theme.ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                PanelButton("完成", "toc_close", theme, onClick = onClose)
            }
            Spacer(Modifier.height(4.dp))

            LazyColumn(
                state = listState,
                modifier = Modifier.heightIn(max = 480.dp)
            ) {
                itemsIndexed(chapters) { i, chapter ->
                    val selected = i == currentChapter

                    val title = chapter.title
                    val idx = title.indexOf("章")
                    val numPart = if (idx >= 0) title.substring(0, idx + 1) else ""
                    val restPart = if (idx >= 0) title.substring(idx + 1) else title

                    val numberColor = if (selected) theme.ink.copy(alpha = 0.75f) else theme.muted
                    val titleColor = if (selected) theme.ink else theme.ink.copy(alpha = 0.92f)

                    val annotated = buildAnnotatedString {
                        if (numPart.isNotEmpty()) {
                            withStyle(
                                SpanStyle(
                                    color = numberColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                )
                            ) {
                                append(numPart)
                            }
                        }
                        withStyle(
                            SpanStyle(
                                color = titleColor,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                            )
                        ) {
                            append(restPart)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) selectedBg else Color.Transparent)
                            .clickable(interactionSource = null, indication = null) { onSelect(i) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(28.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (selected) selectedBar else Color.Transparent)
                        )
                        Spacer(Modifier.width(10.dp))

                        Text(
                            text = annotated,
                            color = theme.ink,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("toc_item_$i"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmarkPanel(
    bookmarks: List<Bookmark>,
    chapters: List<ReaderChapter>,
    pages: List<ReaderPage>,
    pageIndex: Int,
    theme: ReaderTheme,
    onToggleCurrent: () -> Unit,
    onSelect: (Bookmark) -> Unit,
    onDelete: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val marked = bookmarks.any {
        resolvePageIndex(pages, ReadingProgress(it.chapterIndex, it.offset)) == pageIndex
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("bookmark_panel"),
        color = theme.paper,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, theme.seamColor()),
    ) {
        Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "书签",
                    color = theme.ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                PanelButton(
                    label = if (marked) "取消当前页" else "添加当前页",
                    tag = "bookmark_toggle",
                    theme = theme,
                    onClick = onToggleCurrent,
                )
                Spacer(Modifier.width(8.dp))
                PanelButton("完成", "bookmark_close", theme, onClick = onClose)
            }
            Spacer(Modifier.height(4.dp))
            if (bookmarks.isEmpty()) {
                Text(
                    text = "还没有书签",
                    color = theme.muted,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 480.dp)) {
                    itemsIndexed(bookmarks) { i, mark ->
                        val target = resolvePageIndex(pages, ReadingProgress(mark.chapterIndex, mark.offset))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bookmark_item_$i")
                                .clickable(interactionSource = null, indication = null) { onSelect(mark) }
                                .padding(vertical = 8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = chapters.getOrNull(mark.chapterIndex)?.title ?: "",
                                    color = theme.ink,
                                    fontSize = 15.sp,
                                )
                                Text(
                                    text = "第 ${target + 1} 页",
                                    color = theme.muted,
                                    fontSize = 12.sp,
                                )
                            }
                            PanelButton("删除", "bookmark_delete_$i", theme) { onDelete(i) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelRow(label: String, theme: ReaderTheme, controls: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = theme.muted, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = controls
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

/** 面板按钮：统一 36dp 高、圆角 18dp；选中态为墨色底。`checked == null` 表示普通按钮。 */
@Composable
private fun PanelButton(
    label: String,
    tag: String,
    theme: ReaderTheme,
    checked: Boolean? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val isChecked = checked == true
    val bg = if (isChecked) theme.ink else theme.button
    val textColor = if (isChecked) theme.paper else theme.ink
    // 置灰禁用项降透明度；当前固定的选中项保持正常对比度。
    val alpha = if (enabled || isChecked) 1f else 0.55f

    Box(
        modifier = Modifier
            .testTag(tag)
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(bg.copy(alpha = alpha))
            .clickable(
                enabled = enabled,
                interactionSource = null,
                indication = null,
                onClick = onClick
            )
            .then(if (checked != null) Modifier.semantics { selected = checked } else Modifier)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = textColor.copy(alpha = alpha),
            fontSize = 14.sp,
        )
    }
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
    Box(modifier = modifier.fillMaxSize().background(theme.paper)) {
        // 顶部页眉（番茄沉浸态）：弱化色细箭头 + 本页所属章节标题，纯文字无胶囊；随本页一起滑走/滑入。
        // 菜单态时它被固定锚定的菜单顶栏整块盖住（顶栏高度 statusBarsPadding + 42dp + 1dp 线 > 页眉底 84dp）。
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
    imageCache: SnapshotStateMap<String, ImageBitmap>,
    modifier: Modifier = Modifier,
) {
    // 不透明纸色底：覆盖式翻页时上层页要能盖住下层页（否则两页文字透明叠在一起）。
    Column(modifier = modifier.fillMaxSize().background(theme.paper)) {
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
                    style = if (item.indentFirstLine) bodyStyle.copy(textIndent = ReaderParagraphIndent) else bodyStyle,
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
                    background = theme.panel,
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
