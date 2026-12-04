package com.example.voicejournal.core.export

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.text.HtmlCompat
import com.example.voicejournal.Data.model.VoiceJournal
import com.example.voicejournal.Data.model.primaryAudioPath
import com.example.voicejournal.Data.model.primaryBodyPreviewText
import com.example.voicejournal.Data.model.primaryRichTitleHtml
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class NoteExportFormat(
    val extension: String,
    val mimeType: String,
    val label: String,
    val description: String
) {
    PDF(
        extension = "pdf",
        mimeType = "application/pdf",
        label = "PDF Document (.pdf)",
        description = "Formatted printable document with heading & styling"
    ),
    TEXT(
        extension = "txt",
        mimeType = "text/plain",
        label = "Plain Text (.txt)",
        description = "Universal text file readable on any device"
    ),
    MARKDOWN(
        extension = "md",
        mimeType = "text/markdown",
        label = "Markdown (.md)",
        description = "Clean markdown for Notion, Obsidian & note apps"
    ),
    HTML(
        extension = "html",
        mimeType = "text/html",
        label = "Web Page (.html)",
        description = "Standalone styled HTML keeping rich formatting"
    )
}

data class NoteExportPayload(
    val heading: String,
    val bodyHtml: String,
    val createdMillis: Long = System.currentTimeMillis(),
    val folderName: String? = null,
    val tags: List<String> = emptyList(),
    val audioFilePath: String? = null
) {
    val displayTitle: String
        get() = heading.trim().ifBlank { "Untitled Note" }

    val hasExistingAudioFile: Boolean
        get() = !audioFilePath.isNullOrBlank() && File(audioFilePath).let { it.exists() && it.length() > 0L }

    companion object {
        fun fromVoiceJournal(
            note: VoiceJournal,
            revealLockedContent: Boolean = true
        ): NoteExportPayload {
            val heading = note.primaryBodyPreviewText(revealLockedContent = revealLockedContent)
            val richBody = note.primaryRichTitleHtml(revealLockedContent = revealLockedContent)
            val audioPath = note.primaryAudioPath(revealLockedContent = revealLockedContent)
            val checkedTags = note.tags.orEmpty()
                .filter { it.isChecked }
                .map { it.name.trim() }
                .filter { it.isNotBlank() }
            return NoteExportPayload(
                heading = heading,
                bodyHtml = richBody,
                createdMillis = note.created,
                folderName = note.folderName?.trim()?.takeIf { it.isNotBlank() },
                tags = checkedTags,
                audioFilePath = audioPath.takeIf { it.isNotBlank() }
            )
        }
    }
}

object NoteExportManager {

    private const val PAGE_WIDTH_PT = 595   // A4 portrait
    private const val PAGE_HEIGHT_PT = 842
    private const val MARGIN_PT = 48f
    private const val FOOTER_CLEARANCE_PT = 44f
    private const val SHARED_NOTES_DIR = "shared_notes"

    private val ZERO_WIDTH_REGEX = Regex("[\u200B\u2060\uFEFF]")
    private val MULTI_NEWLINE_REGEX = Regex("\n{3,}")
    private val UNSAFE_FILE_CHARS = Regex("[^A-Za-z0-9._ -]")

    fun formatDate(millis: Long, locale: Locale = Locale.getDefault()): String {
        val safeMillis = if (millis > 0L) millis else System.currentTimeMillis()
        val sdf = SimpleDateFormat("MMM d, yyyy · h:mm a", locale)
        return sdf.format(Date(safeMillis))
    }

