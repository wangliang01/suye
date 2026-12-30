package top.wlv587.suye

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import top.wlv587.suye.library.BookMeta
import top.wlv587.suye.library.LibraryStore
import top.wlv587.suye.reader.ReaderTextStyle
import top.wlv587.suye.reader.paginateChapters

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(book: BookMeta, store: LibraryStore, onBack: () -> Unit) {
    val chapters = remember(book.id) {
        runCatching { store.readChapters(book.id) }.getOrDefault(emptyList())
    }
    val measurer = rememberTextMeasurer()
    var pageIndex by remember(book.id) { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(book.title) },
                navigationIcon = {
                    TextButton(onClick = onBack, modifier = Modifier.testTag("reader_back")) {
                        Text("返回")
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            val widthPx = constraints.maxWidth
            val heightPx = constraints.maxHeight
            val pages = remember(chapters, widthPx, heightPx) {
                paginateChapters(chapters, measurer, widthPx, heightPx)
            }
            if (pages.isEmpty()) {
                Text("没有可显示的内容")
            } else {
                val index = pageIndex.coerceIn(0, pages.lastIndex)
                val dragThreshold = with(LocalDensity.current) { 56.dp.toPx() }
                val dragTotal = remember { mutableFloatStateOf(0f) }
                val turnTo: (Int) -> Unit = { target -> pageIndex = target.coerceIn(0, pages.lastIndex) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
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
                    Text(
                        text = pages[index].text,
                        style = ReaderTextStyle,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("reader_page")
                    )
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
        }
    }
}
