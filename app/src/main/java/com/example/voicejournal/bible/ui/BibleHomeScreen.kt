package com.example.voicejournal.bible.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.voicejournal.bible.domain.BibleBook
import com.example.voicejournal.bible.domain.BibleBookCatalog
import com.example.voicejournal.bible.domain.BibleTestament
import kotlinx.coroutines.launch

@Composable
fun BibleHomeScreen(
    navController: NavController,
    viewModel: BibleViewModel = hiltViewModel(),
    embeddedInMainTab: Boolean = false
) {
    val prefs by viewModel.preferences.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()

    BibleHomeContent(
        translationShortName = prefs.primaryTranslationId,
        bookmarkCount = bookmarks.size,
        fontScale = prefs.fontScale,
        embeddedInMainTab = embeddedInMainTab,
        onBookClick = { book ->
            navController.navigate(BibleRoutes.reader(bookId = book.id, chapter = 1))
        },
        onOpenPassage = { book, chapter, verse ->
            navController.navigate(
                BibleRoutes.reader(
                    bookId = book.id,
                    chapter = chapter,
                    startVerse = verse ?: -1,
                    endVerse = verse ?: -1
                )
            )
        },
        onLoadVerseCount = { bookId, chapter ->
            viewModel.getChapterVerseCount(bookId, chapter)
        },
        onOpenBookmarks = {
            navController.navigate(BibleRoutes.BOOKMARKS)
        },
        onOpenSearch = {
            navController.navigate(BibleRoutes.SEARCH)
        },
        onOpenLanguages = {
            navController.navigate(BibleRoutes.LANGUAGES)
        },
        onFontScaleChange = { scale ->
            viewModel.setFontScale(scale)
        }
    )
}

