package com.example.voicejournal.bible.ui

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.voicejournal.bible.data.BibleBookmark
import com.example.voicejournal.bible.data.BibleHighlightColor
import com.example.voicejournal.bible.data.BibleOfflineDatabaseHelper
import com.example.voicejournal.bible.data.BibleSearchResults
import com.example.voicejournal.bible.data.BibleSearchScope
import com.example.voicejournal.bible.data.BibleTranslation
import com.example.voicejournal.bible.data.BibleVerse
import com.example.voicejournal.bible.domain.BibleBook
import com.example.voicejournal.bible.domain.BibleBookCatalog
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xxhdpi")
class BibleModuleFlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun offlineDatabase_loadsWebAndKjvTranslationsJohn2v3AndSearch() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbHelper = BibleOfflineDatabaseHelper(context)
        try {
            val translations = dbHelper.getTranslations()
            assertEquals(listOf("WEB", "KJV"), translations.map { it.id })

            val john2Web = dbHelper.getVerse("WEB", bookId = 43, chapter = 2, verse = 3)
            val john2Kjv = dbHelper.getVerse("KJV", bookId = 43, chapter = 2, verse = 3)
            assertNotNull(john2Web)
            assertNotNull(john2Kjv)
            assertTrue(john2Web!!.text.contains("wine", ignoreCase = true))
            assertTrue(john2Kjv!!.text.contains("wine", ignoreCase = true))

            val matt1 = dbHelper.getChapterVerses("WEB", bookId = 40, chapter = 1)
            assertEquals(25, matt1.size)

            assertEquals(22, dbHelper.getChapterVerseCount("WEB", bookId = 8, chapter = 1))
            assertEquals(23, dbHelper.getChapterVerseCount("WEB", bookId = 8, chapter = 2))
            assertEquals(23, dbHelper.getChapterVerseCount("KJV", bookId = 8, chapter = 2))

            val (searchHits, total) = dbHelper.searchVerses("WEB", "shepherd", BibleSearchScope.OLD_TESTAMENT, limit = 25)
            assertTrue("Expected Old Testament shepherd search hits", total > 20)
            assertTrue(searchHits.isNotEmpty())
        } finally {
            dbHelper.close()
        }
    }

    @Test
    fun bibleHomeContent_switchesTestamentsAndOpensBooks() {
        var clickedBook: BibleBook? = null

        composeRule.setContent {
            MaterialTheme {
                BibleHomeContent(
                    translationShortName = "WEB",
                    bookmarkCount = 3,
                    onBookClick = { clickedBook = it },
                    onOpenBookmarks = {},
                    onOpenSearch = {},
                    onOpenLanguages = {}
                )
            }
        }

        composeRule.onNodeWithTag("bible_home_title").assertIsDisplayed()
        composeRule.onNodeWithTag("bible_hero_logo").assertIsDisplayed()
        composeRule.onNodeWithText("WEB · Offline Bible").assertIsDisplayed()
        composeRule.onNodeWithText("Genesis").assertIsDisplayed()

        // Switch to New Testament
        composeRule.onNodeWithTag("bible_tab_new_testament").performClick()
        composeRule.onNodeWithText("Matthew").assertIsDisplayed()
        composeRule.onNodeWithText("John").assertIsDisplayed()

        composeRule.onNodeWithTag("bible_book_43").performClick()
        assertEquals(43, clickedBook?.id)
    }

    @Test
    fun bibleReaderContent_supportsChaptersSheetSplitScreenAndAddBookmark() {
        val john = BibleBookCatalog.getById(43)!!
        val webVerses = listOf(
            BibleVerse("WEB", 43, 2, 1, "The third day, there was a wedding in Cana of Galilee."),
            BibleVerse("WEB", 43, 2, 2, "Jesus also was invited, with his disciples, to the wedding."),
            BibleVerse("WEB", 43, 2, 3, "When the wine ran out, Jesus' mother said to him, \"They have no wine.\"")
        )
        val kjvVerses = listOf(
            BibleVerse("KJV", 43, 2, 1, "And the third day there was a marriage in Cana of Galilee."),
            BibleVerse("KJV", 43, 2, 2, "And both Jesus was called, and his disciples, to the marriage."),
            BibleVerse("KJV", 43, 2, 3, "And when they wanted wine, the mother of Jesus saith unto him, They have no wine.")
        )

        var selectedChapter: Int? = null
        var savedColor: BibleHighlightColor? = null
        var savedNote: String? = null
        var splitToggled = false

        composeRule.setContent {
            MaterialTheme {
                BibleReaderContent(
                    state = BibleReaderUiState(
                        book = john,
                        chapter = 2,
                        primaryTranslationId = "WEB",
                        splitTranslationId = "KJV",
                        primaryVerses = webVerses,
                        splitVerses = kjvVerses,
                        selectedVerse = 3,
                        highlightedRange = 3..3,
                        isSplitScreen = false,
                        isLoading = false
                    ),
                    translations = listOf(
                        BibleTranslation("WEB", "English (WEB)", "WEB", "English", "WEB"),
                        BibleTranslation("KJV", "English (KJV)", "KJV", "English", "KJV")
                    ),
                    onBack = {},
                    onPreviousChapter = {},
                    onNextChapter = {},
                    onSelectChapter = { selectedChapter = it },
                    onToggleVerse = {},
                    onToggleSplitScreen = { splitToggled = true },
                    onSelectPrimaryTranslation = {},
                    onSelectSplitTranslation = {},
                    onSaveBookmark = { _, color, note ->
                        savedColor = color
                        savedNote = note
                    },
                    onOpenBookmarks = {},
                    onOpenSearch = {}
                )
            }
        }

        composeRule.onNodeWithTag("bible_reader_heading").assertIsDisplayed()
        composeRule.onNodeWithTag("bible_verse_3").assertIsDisplayed()

        // Toggle parallel split screen
        composeRule.onNodeWithTag("bible_split_toggle").performClick()
        assertTrue(splitToggled)

        // Open Chapters bottom sheet and pick chapter 5
        composeRule.onNodeWithTag("bible_chapter_picker_pill").performClick()
        composeRule.onNodeWithTag("bible_chapters_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("bible_chapter_tile_5").performClick()
        assertEquals(5, selectedChapter)

        // Open Add Bookmark sheet, pick Amber, enter note, and save
        composeRule.onNodeWithTag("bible_add_bookmark_button").performClick()
        composeRule.onNodeWithTag("bible_add_bookmark_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("add_bookmark_color_amber").performClick()
        composeRule.onNodeWithTag("add_bookmark_note_input").performTextInput("First miracle at Cana")
        composeRule.onNodeWithTag("add_bookmark_save_button").performClick()

        assertEquals(BibleHighlightColor.AMBER, savedColor)
        assertEquals("First miracle at Cana", savedNote)
    }

    @Test
    fun bibleBookmarksAndSearchAndLanguages_renderAndFilterCleanly() {
        val bookmarks = listOf(
            BibleBookmark(
                id = 1L,
                bookId = 43,
                chapter = 2,
                verse = 3,
                translationId = "WEB",
                verseText = "They have no wine.",
                highlightColor = BibleHighlightColor.BLUE,
                note = "Wedding at Cana"
            ),
            BibleBookmark(
                id = 2L,
                bookId = 19,
                chapter = 23,
                verse = 1,
                translationId = "WEB",
                verseText = "Yahweh is my shepherd.",
                highlightColor = BibleHighlightColor.AMBER,
                note = "Morning reflection"
            )
        )

        composeRule.setContent {
            MaterialTheme {
                BibleBookmarksContent(
                    bookmarks = bookmarks,
                    onBack = {},
                    onOpenSearch = {},
                    onOpenBookmarkInReader = {},
                    onDeleteBookmark = {}
                )
            }
        }

        composeRule.onNodeWithText("2 saved").assertIsDisplayed()
        composeRule.onNodeWithText("John 2:3").assertIsDisplayed()
        composeRule.onNodeWithText("Psalms 23:1").assertIsDisplayed()

        // Filter by Amber only
        composeRule.onNodeWithTag("bookmark_filter_amber").performClick()
        composeRule.onNodeWithText("Psalms 23:1").assertIsDisplayed()
        composeRule.onNodeWithText("John 2:3").assertDoesNotExist()
    }

    @Test
    fun bibleSearchResults_rendersBooksAndBoldedVerseMatches() {
        val kingsBooks = listOf(
            BibleBookCatalog.getById(11)!!,
            BibleBookCatalog.getById(12)!!
        )
        val verses = listOf(
            BibleVerse("WEB", 12, 8, 3, "She went to appeal to the king for her house and land.")
        )

        var openedVerse: BibleVerse? = null

        composeRule.setContent {
            MaterialTheme {
                BibleSearchContent(
                    state = BibleSearchUiState(
                        query = "king",
                        scope = BibleSearchScope.ALL,
                        isSearching = false,
                        results = BibleSearchResults(
                            query = "king",
                            matchingBooks = kingsBooks,
                            matchingVerses = verses,
                            totalVerseMatches = 148
                        )
                    ),
                    history = emptyList(),
                    onBack = {},
                    onQueryChange = {},
                    onSubmitSearch = {},
                    onSelectScope = {},
                    onClearHistory = {},
                    onOpenBook = {},
                    onOpenVerse = { openedVerse = it },
                    onOpenDirectReference = {}
                )
            }
        }

        composeRule.onNodeWithText("Showing 2 books and 148 verses for \"king\"").assertIsDisplayed()
        composeRule.onNodeWithText("1 Kings").assertIsDisplayed()
        composeRule.onNodeWithText("2 Kings 8:3").assertIsDisplayed()
        composeRule.onNodeWithText("View in Reader").performClick()
        assertEquals(8, openedVerse?.chapter)
        assertEquals(3, openedVerse?.verse)
    }

    @Test
    fun redLetterVerses_renderWordsOfJesusInCrimson_whileKeepingNarrationDefaultColor() {
        val verseText = "Jesus answered him, “Most certainly, I tell you.”"
        val redStart = verseText.indexOf('“')
        val verse = BibleVerse(
            translationId = "WEB",
            bookId = 43,
            chapter = 3,
            verse = 3,
            text = verseText,
            redLetterSpans = com.example.voicejournal.bible.data.parseRedLetterSpans(
                "$redStart:${verseText.length}",
                verseText.length
            )
        )

        val annotated = buildBibleVerseAnnotatedString(verse)
        val redSpans = annotated.spanStyles.filter { it.item.color == BibleTheme.WordsOfJesusRed }
        assertEquals(1, redSpans.size)
        assertEquals(
            "“Most certainly, I tell you.”",
            annotated.text.substring(redSpans.first().start, redSpans.first().end)
        )
    }

    @Test
    fun offlineBibleAsset_providesRedLetterSpansForWebAndKjv() = kotlinx.coroutines.runBlocking {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val helper = com.example.voicejournal.bible.data.BibleOfflineDatabaseHelper(context)
        try {
            // John 3:3 — narration followed by Jesus's words in BOTH WEB & KJV
            for (tid in listOf("WEB", "KJV")) {
                val john3v3 = helper.getVerse(tid, bookId = 43, chapter = 3, verse = 3)
                assertTrue("$tid John 3:3 should exist", john3v3 != null)
                assertEquals("$tid John 3:3 should have 1 red-letter span", 1, john3v3!!.redLetterSpans.size)
                val redSlice = john3v3.text.substring(
                    john3v3.redLetterSpans.first().start,
                    john3v3.redLetterSpans.first().endExclusive
                )
                assertTrue("$tid John 3:3 narration must not be red", john3v3.redLetterSpans.first().start > 10)
                assertTrue("$tid John 3:3 red slice should contain born", redSlice.contains("born", ignoreCase = true))

                // John 3:16 — full verse in red
                val john3v16 = helper.getVerse(tid, bookId = 43, chapter = 3, verse = 16)
                assertTrue("$tid John 3:16 should have red-letter span", john3v16!!.redLetterSpans.isNotEmpty())
                assertEquals(0, john3v16.redLetterSpans.first().start)
                assertEquals(john3v16.text.length, john3v16.redLetterSpans.first().endExclusive)

                // Revelation 1:8 — two split red-letter spans
                val rev1v8 = helper.getVerse(tid, bookId = 66, chapter = 1, verse = 8)
                assertEquals("$tid Rev 1:8 should have 2 red-letter spans", 2, rev1v8!!.redLetterSpans.size)

                // Genesis 1:1 — Old Testament must have no red-letter spans
                val gen1v1 = helper.getVerse(tid, bookId = 1, chapter = 1, verse = 1)
                assertTrue("$tid Gen 1:1 must not have red-letter spans", gen1v1!!.redLetterSpans.isEmpty())
            }
        } finally {
            helper.close()
        }
    }

    @Test
    fun formatSelectedBibleVerses_buildsCompactRangesAndCleanShareText() {
        assertEquals("16", formatVerseNumbersCompact(listOf(16)))
        assertEquals("16-18", formatVerseNumbersCompact(listOf(18, 16, 17)))
        assertEquals("3-4, 16, 18", formatVerseNumbersCompact(listOf(18, 3, 16, 4)))
        assertEquals("John 3:16-18", formatSelectedBibleReference("John", 3, listOf(16, 17, 18)))

        val single = formatSelectedBibleVersesForShare(
            bookName = "John",
            chapter = 3,
            translationId = "WEB",
            verses = listOf(BibleVerse("WEB", 43, 3, 16, "For God so loved the world."))
        )
        assertEquals("\"For God so loved the world.\"\n— John 3:16 (WEB)", single)

        val multi = formatSelectedBibleVersesForShare(
            bookName = "John",
            chapter = 3,
            translationId = "WEB",
            verses = listOf(
                BibleVerse("WEB", 43, 3, 17, "For God didn't send his Son to judge."),
                BibleVerse("WEB", 43, 3, 16, "For God so loved the world.")
            )
        )
        assertEquals(
            "16 For God so loved the world.\n17 For God didn't send his Son to judge.\n— John 3:16-17 (WEB)",
            multi
        )
    }

    @Test
    fun bibleReader_longPressEntersMultiVerseSelection_supportsCopyAndShare() {
        val johnBook = BibleBookCatalog.getById(43)!!
        val verses = listOf(
            BibleVerse("WEB", 43, 3, 1, "Now there was a man of the Pharisees named Nicodemus."),
            BibleVerse("WEB", 43, 3, 2, "He came to him by night."),
            BibleVerse("WEB", 43, 3, 3, "Jesus answered him, “Most certainly, I tell you.”"),
            BibleVerse("WEB", 43, 3, 4, "Nicodemus said to him, “How can a man be born when he is old?”")
        )
        var copiedRef: String? = null
        var copiedText: String? = null
        var sharedRef: String? = null
        var sharedText: String? = null

        composeRule.setContent {
            MaterialTheme {
                BibleReaderContent(
                    state = BibleReaderUiState(
                        book = johnBook,
                        chapter = 3,
                        primaryTranslationId = "WEB",
                        splitTranslationId = "KJV",
                        primaryVerses = verses,
                        isLoading = false
                    ),
                    translations = listOf(
                        BibleTranslation("WEB", "English (WEB)", "WEB", "English", "World English Bible")
                    ),
                    onBack = {},
                    onPreviousChapter = {},
                    onNextChapter = {},
                    onSelectChapter = {},
                    onToggleVerse = {},
                    onToggleSplitScreen = {},
                    onSelectPrimaryTranslation = {},
                    onSelectSplitTranslation = {},
                    onSaveBookmark = { _, _, _ -> },
                    onOpenBookmarks = {},
                    onOpenSearch = {},
                    onCopyVerses = { ref, text ->
                        copiedRef = ref
                        copiedText = text
                    },
                    onShareVerses = { ref, text ->
                        sharedRef = ref
                        sharedText = text
                    }
                )
            }
        }

        // Long-press verse 1 -> enters selection mode
        composeRule.onNodeWithTag("bible_verse_1").performTouchInput { longClick() }
        composeRule.onNodeWithTag("bible_selection_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("bible_selection_action_bar").assertIsDisplayed()
        composeRule.onNodeWithText("John 3:1").assertIsDisplayed()

        // Tap verses 2 and 4 to multi-select -> "John 3:1-2, 4"
        composeRule.onNodeWithTag("bible_verse_2").performClick()
        composeRule.onNodeWithTag("bible_verse_4").performClick()
        composeRule.onNodeWithText("John 3:1-2, 4").assertIsDisplayed()

        // Tap Copy -> copies formatted passage and exits selection mode
        composeRule.onNodeWithTag("bible_selection_copy_button").performClick()
        assertEquals("John 3:1-2, 4", copiedRef)
        assertTrue(copiedText.orEmpty().contains("1 Now there was a man"))
        assertTrue(copiedText.orEmpty().contains("2 He came to him by night."))
        assertTrue(copiedText.orEmpty().contains("4 Nicodemus said to him"))
        assertTrue(copiedText.orEmpty().endsWith("— John 3:1-2, 4 (WEB)"))
        composeRule.onNodeWithTag("bible_selection_action_bar").assertDoesNotExist()

        // Long-press verse 3 -> tap Share -> shares single verse cleanly and exits selection mode
        composeRule.onNodeWithTag("bible_verse_3").performTouchInput { longClick() }
        composeRule.onNodeWithTag("bible_selection_share_button").performClick()
        assertEquals("John 3:3", sharedRef)
        assertEquals(
            "\"Jesus answered him, “Most certainly, I tell you.”\"\n— John 3:3 (WEB)",
            sharedText
        )
        composeRule.onNodeWithTag("bible_selection_action_bar").assertDoesNotExist()
    }

    @Test
    fun bibleReader_chaptersSheet_changeBookNavigatesToBooksScreen() {
        val johnBook = BibleBookCatalog.getById(43)!!
        val verses = listOf(
            BibleVerse("WEB", 43, 3, 16, "For God so loved the world.")
        )
        var openBooksCalled = false

        composeRule.setContent {
            MaterialTheme {
                BibleReaderContent(
                    state = BibleReaderUiState(
                        book = johnBook,
                        chapter = 3,
                        primaryTranslationId = "WEB",
                        splitTranslationId = "KJV",
                        primaryVerses = verses,
                        isLoading = false
                    ),
                    translations = listOf(
                        BibleTranslation("WEB", "English (WEB)", "WEB", "English", "World English Bible")
                    ),
                    onBack = {},
                    onPreviousChapter = {},
                    onNextChapter = {},
                    onSelectChapter = {},
                    onToggleVerse = {},
                    onToggleSplitScreen = {},
                    onSelectPrimaryTranslation = {},
                    onSelectSplitTranslation = {},
                    onSaveBookmark = { _, _, _ -> },
                    onOpenBookmarks = {},
                    onOpenSearch = {},
                    onOpenBooks = { openBooksCalled = true }
                )
            }
        }

        composeRule.onNodeWithTag("bible_chapter_picker_pill").performClick()
        composeRule.onNodeWithTag("bible_chapters_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("bible_chapters_change_book").assertIsDisplayed()
        composeRule.onNodeWithTag("bible_chapters_change_book").performClick()

        assertTrue("Expected Change Book button to invoke onOpenBooks", openBooksCalled)
        composeRule.onNodeWithTag("bible_chapters_sheet").assertDoesNotExist()
    }

    @Test
    fun bibleHome_clickingRuthOpensChapterAndVersePicker_supportsTypingAndGridSelection() {
        var openedBook: BibleBook? = null
        var openedChapter: Int? = null
        var openedVerse: Int? = null

        composeRule.setContent {
            MaterialTheme {
                BibleHomeContent(
                    translationShortName = "WEB",
                    bookmarkCount = 0,
                    onBookClick = {},
                    onOpenPassage = { book, chapter, verse ->
                        openedBook = book
                        openedChapter = chapter
                        openedVerse = verse
                    },
                    onLoadVerseCount = { _, chapter ->
                        when (chapter) {
                            1 -> 22
                            2 -> 23
                            3 -> 18
                            else -> 22
                        }
                    },
                    onOpenBookmarks = {},
                    onOpenSearch = {},
                    onOpenLanguages = {}
                )
            }
        }

        // Scroll to Ruth (book ID 8) and tap it -> opens Chapter & Verse picker sheet
        composeRule.onNodeWithTag("bible_book_list")
            .performScrollToNode(hasTestTag("bible_book_8"))
        composeRule.onNodeWithTag("bible_book_8").performClick()
        composeRule.onNodeWithTag("bible_book_jump_sheet").assertIsDisplayed()

        // Grid flow: tap Chapter 2 -> switches to Verse grid -> tap Verse 12 -> opens Ruth 2:12
        composeRule.onNodeWithTag("bible_jump_chapter_2").performClick()
        composeRule.onNodeWithText("Verse (Ch. 2)").assertIsDisplayed()
        composeRule.onNodeWithTag("bible_jump_verse_12").performClick()

        assertEquals(8, openedBook?.id)
        assertEquals("Ruth", openedBook?.name)
        assertEquals(2, openedChapter)
        assertEquals(12, openedVerse)
        composeRule.onNodeWithTag("bible_book_jump_sheet").assertDoesNotExist()

        // Typing flow: reopen Ruth -> type Chapter 3 directly (no stale "1" prefix) and Verse 9 -> tap Open button
        composeRule.onNodeWithTag("bible_book_8").performClick()
        composeRule.onNodeWithTag("bible_book_jump_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("bible_jump_chapter_input").performTextInput("3")
        composeRule.onNodeWithTag("bible_jump_verse_input").performTextInput("9")
        composeRule.onNodeWithText("Open Ruth 3:9").assertIsDisplayed()
        composeRule.onNodeWithTag("bible_jump_open_button").performClick()

        assertEquals(8, openedBook?.id)
        assertEquals(3, openedChapter)
        assertEquals(9, openedVerse)
        composeRule.onNodeWithTag("bible_book_jump_sheet").assertDoesNotExist()

        // Out-of-range hint + Chapter-only flow: typing "9" in 4-chapter Ruth shows hint & clamps cleanly to Ch. 4
        composeRule.onNodeWithTag("bible_book_8").performClick()
        composeRule.onNodeWithTag("bible_jump_chapter_input").performTextInput("9")
        composeRule.onNodeWithText("Ruth has 4 chapters — jumping to Ch. 4").assertIsDisplayed()
        composeRule.onNodeWithText("Open Ruth 4").assertIsDisplayed()
        composeRule.onNodeWithTag("bible_jump_open_button").performClick()

        assertEquals(8, openedBook?.id)
        assertEquals(4, openedChapter)
        assertEquals(null, openedVerse)
    }
}
