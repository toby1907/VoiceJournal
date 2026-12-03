package com.example.voicejournal.bible.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BibleCrossLogo(size = 112.dp)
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
                                    pickerBook = book
                                } else {
                                    onBookClick(book)
                                }
                            },
                            modifier = Modifier.testTag("bible_book_${book.id}")
                        )
                    }
                }

                pickerBook?.let { chosenBook ->
                    BookChapterVersePickerSheet(
                        book = chosenBook,
                        onLoadVerseCount = onLoadVerseCount,
                        onDismiss = { pickerBook = null },
                        onConfirm = { chapter, verse ->
                            pickerBook = null
                            onOpenPassage?.invoke(chosenBook, chapter, verse)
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
    var chapterText by remember(book.id) { mutableStateOf("1") }
    var verseText by remember(book.id) { mutableStateOf("") }
    var activeStep by remember(book.id) { mutableStateOf(PickerStep.CHAPTER) }
    var verseCount by remember(book.id) { mutableIntStateOf(30) }

    val selectedChapter = chapterText.toIntOrNull()?.coerceIn(1, book.chapterCount) ?: 1
    val parsedVerse = verseText.toIntOrNull()?.coerceIn(1, verseCount)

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
                .imePadding()
                .clickable(enabled = false) {}
                .testTag("bible_book_jump_sheet"),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = BibleTheme.Background,
            border = BorderStroke(1.dp, BibleTheme.WarmBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(BibleTheme.TextSecondary.copy(alpha = 0.6f))
                )

                // Book header + close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = book.name,
                            style = MaterialTheme.typography.titleLarge.copy(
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
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("bible_jump_close")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = BibleTheme.PrimaryUmber
                        )
                    }
                }

                // Manual numeric inputs for Chapter & optional Verse
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = chapterText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(3)
                            chapterText = digits
                            verseText = ""
                        },
                        singleLine = true,
                        label = { Text("Chapter (1–${book.chapterCount})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BibleTheme.PrimaryUmber,
                            unfocusedBorderColor = BibleTheme.WarmBorder,
                            focusedLabelColor = BibleTheme.PrimaryUmber,
                            cursorColor = BibleTheme.PrimaryUmber,
                            focusedTextColor = BibleTheme.TextPrimary,
                            unfocusedTextColor = BibleTheme.TextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bible_jump_chapter_input")
                    )

                    OutlinedTextField(
                        value = verseText,
                        onValueChange = { raw ->
                            verseText = raw.filter { it.isDigit() }.take(3)
                        },
                        singleLine = true,
                        label = { Text("Verse (1–$verseCount)") },
                        placeholder = { Text("Optional", color = BibleTheme.TextMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BibleTheme.PrimaryUmber,
                            unfocusedBorderColor = BibleTheme.WarmBorder,
                            focusedLabelColor = BibleTheme.PrimaryUmber,
                            cursorColor = BibleTheme.PrimaryUmber,
                            focusedTextColor = BibleTheme.TextPrimary,
                            unfocusedTextColor = BibleTheme.TextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bible_jump_verse_input")
                    )
                }

                // Segmented step switcher: Chapter grid vs Verse grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { activeStep = PickerStep.CHAPTER },
                        shape = RoundedCornerShape(12.dp),
                        color = if (activeStep == PickerStep.CHAPTER) BibleTheme.PrimaryUmber else BibleTheme.SoftPeach,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bible_jump_tab_chapter")
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Select Chapter",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (activeStep == PickerStep.CHAPTER) Color.White else BibleTheme.PrimaryUmber
                                )
                            )
                        }
                    }

                    Surface(
                        onClick = { activeStep = PickerStep.VERSE },
                        shape = RoundedCornerShape(12.dp),
                        color = if (activeStep == PickerStep.VERSE) BibleTheme.PrimaryUmber else BibleTheme.SoftPeach,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bible_jump_tab_verse")
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Select Verse (Ch. $selectedChapter)",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (activeStep == PickerStep.VERSE) Color.White else BibleTheme.PrimaryUmber
                                )
                            )
                        }
                    }
                }

                // Interactive 5-column Chapter or Verse grid
                if (activeStep == PickerStep.CHAPTER) {
                    val chapters = remember(book.chapterCount) { (1..book.chapterCount).toList() }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        gridItems(chapters, key = { "ch_$it" }) { chNum ->
                            val isSelected = chNum == selectedChapter
                            Surface(
                                onClick = {
                                    chapterText = chNum.toString()
                                    verseText = ""
                                    activeStep = PickerStep.VERSE
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) BibleTheme.PrimaryUmber else BibleTheme.SoftPeach,
                                modifier = Modifier
                                    .aspectRatio(1.15f)
                                    .testTag("bible_jump_chapter_$chNum")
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
                } else {
                    val verses = remember(verseCount) { (1..verseCount).toList() }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        gridItems(verses, key = { "v_$it" }) { vNum ->
                            val isSelected = vNum == parsedVerse
                            Surface(
                                onClick = {
                                    onConfirm(selectedChapter, vNum)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) BibleTheme.PrimaryUmber else BibleTheme.SoftPeach,
                                modifier = Modifier
                                    .aspectRatio(1.15f)
                                    .testTag("bible_jump_verse_$vNum")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = vNum.toString(),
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

                // Direct Open CTA button (opens chapter or exact chapter:verse)
                Button(
                    onClick = { onConfirm(selectedChapter, parsedVerse) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("bible_jump_open_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BibleTheme.PrimaryUmber,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = openLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}
