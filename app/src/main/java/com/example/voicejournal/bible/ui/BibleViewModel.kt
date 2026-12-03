package com.example.voicejournal.bible.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.voicejournal.bible.data.BibleBookmark
import com.example.voicejournal.bible.data.BibleHighlightColor
import com.example.voicejournal.bible.data.BibleRepository
import com.example.voicejournal.bible.data.BibleSearchCategory
import com.example.voicejournal.bible.data.BibleSearchHistoryItem
import com.example.voicejournal.bible.data.BibleSearchResults
import com.example.voicejournal.bible.data.BibleSearchScope
import com.example.voicejournal.bible.data.BibleTranslation
import com.example.voicejournal.bible.data.BibleUserPreferences
import com.example.voicejournal.bible.data.BibleVerse
import com.example.voicejournal.bible.domain.BibleBook
import com.example.voicejournal.bible.domain.BibleBookCatalog
import com.example.voicejournal.bible.domain.BibleReference
import com.example.voicejournal.bible.domain.BibleReferenceParser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BibleReaderUiState(
    val book: BibleBook = BibleBookCatalog.getById(40)!!,
    val chapter: Int = 1,
    val primaryTranslationId: String = "WEB",
    val splitTranslationId: String = "KJV",
    val primaryVerses: List<BibleVerse> = emptyList(),
    val splitVerses: List<BibleVerse> = emptyList(),
    val selectedVerse: Int? = null,
    val highlightedRange: IntRange? = null,
    val isSplitScreen: Boolean = false,
    val isLoading: Boolean = true,
    val error: String? = null
)

data class BibleSearchUiState(
    val query: String = "",
    val scope: BibleSearchScope = BibleSearchScope.ALL,
    val isSearching: Boolean = false,
    val directReference: BibleReference? = null,
    val results: BibleSearchResults = BibleSearchResults()
)

