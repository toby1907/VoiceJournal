package com.example.voicejournal.bible.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "bible_bookmarks")
data class BibleBookmarkEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val translationId: String,
    val verseText: String,
    val highlightColor: String,
    val note: String,
    val createdAt: Long
)

@Entity(tableName = "bible_search_history")
data class BibleSearchHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val query: String,
    val category: String,
    val timestamp: Long
)

@Dao
interface BibleUserDao {
    @Query("SELECT * FROM bible_bookmarks ORDER BY createdAt DESC")
    fun observeAllBookmarks(): Flow<List<BibleBookmarkEntity>>

    @Query("SELECT * FROM bible_bookmarks WHERE bookId = :bookId AND chapter = :chapter ORDER BY verse ASC")
    fun observeBookmarksForChapter(bookId: Int, chapter: Int): Flow<List<BibleBookmarkEntity>>

    @Query("SELECT * FROM bible_bookmarks WHERE bookId = :bookId AND chapter = :chapter AND verse = :verse LIMIT 1")
    suspend fun getBookmarkForVerse(bookId: Int, chapter: Int, verse: Int): BibleBookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BibleBookmarkEntity): Long

    @Query("DELETE FROM bible_bookmarks WHERE id = :id")
    suspend fun deleteBookmarkById(id: Long)

    @Query("DELETE FROM bible_bookmarks WHERE bookId = :bookId AND chapter = :chapter AND verse = :verse")
    suspend fun deleteBookmarkForVerse(bookId: Int, chapter: Int, verse: Int)

    @Query("SELECT * FROM bible_search_history ORDER BY timestamp DESC LIMIT 20")
    fun observeSearchHistory(): Flow<List<BibleSearchHistoryEntity>>

    @Query("DELETE FROM bible_search_history WHERE LOWER(query) = LOWER(:query) AND category = :category")
    suspend fun deleteMatchingSearchHistory(query: String, category: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchHistory(item: BibleSearchHistoryEntity): Long

    @Query("DELETE FROM bible_search_history")
    suspend fun clearSearchHistory()
}

@Database(
    entities = [BibleBookmarkEntity::class, BibleSearchHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class BibleUserDatabase : RoomDatabase() {
    abstract fun bibleUserDao(): BibleUserDao

    companion object {
        @Volatile
        private var instance: BibleUserDatabase? = null

        fun getInstance(context: Context): BibleUserDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BibleUserDatabase::class.java,
                    "bible_user.db"
                ).build().also { instance = it }
            }
        }
    }
}
