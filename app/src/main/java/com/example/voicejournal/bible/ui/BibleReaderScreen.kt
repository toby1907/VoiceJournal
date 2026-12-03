package com.example.voicejournal.bible.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import android.content.Context
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.voicejournal.bible.data.BibleBookmark
import com.example.voicejournal.bible.data.BibleHighlightColor
import com.example.voicejournal.bible.data.BibleTranslation
import com.example.voicejournal.bible.data.BibleVerse
import com.example.voicejournal.bible.domain.BibleBookCatalog
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun BibleReaderScreen(
    bookId: Int,
    chapter: Int,
    startVerse: Int = -1,
    endVerse: Int = -1,
    navController: NavController,
    viewModel: BibleViewModel = hiltViewModel()
) {
    val readerState by viewModel.readerState.collectAsState()
    val translations by viewModel.translations.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val localView = LocalView.current

    LaunchedEffect(bookId, chapter, startVerse, endVerse) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        val imm = localView.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(localView.windowToken, 0)
        viewModel.loadChapter(bookId, chapter, startVerse, endVerse)
    }

    val chapterBookmarks = remember(bookmarks, readerState.book.id, readerState.chapter) {
        bookmarks
            .filter { it.bookId == readerState.book.id && it.chapter == readerState.chapter }
            .associateBy { it.verse }
    }

    BibleReaderContent(
        state = readerState,
        translations = translations,
        chapterBookmarks = chapterBookmarks,
        fontScale = prefs.fontScale,
        onBack = { navController.popBackStack() },
        onPreviousChapter = { viewModel.goToPreviousChapter() },
        onNextChapter = { viewModel.goToNextChapter() },
        onSelectChapter = { ch -> viewModel.loadChapter(readerState.book.id, ch) },
        onToggleVerse = { verseNum -> viewModel.toggleVerseSelection(verseNum) },
        onToggleSplitScreen = { viewModel.toggleSplitScreen() },
        onSelectPrimaryTranslation = { viewModel.setPrimaryTranslation(it) },
        onSelectSplitTranslation = { viewModel.setSplitTranslation(it) },
        onSaveBookmark = { verse, color, note ->
            viewModel.saveBookmark(verse, color, note)
        },
        onOpenBookmarks = { navController.navigate(BibleRoutes.BOOKMARKS) },
        onOpenSearch = { navController.navigate(BibleRoutes.SEARCH) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BibleReaderContent(
    state: BibleReaderUiState,
    translations: List<BibleTranslation>,
    chapterBookmarks: Map<Int, BibleBookmark> = emptyMap(),
    fontScale: Float = 1.0f,
    onBack: () -> Unit,
    onPreviousChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onSelectChapter: (Int) -> Unit,
    onToggleVerse: (Int) -> Unit,
    onToggleSplitScreen: () -> Unit,
    onSelectPrimaryTranslation: (String) -> Unit,
    onSelectSplitTranslation: (String) -> Unit,
    onSaveBookmark: (BibleVerse, BibleHighlightColor, String) -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenSearch: () -> Unit
) {
    var showChaptersSheet by remember { mutableStateOf(false) }
    var showAddBookmarkSheet by remember { mutableStateOf(false) }

    val effectiveTranslations = remember(translations) {
        if (translations.isNotEmpty()) translations
        else listOf(
            BibleTranslation("WEB", "English (WEB)", "WEB", "English", "World English Bible"),
            BibleTranslation("KJV", "English (KJV)", "KJV", "English", "King James Version")
        )
    }

    val primaryListState = rememberLazyListState()
    val splitListState = rememberLazyListState()

    // Auto-scroll to linked verse (e.g. from tapping "john 2:3" in a Jorie note)
    LaunchedEffect(state.book.id, state.chapter, state.highlightedRange, state.primaryVerses.size) {
        val targetVerse = state.highlightedRange?.first ?: return@LaunchedEffect
        val idx = state.primaryVerses.indexOfFirst { it.verse == targetVerse }
        if (idx >= 0) {
            // +1 accounts for chapter title header in single-pane mode
            val listIndex = if (state.isSplitScreen) idx else idx + 1
            primaryListState.scrollToItem(listIndex.coerceAtLeast(0))
            if (state.isSplitScreen) {
                splitListState.scrollToItem(idx.coerceAtLeast(0))
            }
        }
    }

    // Synchronize bottom parallel pane with top pane scroll
    LaunchedEffect(state.isSplitScreen, primaryListState) {
        if (!state.isSplitScreen) return@LaunchedEffect
        snapshotFlow { primaryListState.firstVisibleItemIndex to primaryListState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (index, offset) ->
                if (state.splitVerses.isNotEmpty()) {
                    val safeIndex = index.coerceIn(0, (state.splitVerses.size - 1).coerceAtLeast(0))
                    splitListState.scrollToItem(safeIndex, offset)
                }
            }
    }

    val bookmarkTargetVerse: BibleVerse? = remember(state.selectedVerse, state.primaryVerses) {
        val selected = state.selectedVerse
        if (selected != null) {
            state.primaryVerses.firstOrNull { it.verse == selected }
        } else {
            state.primaryVerses.firstOrNull()
        }
    }

    val hasPrevChapter = BibleBookCatalog.previousChapter(state.book.id, state.chapter) != null
    val hasNextChapter = BibleBookCatalog.nextChapter(state.book.id, state.chapter) != null

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = BibleTheme.Background,
        topBar = {
            BibleTopBarContainer {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("bible_reader_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = BibleTheme.PrimaryUmber
                        )
                    }

                    if (state.isSplitScreen) {
                        Text(
                            text = "Parallel Reading",
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 4.dp)
                                .testTag("bible_parallel_title"),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = BibleTheme.PrimaryUmber
                            )
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    // Split-screen toggle button matching DetailScreen.png & SplitScreenReading.png
                    Surface(
                        onClick = onToggleSplitScreen,
                        shape = RoundedCornerShape(10.dp),
                        color = if (state.isSplitScreen) BibleTheme.PrimaryUmber else Color.Transparent,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("bible_split_toggle")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.ViewAgenda,
                                contentDescription = "Toggle Parallel Reading",
                                tint = if (state.isSplitScreen) Color.White else BibleTheme.PrimaryUmber,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(
                        onClick = {
                            if (bookmarkTargetVerse != null) {
                                showAddBookmarkSheet = true
                            }
                        },
                        modifier = Modifier.testTag("bible_add_bookmark_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Highlight and Bookmark",
                            tint = BibleTheme.PrimaryUmber
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = BibleTheme.BottomBarBackground,
                border = BorderStroke(0.5.dp, BibleTheme.DividerColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        onClick = onPreviousChapter,
                        enabled = hasPrevChapter,
                        shape = CircleShape,
                        color = if (hasPrevChapter) BibleTheme.SoftPeach else BibleTheme.MutedCream,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("bible_prev_chapter")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous chapter",
                                tint = if (hasPrevChapter) BibleTheme.PrimaryUmber else BibleTheme.TextMuted
                            )
                        }
                    }

                    Surface(
                        onClick = { showChaptersSheet = !showChaptersSheet },
                        shape = RoundedCornerShape(999.dp),
                        color = BibleTheme.SoftPeach,
                        modifier = Modifier.testTag("bible_chapter_picker_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${state.book.name} ${state.chapter}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = BibleTheme.PrimaryUmber
                                )
                            )
                            Icon(
                                imageVector = if (showChaptersSheet) {
                                    Icons.Default.KeyboardArrowDown
                                } else {
                                    Icons.Default.KeyboardArrowUp
                                },
                                contentDescription = "Choose chapter",
                                tint = BibleTheme.PrimaryUmber,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onNextChapter,
                        enabled = hasNextChapter,
                        shape = CircleShape,
                        color = if (hasNextChapter) BibleTheme.SoftPeach else BibleTheme.MutedCream,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("bible_next_chapter")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next chapter",
                                tint = if (hasNextChapter) BibleTheme.PrimaryUmber else BibleTheme.TextMuted
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BibleTheme.Background)
                .padding(innerPadding)
        ) {
            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = BibleTheme.PrimaryUmber)
                    }
                }

                state.error != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.error,
                            color = BibleTheme.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                state.isSplitScreen -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("bible_split_container")
                    ) {
                        // Top Parallel Pane
                        ParallelTranslationPane(
                            translationId = state.primaryTranslationId,
                            translations = effectiveTranslations,
                            verses = state.primaryVerses,
                            highlightedRange = state.highlightedRange,
                            chapterBookmarks = chapterBookmarks,
                            fontScale = fontScale,
                            listState = primaryListState,
                            onSelectTranslation = onSelectPrimaryTranslation,
                            onVerseClick = onToggleVerse,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("bible_split_top_pane")
                        )

                        // Warm horizontal split divider with center handle matching SplitScreenReading.png
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(BibleTheme.BottomBarBackground)
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            HorizontalDivider(color = BibleTheme.DividerColor)
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(BibleTheme.PrimaryUmber)
                            )
                        }

                        // Bottom Parallel Pane
                        ParallelTranslationPane(
                            translationId = state.splitTranslationId,
                            translations = effectiveTranslations,
                            verses = state.splitVerses,
                            highlightedRange = state.highlightedRange,
                            chapterBookmarks = chapterBookmarks,
                            fontScale = fontScale,
                            listState = splitListState,
                            onSelectTranslation = onSelectSplitTranslation,
                            onVerseClick = onToggleVerse,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("bible_split_bottom_pane")
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        state = primaryListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("bible_reader_verses_list"),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "chapter_heading") {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(bottom = 6.dp)
                            ) {
                                Text(
                                    text = "${state.book.name} ${state.chapter}",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = BibleTheme.TextPrimary
                                    ),
                                    modifier = Modifier.testTag("bible_reader_heading")
                                )
                                Text(
                                    text = "${state.book.name.uppercase()} ${state.chapter} · ${state.primaryTranslationId}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.8.sp,
                                        color = BibleTheme.PrimaryUmber
                                    )
                                )
                            }
                        }

                        items(
                            items = state.primaryVerses,
                            key = { "${it.translationId}_${it.verse}" }
                        ) { verse ->
                            val isHighlighted = state.highlightedRange?.contains(verse.verse) == true
                            val savedBookmark = chapterBookmarks[verse.verse]
                            BibleVerseRow(
                                verse = verse,
                                isHighlighted = isHighlighted,
                                savedHighlightColor = savedBookmark?.highlightColor,
                                fontScale = fontScale,
                                onClick = { onToggleVerse(verse.verse) },
                                modifier = Modifier.testTag("bible_verse_${verse.verse}")
                            )
                        }
                    }
                }
            }

            // Chapters Overlay Sheet matching DetailScreen_-_Chapters.png (keeps bottom chapter bar visible!)
            if (showChaptersSheet) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f))
                        .clickable { showChaptersSheet = false }
                ) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .clickable(enabled = false) {}
                            .testTag("bible_chapters_sheet"),
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                        color = BibleTheme.Background,
                        border = BorderStroke(1.dp, BibleTheme.WarmBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(top = 12.dp, bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .width(40.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(BibleTheme.TextSecondary.copy(alpha = 0.6f))
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Chapters · ${state.book.name}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = BibleTheme.TextPrimary
                                    )
                                )
                                Row {
                                    IconButton(
                                        onClick = {
                                            showChaptersSheet = false
                                            onOpenBookmarks()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.BookmarkBorder,
                                            contentDescription = "Bookmarks",
                                            tint = BibleTheme.PrimaryUmber
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            showChaptersSheet = false
                                            onOpenSearch()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = "Search",
                                            tint = BibleTheme.PrimaryUmber
                                        )
                                    }
                                }
                            }

                            val chapters = remember(state.book.chapterCount) {
                                (1..state.book.chapterCount).toList()
                            }
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(5),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 300.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(chapters, key = { it }) { chNum ->
                                    val isSelected = chNum == state.chapter
                                    Surface(
                                        onClick = {
                                            showChaptersSheet = false
                                            onSelectChapter(chNum)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) BibleTheme.PrimaryUmber else BibleTheme.SoftPeach,
                                        modifier = Modifier
                                            .aspectRatio(1.1f)
                                            .testTag("bible_chapter_tile_$chNum")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = chNum.toString(),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) Color.White else BibleTheme.TextPrimary
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Add Bookmark Overlay Sheet matching AddBookmarkScreen.png (keeps bottom chapter bar visible!)
            if (showAddBookmarkSheet && bookmarkTargetVerse != null) {
                val existing = chapterBookmarks[bookmarkTargetVerse.verse]
                AddBookmarkOverlaySheet(
                    verse = bookmarkTargetVerse,
                    initialColor = existing?.highlightColor ?: BibleHighlightColor.BLUE,
                    initialNote = existing?.note.orEmpty(),
                    onDismiss = { showAddBookmarkSheet = false },
                    onSave = { color, note ->
                        onSaveBookmark(bookmarkTargetVerse, color, note)
                        showAddBookmarkSheet = false
                    }
                )
            }
        }
    }
}

