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
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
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

    @Test
    fun richEditText_tappingRom4v4_triggersCallbackInEditableAndReadOnlyModes() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val state = RichTextState()
        state.setText("Check Rom4:4 today")

        // 1. Editable mode (AddVoiceNoteScreen)
        val editableView = com.example.voicejournal.ui.common.richeditor.RichEditText(context).apply {
            linksClickable = true
            isFocusable = true
            isFocusableInTouchMode = true
            isCursorVisible = false
            state.bindEditor(this)
            measure(
                android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(1600, android.view.View.MeasureSpec.EXACTLY)
            )
            layout(0, 0, 1080, 1600)
        }

        val hitsEditable = mutableListOf<BibleReference>()
        editableView.onBibleReferenceClick = { hitsEditable.add(it) }

        val l = editableView.layout
        assertNotNull("Layout must be initialized", l)
        val romStart = "Check ".length // index 6 ('R')
        val romEnd = romStart + "Rom4:4".length // index 12 (end of '4')
        val lineY = editableView.totalPaddingTop + (l.getLineTop(0) + l.getLineBottom(0)) / 2f
        val startX = editableView.totalPaddingLeft + l.getPrimaryHorizontal(romStart)
        val midX = editableView.totalPaddingLeft + (l.getPrimaryHorizontal(romStart) + l.getPrimaryHorizontal(romEnd)) / 2f
        val endX = editableView.totalPaddingLeft + l.getPrimaryHorizontal(romEnd)

        // Dispatch tap on start ('R'), middle (':'), and end ('4') with realistic 10px finger jitter
        for (tapX in listOf(startX, midX, endX)) {
            val downTime = android.os.SystemClock.uptimeMillis()
            val down = android.view.MotionEvent.obtain(downTime, downTime, android.view.MotionEvent.ACTION_DOWN, tapX, lineY, 0)
            val move = android.view.MotionEvent.obtain(downTime, downTime + 20, android.view.MotionEvent.ACTION_MOVE, tapX + 4f, lineY + 10f, 0)
            val up = android.view.MotionEvent.obtain(downTime, downTime + 40, android.view.MotionEvent.ACTION_UP, tapX + 4f, lineY + 10f, 0)
            editableView.onTouchEvent(down)
            editableView.onTouchEvent(move)
            editableView.onTouchEvent(up)
            down.recycle()
            move.recycle()
            up.recycle()
        }
        assertFalse("Tapping a Bible reference must not grab focus or pop up the keyboard", editableView.hasFocus())
        editableView.clearFocus()
        editableView.cancelLongPress()

        assertEquals(3, hitsEditable.size)
        hitsEditable.forEach { ref ->
            assertEquals(45, ref.bookId)
            assertEquals("Romans", ref.bookName)
            assertEquals(4, ref.chapter)
            assertEquals(4, ref.startVerse)
        }

        // 2. Read-only mode (PreviewScreen)
        val readOnlyState = RichTextState()
        readOnlyState.setHtml("<p>Rom4:4</p>")
        val readOnlyView = com.example.voicejournal.ui.common.richeditor.RichEditText(context).apply {
            linksClickable = true
            isFocusable = false
            isFocusableInTouchMode = false
            readOnlyState.bindEditor(this)
            measure(
                android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(1600, android.view.View.MeasureSpec.EXACTLY)
            )
            layout(0, 0, 1080, 1600)
        }
        val hitsReadOnly = mutableListOf<BibleReference>()
        readOnlyView.onBibleReferenceClick = { hitsReadOnly.add(it) }

        val rl = readOnlyView.layout
        assertNotNull(rl)
        val rY = readOnlyView.totalPaddingTop + (rl.getLineTop(0) + rl.getLineBottom(0)) / 2f
        val rEndX = readOnlyView.totalPaddingLeft + rl.getLineRight(0)
        val t0 = android.os.SystemClock.uptimeMillis()
        val rDown = android.view.MotionEvent.obtain(t0, t0, android.view.MotionEvent.ACTION_DOWN, rEndX, rY, 0)
        val rMove = android.view.MotionEvent.obtain(t0, t0 + 15, android.view.MotionEvent.ACTION_MOVE, rEndX + 12f, rY + 6f, 0)
        val rUp = android.view.MotionEvent.obtain(t0, t0 + 30, android.view.MotionEvent.ACTION_UP, rEndX + 12f, rY + 6f, 0)
        assertTrue(readOnlyView.onTouchEvent(rDown))
        assertTrue(readOnlyView.onTouchEvent(rMove))
        assertTrue(readOnlyView.onTouchEvent(rUp))
        rDown.recycle()
        rMove.recycle()
        rUp.recycle()

        // Tapping in the far-left notebook margin must NOT falsely hit Rom4:4 at line start
        val mDown = android.view.MotionEvent.obtain(t0 + 100, t0 + 100, android.view.MotionEvent.ACTION_DOWN, 4f, rY, 0)
        assertFalse(readOnlyView.onTouchEvent(mDown))
        mDown.recycle()

        assertEquals(1, hitsReadOnly.size)
        assertEquals("Romans 4:4", hitsReadOnly.first().displayLabel)
        ShadowLooper.idleMainLooper()
    }
}