@HiltViewModel
class BibleViewModel @Inject constructor(
    private val repository: BibleRepository
) : ViewModel() {

    val preferences: StateFlow<BibleUserPreferences> = repository.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, BibleUserPreferences())

    val bookmarks: StateFlow<List<BibleBookmark>> = repository.allBookmarks
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val searchHistory: StateFlow<List<BibleSearchHistoryItem>> = repository.searchHistory
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _translations = MutableStateFlow<List<BibleTranslation>>(emptyList())
    val translations: StateFlow<List<BibleTranslation>> = _translations.asStateFlow()

    private val _offlineStorageBytes = MutableStateFlow(0L)
    val offlineStorageBytes: StateFlow<Long> = _offlineStorageBytes.asStateFlow()

    private val _readerState = MutableStateFlow(BibleReaderUiState())
    val readerState: StateFlow<BibleReaderUiState> = _readerState.asStateFlow()

    private val _searchState = MutableStateFlow(BibleSearchUiState())
    val searchState: StateFlow<BibleSearchUiState> = _searchState.asStateFlow()

    private var chapterLoadJob: Job? = null
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            try {
                _translations.value = repository.getTranslations()
                _offlineStorageBytes.value = repository.getOfflineStorageBytes()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep defaults if asset read fails in a synthetic unit test
            }
        }
    }

    fun loadChapter(
        bookId: Int,
        chapter: Int,
        startVerse: Int = -1,
        endVerse: Int = -1
    ) {
        val book = BibleBookCatalog.getById(bookId) ?: BibleBookCatalog.books.first()
        val safeChapter = chapter.coerceIn(1, book.chapterCount)
        val prefs = preferences.value
        val primaryId = prefs.primaryTranslationId
        val splitId = prefs.splitTranslationId
        val highlight = if (startVerse > 0) {
            val end = if (endVerse >= startVerse) endVerse else startVerse
            startVerse..end
        } else {
            null
        }

        _readerState.update { current ->
            current.copy(
                book = book,
                chapter = safeChapter,
                primaryTranslationId = primaryId,
                splitTranslationId = splitId,
                selectedVerse = if (startVerse > 0) startVerse else null,
                highlightedRange = highlight,
                isLoading = true,
                error = null
            )
        }

        chapterLoadJob?.cancel()
        chapterLoadJob = viewModelScope.launch {
            try {
                val primaryVerses = repository.getChapterVerses(primaryId, book.id, safeChapter)
                val splitVerses = repository.getChapterVerses(splitId, book.id, safeChapter)
                repository.setLastRead(book.id, safeChapter)
                _readerState.update { current ->
                    current.copy(
                        primaryVerses = primaryVerses,
                        splitVerses = splitVerses,
                        isLoading = false,
                        error = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _readerState.update { current ->
                    current.copy(
                        isLoading = false,
                        error = e.message ?: "Unable to load chapter"
                    )
                }
            }
        }
    }

    fun goToNextChapter() {
        val current = _readerState.value
        val next = BibleBookCatalog.nextChapter(current.book.id, current.chapter) ?: return
        loadChapter(next.first, next.second)
    }

    fun goToPreviousChapter() {
        val current = _readerState.value
        val prev = BibleBookCatalog.previousChapter(current.book.id, current.chapter) ?: return
        loadChapter(prev.first, prev.second)
    }

    suspend fun getChapterVerseCount(bookId: Int, chapter: Int): Int {
        return try {
            val translationId = preferences.value.primaryTranslationId
            repository.getChapterVerseCount(translationId, bookId, chapter).coerceAtLeast(1)
        } catch (_: Exception) {
            30
        }
    }

    fun toggleVerseSelection(verseNumber: Int) {
        _readerState.update { current ->
            val nextSelected = if (current.selectedVerse == verseNumber) null else verseNumber
            current.copy(
                selectedVerse = nextSelected,
                highlightedRange = nextSelected?.let { it..it }
            )
        }
    }

    fun toggleSplitScreen() {
        _readerState.update { it.copy(isSplitScreen = !it.isSplitScreen) }
    }

    fun setPrimaryTranslation(translationId: String) {
        viewModelScope.launch {
            repository.setPrimaryTranslation(translationId)
            val current = _readerState.value
            val primaryVerses = repository.getChapterVerses(translationId, current.book.id, current.chapter)
            _readerState.update {
                it.copy(primaryTranslationId = translationId, primaryVerses = primaryVerses)
            }
        }
    }

    fun setSplitTranslation(translationId: String) {
        viewModelScope.launch {
            repository.setSplitTranslation(translationId)
            val current = _readerState.value
            val splitVerses = repository.getChapterVerses(translationId, current.book.id, current.chapter)
            _readerState.update {
                it.copy(splitTranslationId = translationId, splitVerses = splitVerses)
            }
        }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch {
            repository.setFontScale(scale)
        }
    }

    fun saveBookmark(
        verse: BibleVerse,
        highlightColor: BibleHighlightColor,
        note: String
    ) {
        viewModelScope.launch {
            repository.saveBookmark(
                bookId = verse.bookId,
                chapter = verse.chapter,
                verse = verse.verse,
                translationId = verse.translationId,
                verseText = verse.text,
                highlightColor = highlightColor,
                note = note
            )
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch {
            repository.deleteBookmark(id)
        }
    }

    fun updateSearchQuery(query: String, recordHistory: Boolean = false) {
        val directRef = BibleReferenceParser.parseSingleOrChapter(query)
        _searchState.update {
            it.copy(
                query = query,
                directReference = directRef,
                isSearching = query.isNotBlank()
            )
        }
        runSearch(query, _searchState.value.scope, recordHistory)
    }

    fun selectSearchScope(scope: BibleSearchScope) {
        _searchState.update { it.copy(scope = scope) }
        val q = _searchState.value.query
        if (q.isNotBlank()) {
            runSearch(q, scope, recordHistory = false)
        }
    }

    fun submitSearch(query: String = _searchState.value.query) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        updateSearchQuery(trimmed, recordHistory = true)
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            repository.clearSearchHistory()
        }
    }

    private fun runSearch(query: String, scope: BibleSearchScope, recordHistory: Boolean) {
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _searchState.update {
                it.copy(
                    isSearching = false,
                    directReference = null,
                    results = BibleSearchResults()
                )
            }
            return
        }

        searchJob = viewModelScope.launch {
            try {
                val translationId = preferences.value.primaryTranslationId
                val results = repository.search(translationId, trimmed, scope)
                if (recordHistory) {
                    val category = if (results.matchingBooks.isNotEmpty() || BibleReferenceParser.parseSingleOrChapter(trimmed) != null) {
                        BibleSearchCategory.BOOK
                    } else {
                        BibleSearchCategory.VERSE
                    }
                    repository.recordSearch(trimmed, category)
                }
                _searchState.update {
                    it.copy(
                        isSearching = false,
                        results = results
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _searchState.update { it.copy(isSearching = false) }
            }
        }
    }
}