@Composable
private fun ParallelTranslationPane(
    translationId: String,
    translations: List<BibleTranslation>,
    verses: List<BibleVerse>,
    highlightedRange: IntRange?,
    chapterBookmarks: Map<Int, BibleBookmark>,
    fontScale: Float,
    listState: LazyListState,
    onSelectTranslation: (String) -> Unit,
    onVerseClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val activeTranslation = translations.firstOrNull { it.id == translationId }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box {
                Surface(
                    onClick = { menuExpanded = true },
                    shape = RoundedCornerShape(10.dp),
                    color = BibleTheme.SoftPeach
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${activeTranslation?.language ?: "English"} · $translationId",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = BibleTheme.TextPrimary
                            )
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Choose translation",
                            tint = BibleTheme.PrimaryUmber,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier.background(BibleTheme.Background)
                ) {
                    translations.forEach { t ->
                        DropdownMenuItem(
                            text = { Text(t.name, color = BibleTheme.TextPrimary) },
                            onClick = {
                                menuExpanded = false
                                onSelectTranslation(t.id)
                            }
                        )
                    }
                }
            }

            Text(
                text = "Synced",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = BibleTheme.TextSecondary
                )
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(
                items = verses,
                key = { "${it.translationId}_${it.verse}" }
            ) { verse ->
                val isHighlighted = highlightedRange?.contains(verse.verse) == true
                val savedBookmark = chapterBookmarks[verse.verse]
                BibleVerseRow(
                    verse = verse,
                    isHighlighted = isHighlighted,
                    savedHighlightColor = savedBookmark?.highlightColor,
                    fontScale = fontScale,
                    onClick = { onVerseClick(verse.verse) }
                )
            }
        }
    }
}

