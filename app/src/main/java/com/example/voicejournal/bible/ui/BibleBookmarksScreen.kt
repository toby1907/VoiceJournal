package com.example.voicejournal.bible.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.voicejournal.bible.data.BibleBookmark
import com.example.voicejournal.bible.data.BibleHighlightColor

@Composable
fun BibleBookmarksScreen(
    navController: NavController,
    viewModel: BibleViewModel = hiltViewModel()
) {
    val bookmarks by viewModel.bookmarks.collectAsState()
    val context = LocalContext.current

    BibleBookmarksContent(
        bookmarks = bookmarks,
        onBack = { navController.popBackStack() },
        onOpenSearch = { navController.navigate(BibleRoutes.SEARCH) },
        onOpenBookmarkInReader = { bookmark ->
            navController.navigate(
                BibleRoutes.reader(
                    bookId = bookmark.bookId,
                    chapter = bookmark.chapter,
                    startVerse = bookmark.verse,
                    endVerse = bookmark.verse
                )
            )
        },
        onCopyBookmark = { bookmark ->
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(
                ClipData.newPlainText(
                    bookmark.referenceLabel,
                    "${bookmark.referenceLabel} (${bookmark.translationId}): ${bookmark.verseText}"
                )
            )
        },
        onDeleteBookmark = { bookmark ->
            viewModel.deleteBookmark(bookmark.id)
        }
    )
}

@Composable
fun BibleBookmarksContent(
    bookmarks: List<BibleBookmark>,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenBookmarkInReader: (BibleBookmark) -> Unit,
    onCopyBookmark: (BibleBookmark) -> Unit = {},
    onDeleteBookmark: (BibleBookmark) -> Unit
) {
    var selectedFilter by remember { mutableStateOf<BibleHighlightColor?>(null) }
    val filteredBookmarks = remember(bookmarks, selectedFilter) {
        if (selectedFilter == null) bookmarks
        else bookmarks.filter { it.highlightColor == selectedFilter }
    }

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
                        modifier = Modifier.testTag("bible_bookmarks_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = BibleTheme.PrimaryUmber
                        )
                    }
                    Text(
                        text = "THE BIBLE",
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.5.sp,
                            color = BibleTheme.PrimaryUmber
                        )
                    )
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = "Bookmarks",
                        tint = BibleTheme.PrimaryUmber,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    IconButton(onClick = onOpenSearch) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = BibleTheme.PrimaryUmber
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(BibleTheme.Background)
                .padding(innerPadding)
                .navigationBarsPadding()
                .testTag("bible_bookmarks_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "bookmarks_header") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bookmark,
                                contentDescription = null,
                                tint = BibleTheme.PrimaryUmber,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Bookmarks",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = BibleTheme.TextPrimary
                                )
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = BibleTheme.SoftPeach
                        ) {
                            Text(
                                text = "${bookmarks.size} saved",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = BibleTheme.TextPrimary
                                ),
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                                    .testTag("bible_bookmarks_saved_count")
                            )
                        }
                    }

                    // Color filter chips matching BookmarksScreen.png
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BookmarkFilterChip(
                            label = "All",
                            dotColor = null,
                            selected = selectedFilter == null,
                            onClick = { selectedFilter = null },
                            modifier = Modifier.testTag("bookmark_filter_all")
                        )
                        BibleHighlightColor.entries.forEach { color ->
                            val palette = BibleTheme.highlightPalette(color)
                            BookmarkFilterChip(
                                label = color.label,
                                dotColor = palette.dot,
                                selected = selectedFilter == color,
                                onClick = { selectedFilter = color },
                                modifier = Modifier.testTag("bookmark_filter_${color.id.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (filteredBookmarks.isEmpty()) {
                item(key = "bookmarks_empty") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .testTag("bible_bookmarks_empty"),
                        shape = RoundedCornerShape(18.dp),
                        color = BibleTheme.MutedCream,
                        border = BorderStroke(1.dp, BibleTheme.WarmBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bookmark,
                                contentDescription = null,
                                tint = BibleTheme.PrimaryUmber,
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = if (selectedFilter == null) "No bookmarks yet" else "No ${selectedFilter?.label} bookmarks",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = BibleTheme.TextPrimary
                                )
                            )
                            Text(
                                text = "Tap any verse while reading and press the bookmark button to save highlights and notes.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = BibleTheme.TextSecondary
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(
                    items = filteredBookmarks,
                    key = { it.id }
                ) { bookmark ->
                    BibleBookmarkCard(
                        bookmark = bookmark,
                        onOpen = { onOpenBookmarkInReader(bookmark) },
                        onCopy = { onCopyBookmark(bookmark) },
                        onDelete = { onDeleteBookmark(bookmark) },
                        modifier = Modifier.testTag("bible_bookmark_card_${bookmark.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun BookmarkFilterChip(
    label: String,
    dotColor: Color?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) BibleTheme.PrimaryUmber else BibleTheme.MutedCream,
        border = if (selected) null else BorderStroke(1.dp, BibleTheme.WarmBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(if (selected) Color.White else dotColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = if (selected) Color.White else BibleTheme.TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }
    }
}

@Composable
private fun BibleBookmarkCard(
    bookmark: BibleBookmark,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = BibleTheme.highlightPalette(bookmark.highlightColor)
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = onOpen,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = palette.cardFill,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = bookmark.referenceLabel,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent
                    )
                )
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Bookmark options",
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.background(BibleTheme.Background)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Open in Reader", color = BibleTheme.TextPrimary) },
                            onClick = {
                                menuExpanded = false
                                onOpen()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Copy Verse", color = BibleTheme.TextPrimary) },
                            onClick = {
                                menuExpanded = false
                                onCopy()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Bookmark", color = Color(0xFFA63A3A)) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = palette.quoteFill
            ) {
                Text(
                    text = "${bookmark.verse} ${bookmark.verseText}",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        lineHeight = 21.sp,
                        color = BibleTheme.TextPrimary
                    ),
                    modifier = Modifier.padding(12.dp)
                )
            }

            if (bookmark.note.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "ADDITIONAL NOTES",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            letterSpacing = 0.6.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent
                        )
                    )
                    Text(
                        text = bookmark.note,
                        style = MaterialTheme.typography.bodySmall.copy(
                            lineHeight = 19.sp,
                            color = BibleTheme.TextPrimary
                        )
                    )
                }
            }
        }
    }
}
