package com.example.voicejournal.bible.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.GZIPInputStream

class BibleOfflineDatabaseHelper(private val context: Context) {

    companion object {
        private const val ASSET_GZ_PATH = "bible/bible_offline.gzdb"
        private const val LEGACY_DB_FILE_NAME = "bible_offline_v1.db"
        private const val DB_FILE_NAME = "bible_offline_v2.db"
        private const val MAX_SEARCH_RESULTS = 200
    }

    private val openMutex = Mutex()
    @Volatile
    private var database: SQLiteDatabase? = null

    private suspend fun getDatabase(): SQLiteDatabase {
        database?.takeIf { it.isOpen }?.let { return it }
        return openMutex.withLock {
            database?.takeIf { it.isOpen }?.let { return@withLock it }
            withContext(Dispatchers.IO) {
                val dbFile = ensureExtractedDatabaseFile()
                SQLiteDatabase.openDatabase(
                    dbFile.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY
                ).also { database = it }
            }
        }
    }

    private fun ensureExtractedDatabaseFile(): File {
        val dbFile = context.getDatabasePath(DB_FILE_NAME)
        val legacyFile = context.getDatabasePath(LEGACY_DB_FILE_NAME)
        if (legacyFile.exists()) {
            legacyFile.delete()
        }
        if (dbFile.exists() && dbFile.length() > 100_000L) {
            return dbFile
        }
        dbFile.parentFile?.mkdirs()
        val tempFile = File(dbFile.parentFile, "$DB_FILE_NAME.tmp")
        context.assets.open(ASSET_GZ_PATH).use { raw ->
            GZIPInputStream(raw).use { gzip ->
                FileOutputStream(tempFile).use { out ->
                    gzip.copyTo(out, bufferSize = 32 * 1024)
                }
            }
        }
        if (dbFile.exists()) {
            dbFile.delete()
        }
        if (!tempFile.renameTo(dbFile)) {
            tempFile.copyTo(dbFile, overwrite = true)
            tempFile.delete()
        }
        return dbFile
    }

    suspend fun getTranslations(): List<BibleTranslation> = withContext(Dispatchers.IO) {
        val db = getDatabase()
        val list = mutableListOf<BibleTranslation>()
        db.rawQuery(
            "SELECT id, name, short_name, language, description FROM translations ORDER BY CASE id WHEN 'WEB' THEN 0 WHEN 'KJV' THEN 1 ELSE 2 END, name",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(
                    BibleTranslation(
                        id = cursor.getString(0),
                        name = cursor.getString(1),
                        shortName = cursor.getString(2),
                        language = cursor.getString(3),
                        description = cursor.getString(4)
                    )
                )
            }
        }
        list
    }

    suspend fun getChapterVerses(
        translationId: String,
        bookId: Int,
        chapter: Int
    ): List<BibleVerse> = withContext(Dispatchers.IO) {
        val db = getDatabase()
        val list = mutableListOf<BibleVerse>()
        db.rawQuery(
            "SELECT verse, text, red_letter_ranges FROM verses WHERE translation_id = ? AND book_id = ? AND chapter = ? ORDER BY verse ASC",
            arrayOf(translationId, bookId.toString(), chapter.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val verseText = cursor.getString(1)
                val redRaw = if (cursor.isNull(2)) null else cursor.getString(2)
                list.add(
                    BibleVerse(
                        translationId = translationId,
                        bookId = bookId,
                        chapter = chapter,
                        verse = cursor.getInt(0),
                        text = verseText,
                        redLetterSpans = parseRedLetterSpans(redRaw, verseText.length)
                    )
                )
            }
        }
        list
    }

    suspend fun getVerse(
        translationId: String,
        bookId: Int,
        chapter: Int,
        verse: Int
    ): BibleVerse? = withContext(Dispatchers.IO) {
        val db = getDatabase()
        db.rawQuery(
            "SELECT text, red_letter_ranges FROM verses WHERE translation_id = ? AND book_id = ? AND chapter = ? AND verse = ? LIMIT 1",
            arrayOf(translationId, bookId.toString(), chapter.toString(), verse.toString())
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                val verseText = cursor.getString(0)
                val redRaw = if (cursor.isNull(1)) null else cursor.getString(1)
                BibleVerse(
                    translationId = translationId,
                    bookId = bookId,
                    chapter = chapter,
                    verse = verse,
                    text = verseText,
                    redLetterSpans = parseRedLetterSpans(redRaw, verseText.length)
                )
            } else {
                null
            }
        }
    }

    suspend fun getChapterVerseCount(
        translationId: String,
        bookId: Int,
        chapter: Int
    ): Int = withContext(Dispatchers.IO) {
        val db = getDatabase()
        db.rawQuery(
            "SELECT COUNT(*) FROM verses WHERE translation_id = ? AND book_id = ? AND chapter = ?",
            arrayOf(translationId, bookId.toString(), chapter.toString())
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    suspend fun searchVerses(
        translationId: String,
        query: String,
        scope: BibleSearchScope,
        limit: Int = MAX_SEARCH_RESULTS
    ): Pair<List<BibleVerse>, Int> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList<BibleVerse>() to 0
        val db = getDatabase()
        val scopeClause = when (scope) {
            BibleSearchScope.ALL -> ""
            BibleSearchScope.OLD_TESTAMENT -> " AND book_id BETWEEN 1 AND 39"
            BibleSearchScope.NEW_TESTAMENT -> " AND book_id BETWEEN 40 AND 66"
        }
        val likeArg = "%$trimmed%"
        val totalCount = db.rawQuery(
            "SELECT COUNT(*) FROM verses WHERE translation_id = ?$scopeClause AND text LIKE ? COLLATE NOCASE",
            arrayOf(translationId, likeArg)
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }

        val list = mutableListOf<BibleVerse>()
        db.rawQuery(
            "SELECT book_id, chapter, verse, text, red_letter_ranges FROM verses WHERE translation_id = ?$scopeClause AND text LIKE ? COLLATE NOCASE ORDER BY book_id ASC, chapter ASC, verse ASC LIMIT ?",
            arrayOf(translationId, likeArg, limit.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val verseText = cursor.getString(3)
                val redRaw = if (cursor.isNull(4)) null else cursor.getString(4)
                list.add(
                    BibleVerse(
                        translationId = translationId,
                        bookId = cursor.getInt(0),
                        chapter = cursor.getInt(1),
                        verse = cursor.getInt(2),
                        text = verseText,
                        redLetterSpans = parseRedLetterSpans(redRaw, verseText.length)
                    )
                )
            }
        }
        list to totalCount
    }

    suspend fun getStorageSizeBytes(): Long = withContext(Dispatchers.IO) {
        val dbFile = ensureExtractedDatabaseFile()
        dbFile.length()
    }

    fun close() {
        database?.close()
        database = null
    }
}