@Composable
private fun BibleVerseRow(
    verse: BibleVerse,
    isHighlighted: Boolean,
    savedHighlightColor: BibleHighlightColor?,
    fontScale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = when {
        savedHighlightColor != null -> savedHighlightColor
        isHighlighted -> BibleHighlightColor.BLUE
        else -> null
    }
    val palette = activeColor?.let { BibleTheme.highlightPalette(it) }
    val bgColor = when {
        isHighlighted && palette != null -> palette.quoteFill
        palette != null -> palette.quoteFill.copy(alpha = 0.65f)
        else -> Color.Transparent
    }

    val verseText = remember(verse.verse, verse.text, verse.redLetterSpans, fontScale) {
        buildBibleVerseAnnotatedString(verse = verse, fontScale = fontScale)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (bgColor != Color.Transparent) 12.dp else 2.dp,
                vertical = if (bgColor != Color.Transparent) 10.dp else 3.dp
            )
    ) {
        Text(
            text = verseText,
            lineHeight = (24f * fontScale).sp
        )
    }
}

internal fun buildBibleVerseAnnotatedString(
    verse: BibleVerse,
    fontScale: Float = 1f,
    verseNumberSpacer: String = "  ",
    bodyFontSizeSp: Float = 16f
): AnnotatedString {
    val prefix = "${verse.verse}$verseNumberSpacer"
    return buildAnnotatedString {
        withStyle(
            SpanStyle(
                color = BibleTheme.PrimaryUmber,
                fontWeight = FontWeight.Bold,
                fontSize = (13f * fontScale).sp
            )
        ) {
            append(prefix)
        }
        val textOffset = prefix.length
        withStyle(
            SpanStyle(
                color = BibleTheme.TextPrimary,
                fontWeight = FontWeight.Normal,
                fontSize = (bodyFontSizeSp * fontScale).sp
            )
        ) {
            append(verse.text)
        }
        for (span in verse.redLetterSpans) {
            val s = span.start.coerceIn(0, verse.text.length)
            val e = span.endExclusive.coerceIn(0, verse.text.length)
            if (s < e) {
                addStyle(
                    style = SpanStyle(color = BibleTheme.WordsOfJesusRed),
                    start = textOffset + s,
                    end = textOffset + e
                )
            }
        }
    }
}

