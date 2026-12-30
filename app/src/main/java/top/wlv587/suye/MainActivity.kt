package top.wlv587.suye

import android.app.Activity
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import top.wlv587.suye.library.BookMeta
import top.wlv587.suye.library.LibraryStore
import top.wlv587.suye.reader.ReaderBodyInset
import top.wlv587.suye.reader.ReaderBodyStyle
import top.wlv587.suye.reader.ReaderColors
import top.wlv587.suye.reader.ReaderHeadingStyle
import top.wlv587.suye.reader.ReaderMutedStyle
import top.wlv587.suye.reader.ReaderTitleGap
import top.wlv587.suye.reader.paginateChapters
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
            runCatching { store.importTxt(uri) }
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
                onBookClick = { openBookId = it.id }
            )
        } else {
            ReaderScreen(book = book, store = store, onBack = { openBookId = null })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookshelfScreen(
    books: List<BookMeta>,
    onImportClick: () -> Unit,
    onBookClick: (BookMeta) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("素页") })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onImportClick, modifier = Modifier.testTag("import_fab")) {
                Text("导入")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (books.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("书架空空如也", style = MaterialTheme.typography.titleMedium)
                    Text("导入一本 TXT 或 EPUB 开始阅读", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize().testTag("book_list")) {
                    items(books, key = { it.id }) { book ->
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onBookClick(book) }
                                .testTag("book_item_${book.id}")
                                .padding(horizontal = 20.dp, vertical = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReaderScreen(book: BookMeta, store: LibraryStore, onBack: () -> Unit) {
    val chapters = remember(book.id) {
        runCatching { store.readChapters(book.id) }.getOrDefault(emptyList())
    }
    val measurer = rememberTextMeasurer()
    var pageIndex by remember(book.id) { mutableIntStateOf(0) }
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
            .background(ReaderColors.paper)
            .testTag("reader_root")
    ) {
        Box(
            modifier = Modifier
                .padding(start = 24.dp, end = 24.dp, top = 56.dp)
                .clickable(interactionSource = null, indication = null, onClick = onBack)
                .testTag("reader_back")
        ) {
            Text(text = "‹  ${book.title}", style = ReaderMutedStyle)
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val density = LocalDensity.current
            val widthPx = constraints.maxWidth - with(density) { 56.dp.roundToPx() }
            val heightPx = constraints.maxHeight - with(density) { (84 + 44).dp.roundToPx() }
            val pages = remember(chapters, widthPx, heightPx) {
                paginateChapters(
                    chapters = chapters,
                    measurer = measurer,
                    widthPx = widthPx,
                    heightPx = heightPx,
                    bodyStyle = ReaderBodyStyle,
                    headingStyle = ReaderHeadingStyle,
                    bodyInsetPx = with(density) { ReaderBodyInset.roundToPx() },
                    titleGapPx = with(density) { ReaderTitleGap.roundToPx() },
                )
            }
            val index = if (pages.isEmpty()) 0 else pageIndex.coerceIn(0, pages.lastIndex)
            val dragThreshold = with(density) { 56.dp.toPx() }
            val dragTotal = remember { mutableFloatStateOf(0f) }
            val turnTo: (Int) -> Unit = { target -> pageIndex = target.coerceIn(0, pages.lastIndex) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 28.dp, end = 28.dp, top = 84.dp, bottom = 44.dp)
                    .testTag("reader_content")
                    .draggable(
                        state = rememberDraggableState { delta -> dragTotal.floatValue += delta },
                        orientation = Orientation.Horizontal,
                        onDragStarted = { dragTotal.floatValue = 0f },
                        onDragStopped = { _ ->
                            if (dragTotal.floatValue <= -dragThreshold) turnTo(index + 1)
                            else if (dragTotal.floatValue >= dragThreshold) turnTo(index - 1)
                            dragTotal.floatValue = 0f
                        }
                    )
            ) {
                if (pages.isEmpty()) {
                    Text("没有可显示的内容", style = ReaderBodyStyle)
                } else {
                    val page = pages[index]
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (page.heading != null) {
                            Text(
                                text = page.heading,
                                style = ReaderHeadingStyle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reader_heading")
                            )
                            Spacer(Modifier.height(ReaderTitleGap))
                        }
                        Text(
                            text = page.text,
                            style = ReaderBodyStyle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = ReaderBodyInset)
                                .testTag("reader_page")
                        )
                    }
                    Row(modifier = Modifier.matchParentSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("reader_prev")
                                .clickable(interactionSource = null, indication = null) { turnTo(index - 1) }
                        )
                        Spacer(Modifier.weight(1f).fillMaxHeight())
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
                if (pages.isNotEmpty()) {
                    Text(
                        text = "${index + 1}/${pages.size}",
                        style = ReaderMutedStyle,
                        modifier = Modifier.testTag("reader_page_indicator")
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(text = rememberClockText(), style = ReaderMutedStyle)
                Spacer(Modifier.width(6.dp))
                BatteryIcon(level = rememberBatteryLevel(), color = ReaderColors.muted)
            }
        }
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
