package com.example.voicejournal.bible.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.voicejournal.bible.data.BibleSearchCategory
import com.example.voicejournal.bible.data.BibleSearchHistoryItem
import com.example.voicejournal.bible.data.BibleSearchScope
import com.example.voicejournal.bible.data.BibleVerse
import com.example.voicejournal.bible.domain.BibleBook
import com.example.voicejournal.bible.domain.BibleReference

private val POPULAR_SEARCH_TOPICS = listOf(
    "Shepherd", "Beatitudes", "Faith", "Creation",
    "Grace", "Love", "Wisdom", "Forgiveness"
)

@Composable
fun BibleSearchScreen(
    navController: NavController,
    viewModel: BibleViewModel = hiltViewModel()
) {
    val searchState by viewModel.searchState.collectAsState()
    val history by viewModel.searchHistory.collectAsState()

    BibleSearchContent(
        state = searchState,
        history = history,
        onBack = { navController.popBackStack() },
        onQueryChange = { viewModel.updateSearchQuery(it) },
        onSubmitSearch = { viewModel.submitSearch(it) },
        onSelectScope = { viewModel.selectSearchScope(it) },
        onClearHistory = { viewModel.clearSearchHistory() },
        onOpenBook = { book ->
            navController.navigate(BibleRoutes.reader(bookId = book.id, chapter = 1))
        },
        onOpenVerse = { verse ->
            navController.navigate(
                BibleRoutes.reader(
                    bookId = verse.bookId,
                    chapter = verse.chapter,
                    startVerse = verse.verse,
                    endVerse = verse.verse
                )
            )
        },
        onOpenDirectReference = { ref ->
            navController.navigate(BibleRoutes.fromReference(ref))
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BibleSearchContent(
    state: BibleSearchUiState,
    history: List<BibleSearchHistoryItem>,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onSelectScope: (BibleSearchScope) -> Unit,
    onClearHistory: () -> Unit,
    onOpenBook: (BibleBook) -> Unit,
    onOpenVerse: (BibleVerse) -> Unit,
    onOpenDirectReference: (BibleReference) -> Unit
) {
    val bookHistory = remember(history) { history.filter { it.category == BibleSearchCategory.BOOK } }
    val verseHistory = remember(history) { history.filter { it.category == BibleSearchCategory.VERSE } }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = BibleTheme.Background,
        topBar = {
            BibleTopBarContainer {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("bible_search_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = BibleTheme.PrimaryUmber
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (state.query.isEmpty()) {
                                Text(
                                    text = "Search The Bible",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = BibleTheme.TextSecondary
                                    )
                                )
                            }
                            BasicTextField(
                                value = state.query,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                cursorBrush = SolidColor(BibleTheme.PrimaryUmber),
                                textStyle = TextStyle(
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = BibleTheme.TextPrimary
                                ),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = { onSubmitSearch(state.query) }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bible_search_input")
                            )
                        }

                        if (state.query.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.testTag("bible_search_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = BibleTheme.PrimaryUmber
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { onSubmitSearch(state.query) }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = BibleTheme.PrimaryUmber
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = BibleTheme.DividerColor)
                }
            }
        }
    ) { innerPadding ->
        if (state.query.isBlank()) {
            // SearchScreen.png state
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BibleTheme.Background)
                    .padding(innerPadding)
                    .navigationBarsPadding()
                    .testTag("bible_search_idle"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item(key = "scope_chips") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BibleSearchScope.entries.forEach { scope ->
                            val selected = state.scope == scope
                            Surface(
                                onClick = { onSelectScope(scope) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) BibleTheme.PrimaryUmber else BibleTheme.MutedCream,
                                border = if (selected) null else BorderStroke(1.dp, BibleTheme.WarmBorder),
                                modifier = Modifier.testTag("bible_search_scope_${scope.name.lowercase()}")
                            ) {
                                Text(
                                    text = scope.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = if (selected) Color.White else BibleTheme.TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                if (bookHistory.isNotEmpty()) {
                    item(key = "history_books_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Books",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = BibleTheme.PrimaryUmber
                                )
                            )
                            TextButton(
                                onClick = onClearHistory,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.testTag("bible_clear_history")
                            ) {
                                Text(
                                    text = "Clear history",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = BibleTheme.TextSecondary
                                    )
                                )
                            }
                        }
                    }
                    items(bookHistory, key = { "bh_${it.id}" }) { item ->
                        SearchHistoryRow(
                            query = item.query,
                            onSelect = { onSubmitSearch(item.query) },
                            onFill = { onQueryChange(item.query) }
                        )
                    }
                }

                if (verseHistory.isNotEmpty()) {
                    item(key = "history_verses_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Verses",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = BibleTheme.PrimaryUmber
                                )
                            )
                            if (bookHistory.isEmpty()) {
                                TextButton(
                                    onClick = onClearHistory,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.testTag("bible_clear_history")
                                ) {
                                    Text(
                                        text = "Clear history",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = BibleTheme.TextSecondary
                                        )
                                    )
                                }
                            }
                        }
                    }
                    items(verseHistory, key = { "vh_${it.id}" }) { item ->
                        SearchHistoryRow(
                            query = item.query,
                            onSelect = { onSubmitSearch(item.query) },
                            onFill = { onQueryChange(item.query) }
                        )
                    }
                }

                item(key = "popular_searches") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Popular Searches",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = BibleTheme.PrimaryUmber
                            )
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            POPULAR_SEARCH_TOPICS.forEach { topic ->
                                Surface(
                                    onClick = { onSubmitSearch(topic) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = BibleTheme.SoftPeach,
                                    modifier = Modifier.testTag("bible_popular_${topic.lowercase()}")
                                ) {
                                    Text(
                                        text = topic,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = BibleTheme.TextPrimary,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // SearchResultsScreen.png state
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BibleTheme.Background)
                    .padding(innerPadding)
                    .navigationBarsPadding()
                    .testTag("bible_search_results"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.isSearching) {
                    item(key = "searching") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = BibleTheme.PrimaryUmber)
                        }
                    }
                } else {
                    item(key = "results_summary") {
                        val bookCount = state.results.matchingBooks.size
                        val verseCount = state.results.totalVerseMatches
                        val bookWord = if (bookCount == 1) "book" else "books"
                        val verseWord = if (verseCount == 1) "verse" else "verses"
                        Text(
                            text = "Showing $bookCount $bookWord and $verseCount $verseWord for \"${state.results.query}\"",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = BibleTheme.TextSecondary
                            ),
                            modifier = Modifier.testTag("bible_search_summary")
                        )
                    }

                    state.directReference?.let { ref ->
                        item(key = "direct_ref_jump") {
                            Surface(
                                onClick = { onOpenDirectReference(ref) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bible_direct_ref_card"),
                                shape = RoundedCornerShape(14.dp),
                                color = BibleTheme.SoftPeach,
                                border = BorderStroke(1.dp, BibleTheme.PrimaryUmber.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "Jump to passage",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = BibleTheme.PrimaryUmber,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                        Text(
                                            text = ref.displayLabel,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = BibleTheme.TextPrimary
                                            )
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Open",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                color = BibleTheme.PrimaryUmber,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = BibleTheme.PrimaryUmber,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.results.matchingBooks.isNotEmpty()) {
                        item(key = "books_section_header") {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Books",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = BibleTheme.TextPrimary
                                    )
                                )
                                Text(
                                    text = state.results.matchingBooks.first().testament.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = BibleTheme.TextSecondary,
                                        letterSpacing = 0.6.sp
                                    )
                                )
                            }
                        }
                        items(
                            items = state.results.matchingBooks,
                            key = { "rb_${it.id}" }
                        ) { book ->
                            BibleBookRowCard(
                                book = book,
                                displayNumber = book.testamentBookNumber,
                                onClick = { onOpenBook(book) }
                            )
                        }
                    }

                    if (state.results.matchingVerses.isNotEmpty()) {
                        item(key = "verses_section_header") {
                            Text(
                                text = "Verses",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = BibleTheme.TextPrimary
                                ),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(
                            items = state.results.matchingVerses,
                            key = { "rv_${it.bookId}_${it.chapter}_${it.verse}" }
                        ) { verse ->
                            BibleSearchVerseCard(
                                verse = verse,
                                highlightQuery = state.results.query,
                                onClick = { onOpenVerse(verse) }
                            )
                        }
                    }

                    if (state.results.matchingBooks.isEmpty() &&
                        state.results.matchingVerses.isEmpty() &&
                        state.directReference == null
                    ) {
                        item(key = "no_results") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = BibleTheme.MutedCream,
                                border = BorderStroke(1.dp, BibleTheme.WarmBorder)
                            ) {
                                Text(
                                    text = "No matching books or verses found for \"${state.results.query}\".",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = BibleTheme.TextSecondary
                                    ),
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchHistoryRow(
    query: String,
    onSelect: () -> Unit,
    onFill: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onSelect)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.History,
                contentDescription = null,
                tint = BibleTheme.TextSecondary,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = query,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = BibleTheme.TextPrimary
                )
            )
            IconButton(
                onClick = onFill,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.NorthWest,
                    contentDescription = "Fill query",
                    tint = BibleTheme.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        HorizontalDivider(color = BibleTheme.DividerColor)
    }
}