@Composable
fun AddBookmarkOverlaySheet(
    verse: BibleVerse,
    initialColor: BibleHighlightColor = BibleHighlightColor.BLUE,
    initialNote: String = "",
    onDismiss: () -> Unit,
    onSave: (BibleHighlightColor, String) -> Unit
) {
    var selectedColor by remember(verse.verse) { mutableStateOf(initialColor) }
    var noteText by remember(verse.verse) { mutableStateOf(initialNote) }
    val palette = BibleTheme.highlightPalette(selectedColor)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.28f))
            .clickable(onClick = onDismiss)
    ) {
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .testTag("bible_add_bookmark_sheet"),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = BibleTheme.Background,
            border = BorderStroke(1.dp, BibleTheme.WarmBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(BibleTheme.TextSecondary.copy(alpha = 0.6f))
                )

                // Live tinted verse preview matching AddBookmarkScreen.png
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = palette.cardFill,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${verse.referenceLabel} · ${verse.translationId}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = palette.accent
                            )
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = palette.quoteFill
                        ) {
                            val previewText = remember(verse.verse, verse.text, verse.redLetterSpans) {
                                buildBibleVerseAnnotatedString(
                                    verse = verse,
                                    fontScale = 1f,
                                    verseNumberSpacer = " ",
                                    bodyFontSizeSp = 14f
                                )
                            }
                            Text(
                                text = previewText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    lineHeight = 21.sp,
                                    color = BibleTheme.TextPrimary
                                ),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BookmarkAdd,
                        contentDescription = null,
                        tint = BibleTheme.PrimaryUmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Add Bookmark",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = BibleTheme.TextPrimary
                        )
                    )
                }

                // Highlight Color selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Highlight Color",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = BibleTheme.TextSecondary
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BibleHighlightColor.entries.forEach { color ->
                            val chipPalette = BibleTheme.highlightPalette(color)
                            val isSelected = selectedColor == color
                            Surface(
                                onClick = { selectedColor = color },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("add_bookmark_color_${color.id.lowercase()}"),
                                shape = RoundedCornerShape(12.dp),
                                color = chipPalette.quoteFill,
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) chipPalette.accent else chipPalette.border
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = chipPalette.accent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                    }
                                    Text(
                                        text = color.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) chipPalette.accent else BibleTheme.TextPrimary
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Additional Notes with live character counter
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Additional Notes",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = BibleTheme.TextSecondary
                            )
                        )
                        Text(
                            text = "${noteText.length} / 300",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = BibleTheme.TextSecondary
                            )
                        )
                    }
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { if (it.length <= 300) noteText = it },
                        placeholder = {
                            Text(
                                text = "Write a reflection or study note...",
                                color = BibleTheme.TextMuted
                            )
                        },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BibleTheme.PrimaryUmber,
                            unfocusedBorderColor = BibleTheme.TextSecondary.copy(alpha = 0.55f),
                            focusedTextColor = BibleTheme.TextPrimary,
                            unfocusedTextColor = BibleTheme.TextPrimary,
                            cursorColor = BibleTheme.PrimaryUmber
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_bookmark_note_input")
                    )
                }

                // Cancel + Save Bookmark buttons matching AddBookmarkScreen.png
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, BibleTheme.WarmBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = BibleTheme.MutedCream,
                            contentColor = BibleTheme.TextPrimary
                        ),
                        modifier = Modifier.weight(0.38f)
                    ) {
                        Text(
                            text = "Cancel",
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }

                    Button(
                        onClick = { onSave(selectedColor, noteText) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BibleTheme.PrimaryUmber,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(0.62f)
                            .testTag("add_bookmark_save_button")
                    ) {
                        Text(
                            text = "Save Bookmark",
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
