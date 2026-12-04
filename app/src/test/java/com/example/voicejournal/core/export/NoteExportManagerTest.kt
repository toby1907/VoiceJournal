package com.example.voicejournal.core.export

import android.content.Context
import android.content.Intent
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.voicejournal.Data.model.VoiceJournal
import com.example.voicejournal.ui.common.NoteShareSaveSheetContent
import com.example.voicejournal.ui.main.AddVoiceNote.components.Tag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xxhdpi")
class NoteExportManagerTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val samplePayload = NoteExportPayload(
        heading = "Sunday Study: Romans 4/5?",
        bodyHtml = "<p>Read <b>Rom4:4</b> and <i>John 3:16</i></p><p>☐ Pray for family</p><p>☑ Finish chapter</p>",
        createdMillis = 1764777600000L, // Dec 3, 2025
        folderName = "Devotional",
        tags = listOf("Bible", "Grace")
    )

    @Test
    fun suggestedFileName_sanitizesSpecialCharactersAndFallsBackForUntitled() {
        val pdfName = NoteExportManager.suggestedFileName(samplePayload, NoteExportFormat.PDF, Locale.US)
        assertEquals("Sunday_Study_Romans_45.pdf", pdfName)

        val mdName = NoteExportManager.suggestedFileName(samplePayload, NoteExportFormat.MARKDOWN, Locale.US)
        assertEquals("Sunday_Study_Romans_45.md", mdName)

        val blankPayload = NoteExportPayload(heading = "   ", bodyHtml = "<p>Hello</p>", createdMillis = 1764777600000L)
        val fallback = NoteExportManager.suggestedFileName(blankPayload, NoteExportFormat.TEXT, Locale.US)
        assertTrue("Blank title should fall back to timestamped name, got $fallback", fallback.startsWith("Jorie_Note_"))
        assertTrue(fallback.endsWith(".txt"))
    }

    @Test
    fun buildPlainText_buildMarkdown_and_buildHtml_preserveContentAndMetadata() {
        val plain = NoteExportManager.buildPlainText(samplePayload, Locale.US)
        assertTrue(plain.contains("Sunday Study: Romans 4/5?"))
        assertTrue(plain.contains("Folder: Devotional"))
        assertTrue(plain.contains("Tags: Bible, Grace"))
        assertTrue(plain.contains("Read Rom4:4 and John 3:16"))
        assertFalse("Plain text should not contain raw HTML tags", plain.contains("<b>"))

        val md = NoteExportManager.buildMarkdown(samplePayload, Locale.US)
        assertTrue(md.startsWith("# Sunday Study: Romans 4/5?"))
        assertTrue(md.contains("**Rom4:4**"))
        assertTrue(md.contains("*John 3:16*"))
        assertTrue(md.contains("- [ ] Pray for family"))
        assertTrue(md.contains("- [x] Finish chapter"))
        assertTrue(md.contains("#Bible #Grace"))

        val html = NoteExportManager.buildHtmlDocument(samplePayload, Locale.US)
        assertTrue(html.contains("<!DOCTYPE html>"))
        assertTrue(html.contains("<title>Sunday Study: Romans 4/5?</title>"))
        assertTrue(html.contains("Exported from Jorie"))
        assertTrue(html.contains("Rom4:4"))
    }

    @Test
    fun writePdf_generatesValidPdfBytesForShortAndLongNotes() {
        val shortOut = ByteArrayOutputStream()
        NoteExportManager.writePdf(samplePayload, shortOut, Locale.US)
        val shortBytes = shortOut.toByteArray()
        assertTrue("PDF output must be non-empty", shortBytes.size > 100)
        assertEquals("%PDF-", String(shortBytes, 0, 5, Charsets.US_ASCII))

        // Long multi-page note
        val longBody = (1..80).joinToString("") { "<p>Paragraph $it: Studying Romans 4:4 and reflecting on grace and faith.</p>" }
        val longOut = ByteArrayOutputStream()
        NoteExportManager.writePdf(samplePayload.copy(bodyHtml = longBody), longOut, Locale.US)
        val longBytes = longOut.toByteArray()
        assertTrue("Multi-page PDF should be larger than single-page PDF", longBytes.size > shortBytes.size)
        assertEquals("%PDF-", String(longBytes, 0, 5, Charsets.US_ASCII))
    }

    @Test
    fun fromVoiceJournal_and_createShareIntents_produceValidChoosers() {
        val journal = VoiceJournal(
            id = 7,
            title = "<p>Reflections on <b>Rom4:4</b></p>",
            content = "Morning Devotion",
            created = 1764777600000L,
            fileName = "",
            color = -1,
            imageUris = null,
            favourite = false,
            folderName = "Study",
            tags = listOf(Tag("Faith", true), Tag("Unused", false))
        )
        val payload = NoteExportPayload.fromVoiceJournal(journal, revealLockedContent = true)
        assertEquals("Morning Devotion", payload.displayTitle)
        assertEquals("Study", payload.folderName)
        assertEquals(listOf("Faith"), payload.tags)

        val textChooser = NoteExportManager.createShareTextChooser(payload)
        assertEquals(Intent.ACTION_CHOOSER, textChooser.action)
        @Suppress("DEPRECATION")
        val targetIntent = textChooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull(targetIntent)
        assertEquals(Intent.ACTION_SEND, targetIntent?.action)
        assertEquals("text/plain", targetIntent?.type)
        assertTrue(targetIntent?.getStringExtra(Intent.EXTRA_TEXT).orEmpty().contains("Reflections on Rom4:4"))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val pdfChooserResult = NoteExportManager.createShareFileChooser(context, payload, NoteExportFormat.PDF)
        assertTrue("FileProvider share chooser should succeed: ${pdfChooserResult.exceptionOrNull()}", pdfChooserResult.isSuccess)
        val pdfChooser = pdfChooserResult.getOrThrow()
        assertEquals(Intent.ACTION_CHOOSER, pdfChooser.action)
        @Suppress("DEPRECATION")
        val pdfTarget = pdfChooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertEquals("application/pdf", pdfTarget?.type)
        assertTrue((pdfTarget?.flags ?: 0) and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
    }

    @Test
    fun shareSaveSheetContent_triggersShareAndSaveAsCallbacks() {
        var sharedText = false
        var sharedAudio = false
        val sharedFiles = mutableListOf<NoteExportFormat>()
        val savedFormats = mutableListOf<NoteExportFormat>()

        composeRule.setContent {
            MaterialTheme {
                NoteShareSaveSheetContent(
                    noteTitle = "Morning Devotion",
                    hasAudio = true,
                    onShareText = { sharedText = true },
                    onShareFile = { sharedFiles.add(it) },
                    onShareAudio = { sharedAudio = true },
                    onSaveAs = { savedFormats.add(it) }
                )
            }
        }

        composeRule.onNodeWithTag("share_as_text_row").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("share_as_pdf_row").performClick()
        composeRule.onNodeWithTag("share_audio_row").performClick()
        composeRule.onNodeWithTag("save_as_pdf_row").performScrollTo().performClick()
        composeRule.onNodeWithTag("save_as_txt_row").performScrollTo().performClick()
        composeRule.onNodeWithTag("save_as_md_row").performScrollTo().performClick()
        composeRule.onNodeWithTag("save_as_html_row").performScrollTo().performClick()

        assertTrue(sharedText)
        assertTrue(sharedAudio)
        assertEquals(listOf(NoteExportFormat.PDF), sharedFiles)
        assertEquals(
            listOf(
                NoteExportFormat.PDF,
                NoteExportFormat.TEXT,
                NoteExportFormat.MARKDOWN,
                NoteExportFormat.HTML
            ),
            savedFormats
        )
    }
}
