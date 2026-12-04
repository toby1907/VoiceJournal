package com.example.voicejournal.ui.main.mainScreen

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.voicejournal.Data.model.VoiceJournal
import com.example.voicejournal.Data.model.hashNotePin
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xxhdpi")
class MainScreenHomeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val utcZone: ZoneId = ZoneId.of("UTC")

    @After
    fun tearDown() {
        AudioDurationCache.clear()
    }

    private fun sampleNote(
        id: Int,
        date: LocalDate,
        hour: Int = 9,
        heading: String? = "Note $id",
        richBodyHtml: String = "<p>Details for note $id</p>",
        audioPath: String = "",
        imageUris: List<String>? = null,
        favourite: Boolean = false,
        folderName: String? = null,
        isLocked: Boolean = false
    ): VoiceJournal {
        return VoiceJournal(
            id = id,
            title = richBodyHtml,
            content = heading,
            created = date.atTime(hour, 15).atZone(utcZone).toInstant().toEpochMilli(),
            fileName = audioPath,
            color = -1,
            imageUris = imageUris,
            tags = emptyList(),
            favourite = favourite,
            folderName = folderName,
            isLocked = isLocked,
            lockPinHash = if (isLocked) hashNotePin("1234") else null
        )
    }

    @Test
    fun formatAudioDurationLabel_formatsSecondsMinutesAndHours() {
        assertEquals("", formatAudioDurationLabel(-100L))
        assertEquals("", formatAudioDurationLabel(0L))
        assertEquals("0:01", formatAudioDurationLabel(400L))
        assertEquals("0:08", formatAudioDurationLabel(8_000L))
        assertEquals("1:24", formatAudioDurationLabel(84_000L))
        assertEquals("1:02:05", formatAudioDurationLabel(3_725_000L))
    }

    @Test
    fun homeFiltersAndDateHeaders_workAccuratelyAndRespectLocks() {
        val today = LocalDate.of(2026, 11, 27)
        val yesterday = LocalDate.of(2026, 11, 26)
        val older = LocalDate.of(2026, 11, 10)

        assertEquals("Today · Nov 27", formatHomeDateGroupHeader(today, today, Locale.US))
        assertEquals("Yesterday · Nov 26", formatHomeDateGroupHeader(yesterday, today, Locale.US))
        assertEquals("November 10, 2026 · Tue", formatHomeDateGroupHeader(older, today, Locale.US))

        val voiceNote = sampleNote(id = 1, date = today, audioPath = "/tmp/a.mp3")
        val photoNote = sampleNote(id = 2, date = yesterday, imageUris = listOf("content://img/1"), favourite = true)
        val lockedVoice = sampleNote(id = 3, date = older, audioPath = "/tmp/secret.mp3", isLocked = true)

        val all = listOf(voiceNote, photoNote, lockedVoice)
        assertEquals(listOf(1), filterNotesByQuickFilter(all, HomeQuickFilter.VOICE).map { it.id })
        assertEquals(listOf(2), filterNotesByQuickFilter(all, HomeQuickFilter.PHOTOS).map { it.id })
        assertEquals(listOf(2), filterNotesByQuickFilter(all, HomeQuickFilter.FAVORITES).map { it.id })
    }

    @Test
    fun newJournalItem_withAudioFile_displaysAudioIconAndDuration() {
        val today = LocalDate.of(2026, 11, 27)
        val audioPath = "/tmp/cached_voice_memo.mp3"
        AudioDurationCache.put(audioPath, 84_000L)

        val audioNote = sampleNote(
            id = 5,
            date = today,
            heading = "Morning Voice Memo",
            audioPath = audioPath
        )

        composeRule.setContent {
            MaterialTheme {
                NewJournalItem(voiceJournal = audioNote)
            }
        }

        composeRule.onNodeWithText("Morning Voice Memo").assertIsDisplayed()
        composeRule.onNodeWithTag("note_audio_duration_badge").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Audio file").assertIsDisplayed()
        composeRule.onNodeWithText("1:24").assertIsDisplayed()
    }

    @Test
    fun newJournalItem_lockedNote_hidesPrivateContentAndAudioBadge() {
        val today = LocalDate.of(2026, 11, 27)
        val lockedAudioNote = sampleNote(
            id = 6,
            date = today,
            heading = "Secret Plan",
            audioPath = "/tmp/secret.mp3",
            isLocked = true
        )

        composeRule.setContent {
            MaterialTheme {
                NewJournalItem(voiceJournal = lockedAudioNote, audioDurationMsOverride = 45_000L)
            }
        }

        composeRule.onNodeWithText("Locked note").assertIsDisplayed()
        composeRule.onNodeWithText("Secret Plan").assertDoesNotExist()
        composeRule.onNodeWithTag("note_audio_duration_badge").assertDoesNotExist()
    }

    @Test
    fun noteListContent_supportsQuickFiltersFolderChipAndEmptyState() {
        val today = LocalDate.of(2026, 11, 27)
        val audioPath = "/tmp/memo_45s.mp3"
        AudioDurationCache.put(audioPath, 45_000L)

        val voiceNote = sampleNote(id = 1, date = today, hour = 10, heading = "Voice Summary", audioPath = audioPath, folderName = "Work")
        val textNote = sampleNote(id = 2, date = today, hour = 8, heading = "Quick Idea", folderName = "Work")

        var opened: VoiceJournal? = null
        var clearedFolder = false

        composeRule.setContent {
            MaterialTheme {
                NoteListContent(
                    journals = listOf(voiceNote, textNote),
                    selectedFolder = "Work",
                    onClearFolder = { clearedFolder = true },
                    onOpenJournal = { opened = it },
                    today = today,
                    zoneId = utcZone
                )
            }
        }

        composeRule.onNodeWithText("Voice Summary").assertIsDisplayed()
        composeRule.onNodeWithText("0:45").assertIsDisplayed()
        composeRule.onNodeWithText("Quick Idea").assertIsDisplayed()
        composeRule.onNodeWithTag("home_active_folder_chip").assertIsDisplayed()

        // Filter to Voice-only notes
        composeRule.onNodeWithTag("home_filter_voice").performClick()
        composeRule.onNodeWithText("Voice Summary").assertIsDisplayed()
        composeRule.onNodeWithText("Quick Idea").assertDoesNotExist()

        // Filter to Photos (none exist -> empty state card with "Show all entries")
        composeRule.onNodeWithTag("home_filter_photos").performClick()
        composeRule.onNodeWithTag("home_empty_state_card").assertIsDisplayed()
        composeRule.onNodeWithText("Show all entries").performClick()
        assertTrue(clearedFolder)
        composeRule.onNodeWithText("Quick Idea").assertIsDisplayed()

        // Clicking a note invokes onOpenJournal
        composeRule.onNodeWithTag("home_note_item_1").performClick()
        assertEquals(1, opened?.id)
    }

    @Test
    fun noteListContent_whenJournalIsEmpty_showsCreateFirstEntryCta() {
        var createClicked = false

        composeRule.setContent {
            MaterialTheme {
                NoteListContent(
                    journals = emptyList(),
                    onOpenJournal = {},
                    onCreateNote = { createClicked = true }
                )
            }
        }

        composeRule.onNodeWithText("Your journal awaits").assertIsDisplayed()
        composeRule.onNodeWithText("Create first entry").performClick()
        assertTrue(createClicked)
    }

    @Test
    fun bottomNavPanel_switchesToBibleThemeOnBibleClick_andRevertsOnOtherTabClick() {
        val biblePalette = com.example.voicejournal.ui.main.mainScreen.components.resolveBottomNavPalette(isBibleTab = true)
        val defaultPalette = com.example.voicejournal.ui.main.mainScreen.components.resolveBottomNavPalette(isBibleTab = false)

        assertEquals(com.example.voicejournal.bible.ui.BibleTheme.BottomBarBackground, biblePalette.containerColor)
        assertEquals(com.example.voicejournal.bible.ui.BibleTheme.PrimaryUmber, biblePalette.indicatorColor)
        assertEquals(com.example.voicejournal.bible.ui.BibleTheme.WarmBorder, biblePalette.topDividerColor)

        assertEquals(com.example.voicejournal.ui.theme.Variables.SchemesPrimaryContainer, defaultPalette.containerColor)
        assertEquals(com.example.voicejournal.ui.theme.Variables.SchemesPrimary, defaultPalette.indicatorColor)

        composeRule.setContent {
            MaterialTheme {
                val navController = rememberNavController()
                androidx.compose.foundation.layout.Column {
                    NavHost(
                        navController = navController,
                        startDestination = "home"
                    ) {
                        composable("home") {}
                        composable("favourite") {}
                        composable("calendar") {}
                        composable("media") {}
                        composable("bible") {}
                    }
                    com.example.voicejournal.ui.main.mainScreen.components.BottomNavPanel(
                        navController2 = navController,
                        showBibleTab = true
                    )
                }
            }
        }

        // Starts on Notes -> default theme
        composeRule.onNodeWithTag("bottom_nav_default_theme").assertIsDisplayed()

        // Click Bible -> switches to Bible theme
        composeRule.onNodeWithText("Bible").performClick()
        composeRule.onNodeWithTag("bottom_nav_bible_theme").assertIsDisplayed()

        // Click Calendar -> reverts back to default theme
        composeRule.onNodeWithText("Calendar").performClick()
        composeRule.onNodeWithTag("bottom_nav_default_theme").assertIsDisplayed()

        // Click Bible again -> Bible theme again
        composeRule.onNodeWithText("Bible").performClick()
        composeRule.onNodeWithTag("bottom_nav_bible_theme").assertIsDisplayed()

        // Click Notes -> reverts back to default theme
        composeRule.onNodeWithText("Notes").performClick()
        composeRule.onNodeWithTag("bottom_nav_default_theme").assertIsDisplayed()
    }

    @Test
    fun bottomNavPanel_defaultsToFourCoreTabs_hidingBibleUntilOptedIn() {
        composeRule.setContent {
            MaterialTheme {
                val navController = rememberNavController()
                androidx.compose.foundation.layout.Column {
                    NavHost(
                        navController = navController,
                        startDestination = "home"
                    ) {
                        composable("home") {}
                        composable("favourite") {}
                        composable("calendar") {}
                        composable("media") {}
                    }
                    com.example.voicejournal.ui.main.mainScreen.components.BottomNavPanel(navController)
                }
            }
        }

        composeRule.onNodeWithText("Notes").assertIsDisplayed()
        composeRule.onNodeWithText("Favorites").assertIsDisplayed()
        composeRule.onNodeWithText("Calendar").assertIsDisplayed()
        composeRule.onNodeWithText("Media").assertIsDisplayed()
        composeRule.onNodeWithText("Bible").assertDoesNotExist()
    }

    @Test
    fun personalizeJorieScreen_defaultsBibleOff_andSupportsOptInToggle() {
        var resultDefault: Boolean? = null
        var resultOptIn: Boolean? = null
        var step by androidx.compose.runtime.mutableStateOf(0)

        composeRule.setContent {
            MaterialTheme {
                if (step == 0) {
                    com.example.voicejournal.PersonalizeJorieScreen(
                        onContinue = {
                            resultDefault = it
                            step = 1
                        }
                    )
                } else {
                    com.example.voicejournal.PersonalizeJorieScreen(
                        onContinue = { resultOptIn = it }
                    )
                }
            }
        }

        // First render: tap Start Journaling directly -> Bible companion remains OFF
        composeRule.onNodeWithTag("personalize_jorie_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_start_button").performClick()
        assertEquals(false, resultDefault)

        // Second render: opt-in by toggling Offline Bible Companion ON -> returns true
        composeRule.onNodeWithTag("onboarding_bible_toggle").performClick()
        composeRule.onNodeWithTag("onboarding_start_button").performClick()
        assertEquals(true, resultOptIn)
    }

    @Test
    fun jorieSettingsDialog_allowsEnablingBibleCompanionAndTogglingScriptureLinksIndependently() {
        var bibleEnabled by androidx.compose.runtime.mutableStateOf(false)
        var linksEnabled by androidx.compose.runtime.mutableStateOf(false)
        var dismissed = false

        composeRule.setContent {
            MaterialTheme {
                com.example.voicejournal.ui.main.JorieSettingsDialog(
                    bibleFeatureEnabled = bibleEnabled,
                    bibleReferenceLinksEnabled = linksEnabled,
                    onToggleBibleFeature = { enabled ->
                        bibleEnabled = enabled
                        linksEnabled = enabled
                    },
                    onToggleBibleLinks = { linksEnabled = it },
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeRule.onNodeWithTag("jorie_settings_dialog").assertIsDisplayed()
        // Turning Bible Companion ON enables both Bible tab and auto-links
        composeRule.onNodeWithTag("settings_bible_tab_switch").performClick()
        assertTrue(bibleEnabled)
        assertTrue(linksEnabled)

        // User can independently disable auto-links while keeping the Bible tab ON
        composeRule.onNodeWithTag("settings_bible_links_switch").performClick()
        assertTrue(bibleEnabled)
        assertEquals(false, linksEnabled)

        composeRule.onNodeWithTag("settings_done_button").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun richTextState_disablingBibleLinks_preventsAndClearsScriptureSpans() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val editText = com.example.voicejournal.ui.common.richeditor.RichEditText(context)
        val state = com.example.voicejournal.ui.common.richeditor.RichTextState()
        state.setBibleReferenceLinksEnabled(false)
        state.bindEditor(editText)
        state.setHtml("<p>Check Job 2:30 and John 3:16</p>")

        val spansWhenOff = editText.text!!.getSpans(
            0,
            editText.text!!.length,
            com.example.voicejournal.ui.common.richeditor.BibleReferenceSpan::class.java
        )
        assertEquals(0, spansWhenOff.size)

        // Opting in immediately spans scripture references
        state.setBibleReferenceLinksEnabled(true)
        val spansWhenOn = editText.text!!.getSpans(
            0,
            editText.text!!.length,
            com.example.voicejournal.ui.common.richeditor.BibleReferenceSpan::class.java
        )
        assertEquals(2, spansWhenOn.size)

        // Turning back off immediately strips them
        state.setBibleReferenceLinksEnabled(false)
        val spansAfterDisable = editText.text!!.getSpans(
            0,
            editText.text!!.length,
            com.example.voicejournal.ui.common.richeditor.BibleReferenceSpan::class.java
        )
        assertEquals(0, spansAfterDisable.size)
    }

    @Test
    fun noteListContent_whileLoading_showsSkeletonAndNeverFlashesEmptyState() {
        val today = LocalDate.of(2026, 11, 27)
        val loadedNote = sampleNote(id = 42, date = today, heading = "Loaded Entry")
        var loading by androidx.compose.runtime.mutableStateOf(true)
        var notes by androidx.compose.runtime.mutableStateOf<List<VoiceJournal>>(emptyList())

        composeRule.setContent {
            MaterialTheme {
                NoteListContent(
                    journals = notes,
                    isLoading = loading,
                    onOpenJournal = {},
                    today = today,
                    zoneId = utcZone
                )
            }
        }

        // While loading -> skeleton is shown and empty state must NOT appear
        composeRule.onNodeWithTag("home_loading_state").assertIsDisplayed()
        composeRule.onNodeWithTag("home_empty_state_card").assertDoesNotExist()
        composeRule.onNodeWithText("Your journal awaits").assertDoesNotExist()

        // Once Room emits notes and clears isLoading -> notes render directly without empty state
        composeRule.runOnIdle {
            notes = listOf(loadedNote)
            loading = false
        }
        composeRule.onNodeWithTag("home_loading_state").assertDoesNotExist()
        composeRule.onNodeWithTag("home_empty_state_card").assertDoesNotExist()
        composeRule.onNodeWithText("Loaded Entry").assertIsDisplayed()
    }
}
