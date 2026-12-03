package com.example.voicejournal.bible.domain

import android.text.SpannableStringBuilder
import com.example.voicejournal.ui.common.richeditor.BibleReferenceSpan
import com.example.voicejournal.ui.common.richeditor.RichTextState
import com.example.voicejournal.ui.common.richeditor.applyBibleReferenceSpans
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BibleReferenceParserTest {

    @Test
    fun parser_matchesAllUserRequestedJohnVariantsAndExcludesTrailingPunctuation() {
        val sample = "Check john 2:3; also John 2:3, then JOHN 2:3; and compact john2:3."
        val refs = BibleReferenceParser.findAll(sample)

        assertEquals(4, refs.size)
        assertEquals(listOf("john 2:3", "John 2:3", "JOHN 2:3", "john2:3"), refs.map { it.rawText })
        refs.forEach { ref ->
            assertEquals(43, ref.bookId)
            assertEquals("John", ref.bookName)
            assertEquals(2, ref.chapter)
            assertEquals(3, ref.startVerse)
            assertEquals(3, ref.endVerse)
            assertEquals("John 2:3", ref.displayLabel)
            assertFalse("Trailing punctuation must not be inside span", ref.rawText.endsWith(";"))
            assertFalse("Trailing punctuation must not be inside span", ref.rawText.endsWith("."))
        }
    }

    @Test
    fun parser_matchesNumberedBooksAbbreviationsAndVerseRanges() {
        val sample = "Study 1 John 4:8, 1Cor13:4-7, Ps. 23:1–6, and Song of Songs 2:4 today."
        val refs = BibleReferenceParser.findAll(sample)

        assertEquals(4, refs.size)

        assertEquals(62, refs[0].bookId)
        assertEquals("1 John 4:8", refs[0].displayLabel)

        assertEquals(46, refs[1].bookId)
        assertEquals("1 Corinthians 13:4-7", refs[1].displayLabel)
        assertEquals(4, refs[1].startVerse)
        assertEquals(7, refs[1].endVerse)

        assertEquals(19, refs[2].bookId)
        assertEquals("Psalms 23:1-6", refs[2].displayLabel)

        assertEquals(22, refs[3].bookId)
        assertEquals("Song of Solomon 2:4", refs[3].displayLabel)
    }

    @Test
    fun parser_rejectsFalsePositivesAndOutOfBoundsChapters() {
        val sample = "The time is 2:30, he 1:05, Mark 12:00, John 99:1, Jude 2:1, and Obadiah 5:2."
        val refs = BibleReferenceParser.findAll(sample)
        assertTrue("Expected no false positives but got: $refs", refs.isEmpty())
    }

    @Test
    fun parseSingleOrChapter_supportsChapterOnlyAndFullReferences() {
        val chOnly = BibleReferenceParser.parseSingleOrChapter("matthew 3")
        assertNotNull(chOnly)
        assertEquals(40, chOnly?.bookId)
        assertEquals(3, chOnly?.chapter)
        assertEquals(1, chOnly?.startVerse)

        val full = BibleReferenceParser.parseSingleOrChapter("john2:3")
        assertNotNull(full)
        assertEquals(43, full?.bookId)
        assertEquals(2, full?.chapter)
        assertEquals(3, full?.startVerse)

        assertNull(BibleReferenceParser.parseSingleOrChapter("matthew 99"))
    }

    @Test
    fun catalog_hasAll66BooksAndCrossesBookBoundariesCleanly() {
        assertEquals(66, BibleBookCatalog.books.size)
        assertEquals(39, BibleBookCatalog.oldTestamentBooks.size)
        assertEquals(27, BibleBookCatalog.newTestamentBooks.size)

        // End of Malachi -> Matthew 1
        assertEquals(40 to 1, BibleBookCatalog.nextChapter(39, 4))
        // Start of Matthew -> Malachi 4
        assertEquals(39 to 4, BibleBookCatalog.previousChapter(40, 1))
        // Boundaries
        assertNull(BibleBookCatalog.previousChapter(1, 1))
        assertNull(BibleBookCatalog.nextChapter(66, 22))
    }

    @Test
    fun richTextState_appliesTransientBibleReferenceSpansWithoutPollutingSavedHtml() {
        val state = RichTextState()
        state.setText("Read john 2:3; and john2:3 for reflection")

        val spanned = SpannableStringBuilder(state.annotatedString.text)
        applyBibleReferenceSpans(spanned)
        val spans = spanned.getSpans(0, spanned.length, BibleReferenceSpan::class.java)
        assertEquals(2, spans.size)
        assertEquals(43, spans[0].reference.bookId)
        assertEquals(2, spans[0].reference.chapter)
        assertEquals(3, spans[0].reference.startVerse)

        val html = state.toHtml()
        assertFalse("Saved HTML should not inject anchor tags for transient Bible links", html.contains("<a "))
        assertTrue(html.contains("john 2:3"))
        assertTrue(html.contains("john2:3"))
    }
}