@Composable
fun BibleHomeContent(
    translationShortName: String,
    bookmarkCount: Int,
    fontScale: Float = 1.0f,
    embeddedInMainTab: Boolean = false,
    onBookClick: (BibleBook) -> Unit,
    onOpenPassage: ((book: BibleBook, chapter: Int, verse: Int?) -> Unit)? = null,
    onLoadVerseCount: (suspend (bookId: Int, chapter: Int) -> Int)? = null,
    onOpenBookmarks: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenLanguages: () -> Unit,
    onFontScaleChange: (Float) -> Unit = {},
) {
    var selectedTestament by remember { mutableStateOf(BibleTestament.OLD) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showPreferencesDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var pickerBook by remember { mutableStateOf<BibleBook?>(null) }
    var lastPickerBook by remember { mutableStateOf<BibleBook?>(null) }

    BackHandler(enabled = pickerBook != null) {
        pickerBook = null
    }

    val displayedBooks = remember(selectedTestament) {
        if (selectedTestament == BibleTestament.OLD) {
            BibleBookCatalog.oldTestamentBooks
        } else {
            BibleBookCatalog.newTestamentBooks
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = BibleTheme.Background,
                drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                modifier = Modifier
                    .width(290.dp)
                    .fillMaxHeight()
                    .testTag("bible_navigation_drawer")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BibleTheme.Background)
                        .navigationBarsPadding()
                ) {
                    // Drawer header matching NavigationDrawer.png
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BibleTheme.TopBarBrush)
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BibleTheme.Background,
                                border = BorderStroke(1.dp, BibleTheme.WarmBorder),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    BibleCrossLogo(size = 34.dp)
                                }
                            }
                            Column {
                                Text(
                                    text = "THE BIBLE",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        color = BibleTheme.PrimaryUmber
                                    )
                                )
                                Text(
                                    text = "$translationShortName · Offline Edition",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = BibleTheme.TextSecondary
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BibleDrawerItem(
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            label = "Bible",
                            selected = true,
                            onClick = { scope.launch { drawerState.close() } }
                        )
                        BibleDrawerItem(
                            icon = Icons.Default.Translate,
                            label = "Languages",
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onOpenLanguages()
                            }
                        )
                        BibleDrawerItem(
                            icon = Icons.Default.BookmarkBorder,
                            label = "Bookmarks",
                            badgeCount = bookmarkCount.takeIf { it > 0 },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onOpenBookmarks()
                            }
                        )
                        BibleDrawerItem(
                            icon = Icons.Default.Tune,
                            label = "Preferences",
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                showPreferencesDialog = true
                            }
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                            color = BibleTheme.DividerColor
                        )

                        BibleDrawerItem(
                            icon = Icons.Default.Info,
                            label = "About",
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                showAboutDialog = true
                            }
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Text(
                        text = "The Bible · Offline Edition",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = BibleTheme.TextSecondary
                        ),
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp)
                    )
                }
            }
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
            containerColor = BibleTheme.Background,
            topBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BibleTheme.TopBarBrush)
                        .let { if (embeddedInMainTab) it else it.statusBarsPadding() }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("bible_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Menu",
                                tint = BibleTheme.PrimaryUmber
                            )
                        }

                        Text(
                            text = "THE BIBLE",
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bible_home_title"),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.5.sp,
                                color = BibleTheme.PrimaryUmber
                            )
                        )

                        IconButton(
                            onClick = onOpenBookmarks,
                            modifier = Modifier.testTag("bible_home_bookmarks_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.BookmarkBorder,
                                contentDescription = "Bookmarks",
                                tint = BibleTheme.PrimaryUmber
                            )
                        }
                        IconButton(
                            onClick = onOpenSearch,
                            modifier = Modifier.testTag("bible_home_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search Bible",
                                tint = BibleTheme.PrimaryUmber
                            )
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
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("bible_book_list"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = if (embeddedInMainTab) 92.dp else 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "bible_emblem") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BibleCrossLogo(
                                size = 122.dp,
                                modifier = Modifier.testTag("bible_hero_logo")
                            )
                            Surface(
                                onClick = onOpenLanguages,
                                shape = RoundedCornerShape(999.dp),
                                color = BibleTheme.MutedCream,
                                border = BorderStroke(1.dp, BibleTheme.WarmBorder)
                            ) {
                                Text(
                                    text = "$translationShortName · Offline Bible",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.4.sp,
                                        color = BibleTheme.PrimaryUmber
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    item(key = "testament_tabs") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                BibleTestamentTab(
                                    label = "Old Testament",
                                    selected = selectedTestament == BibleTestament.OLD,
                                    onClick = { selectedTestament = BibleTestament.OLD },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bible_tab_old_testament")
                                )
                                BibleTestamentTab(
                                    label = "New Testament",
                                    selected = selectedTestament == BibleTestament.NEW,
                                    onClick = { selectedTestament = BibleTestament.NEW },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bible_tab_new_testament")
                                )
                            }
                            HorizontalDivider(color = BibleTheme.DividerColor)
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }

                    items(
                        items = displayedBooks,
                        key = { it.id }
                    ) { book ->
                        BibleBookRowCard(
                            book = book,
                            displayNumber = book.testamentBookNumber,
                            onClick = {
                                if (onOpenPassage != null) {
                                    lastPickerBook = book
                                    pickerBook = book
                                } else {
                                    onBookClick(book)
                                }
                            },
                            modifier = Modifier.testTag("bible_book_${book.id}")
                        )
                    }
                }
            }
        }

            AnimatedVisibility(
                visible = pickerBook != null,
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
                            onClick = { pickerBook = null }
                        )
                )
            }

            AnimatedVisibility(
                visible = pickerBook != null,
                enter = slideInVertically(tween(240)) { it / 2 } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(200)) { it / 2 } + fadeOut(tween(150)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                val activeBook = pickerBook ?: lastPickerBook
                if (activeBook != null) {
                    BookChapterVersePickerSheet(
                        book = activeBook,
                        onLoadVerseCount = onLoadVerseCount,
                        onDismiss = { pickerBook = null },
                        onConfirm = { chapter, verse ->
                            pickerBook = null
                            onOpenPassage?.invoke(activeBook, chapter, verse)
                        }
                    )
                }
            }
        }
    }

    if (showPreferencesDialog) {
        AlertDialog(
            onDismissRequest = { showPreferencesDialog = false },
            containerColor = BibleTheme.Background,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Reading Preferences",
                    fontWeight = FontWeight.Bold,
                    color = BibleTheme.TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Scripture Text Size (${(fontScale * 100).toInt()}%)",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = BibleTheme.TextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Slider(
                        value = fontScale,
                        onValueChange = onFontScaleChange,
                        valueRange = 0.85f..1.40f,
                        colors = SliderDefaults.colors(
                            thumbColor = BibleTheme.PrimaryUmber,
                            activeTrackColor = BibleTheme.PrimaryUmber,
                            inactiveTrackColor = BibleTheme.SoftPeach
                        )
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BibleTheme.MutedCream,
                        border = BorderStroke(1.dp, BibleTheme.WarmBorder)
                    ) {
                        Text(
                            text = "1 In the beginning was the Word, and the Word was with God.",
                            fontSize = (15f * fontScale).sp,
                            lineHeight = (22f * fontScale).sp,
                            color = BibleTheme.TextPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showPreferencesDialog = false },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BibleTheme.PrimaryUmber,
                        contentColor = Color.White
                    )
                ) {
                    Text("Done")
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = BibleTheme.Background,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "The Bible in Jorie",
                    fontWeight = FontWeight.Bold,
                    color = BibleTheme.TextPrimary
                )
            },
            text = {
                Text(
                    text = "Offline Bible reader integrated directly with your Jorie journal notes. Includes the public-domain World English Bible (WEB) and King James Version (KJV) with synchronized parallel reading, color-coded bookmarks, and instant offline search.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = BibleTheme.TextSecondary
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = { showAboutDialog = false },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BibleTheme.PrimaryUmber,
                        contentColor = Color.White
                    )
                ) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun BibleTestamentTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) BibleTheme.PrimaryUmber else BibleTheme.TextMuted
            ),
            modifier = Modifier.padding(bottom = 10.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .height(3.dp)
                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                .background(if (selected) BibleTheme.PrimaryUmber else Color.Transparent)
        )
    }
}

