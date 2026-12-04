package com.example.voicejournal.bible.data

import com.example.voicejournal.bible.domain.BibleBookCatalog
import com.example.voicejournal.bible.domain.BibleTestament
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class BibleRepository(
    private val offlineDb: BibleOfflineDatabaseHelper,
    private val userDao: BibleUserDao,
    private val prefsRepo: BiblePreferencesRepository
) {
    val preferences: Flow<BibleUserPreferences> = prefsRepo.preferences

    val allBookmarks: Flow<List<BibleBookmark>> = userDao.observeAllBookmarks().map { list ->
        list.map { it.toDomain() }
    }

    val searchHistory: Flow<List<BibleSearchHistoryItem>> = userDao.observeSearchHistory().map { list ->
        list.map {
            BibleSearchHistoryItem(
                id = it.id,
                query = it.query,
                category = BibleSearchCategory.fromId(it.category),
                timestamp = it.timestamp
            )
        }
    }

    fun observeBookmarksForChapter(bookId: Int, chapter: Int): Flow<List<BibleBookmark>> {
        return userDao.observeBookmarksForChapter(bookId, chapter).map { list ->
            list.map { it.toDomain() }
        }
    }

    suspend fun getTranslations(): List<BibleTranslation> = offlineDb.getTranslations()

    suspend fun getChapterVerses(
        translationId: String,
        bookId: Int,
        chapter: Int
    ): List<BibleVerse> = offlineDb.getChapterVerses(translationId, bookId, chapter)

    suspend fun getVerse(
        translationId: String,
        bookId: Int,
        chapter: Int,
        verse: Int
    ): BibleVerse? = offlineDb.getVerse(translationId, bookId, chapter, verse)

    suspend fun getChapterVerseCount(
        translationId: String,
        bookId: Int,
        chapter: Int
    ): Int = offlineDb.getChapterVerseCount(translationId, bookId, chapter)

    suspend fun search(
        translationId: String,
        query: String,
        scope: BibleSearchScope
    ): BibleSearchResults {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return BibleSearchResults(query = "")
        val testament = when (scope) {
            BibleSearchScope.ALL -> null
            BibleSearchScope.OLD_TESTAMENT -> BibleTestament.OLD
            BibleSearchScope.NEW_TESTAMENT -> BibleTestament.NEW
        }
        val books = BibleBookCatalog.searchBooks(trimmed, testament)
        val (verses, totalCount) = offlineDb.searchVerses(translationId, trimmed, scope)
        return BibleSearchResults(
            query = trimmed,
            matchingBooks = books,
            matchingVerses = verses,
            totalVerseMatches = totalCount
        )
    }

    suspend fun saveBookmark(
        bookId: Int,
        chapter: Int,
        verse: Int,
        translationId: String,
        verseText: String,
        highlightColor: BibleHighlightColor,
        note: String
    ) {
        val existing = userDao.getBookmarkForVerse(bookId, chapter, verse)
        val entity = BibleBookmarkEntity(
            id = existing?.id ?: 0L,
            bookId = bookId,
            chapter = chapter,
            verse = verse,
            translationId = translationId,
            verseText = verseText,
            highlightColor = highlightColor.id,
            note = note.trim().take(300),
            createdAt = System.currentTimeMillis()
        )
        userDao.upsertBookmark(entity)
    }

    suspend fun deleteBookmark(id: Long) {
        userDao.deleteBookmarkById(id)
    }

    suspend fun recordSearch(query: String, category: BibleSearchCategory) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        userDao.deleteMatchingSearchHistory(trimmed, category.id)
        userDao.insertSearchHistory(
            BibleSearchHistoryEntity(
                query = trimmed,
                category = category.id,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearSearchHistory() {
        userDao.clearSearchHistory()
    }

    suspend fun setPrimaryTranslation(translationId: String) {
        prefsRepo.setPrimaryTranslation(translationId)
    }

    suspend fun setSplitTranslation(translationId: String) {
        prefsRepo.setSplitTranslation(translationId)
    }

    suspend fun setLastRead(bookId: Int, chapter: Int) {
        prefsRepo.setLastRead(bookId, chapter)
    }

    suspend fun setFontScale(scale: Float) {
        prefsRepo.setFontScale(scale)
    }

    suspend fun setBibleFeatureEnabled(enabled: Boolean) {
        prefsRepo.setBibleFeatureEnabled(enabled)
    }

    suspend fun setBibleReferenceLinksEnabled(enabled: Boolean) {
        prefsRepo.setBibleReferenceLinksEnabled(enabled)
    }

    suspend fun completePersonalization(enableBible: Boolean) {
        prefsRepo.completePersonalization(enableBible)
    }

    suspend fun getOfflineStorageBytes(): Long = offlineDb.getStorageSizeBytes()

    private fun BibleBookmarkEntity.toDomain(): BibleBookmark = BibleBookmark(
        id = id,
        bookId = bookId,
        chapter = chapter,
        verse = verse,
        translationId = translationId,
        verseText = verseText,
        highlightColor = BibleHighlightColor.fromId(highlightColor),
        note = note,
        createdAt = createdAt
    )
}
