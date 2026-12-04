package com.example.voicejournal.bible.ui

import android.content.Context
import android.content.Intent
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.voicejournal.bible.data.BibleBookmark
import com.example.voicejournal.bible.data.BibleHighlightColor
import com.example.voicejournal.bible.data.BibleTranslation
import kotlinx.coroutines.launch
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
        onOpenSearch = { navController.navigate(BibleRoutes.SEARCH) },
        onOpenBooks = {
            navController.navigate(BibleRoutes.HOME) {
                launchSingleTop = true
            }
        }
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
    onOpenSearch: () -> Unit,
    onOpenBooks: () -> Unit = {},
    onCopyVerses: ((referenceLabel: String, formattedText: String) -> Unit)? = null,
    onShareVerses: ((referenceLabel: String, formattedText: String) -> Unit)? = null
) {
    var showChaptersSheet by remember { mutableStateOf(false) }
    var showAddBookmarkSheet by remember { mutableStateOf(false) }
    var selectedVerseNumbers by remember(state.book.id, state.chapter) { mutableStateOf<Set<Int>>(emptySet()) }
    var selectionTranslationId by remember(state.book.id, state.chapter) { mutableStateOf<String?>(null) }

    val isSelectionMode = selectedVerseNumbers.isNotEmpty()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val hapticFeedback = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    BackHandler(enabled = showChaptersSheet || showAddBookmarkSheet || isSelectionMode) {
        when {
            showAddBookmarkSheet -> showAddBookmarkSheet = false
            showChaptersSheet -> showChaptersSheet = false
            isSelectionMode -> {
                selectedVerseNumbers = emptySet()
                selectionTranslationId = null
            }
        }
    }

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

    val activeSelectionTranslation = selectionTranslationId ?: state.primaryTranslationId
    val selectedVerses: List<BibleVerse> = remember(
        selectedVerseNumbers,
        activeSelectionTranslation,
        state.primaryVerses,
        state.splitVerses,
        state.splitTranslationId
    ) {
        if (selectedVerseNumbers.isEmpty()) return@remember emptyList()
        val sourceList = if (activeSelectionTranslation == state.splitTranslationId && state.splitVerses.isNotEmpty()) {
            state.splitVerses
        } else {
            state.primaryVerses
        }
        sourceList
            .filter { it.verse in selectedVerseNumbers }
            .sortedBy { it.verse }
    }

    val selectedReferenceLabel = remember(state.book.name, state.chapter, selectedVerses) {
        formatSelectedBibleReference(
            bookName = state.book.name,
            chapter = state.chapter,
            verseNumbers = selectedVerses.map { it.verse }
        )
    }

    fun clearSelection() {
        selectedVerseNumbers = emptySet()
        selectionTranslationId = null
    }

    fun handleVerseLongPress(verse: BibleVerse) {
        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        selectionTranslationId = verse.translationId
        selectedVerseNumbers = selectedVerseNumbers + verse.verse
    }

    fun handleVerseTap(verse: BibleVerse) {
        if (isSelectionMode) {
            val updated = if (verse.verse in selectedVerseNumbers) {
                selectedVerseNumbers - verse.verse
            } else {
                selectedVerseNumbers + verse.verse
            }
            selectedVerseNumbers = updated
            if (updated.isEmpty()) {
                selectionTranslationId = null
            }
        } else {
            onToggleVerse(verse.verse)
        }
    }

    fun performCopySelected() {
        if (selectedVerses.isEmpty()) return
        val formatted = formatSelectedBibleVersesForShare(
            bookName = state.book.name,
            chapter = state.chapter,
            translationId = activeSelectionTranslation,
            verses = selectedVerses
        )
        val refLabel = selectedReferenceLabel
        if (onCopyVerses != null) {
            onCopyVerses(refLabel, formatted)
        } else {
            clipboardManager.setText(AnnotatedString(formatted))
        }
        clearSelection()
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar("Copied $refLabel")
        }
    }

    fun performShareSelected() {
        if (selectedVerses.isEmpty()) return
        val formatted = formatSelectedBibleVersesForShare(
            bookName = state.book.name,
            chapter = state.chapter,
            translationId = activeSelectionTranslation,
            verses = selectedVerses
        )
        val refLabel = selectedReferenceLabel
        clearSelection()
        if (onShareVerses != null) {
            onShareVerses(refLabel, formatted)
        } else {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, refLabel)
                putExtra(Intent.EXTRA_TEXT, formatted)
            }
            runCatching {
                context.startActivity(Intent.createChooser(sendIntent, "Share $refLabel"))
            }.onFailure {
                scope.launch {
                    snackbarHostState.showSnackbar("Unable to open share sheet")
                }
            }
        }
    }

    val bookmarkTargetVerse: BibleVerse? = remember(selectedVerses, state.selectedVerse, state.primaryVerses) {
        when {
            selectedVerses.isNotEmpty() -> selectedVerses.first()
            state.selectedVerse != null -> state.primaryVerses.firstOrNull { it.verse == state.selectedVerse }
            else -> state.primaryVerses.firstOrNull()
        }
    }

    val hasPrevChapter = BibleBookCatalog.previousChapter(state.book.id, state.chapter) != null
    val hasNextChapter = BibleBookCatalog.nextChapter(state.book.id, state.chapter) != null

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = BibleTheme.Background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            BibleTopBarContainer {
                if (isSelectionMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(horizontal = 8.dp)
                            .testTag("bible_selection_top_bar"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { clearSelection() },
                            modifier = Modifier.testTag("bible_selection_close")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cancel selection",
                                tint = BibleTheme.PrimaryUmber
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = selectedReferenceLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = BibleTheme.PrimaryUmber
                                ),
                                modifier = Modifier.testTag("bible_selection_title")
                            )
                            Text(
                                text = if (selectedVerses.size == 1) {
                                    "1 verse selected · Tap more to add"
                                } else {
                                    "${selectedVerses.size} verses selected"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = BibleTheme.TextSecondary
                                )
                            )
                        }

                        IconButton(
                            onClick = { performCopySelected() },
                            modifier = Modifier.testTag("bible_selection_copy_top")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy verses",
                                tint = BibleTheme.PrimaryUmber
                            )
                        }

                        IconButton(
                            onClick = { performShareSelected() },
                            modifier = Modifier.testTag("bible_selection_share_top")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share verses",
                                tint = BibleTheme.PrimaryUmber
                            )
                        }
                    }
                } else {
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
            }
        },
        bottomBar = {
            Surface(
                color = BibleTheme.BottomBarBackground,
                border = BorderStroke(0.5.dp, BibleTheme.DividerColor)
            ) {
                if (isSelectionMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("bible_selection_action_bar"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = { performCopySelected() },
                            shape = RoundedCornerShape(14.dp),
                            color = BibleTheme.SoftPeach,
                            border = BorderStroke(1.dp, BibleTheme.WarmBorder),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bible_selection_copy_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 11.dp, horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy",
                                    tint = BibleTheme.PrimaryUmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Copy",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = BibleTheme.PrimaryUmber
                                    )
                                )
                            }
                        }

                        Surface(
                            onClick = { performShareSelected() },
                            shape = RoundedCornerShape(14.dp),
                            color = BibleTheme.PrimaryUmber,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bible_selection_share_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 11.dp, horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Share",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                if (bookmarkTargetVerse != null) {
                                    showAddBookmarkSheet = true
                                    clearSelection()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = BibleTheme.MutedCream,
                            border = BorderStroke(1.dp, BibleTheme.WarmBorder),
                            modifier = Modifier.testTag("bible_selection_bookmark_button")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 11.dp, horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BookmarkAdd,
                                    contentDescription = "Bookmark",
                                    tint = BibleTheme.PrimaryUmber,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                } else {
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
                            selectedVerses = if (activeSelectionTranslation == state.primaryTranslationId) selectedVerseNumbers else emptySet(),
                            chapterBookmarks = chapterBookmarks,
                            fontScale = fontScale,
                            listState = primaryListState,
                            onSelectTranslation = onSelectPrimaryTranslation,
                            onVerseClick = { handleVerseTap(it) },
                            onVerseLongClick = { handleVerseLongPress(it) },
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
                            selectedVerses = if (activeSelectionTranslation == state.splitTranslationId) selectedVerseNumbers else emptySet(),
                            chapterBookmarks = chapterBookmarks,
                            fontScale = fontScale,
                            listState = splitListState,
                            onSelectTranslation = onSelectSplitTranslation,
                            onVerseClick = { handleVerseTap(it) },
                            onVerseLongClick = { handleVerseLongPress(it) },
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
                            val isMultiSelected = verse.verse in selectedVerseNumbers
                            val savedBookmark = chapterBookmarks[verse.verse]
                            BibleVerseRow(
                                verse = verse,
                                isHighlighted = isHighlighted,
                                isSelectedForAction = isMultiSelected,
                                savedHighlightColor = savedBookmark?.highlightColor,
                                fontScale = fontScale,
                                onClick = { handleVerseTap(verse) },
                                onLongClick = { handleVerseLongPress(verse) },
                                modifier = Modifier.testTag("bible_verse_${verse.verse}")
                            )
                        }
                    }
                }
            }

            // Chapters Overlay Sheet (keeps bottom chapter bar visible!)
            AnimatedVisibility(
                visible = showChaptersSheet,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(160)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF1F140A).copy(alpha = 0.42f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { showChaptersSheet = false }
                        )
                )
            }

            AnimatedVisibility(
                visible = showChaptersSheet,
                enter = slideInVertically(tween(240)) { it / 2 } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(200)) { it / 2 } + fadeOut(tween(150)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                val chapterGridState = rememberLazyGridState()
                LaunchedEffect(showChaptersSheet, state.book.id, state.chapter) {
                    if (showChaptersSheet) {
                        val targetIdx = (state.chapter - 1).coerceIn(0, (state.book.chapterCount - 1).coerceAtLeast(0))
                        chapterGridState.scrollToItem(targetIdx)
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .testTag("bible_chapters_sheet"),
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = BibleTheme.Background,
                    shadowElevation = 16.dp,
                    border = BorderStroke(1.dp, BibleTheme.WarmBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 10.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Drag handle
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(38.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(BibleTheme.WarmBorder)
                        )

                        // Calm header row with circular quick actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Chapters",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BibleTheme.TextPrimary
                                    )
                                )
                                Text(
                                    text = "Chapter ${state.chapter} of ${state.book.chapterCount}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = BibleTheme.TextSecondary
                                    )
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        showChaptersSheet = false
                                        onOpenBookmarks()
                                    },
                                    shape = CircleShape,
                                    color = BibleTheme.MutedCream,
                                    border = BorderStroke(1.dp, BibleTheme.WarmBorder),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.BookmarkBorder,
                                            contentDescription = "Bookmarks",
                                            tint = BibleTheme.PrimaryUmber,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Surface(
                                    onClick = {
                                        showChaptersSheet = false
                                        onOpenSearch()
                                    },
                                    shape = CircleShape,
                                    color = BibleTheme.MutedCream,
                                    border = BorderStroke(1.dp, BibleTheme.WarmBorder),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = "Search",
                                            tint = BibleTheme.PrimaryUmber,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { showChaptersSheet = false },
                                    shape = CircleShape,
                                    color = BibleTheme.MutedCream,
                                    border = BorderStroke(1.dp, BibleTheme.WarmBorder),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Close chapters",
                                            tint = BibleTheme.TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Dedicated Book Switcher Card (ample breathing room for long book names)
                        Surface(
                            onClick = {
                                showChaptersSheet = false
                                onOpenBooks()
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = BibleTheme.SoftPeach.copy(alpha = 0.68f),
                            border = BorderStroke(1.dp, BibleTheme.WarmBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bible_chapters_change_book")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(BibleTheme.PrimaryUmber),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = state.book.name,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BibleTheme.TextPrimary
                                        )
                                    )
                                    Text(
                                        text = "${state.book.testament.label} · ${state.book.chapterCount} ${if (state.book.chapterCount == 1) "Chapter" else "Chapters"}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = BibleTheme.TextSecondary
                                        )
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = BibleTheme.Background,
                                    border = BorderStroke(1.dp, BibleTheme.WarmBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Change Book",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = BibleTheme.PrimaryUmber
                                            )
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = BibleTheme.PrimaryUmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        val chapters = remember(state.book.chapterCount) {
                            (1..state.book.chapterCount).toList()
                        }
                        val columns = if (state.book.chapterCount > 30) 6 else 5
                        LazyVerticalGrid(
                            state = chapterGridState,
                            columns = GridCells.Fixed(columns),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(chapters, key = { it }) { chNum ->
                                val isSelected = chNum == state.chapter
                                Surface(
                                    onClick = {
                                        showChaptersSheet = false
                                        onSelectChapter(chNum)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) BibleTheme.PrimaryUmber else BibleTheme.MutedCream,
                                    border = if (isSelected) null else BorderStroke(1.dp, BibleTheme.WarmBorder),
                                    shadowElevation = if (isSelected) 2.dp else 0.dp,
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
    selectedVerses: Set<Int>,
    chapterBookmarks: Map<Int, BibleBookmark>,
    fontScale: Float,
    listState: LazyListState,
    onSelectTranslation: (String) -> Unit,
    onVerseClick: (BibleVerse) -> Unit,
    onVerseLongClick: (BibleVerse) -> Unit,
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
                val isSelected = verse.verse in selectedVerses
                val savedBookmark = chapterBookmarks[verse.verse]
                BibleVerseRow(
                    verse = verse,
                    isHighlighted = isHighlighted,
                    isSelectedForAction = isSelected,
                    savedHighlightColor = savedBookmark?.highlightColor,
                    fontScale = fontScale,
                    onClick = { onVerseClick(verse) },
                    onLongClick = { onVerseLongClick(verse) }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BibleVerseRow(
    verse: BibleVerse,
    isHighlighted: Boolean,
    isSelectedForAction: Boolean = false,
    savedHighlightColor: BibleHighlightColor?,
    fontScale: Float,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val activeColor = when {
        savedHighlightColor != null -> savedHighlightColor
        isHighlighted -> BibleHighlightColor.BLUE
        else -> null
    }
    val palette = activeColor?.let { BibleTheme.highlightPalette(it) }
    val bgColor = when {
        isSelectedForAction -> BibleTheme.SoftPeach.copy(alpha = 0.85f)
        isHighlighted && palette != null -> palette.quoteFill
        palette != null -> palette.quoteFill.copy(alpha = 0.65f)
        else -> Color.Transparent
    }
    val shape = RoundedCornerShape(12.dp)

    val verseText = remember(verse.verse, verse.text, verse.redLetterSpans, fontScale) {
        buildBibleVerseAnnotatedString(verse = verse, fontScale = fontScale)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .then(
                if (isSelectedForAction) {
                    Modifier.border(1.5.dp, BibleTheme.PrimaryUmber, shape)
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(
                horizontal = if (bgColor != Color.Transparent) 12.dp else 2.dp,
                vertical = if (bgColor != Color.Transparent) 10.dp else 3.dp
            ),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = verseText,
            lineHeight = (24f * fontScale).sp,
            modifier = Modifier.weight(1f)
        )
        if (isSelectedForAction) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(BibleTheme.PrimaryUmber),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

internal fun formatVerseNumbersCompact(verseNumbers: List<Int>): String {
    val sorted = verseNumbers.distinct().sorted()
    if (sorted.isEmpty()) return ""
    val ranges = mutableListOf<String>()
    var rangeStart = sorted.first()
    var prev = rangeStart
    for (i in 1 until sorted.size) {
        val current = sorted[i]
        if (current == prev + 1) {
            prev = current
        } else {
            ranges.add(if (rangeStart == prev) "$rangeStart" else "$rangeStart-$prev")
            rangeStart = current
            prev = current
        }
    }
    ranges.add(if (rangeStart == prev) "$rangeStart" else "$rangeStart-$prev")
    return ranges.joinToString(", ")
}

internal fun formatSelectedBibleReference(
    bookName: String,
    chapter: Int,
    verseNumbers: List<Int>
): String {
    val compact = formatVerseNumbersCompact(verseNumbers)
    return if (compact.isBlank()) "$bookName $chapter" else "$bookName $chapter:$compact"
}

internal fun formatSelectedBibleVersesForShare(
    bookName: String,
    chapter: Int,
    translationId: String,
    verses: List<BibleVerse>
): String {
    val ordered = verses.sortedBy { it.verse }
    if (ordered.isEmpty()) return ""
    val ref = formatSelectedBibleReference(bookName, chapter, ordered.map { it.verse })
    val body = if (ordered.size == 1) {
        "\"${ordered.first().text.trim()}\""
    } else {
        ordered.joinToString("\n") { "${it.verse} ${it.text.trim()}" }
    }
    return "$body\n— $ref ($translationId)"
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
