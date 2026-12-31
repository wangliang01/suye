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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.TextStyle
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import top.wlv587.suye.library.BookMeta
import top.wlv587.suye.library.LibraryStore
import top.wlv587.suye.reader.Bookmark
import top.wlv587.suye.reader.PageItem
import top.wlv587.suye.reader.ReadingProgress
import top.wlv587.suye.reader.ReaderChapter
import top.wlv587.suye.reader.ReaderMutedStyle
import top.wlv587.suye.reader.ReaderPage
import top.wlv587.suye.reader.ReaderParagraphIndent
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

private enum class ReaderPanel { NONE, SETTINGS, TOC, BOOKMARKS }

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
    var panel by remember { mutableStateOf(ReaderPanel.NONE) }
    // 翻页动画（横向滑动式）：当前页与相邻页始终相隔一整页宽。
    // 拖动时两页跟随手指；松手或点击后用 spring 把两页一起滑到位，动画结束后才提交 pageIndex。
    val scope = rememberCoroutineScope()
    val animOffset = remember { Animatable(0f) }
    var animBase by remember { mutableIntStateOf(-1) }
    var animTarget by remember { mutableIntStateOf(-1) }
    var dragDelta by remember { mutableFloatStateOf(0f) }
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
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.paper)
            .testTag("reader_root")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 24.dp, top = 40.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(50))
                    .background(theme.ink.copy(alpha = 0.09f))
                    .clickable(interactionSource = null, indication = null, onClick = onBack)
                    .padding(start = 12.dp, end = 16.dp, top = 9.dp, bottom = 9.dp)
                    .testTag("reader_back"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Canvas(modifier = Modifier.size(width = 8.dp, height = 14.dp)) {
                    val stroke = 2.dp.toPx()
                    val tip = Offset(0f, size.height * 0.5f)
                    drawLine(theme.ink, Offset(size.width, size.height * 0.1f), tip, strokeWidth = stroke, cap = StrokeCap.Round)
                    drawLine(theme.ink, tip, Offset(size.width, size.height * 0.9f), strokeWidth = stroke, cap = StrokeCap.Round)
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = displayTitle(book.title),
                    style = ReaderMutedStyle.copy(color = theme.ink.copy(alpha = 0.86f), fontSize = 14.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val density = LocalDensity.current
            val bodyStyle = settings.bodyStyle(theme)
            val headingStyle = settings.headingStyle(theme)
            val titleGap = settings.titleGapDp()
            val contentTop = 24.dp
            val contentBottom = 44.dp
            val widthPx = constraints.maxWidth - with(density) { (settings.marginDp * 2).dp.roundToPx() }
            val heightPx = constraints.maxHeight - with(density) { (contentTop + contentBottom).roundToPx() }
            val dimCache = remember(book.id) { HashMap<String, Pair<Int, Int>>() }
            val imageSize: (String) -> Pair<Int, Int>? = { src ->
                dimCache[src] ?: store.epubImageSize(book.id, src)?.also { dimCache[src] = it }
            }
            // 分批分页：首章同步分完（首屏立即可见），其余章节每批 16 章、批间 yield 让出主线程。
            // 10MB / 372 章的书：首屏在首章分完时可见，约 2.8 万页在约 3s 内补齐（页表只追加，已显示的页号不变）。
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
            )
            val firstPages = remember(chapters, widthPx, heightPx, settings) {
                if (chapters.isEmpty()) emptyList() else paginateBatch(0, 1)
            }
            var pages by remember(chapters, widthPx, heightPx, settings) { mutableStateOf(firstPages) }
            var pagesComplete by remember(chapters, widthPx, heightPx, settings) {
                mutableStateOf(chapters.size <= 1)
            }
            LaunchedEffect(chapters, widthPx, heightPx, settings) {
                pageIndex = -1 // 重新分页后按 anchor（当前阅读位置）定位
                if (chapters.size > 1) {
                    val acc = firstPages.toMutableList()
                    var next = 1
                    while (next < chapters.size) {
                        val end = minOf(next + 16, chapters.size)
                        acc += paginateBatch(next, end)
                        pages = acc.toList()
                        next = end
                        if (next >= chapters.size) pagesComplete = true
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
            val dragThreshold = with(density) { 56.dp.toPx() }
            val turnWidthPx = constraints.maxWidth
            val turning = animBase >= 0
            val turnTo: (Int) -> Unit = { target ->
                val clamped = target.coerceIn(0, pages.lastIndex)
                if (!turning && pages.isNotEmpty() && clamped != index) {
                    val from = index
                    val step = (clamped - from).toFloat()
                    scope.launch {
                        animOffset.snapTo(0f)
                        animBase = from
                        animTarget = clamped
                        animOffset.animateTo(-step * turnWidthPx, spring(dampingRatio = 0.85f, stiffness = 420f))
                        pageIndex = clamped
                        anchor = ReadingProgress(pages[clamped].chapterIndex, pages[clamped].startOffset)
                        animBase = -1
                        animTarget = -1
                        animOffset.snapTo(0f)
                    }
                }
            }
            val releaseDrag: () -> Unit = {
                val delta = dragDelta
                if (!turning && pages.isNotEmpty()) {
                    val clamped = when {
                        delta <= -dragThreshold -> (index + 1).coerceAtMost(pages.lastIndex)
                        delta >= dragThreshold -> (index - 1).coerceAtLeast(0)
                        else -> index
                    }
                    if (clamped != index) {
                        val step = (clamped - index).toFloat()
                        scope.launch {
                            animOffset.snapTo(delta)
                            dragDelta = 0f
                            animBase = index
                            animTarget = clamped
                            animOffset.animateTo(-step * turnWidthPx, spring(dampingRatio = 0.85f, stiffness = 420f))
                            pageIndex = clamped
                            animBase = -1
                            animTarget = -1
                            animOffset.snapTo(0f)
                        }
                    } else {
                        scope.launch {
                            animOffset.snapTo(delta)
                            dragDelta = 0f
                            animOffset.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 420f))
                        }
                    }
                } else {
                    dragDelta = 0f
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = settings.marginDp.dp, end = settings.marginDp.dp, top = contentTop, bottom = contentBottom)
                    .testTag("reader_content")
                    .draggable(
                        state = rememberDraggableState { delta ->
                            if (!turning) dragDelta += delta
                        },
                        orientation = Orientation.Horizontal,
                        onDragStarted = { dragDelta = 0f },
                        onDragStopped = { releaseDrag() }
                    )
            ) {
                if (pages.isEmpty()) {
                    Text("没有可显示的内容", style = bodyStyle)
                } else {
                    val currentPage = pages[index]
                    val neighbor = when {
                        !turning && dragDelta < 0f -> pages.getOrNull(index + 1)
                        !turning && dragDelta > 0f -> pages.getOrNull(index - 1)
                        else -> null
                    }
                    when {
                        turning -> {
                            // 动画中：旧页（animBase）在左/右，新页（animTarget）紧随其后，两页同步平移。
                            val basePage = pages[animBase]
                            val targetPage = pages[animTarget]
                            val step = (animTarget - animBase).toFloat()
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("reader_turn_from")
                                    .graphicsLayer { translationX = animOffset.value }
                            ) {
                                PageContent(
                                    page = basePage,
                                    book = book,
                                    store = store,
                                    bodyStyle = bodyStyle,
                                    headingStyle = headingStyle,
                                    titleGap = titleGap,
                                    theme = theme,
                                    imageCache = imageCache,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("reader_turn_to")
                                    .graphicsLayer { translationX = animOffset.value + step * turnWidthPx }
                            ) {
                                PageContent(
                                    page = targetPage,
                                    book = book,
                                    store = store,
                                    bodyStyle = bodyStyle,
                                    headingStyle = headingStyle,
                                    titleGap = titleGap,
                                    theme = theme,
                                    imageCache = imageCache,
                                )
                            }
                        }
                        neighbor != null -> {
                            // 拖动中：当前页跟随手指，相邻页从另一侧滑入。
                            val sign = if (dragDelta < 0f) 1f else -1f
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("reader_turn_to")
                                    .graphicsLayer { translationX = dragDelta + sign * turnWidthPx }
                            ) {
                                PageContent(
                                    page = neighbor,
                                    book = book,
                                    store = store,
                                    bodyStyle = bodyStyle,
                                    headingStyle = headingStyle,
                                    titleGap = titleGap,
                                    theme = theme,
                                    imageCache = imageCache,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("reader_turn_from")
                                    .graphicsLayer { translationX = dragDelta }
                            ) {
                                PageContent(
                                    page = currentPage,
                                    book = book,
                                    store = store,
                                    bodyStyle = bodyStyle,
                                    headingStyle = headingStyle,
                                    titleGap = titleGap,
                                    theme = theme,
                                    imageCache = imageCache,
                                )
                            }
                        }
                        else -> {
                            PageContent(
                                page = currentPage,
                                book = book,
                                store = store,
                                bodyStyle = bodyStyle,
                                headingStyle = headingStyle,
                                titleGap = titleGap,
                                theme = theme,
                                imageCache = imageCache,
                                modifier = Modifier.graphicsLayer { translationX = animOffset.value },
                            )
                        }
                    }
                    Row(modifier = Modifier.matchParentSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("reader_prev")
                                .clickable(interactionSource = null, indication = null) { turnTo(index - 1) }
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("reader_menu")
                                .pointerInput(Unit) { detectTapGestures { panel = ReaderPanel.SETTINGS } }
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("reader_next")
                                .clickable(interactionSource = null, indication = null) { turnTo(index + 1) }
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, bottom = 16.dp)
                    .testTag("reader_footer"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val mutedStyle = ReaderMutedStyle.copy(color = theme.muted)
                if (pages.isNotEmpty()) {
                    Text(
                        text = "${index + 1}/${pages.size}",
                        style = mutedStyle,
                        modifier = Modifier.testTag("reader_page_indicator")
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(text = rememberClockText(), style = mutedStyle)
                Spacer(Modifier.width(6.dp))
                BatteryIcon(level = rememberBatteryLevel(), color = theme.muted)
            }
            if (panel != ReaderPanel.NONE) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color(0x55000000))
                        .clickable(interactionSource = null, indication = null) { panel = ReaderPanel.NONE }
                        .testTag("typo_scrim")
                )
                when (panel) {
                    ReaderPanel.SETTINGS -> TypographyPanel(
                        settings = settings,
                        theme = theme,
                        onChange = { updated ->
                            settings = updated
                            saveTypography(context, updated)
                        },
                        onThemeChange = { updated ->
                            theme = updated
                            ReaderTheme.save(context, updated)
                        },
                        onOpenToc = { panel = ReaderPanel.TOC },
                        onOpenBookmarks = { panel = ReaderPanel.BOOKMARKS },
                        onClose = { panel = ReaderPanel.NONE },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                    ReaderPanel.TOC -> TocPanel(
                        chapters = chapters,
                        currentChapter = if (pages.isEmpty()) -1 else pages[index].chapterIndex,
                        theme = theme,
                        onSelect = { chapterIdx ->
                            val target = pages.indexOfFirst { it.chapterIndex == chapterIdx }
                            if (target >= 0) {
                                pageIndex = target
                                anchor = ReadingProgress(pages[target].chapterIndex, pages[target].startOffset)
                            } else {
                                // 分页还没补到这一章：记下锚点，补到后自动定位过去
                                pageIndex = -1
                                anchor = ReadingProgress(chapterIdx, 0)
                            }
                            panel = ReaderPanel.NONE
                        },
                        onClose = { panel = ReaderPanel.NONE },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                    ReaderPanel.BOOKMARKS -> BookmarkPanel(
                        bookmarks = bookmarks,
                        chapters = chapters,
                        pages = pages,
                        pageIndex = index,
                        theme = theme,
                        onToggleCurrent = {
                            val page = pages.getOrNull(index)
                            if (page != null) {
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
                        },
                        onSelect = { mark ->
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
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                    ReaderPanel.NONE -> Unit
                }
            }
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
        color = theme.panel,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        shadowElevation = 12.dp,
    ) {
        Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp)) {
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
                PanelButton("完成", "typo_close", theme, onClick = onClose)
            }
            Spacer(Modifier.height(4.dp))
            PanelRow("主题", theme) {
                ReaderTheme.entries.forEach { t ->
                    PanelButton(t.label, "theme_${t.name.lowercase()}", theme, checked = t == theme) {
                        onThemeChange(t)
                    }
                }
            }
            PanelRow("字体", theme) {
                PanelButton(settings.font.label, "typo_font", theme) { onChange(settings.nextFont()) }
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
            PanelRow("对齐", theme) {
                PanelButton(settings.align.label, "typo_align_toggle", theme) { onChange(settings.nextAlign()) }
            }
        }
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
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("toc_panel"),
        color = theme.panel,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        shadowElevation = 12.dp,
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
            LazyColumn(modifier = Modifier.heightIn(max = 480.dp)) {
                itemsIndexed(chapters) { i, chapter ->
                    Text(
                        text = chapter.title,
                        color = theme.ink,
                        fontSize = 15.sp,
                        fontWeight = if (i == currentChapter) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toc_item_$i")
                            .clickable(interactionSource = null, indication = null) { onSelect(i) }
                            .padding(vertical = 14.dp)
                    )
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
        color = theme.panel,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        shadowElevation = 12.dp,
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
            .padding(vertical = 6.dp),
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
            .width(44.dp)
            .testTag(tag)
    )
}

@Composable
private fun PanelButton(
    label: String,
    tag: String,
    theme: ReaderTheme,
    checked: Boolean? = null,
    onClick: () -> Unit,
) {
    val isChecked = checked == true
    Box(
        modifier = Modifier
            .testTag(tag)
            .background(if (isChecked) theme.ink else theme.button, RoundedCornerShape(8.dp))
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .then(if (checked != null) Modifier.semantics { selected = checked } else Modifier)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(label, color = if (isChecked) theme.paper else theme.ink, fontSize = 14.sp)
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

/** 一页的内容（章首标题 + 文本段落 + 插图），供翻页动画的旧页/新页复用。 */
@Composable
private fun PageContent(
    page: ReaderPage,
    book: BookMeta,
    store: LibraryStore,
    bodyStyle: TextStyle,
    headingStyle: TextStyle,
    titleGap: Dp,
    theme: ReaderTheme,
    imageCache: SnapshotStateMap<String, ImageBitmap>,
    modifier: Modifier = Modifier,
) {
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
        page.items.forEach { item ->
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