@Composable
private fun BibleSearchVerseCard(
    verse: BibleVerse,
    highlightQuery: String,
    onClick: () -> Unit
) {
    val highlightedText = remember(verse.text, verse.redLetterSpans, highlightQuery) {
        buildHighlightedVerseSnippet(
            verseNumber = verse.verse,
            text = verse.text,
            query = highlightQuery,
            redLetterSpans = verse.redLetterSpans
        )
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = BibleTheme.MutedCream,
        border = BorderStroke(1.dp, BibleTheme.WarmBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = verse.referenceLabel,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = BibleTheme.TextPrimary
                    )
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "View in Reader",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = BibleTheme.PrimaryUmber,
                            fontWeight = FontWeight.SemiBold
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

            Text(
                text = highlightedText,
                style = MaterialTheme.typography.bodyMedium.copy(
                    lineHeight = 21.sp,
                    color = BibleTheme.TextPrimary
                )
            )
        }
    }
}

internal fun buildHighlightedVerseSnippet(
    verseNumber: Int,
    text: String,
    query: String,
    redLetterSpans: List<com.example.voicejournal.bible.data.BibleTextSpan> = emptyList()
): AnnotatedString {
    val trimmed = query.trim()
    val prefix = "$verseNumber "
    return buildAnnotatedString {
        append(prefix)
        val textOffset = prefix.length
        append(text)
        for (span in redLetterSpans) {
            val s = span.start.coerceIn(0, text.length)
            val e = span.endExclusive.coerceIn(0, text.length)
            if (s < e) {
                addStyle(
                    style = SpanStyle(color = BibleTheme.WordsOfJesusRed),
                    start = textOffset + s,
                    end = textOffset + e
                )
            }
        }
        if (trimmed.isNotEmpty()) {
            var searchFrom = 0
            while (searchFrom < text.length) {
                val idx = text.indexOf(trimmed, startIndex = searchFrom, ignoreCase = true)
                if (idx < 0) break
                val isInsideRed = redLetterSpans.any { idx < it.endExclusive && (idx + trimmed.length) > it.start }
                addStyle(
                    style = SpanStyle(
                        color = if (isInsideRed) BibleTheme.WordsOfJesusRed else BibleTheme.PrimaryUmber,
                        fontWeight = FontWeight.Bold
                    ),
                    start = textOffset + idx,
                    end = textOffset + idx + trimmed.length
                )
                searchFrom = idx + trimmed.length
            }
        }
    }
}