    fun suggestedFileName(
        payload: NoteExportPayload,
        format: NoteExportFormat,
        locale: Locale = Locale.getDefault()
    ): String {
        val cleaned = payload.displayTitle
            .replace(UNSAFE_FILE_CHARS, "")
            .trim()
            .replace(Regex("\\s+"), "_")
            .take(56)
            .trim('_')
        val base = if (cleaned.isNotBlank() && !cleaned.equals("Untitled_Note", ignoreCase = true)) {
            cleaned
        } else {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", locale).format(
                Date(if (payload.createdMillis > 0L) payload.createdMillis else System.currentTimeMillis())
            )
            "Jorie_Note_$stamp"
        }
        return "$base.${format.extension}"
    }

    fun extractCleanPlainText(html: String): String {
        if (html.isBlank()) return ""
        val cleanedHtml = stripEditorBridgeSpans(html)
        val spanned = HtmlCompat.fromHtml(cleanedHtml, HtmlCompat.FROM_HTML_MODE_LEGACY)
        return spanned.toString()
            .replace(ZERO_WIDTH_REGEX, "")
            .replace("\r\n", "\n")
            .replace(MULTI_NEWLINE_REGEX, "\n\n")
            .trim()
    }

    fun buildPlainText(payload: NoteExportPayload, locale: Locale = Locale.getDefault()): String {
        val body = extractCleanPlainText(payload.bodyHtml)
        val dateStr = formatDate(payload.createdMillis, locale)
        val folder = payload.folderName?.trim().orEmpty()
        val tags = payload.tags.filter { it.isNotBlank() }

        return buildString {
            append(payload.displayTitle)
            append("\n")
            append(dateStr)
            if (folder.isNotBlank()) {
                append(" · Folder: ")
                append(folder)
            }
            if (tags.isNotEmpty()) {
                append("\nTags: ")
                append(tags.joinToString(", "))
            }
            if (body.isNotBlank()) {
                append("\n\n")
                append(body)
            }
        }
    }

    fun buildMarkdown(payload: NoteExportPayload, locale: Locale = Locale.getDefault()): String {
        val dateStr = formatDate(payload.createdMillis, locale)
        val folder = payload.folderName?.trim().orEmpty()
        val tags = payload.tags.filter { it.isNotBlank() }
        val bodyMd = htmlToMarkdown(payload.bodyHtml)

        return buildString {
            append("# ")
            append(payload.displayTitle)
            append("\n\n")
            val metaParts = mutableListOf(dateStr)
            if (folder.isNotBlank()) metaParts.add("Folder: $folder")
            if (tags.isNotEmpty()) metaParts.add(tags.joinToString(" ") { "#${it.replace(" ", "_")}" })
            append("*")
            append(metaParts.joinToString(" · "))
            append("*")
            if (bodyMd.isNotBlank()) {
                append("\n\n---\n\n")
                append(bodyMd)
            }
            append("\n")
        }
    }

    fun buildHtmlDocument(payload: NoteExportPayload, locale: Locale = Locale.getDefault()): String {
        val dateStr = escapeHtml(formatDate(payload.createdMillis, locale))
        val titleEscaped = escapeHtml(payload.displayTitle)
        val folder = payload.folderName?.trim().orEmpty()
        val tags = payload.tags.filter { it.isNotBlank() }
        val sanitizedBody = stripEditorBridgeSpans(payload.bodyHtml)
            .replace(ZERO_WIDTH_REGEX, "")
            .ifBlank { "<p></p>" }

        val metaItems = buildString {
            append("<span>$dateStr</span>")
            if (folder.isNotBlank()) {
                append(" &middot; <span>Folder: ${escapeHtml(folder)}</span>")
            }
            if (tags.isNotEmpty()) {
                val tagHtml = tags.joinToString(" ") {
                    """<span class="tag">#${escapeHtml(it)}</span>"""
                }
                append("<div class=\"tags\">$tagHtml</div>")
            }
        }

        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <title>$titleEscaped</title>
              <style>
                body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; background: #FAF6F2; color: #221919; margin: 0; padding: 24px 16px; line-height: 1.6; }
                .card { max-width: 720px; margin: 0 auto; background: #FFFFFF; border-radius: 16px; border: 1px solid #EBDCD9; padding: 28px 28px 36px; border-top: 5px solid #8D4A4B; }
                h1.note-title { margin: 0 0 6px; font-size: 24px; color: #3B1F20; }
                .meta { font-size: 13px; color: #756363; margin-bottom: 18px; padding-bottom: 14px; border-bottom: 1px solid #EFE4E1; }
                .tags { margin-top: 8px; }
                .tag { display: inline-block; background: #F5E6E4; color: #74393A; padding: 2px 9px; border-radius: 999px; font-size: 12px; margin-right: 6px; }
                .content p { margin: 0 0 12px; }
                .footer { max-width: 720px; margin: 14px auto 0; font-size: 12px; color: #8C7A7A; text-align: center; }
              </style>
            </head>
            <body>
              <article class="card">
                <h1 class="note-title">$titleEscaped</h1>
                <div class="meta">$metaItems</div>
                <div class="content">$sanitizedBody</div>
              </article>
              <div class="footer">Exported from Jorie</div>
            </body>
            </html>
        """.trimIndent()
    }

    fun writePdf(
        payload: NoteExportPayload,
        outputStream: OutputStream,
        locale: Locale = Locale.getDefault()
    ) {
        val wroteWithAndroidPdf = try {
            writeAndroidPdfDocument(payload, outputStream, locale)
            true
        } catch (_: Throwable) {
            false
        }
        if (!wroteWithAndroidPdf) {
            writeFallbackPdf14(payload, outputStream, locale)
        }
    }

    private fun writeAndroidPdfDocument(
        payload: NoteExportPayload,
        outputStream: OutputStream,
        locale: Locale
    ) {
        val document = PdfDocument()
        try {
            val contentWidth = (PAGE_WIDTH_PT - MARGIN_PT * 2).toInt()
            val maxContentBottom = PAGE_HEIGHT_PT - MARGIN_PT - FOOTER_CLEARANCE_PT

            val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#8D4A4B")
                style = Paint.Style.FILL
            }
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E3D3D0")
                strokeWidth = 1f
            }
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#2B1617")
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6E5A5A")
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#211A1A")
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#8C7A7A")
                textSize = 9.5f
                textAlign = Paint.Align.CENTER
            }

            fun createStaticLayout(
                source: CharSequence,
                paint: TextPaint,
                spacingAdd: Float,
                spacingMult: Float
            ): StaticLayout {
                return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    StaticLayout.Builder
                        .obtain(source, 0, source.length, paint, contentWidth)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .setLineSpacing(spacingAdd, spacingMult)
                        .build()
                } else {
                    @Suppress("DEPRECATION")
                    StaticLayout(
                        source,
                        paint,
                        contentWidth,
                        Layout.Alignment.ALIGN_NORMAL,
                        spacingMult,
                        spacingAdd,
                        true
                    )
                }
            }

            // Prepare header layouts for page 1
            val titleLayout = createStaticLayout(payload.displayTitle, titlePaint, 2f, 1.15f)

            val metaParts = mutableListOf(formatDate(payload.createdMillis, locale))
            payload.folderName?.trim()?.takeIf { it.isNotBlank() }?.let { metaParts.add("Folder: $it") }
            if (payload.tags.isNotEmpty()) {
                metaParts.add(payload.tags.joinToString(" ") { "#$it" })
            }
            val metaText = metaParts.joinToString(" · ")
            val metaLayout = createStaticLayout(metaText, metaPaint, 1.5f, 1.1f)

            // Prepare styled rich-text body layout
            val cleanBodyHtml = stripEditorBridgeSpans(payload.bodyHtml).replace(ZERO_WIDTH_REGEX, "")
            val styledBody: CharSequence = if (cleanBodyHtml.isNotBlank()) {
                HtmlCompat.fromHtml(cleanBodyHtml, HtmlCompat.FROM_HTML_MODE_LEGACY).trimEnd()
            } else {
                ""
            }
            val bodyLayout = createStaticLayout(styledBody, bodyPaint, 3.5f, 1.18f)

            // Pre-compute page line slices so we know total page count for footers
            val headerHeightPage1 = 14f + titleLayout.height + 6f + metaLayout.height + 16f
            val firstPageBodyAvail = (maxContentBottom - (MARGIN_PT + headerHeightPage1)).coerceAtLeast(80f)
            val otherPageBodyAvail = (maxContentBottom - MARGIN_PT).coerceAtLeast(80f)

            val pageLineRanges = mutableListOf<IntRange>()
            if (bodyLayout.lineCount == 0 || styledBody.isEmpty()) {
                pageLineRanges.add(0 until 0)
            } else {
                var startLine = 0
                while (startLine < bodyLayout.lineCount) {
                    val avail = if (pageLineRanges.isEmpty()) firstPageBodyAvail else otherPageBodyAvail
                    val startTop = bodyLayout.getLineTop(startLine)
                    var endLine = startLine
                    while (endLine < bodyLayout.lineCount) {
                        val lineBottom = bodyLayout.getLineBottom(endLine) - startTop
                        if (lineBottom > avail && endLine > startLine) break
                        endLine++
                    }
                    pageLineRanges.add(startLine until endLine)
                    startLine = endLine
                }
            }

            val totalPages = pageLineRanges.size
            for ((pageIdx, lineRange) in pageLineRanges.withIndex()) {
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH_PT, PAGE_HEIGHT_PT, pageIdx + 1).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas

                // Top rosewood bar on page 1
                var cursorY = MARGIN_PT
                if (pageIdx == 0) {
                    canvas.drawRect(MARGIN_PT, cursorY, PAGE_WIDTH_PT - MARGIN_PT, cursorY + 4f, accentPaint)
                    cursorY += 14f

                    canvas.save()
                    canvas.translate(MARGIN_PT, cursorY)
                    titleLayout.draw(canvas)
                    canvas.restore()
                    cursorY += titleLayout.height + 6f

                    canvas.save()
                    canvas.translate(MARGIN_PT, cursorY)
                    metaLayout.draw(canvas)
                    canvas.restore()
                    cursorY += metaLayout.height + 10f

                    canvas.drawLine(MARGIN_PT, cursorY, PAGE_WIDTH_PT - MARGIN_PT, cursorY, dividerPaint)
                    cursorY += 14f
                }

                // Clip & draw exact lines belonging to this page
                if (!lineRange.isEmpty()) {
                    val sliceTop = bodyLayout.getLineTop(lineRange.first)
                    val sliceBottom = bodyLayout.getLineBottom(lineRange.last)
                    val sliceHeight = (sliceBottom - sliceTop).toFloat()

                    canvas.save()
                    canvas.translate(MARGIN_PT, cursorY)
                    canvas.clipRect(0f, 0f, contentWidth.toFloat(), sliceHeight)
                    canvas.translate(0f, -sliceTop.toFloat())
                    bodyLayout.draw(canvas)
                    canvas.restore()
                }

                // Footer
                canvas.drawText(
                    "Page ${pageIdx + 1} of $totalPages · Jorie",
                    PAGE_WIDTH_PT / 2f,
                    PAGE_HEIGHT_PT - 24f,
                    footerPaint
                )
                document.finishPage(page)
            }

            document.writeTo(outputStream)
            outputStream.flush()
        } finally {
            runCatching { document.close() }
        }
    }

    /**
     * Pure-Kotlin PDF 1.4 fallback generator (multi-page A4 with Helvetica fonts).
     */
    private fun writeFallbackPdf14(
        payload: NoteExportPayload,
        outputStream: OutputStream,
        locale: Locale
    ) {
        fun pdfEscape(s: String): String {
            val sb = StringBuilder(s.length)
            for (ch in s) {
                when (ch) {
                    '\\' -> sb.append("\\\\")
                    '(' -> sb.append("\\(")
                    ')' -> sb.append("\\)")
                    else -> sb.append(if (ch.code in 32..126) ch else ' ')
                }
            }
            return sb.toString()
        }

        fun wrapText(text: String, maxChars: Int): List<String> {
            val out = mutableListOf<String>()
            for (paragraph in text.split('\n')) {
                if (paragraph.isBlank()) {
                    out.add("")
                    continue
                }
                var line = StringBuilder()
                for (word in paragraph.split(Regex("\\s+"))) {
                    if (line.isNotEmpty() && line.length + 1 + word.length > maxChars) {
                        out.add(line.toString())
                        line = StringBuilder(word)
                    } else {
                        if (line.isNotEmpty()) line.append(' ')
                        line.append(word)
                    }
                }
                if (line.isNotEmpty()) out.add(line.toString())
            }
            return out
        }

        val allLines = wrapText(buildPlainText(payload, locale), maxChars = 84)
        val linesPerPage = 44
        val pages = if (allLines.isEmpty()) listOf(emptyList()) else allLines.chunked(linesPerPage)

        val objects = mutableListOf<String>()
        // Object 1: Catalog, Object 2: Pages, Object 3: Font (Helvetica), Object 4: Font (Helvetica-Bold)
        val pageObjIds = mutableListOf<Int>()
        val pageAndStreamObjs = mutableListOf<Pair<Int, String>>()
        var nextId = 5
        for ((idx, pageLines) in pages.withIndex()) {
            val pageId = nextId++
            val contentId = nextId++
            pageObjIds.add(pageId)
            val stream = buildString {
                append("BT\n")
                var y = PAGE_HEIGHT_PT - 64
                for ((lineIdx, lineText) in pageLines.withIndex()) {
                    val isTitle = idx == 0 && lineIdx == 0
                    val fontKey = if (isTitle) "/F2" else "/F1"
                    val fontSize = if (isTitle) 16 else 11
                    append("$fontKey $fontSize Tf 48 $y Td (${pdfEscape(lineText)}) Tj -48 ${-y} Td\n")
                    y -= if (isTitle) 22 else 16
                }
                val footer = "Page ${idx + 1} of ${pages.size} - Jorie"
                append("/F1 9 Tf 245 28 Td (${pdfEscape(footer)}) Tj\n")
                append("ET\n")
            }
            val pageObj = "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $PAGE_WIDTH_PT $PAGE_HEIGHT_PT] " +
                "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents $contentId 0 R >>"
            val streamBytes = stream.toByteArray(Charsets.US_ASCII)
            val contentObj = "<< /Length ${streamBytes.size} >>\nstream\n$stream\nendstream"
            pageAndStreamObjs.add(pageId to pageObj)
            pageAndStreamObjs.add(contentId to contentObj)
        }

        objects.add("<< /Type /Catalog /Pages 2 0 R >>")
        objects.add("<< /Type /Pages /Kids [${pageObjIds.joinToString(" ") { "$it 0 R" }}] /Count ${pageObjIds.size} >>")
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>")
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>")
        for ((_, body) in pageAndStreamObjs) {
            objects.add(body)
        }

        val out = java.io.ByteArrayOutputStream()
        fun writeAscii(s: String) = out.write(s.toByteArray(Charsets.US_ASCII))
        writeAscii("%PDF-1.4\n")
        val offsets = mutableListOf(0)
        for ((idx, body) in objects.withIndex()) {
            offsets.add(out.size())
            writeAscii("${idx + 1} 0 obj\n$body\nendobj\n")
        }
        val xrefOffset = out.size()
        writeAscii("xref\n0 ${objects.size + 1}\n")
        writeAscii("0000000000 65535 f \n")
        for (i in 1..objects.size) {
            writeAscii(String.format(Locale.US, "%010d 00000 n \n", offsets[i]))
        }
        writeAscii("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n")
        outputStream.write(out.toByteArray())
        outputStream.flush()
    }

    fun writeToOutputStream(
        payload: NoteExportPayload,
        format: NoteExportFormat,
        outputStream: OutputStream,
        locale: Locale = Locale.getDefault()
    ) {
        when (format) {
            NoteExportFormat.PDF -> writePdf(payload, outputStream, locale)
            NoteExportFormat.TEXT -> {
                outputStream.write(buildPlainText(payload, locale).toByteArray(Charsets.UTF_8))
                outputStream.flush()
            }
            NoteExportFormat.MARKDOWN -> {
                outputStream.write(buildMarkdown(payload, locale).toByteArray(Charsets.UTF_8))
                outputStream.flush()
            }
            NoteExportFormat.HTML -> {
                outputStream.write(buildHtmlDocument(payload, locale).toByteArray(Charsets.UTF_8))
                outputStream.flush()
            }
        }
    }

    fun saveToUri(
        context: Context,
        uri: Uri,
        payload: NoteExportPayload,
        format: NoteExportFormat
    ): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            writeToOutputStream(payload, format, out)
        } ?: error("Unable to open destination file")
    }

    fun createShareTextChooser(payload: NoteExportPayload): Intent {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, payload.displayTitle)
            putExtra(Intent.EXTRA_TEXT, buildPlainText(payload))
        }
        return Intent.createChooser(sendIntent, "Share note")
    }

    fun createShareFileChooser(
        context: Context,
        payload: NoteExportPayload,
        format: NoteExportFormat
    ): Result<Intent> = runCatching {
        val outDir = File(context.cacheDir, SHARED_NOTES_DIR).apply { mkdirs() }
        val fileName = suggestedFileName(payload, format)
        val outFile = File(outDir, fileName)
        FileOutputStream(outFile).use { out ->
            writeToOutputStream(payload, format, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = format.mimeType
            putExtra(Intent.EXTRA_SUBJECT, payload.displayTitle)
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        Intent.createChooser(sendIntent, "Share as ${format.extension.uppercase(Locale.US)}")
    }

    fun createShareAudioChooser(
        context: Context,
        payload: NoteExportPayload
    ): Result<Intent> = runCatching {
        val path = payload.audioFilePath?.takeIf { it.isNotBlank() }
            ?: error("No voice recording attached")
        val source = File(path)
        require(source.exists() && source.length() > 0L) { "Voice recording file not found" }

        val outDir = File(context.cacheDir, SHARED_NOTES_DIR).apply { mkdirs() }
        val ext = source.extension.ifBlank { "mp3" }
        val baseName = suggestedFileName(payload, NoteExportFormat.TEXT).removeSuffix(".txt")
        val sharedAudio = File(outDir, "$baseName.$ext")
        source.copyTo(sharedAudio, overwrite = true)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            sharedAudio
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_SUBJECT, payload.displayTitle)
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(sharedAudio.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        Intent.createChooser(sendIntent, "Share voice recording")
    }

    private fun stripEditorBridgeSpans(html: String): String {
        return html
            .replace(
                Regex("""<span[^>]*data-voicejournal-align="[^"]*"[^>]*>.*?</span>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)),
                ""
            )
            .replace(
                Regex("""<span[^>]*data-voicejournal-page-break="true"[^>]*>.*?</span>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)),
                "<br/><hr/><br/>"
            )
    }

    private fun htmlToMarkdown(html: String): String {
        if (html.isBlank()) return ""
        var s = stripEditorBridgeSpans(html).replace(ZERO_WIDTH_REGEX, "")
        s = s.replace(Regex("""<h1[^>]*>(.*?)</h1>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))) { "\n# ${it.groupValues[1].trim()}\n\n" }
        s = s.replace(Regex("""<h2[^>]*>(.*?)</h2>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))) { "\n## ${it.groupValues[1].trim()}\n\n" }
        s = s.replace(Regex("""<h3[^>]*>(.*?)</h3>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))) { "\n### ${it.groupValues[1].trim()}\n\n" }
        s = s.replace(Regex("""<(?:b|strong)[^>]*>(.*?)</(?:b|strong)>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))) {
            val inner = it.groupValues[1]
            if (inner.isBlank()) inner else "**$inner**"
        }
        s = s.replace(Regex("""<(?:i|em)[^>]*>(.*?)</(?:i|em)>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))) {
            val inner = it.groupValues[1]
            if (inner.isBlank()) inner else "*$inner*"
        }
        s = s.replace(Regex("""<(?:s|strike|del)[^>]*>(.*?)</(?:s|strike|del)>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))) {
            val inner = it.groupValues[1]
            if (inner.isBlank()) inner else "~~$inner~~"
        }
        s = s.replace(Regex("""<hr\s*/?>""", RegexOption.IGNORE_CASE), "\n---\n")
        s = s.replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
        s = s.replace(Regex("""</p>""", RegexOption.IGNORE_CASE), "\n\n")
        s = s.replace(Regex("""<p[^>]*>""", RegexOption.IGNORE_CASE), "")
        s = s.replace(Regex("""<[^>]+>"""), "")
        // Decode HTML entities cleanly without collapsing newlines
        val lines = s.split("\n").map { line ->
            val decoded = HtmlCompat.fromHtml(line, HtmlCompat.FROM_HTML_MODE_LEGACY)
                .toString()
                .replace(ZERO_WIDTH_REGEX, "")
                .trimEnd()
            when {
                decoded.startsWith("☐ ") -> "- [ ] ${decoded.removePrefix("☐ ")}"
                decoded.startsWith("☑ ") -> "- [x] ${decoded.removePrefix("☑ ")}"
                decoded.startsWith("• ") -> "- ${decoded.removePrefix("• ")}"
                else -> decoded
            }
        }
        return lines.joinToString("\n")
            .replace(MULTI_NEWLINE_REGEX, "\n\n")
            .trim()
    }

    private fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }
}