@Composable
fun BibleBookRowCard(
    book: BibleBook,
    displayNumber: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = BibleTheme.SoftPeach,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(BibleTheme.PrimaryUmber),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = displayNumber.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }

            Text(
                text = book.name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = BibleTheme.TextPrimary
                )
            )

            Text(
                text = "${book.chapterCount} ch",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = BibleTheme.TextSecondary,
                    fontWeight = FontWeight.Medium
                )
            )
        }
    }
}

@Composable
private fun BibleDrawerItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    badgeCount: Int? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) BibleTheme.SoftPeach else Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) BibleTheme.PrimaryUmber else BibleTheme.TextSecondary,
                modifier = Modifier.size(21.dp)
            )
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = BibleTheme.TextPrimary
                )
            )
            if (badgeCount != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = BibleTheme.MutedCream,
                    border = BorderStroke(1.dp, BibleTheme.WarmBorder)
                ) {
                    Text(
                        text = badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = BibleTheme.TextSecondary,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

private enum class PickerStep { CHAPTER, VERSE }

@Composable
private fun BookChapterVersePickerSheet(
    book: BibleBook,
    onLoadVerseCount: (suspend (bookId: Int, chapter: Int) -> Int)?,
    onDismiss: () -> Unit,
    onConfirm: (chapter: Int, verse: Int?) -> Unit
) {
    val isSingleChapterBook = book.chapterCount == 1
    var chapterText by remember(book.id) { mutableStateOf(if (isSingleChapterBook) "1" else "") }
    var verseText by remember(book.id) { mutableStateOf("") }
    var activeStep by remember(book.id) {
        mutableStateOf(if (isSingleChapterBook) PickerStep.VERSE else PickerStep.CHAPTER)
    }
    var verseCount by remember(book.id) { mutableIntStateOf(30) }
    var chapterFocused by remember { mutableStateOf(false) }
    var verseFocused by remember { mutableStateOf(false) }
    val verseFocusRequester = remember { FocusRequester() }

    val rawChapter = chapterText.toIntOrNull()
    val rawVerse = verseText.toIntOrNull()
    val selectedChapter = rawChapter?.coerceIn(1, book.chapterCount) ?: 1
    val parsedVerse = rawVerse?.coerceIn(1, verseCount)

    val chapterOutOfRange = rawChapter != null && (rawChapter < 1 || rawChapter > book.chapterCount)
    val verseOutOfRange = rawVerse != null && (rawVerse < 1 || rawVerse > verseCount)
    val rangeHint = when {
        chapterOutOfRange -> "${book.name} has ${book.chapterCount} ${if (book.chapterCount == 1) "chapter" else "chapters"} — jumping to Ch. $selectedChapter"
        verseOutOfRange -> "Chapter $selectedChapter has $verseCount verses — jumping to v. $parsedVerse"
        else -> null
    }

    LaunchedEffect(book.id, selectedChapter) {
        if (onLoadVerseCount != null) {
            verseCount = onLoadVerseCount(book.id, selectedChapter).coerceAtLeast(1)
        }
    }

    val openLabel = if (parsedVerse != null) {
        "Open ${book.name} $selectedChapter:$parsedVerse"
    } else {
        "Open ${book.name} $selectedChapter"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .testTag("bible_book_jump_sheet"),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = BibleTheme.Background,
        shadowElevation = 16.dp,
        border = BorderStroke(1.dp, BibleTheme.WarmBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 10.dp, bottom = 18.dp),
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

            // Calm book header with emblem + close circle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(BibleTheme.SoftPeach),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = BibleTheme.PrimaryUmber,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = book.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = BibleTheme.TextPrimary
                        )
                    )
                    Text(
                        text = "${book.testament.label} · ${book.chapterCount} ${if (book.chapterCount == 1) "Chapter" else "Chapters"}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = BibleTheme.TextSecondary
                        )
                    )
                }

                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = BibleTheme.MutedCream,
                    border = BorderStroke(1.dp, BibleTheme.WarmBorder),
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("bible_jump_close")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = BibleTheme.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Unified live reference jump bar: [Ruth] [Ch] : [Verse]
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BibleTheme.MutedCream,
                    border = BorderStroke(1.dp, BibleTheme.WarmBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = book.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = BibleTheme.PrimaryUmber
                            ),
                            modifier = Modifier.widthIn(max = 120.dp)
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        // Chapter numeric box
                        JumpNumberField(
                            label = "Ch",
                            value = chapterText,
                            placeholder = "1",
                            isFocused = chapterFocused,
                            isError = chapterOutOfRange,
                            imeAction = ImeAction.Next,
                            onImeAction = { verseFocusRequester.requestFocus() },
                            onFocusChanged = { chapterFocused = it },
                            onValueChange = { raw ->
                                chapterText = raw.filter { it.isDigit() }.take(3)
                                verseText = ""
                            },
                            modifier = Modifier
                                .width(72.dp)
                                .testTag("bible_jump_chapter_input")
                        )

                        Text(
                            text = ":",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = BibleTheme.TextSecondary
                            )
                        )

                        // Verse numeric box
                        JumpNumberField(
                            label = "Verse",
                            value = verseText,
                            placeholder = "All",
                            isFocused = verseFocused,
                            isError = verseOutOfRange,
                            imeAction = ImeAction.Go,
                            onImeAction = { onConfirm(selectedChapter, parsedVerse) },
                            onFocusChanged = { verseFocused = it },
                            onValueChange = { raw ->
                                verseText = raw.filter { it.isDigit() }.take(3)
                            },
                            modifier = Modifier
                                .width(78.dp)
                                .focusRequester(verseFocusRequester)
                                .testTag("bible_jump_verse_input")
                        )
                    }
                }

                if (rangeHint != null) {
                    Text(
                        text = rangeHint,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = BibleTheme.WordsOfJesusRed,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }

            // Sleek low-weight segmented track (keeps bottom CTA as the single primary accent)
            if (!isSingleChapterBook) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BibleTheme.MutedCream,
                    border = BorderStroke(1.dp, BibleTheme.WarmBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PickerSegmentTab(
                            label = "Chapter (1–${book.chapterCount})",
                            selected = activeStep == PickerStep.CHAPTER,
                            onClick = { activeStep = PickerStep.CHAPTER },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bible_jump_tab_chapter")
                        )
                        PickerSegmentTab(
                            label = "Verse (Ch. $selectedChapter)",
                            selected = activeStep == PickerStep.VERSE,
                            onClick = { activeStep = PickerStep.VERSE },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bible_jump_tab_verse")
                        )
                    }
                }
            }

            // Animated Chapter <-> Verse number grid
            AnimatedContent(
                targetState = activeStep,
                transitionSpec = {
                    if (targetState == PickerStep.VERSE) {
                        (slideInHorizontally(tween(200)) { it / 4 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(160)) { -it / 4 } + fadeOut(tween(140)))
                    } else {
                        (slideInHorizontally(tween(200)) { -it / 4 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(160)) { it / 4 } + fadeOut(tween(140)))
                    }
                },
                label = "chapter_verse_grid"
            ) { step ->
                if (step == PickerStep.CHAPTER) {
                    val chapters = remember(book.chapterCount) { (1..book.chapterCount).toList() }
                    val columns = if (book.chapterCount > 25) 6 else 5
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Choose a chapter",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = BibleTheme.TextSecondary,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            Text(
                                text = "${book.chapterCount} total",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = BibleTheme.TextMuted
                                )
                            )
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 228.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            gridItems(chapters, key = { "ch_$it" }) { chNum ->
                                val isSelected = chNum == selectedChapter
                                PickerNumberTile(
                                    number = chNum,
                                    selected = isSelected,
                                    onClick = {
                                        chapterText = chNum.toString()
                                        verseText = ""
                                        activeStep = PickerStep.VERSE
                                    },
                                    modifier = Modifier.testTag("bible_jump_chapter_$chNum")
                                )
                            }
                        }
                    }
                } else {
                    val verses = remember(verseCount) { (1..verseCount).toList() }
                    val columns = if (verseCount > 25) 6 else 5
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tap a verse to jump straight there",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = BibleTheme.TextSecondary,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            Text(
                                text = "$verseCount verses",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = BibleTheme.TextMuted
                                )
                            )
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 228.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            gridItems(verses, key = { "v_$it" }) { vNum ->
                                val isSelected = vNum == parsedVerse
                                PickerNumberTile(
                                    number = vNum,
                                    selected = isSelected,
                                    onClick = { onConfirm(selectedChapter, vNum) },
                                    modifier = Modifier.testTag("bible_jump_verse_$vNum")
                                )
                            }
                        }
                    }
                }
            }

            // Primary CTA button
            Button(
                onClick = { onConfirm(selectedChapter, parsedVerse) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("bible_jump_open_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BibleTheme.PrimaryUmber,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = openLabel,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun JumpNumberField(
    label: String,
    value: String,
    placeholder: String,
    isFocused: Boolean,
    isError: Boolean,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        isError -> BibleTheme.WordsOfJesusRed
        isFocused -> BibleTheme.PrimaryUmber
        else -> BibleTheme.WarmBorder
    }
    val borderWidth = if (isFocused || isError) 1.5.dp else 1.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = if (isFocused) BibleTheme.PrimaryUmber else BibleTheme.TextSecondary
            )
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(BibleTheme.Background)
                .border(borderWidth, borderColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = BibleTheme.TextPrimary,
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(BibleTheme.PrimaryUmber),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = imeAction
                ),
                keyboardActions = KeyboardActions(
                    onNext = { onImeAction() },
                    onGo = { onImeAction() },
                    onDone = { onImeAction() }
                ),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = BibleTheme.TextMuted,
                                    textAlign = TextAlign.Center
                                )
                            )
                        }
                        innerTextField()
                    }
                },
                modifier = modifier.onFocusChanged { onFocusChanged(it.isFocused) }
            )
        }
    }
}

@Composable
private fun PickerSegmentTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) BibleTheme.Background else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, BibleTheme.WarmBorder) else null,
        shadowElevation = if (selected) 1.dp else 0.dp,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) BibleTheme.PrimaryUmber else BibleTheme.TextSecondary
                )
            )
        }
    }
}

@Composable
private fun PickerNumberTile(
    number: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) BibleTheme.PrimaryUmber else BibleTheme.MutedCream,
        border = if (selected) null else BorderStroke(1.dp, BibleTheme.WarmBorder),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier.aspectRatio(1.1f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = number.toString(),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) Color.White else BibleTheme.TextPrimary
                )
            )
        }
    }
}
