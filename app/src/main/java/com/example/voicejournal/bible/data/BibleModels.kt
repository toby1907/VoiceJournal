package com.example.voicejournal.bible.data

import com.example.voicejournal.bible.domain.BibleBook
import com.example.voicejournal.bible.domain.BibleBookCatalog

data class BibleTranslation(
    val id: String,
    val name: String,
    val shortName: String,
    val language: String,
    val description: String
)

data class BibleVerse(
    val translationId: String,
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val text: String
) {
    val bookName: String
        get() = BibleBookCatalog.getById(bookId)?.name ?: "Book $bookId"

    val referenceLabel: String
        get() = "$bookName $chapter:$verse"
}

enum class BibleHighlightColor(val id: String, val label: String) {
    BLUE("BLUE", "Blue"),
    RED("RED", "Red"),
    AMBER("AMBER", "Amber"),
    GREEN("GREEN", "Green");

    companion object {
        fun fromId(id: String?): BibleHighlightColor {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: BLUE
        }
    }
}

data class BibleBookmark(
    val id: Long = 0L,
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val translationId: String,
    val verseText: String,
    val highlightColor: BibleHighlightColor,
    val note: String,
    val createdAt: Long = System.currentTimeMillis()
) {
    val bookName: String
        get() = BibleBookCatalog.getById(bookId)?.name ?: "Book $bookId"

    val referenceLabel: String
        get() = "$bookName $chapter:$verse"
}

enum class BibleSearchCategory(val id: String) {
    BOOK("BOOK"),
    VERSE("VERSE");

    companion object {
        fun fromId(id: String?): BibleSearchCategory {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: VERSE
        }
    }
}

data class BibleSearchHistoryItem(
    val id: Long = 0L,
    val query: String,
    val category: BibleSearchCategory,
    val timestamp: Long = System.currentTimeMillis()
)

enum class BibleSearchScope(val label: String) {
    ALL("All"),
    OLD_TESTAMENT("Old Testament"),
    NEW_TESTAMENT("New Testament")
}

data class BibleSearchResults(
    val query: String = "",
    val matchingBooks: List<BibleBook> = emptyList(),
    val matchingVerses: List<BibleVerse> = emptyList(),
    val totalVerseMatches: Int = 0
)

data class BibleUserPreferences(
    val primaryTranslationId: String = "WEB",
    val splitTranslationId: String = "KJV",
    val lastBookId: Int = 40,
    val lastChapter: Int = 1,
    val fontScale: Float = 1.0f
)
