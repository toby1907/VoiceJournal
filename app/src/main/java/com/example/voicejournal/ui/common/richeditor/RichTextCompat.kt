package com.example.voicejournal.ui.common.richeditor

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import android.text.Editable
import android.text.InputType
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextPaint
import android.text.TextWatcher
import android.text.method.ArrowKeyMovementMethod
import android.text.method.LinkMovementMethod
import android.text.style.AbsoluteSizeSpan
import android.text.style.AlignmentSpan
import android.text.style.BulletSpan
import android.text.style.CharacterStyle
import android.text.style.ForegroundColorSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.URLSpan
import android.text.style.UnderlineSpan
import android.text.util.Linkify
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import androidx.appcompat.widget.AppCompatEditText
import android.graphics.DashPathEffect
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputConnectionWrapper
import com.example.voicejournal.Data.model.NoteBlock
import com.example.voicejournal.Data.model.NotePaperStyle
import com.example.voicejournal.Data.model.decodeDrawingPath
import com.example.voicejournal.bible.domain.BibleReference
import com.example.voicejournal.bible.domain.BibleReferenceParser
import com.example.voicejournal.ui.main.AddVoiceNote.components.CanvasDrawingTool
import kotlin.math.roundToInt
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.text.HtmlCompat
import androidx.compose.material3.Text

enum class HeadingStyle(val label: String, val sizeSp: Int, val isBold: Boolean) {
    TITLE("Title", 24, true),
    HEADING_1("Heading 1", 20, true),
    HEADING_2("Heading 2", 18, true),
    HEADING_3("Heading 3", 16, true),
    BODY_1("Body 1", 16, false),
    BODY_2("Body 2", 13, false);

    companion object {
        fun fromLabel(label: String): HeadingStyle =
            values().firstOrNull { it.label == label } ?: BODY_1
    }
}

@Composable
fun rememberRichTextState(): RichTextState = remember { RichTextState() }

private const val LEGACY_PAGE_BREAK_LABEL = "────────── Page break ──────────"
private const val PAGE_BREAK_TOKEN = "\u200B\u2060\u200B"
private const val PAGE_BREAK_MARKER = "\n$PAGE_BREAK_TOKEN\n\n"
private const val ALIGN_MARKER_TOKEN = "\u200B"
private val ORDERED_LIST_LINE_REGEX = Regex("^(\\d+)\\.\\s")
private const val UNORDERED_LIST_PREFIX = "• "
private const val CHECKLIST_UNCHECKED_PREFIX = "☐ "
private const val CHECKLIST_CHECKED_PREFIX = "☑ "
private const val COLOR_NONE_SENTINEL = 0

/**
 * Custom [StyleSpan] subclass for bold / bold-italic runs that guarantees visible weight contrast
 * across all Android and Samsung One UI fonts — including when system "Bold font"
 * (`fontWeightAdjustment`) is enabled or a custom single-weight system font lacks a distinct bold
 * typeface. Extends [StyleSpan] so `HtmlCompat.toHtml` still serializes cleanly as `<b>...</b>`.
 */
internal class BoldStyleSpan(style: Int = Typeface.BOLD) : StyleSpan(style) {
    override fun updateDrawState(ds: TextPaint) {
        applyBold(ds)
    }

    override fun updateMeasureState(paint: TextPaint) {
        applyBold(paint)
    }

    private fun applyBold(paint: TextPaint) {
        val baseTf = paint.typeface ?: Typeface.DEFAULT
        val wantItalic = baseTf.isItalic || (style and Typeface.ITALIC) != 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val baseWeight = baseTf.weight.coerceIn(100, 1000)
            val targetWeight = if (baseWeight >= 600) 900 else (baseWeight + 300).coerceIn(700, 900)
            paint.typeface = Typeface.create(baseTf, targetWeight, wantItalic)
        } else {
            val wantStyle = if (wantItalic) Typeface.BOLD_ITALIC else Typeface.BOLD
            paint.typeface = Typeface.create(baseTf, wantStyle)
        }
        paint.isFakeBoldText = true
    }
}

private fun upgradeBoldSpans(spannable: Spannable) {
    val spans = spannable.getSpans(0, spannable.length, StyleSpan::class.java)
    for (span in spans) {
        if (span is BoldStyleSpan) continue
        if ((span.style and Typeface.BOLD) == 0) continue
        val sStart = spannable.getSpanStart(span)
        val sEnd = spannable.getSpanEnd(span)
        val sStyle = span.style
        spannable.removeSpan(span)
        if (sStart in 0 until sEnd && sEnd <= spannable.length) {
            spannable.setSpan(BoldStyleSpan(sStyle), sStart, sEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }
}

/**
 * Transient clickable styling span applied automatically to Bible references (e.g. "john 2:3", "john2:3").
 * Intentionally extends [CharacterStyle] (not URLSpan) so saved HTML remains untouched.
 */
class BibleReferenceSpan(val reference: BibleReference) : CharacterStyle() {
    override fun updateDrawState(tp: TextPaint) {
        tp.color = 0xFF7A4A0B.toInt()
        tp.isUnderlineText = true
    }
}

internal fun applyBibleReferenceSpans(target: Spannable) {
    val existing = target.getSpans(0, target.length, BibleReferenceSpan::class.java)
    val detected = BibleReferenceParser.findAll(target)

    // Fast path: skip churn if exact same references & ranges are already spanned
    if (existing.size == detected.size) {
        var identical = true
        for (i in detected.indices) {
            val span = existing[i]
            val ref = detected[i]
            if (target.getSpanStart(span) != ref.startIndex ||
                target.getSpanEnd(span) != ref.endIndex ||
                span.reference != ref
            ) {
                identical = false
                break
            }
        }
        if (identical) return
    }

    for (span in existing) {
        target.removeSpan(span)
    }

    if (detected.isEmpty()) return
    val urlSpans = target.getSpans(0, target.length, URLSpan::class.java)
    for (ref in detected) {
        if (ref.startIndex !in 0 until ref.endIndex || ref.endIndex > target.length) continue
        val overlapsExplicitLink = urlSpans.any { urlSpan ->
            val uStart = target.getSpanStart(urlSpan)
            val uEnd = target.getSpanEnd(urlSpan)
            ref.startIndex < uEnd && ref.endIndex > uStart
        }
        if (!overlapsExplicitLink) {
            target.setSpan(
                BibleReferenceSpan(ref),
                ref.startIndex,
                ref.endIndex,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
    }
}

internal fun clearBibleReferenceSpans(target: Spannable) {
    val existing = target.getSpans(0, target.length, BibleReferenceSpan::class.java)
    for (span in existing) {
        target.removeSpan(span)
    }
}

class RichTextState {
    private data class Snapshot(
        val content: SpannableStringBuilder,
        val selectionStart: Int,
        val selectionEnd: Int
    )

    private var editable: SpannableStringBuilder = SpannableStringBuilder()
    private var boundEditor: AppCompatEditText? = null
    private val undoStack = ArrayDeque<Snapshot>()
    private val redoStack = ArrayDeque<Snapshot>()
    private var isHistoryMuted = false
    var isProgrammaticChange = false
    var bibleReferenceLinksEnabled: Boolean = true
        internal set

    fun setBibleReferenceLinksEnabled(enabled: Boolean) {
        if (bibleReferenceLinksEnabled == enabled) return
        bibleReferenceLinksEnabled = enabled
        val editorText = boundEditor?.text
        if (editorText != null) {
            isProgrammaticChange = true
            try {
                if (enabled) {
                    applyBibleReferenceSpans(editorText)
                } else {
                    clearBibleReferenceSpans(editorText)
                }
            } finally {
                isProgrammaticChange = false
            }
            boundEditor?.invalidate()
        } else {
            if (enabled) {
                applyBibleReferenceSpans(editable)
            } else {
                clearBibleReferenceSpans(editable)
            }
        }
    }

    var annotatedString by mutableStateOf(AnnotatedString(""))
        private set

    var currentSpanStyle by mutableStateOf(SpanStyle())
        private set

    var currentTextAlign by mutableStateOf(TextAlign.Start)
        private set

    private var activeTypingAlignment: android.text.Layout.Alignment? = null
    private var activeTypingAlignAnchor: Int = -1
    private var activeTypingAlignArmedUnfocused: Boolean = false

    private var activeTypingBold: Boolean? = null
    private var activeTypingItalic: Boolean? = null
    private var activeTypingUnderline: Boolean? = null
    private var activeTypingStrikethrough: Boolean? = null
    private var activeTypingColorArgb: Int? = null
    private var activeTypingStyleAnchor: Int = -1
    private var activeTypingStyleStart: Int = -1
    private var activeTypingStyleArmedUnfocused: Boolean = false

    var currentFontSizeSp by mutableIntStateOf(16)
        private set

    var activeTypingFontSizeSp: Int? by mutableStateOf(null)
        private set

    var currentHeadingStyle by mutableStateOf(HeadingStyle.BODY_1)
        private set

    var isOrderedList by mutableStateOf(false)
        private set

    var isUnorderedList by mutableStateOf(false)
        private set

    var isChecklist by mutableStateOf(false)
        private set

    var canUndo by mutableStateOf(false)
        private set

    var canRedo by mutableStateOf(false)
        private set

    private var selectionStart: Int = 0
    private var selectionEnd: Int = 0

    fun setHtml(html: String) {
        isProgrammaticChange = true
        try {
            var preprocessed = html
            // Normalize font-size spans to voicejournal-size links so fromHtml reliably preserves them
            preprocessed = preprocessed.replace(
                Regex("""<span[^>]*style="[^"]*font-size:\s*(\d+)[a-z%]*[^"]*"[^>]*>(.*?)</span>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            ) { match ->
                val size = match.groupValues[1]
                val content = match.groupValues[2]
                "<a href=\"voicejournal-size:${size}\">$content</a>"
            }
            preprocessed = preprocessed.replace(
                Regex("""<span[^>]*data-font-size="(\d+)"[^>]*>(.*?)</span>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            ) { match ->
                val size = match.groupValues[1]
                val content = match.groupValues[2]
                "<a href=\"voicejournal-size:${size}\">$content</a>"
            }
            preprocessed = preprocessed.replace(Regex("<h1>(.*?)</h1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))) {
                "<p><a href=\"voicejournal-size:28\"><b>${it.groupValues[1]}</b></a></p>"
            }
            preprocessed = preprocessed.replace(Regex("<h2>(.*?)</h2>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))) {
                "<p><a href=\"voicejournal-size:24\"><b>${it.groupValues[1]}</b></a></p>"
            }
            preprocessed = preprocessed.replace(Regex("<h3>(.*?)</h3>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))) {
                "<p><a href=\"voicejournal-size:20\"><b>${it.groupValues[1]}</b></a></p>"
            }
            // Bridge paragraph alignment markers and standard CSS text-align paragraphs
            preprocessed = preprocessed.replace(
                Regex("""<span[^>]*data-voicejournal-align="(center|end|right)"[^>]*>.*?</span>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            ) { match ->
                val align = if (match.groupValues[1].equals("center", ignoreCase = true)) "center" else "end"
                "<a href=\"voicejournal-align:$align\">$ALIGN_MARKER_TOKEN</a>"
            }
            preprocessed = preprocessed.replace(
                Regex("""<p[^>]*style="[^"]*text-align:\s*(center|right|end)[^"]*"[^>]*>(.*?)</p>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            ) { match ->
                val align = if (match.groupValues[1].equals("center", ignoreCase = true)) "center" else "end"
                val inner = match.groupValues[2]
                "<p><a href=\"voicejournal-align:$align\">$ALIGN_MARKER_TOKEN</a>$inner</p>"
            }
            // Bridge invisible page break spans and upgrade any legacy visible page break labels
            preprocessed = preprocessed.replace(
                Regex("""<span[^>]*data-voicejournal-page-break="true"[^>]*>.*?</span>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)),
                "<a href=\"voicejournal-page-break:1\">$PAGE_BREAK_TOKEN</a>"
            )
            preprocessed = preprocessed.replace(
                Regex("""<p[^>]*>(?:\s|<[^>]+>)*${Regex.escape(LEGACY_PAGE_BREAK_LABEL)}(?:\s|<[^>]+>)*</p>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)),
                "<a href=\"voicejournal-page-break:1\">$PAGE_BREAK_TOKEN</a>"
            )
            preprocessed = preprocessed.replace(
                LEGACY_PAGE_BREAK_LABEL,
                "<a href=\"voicejournal-page-break:1\">$PAGE_BREAK_TOKEN</a>"
            )

            val spanned = HtmlCompat.fromHtml(preprocessed, HtmlCompat.FROM_HTML_MODE_LEGACY)
            val parsed = SpannableStringBuilder(spanned)
            // Strip any legacy BulletSpans that could cause double bullets
            parsed.getSpans(0, parsed.length, BulletSpan::class.java).forEach { parsed.removeSpan(it) }

            // Pass 1: restore font-size spans and page-break markers first so text lengths are final
            val urlSpans = parsed.getSpans(0, parsed.length, URLSpan::class.java)
            for (span in urlSpans) {
                val url = span.url
                if (url != null && url.startsWith("voicejournal-size:")) {
                    val size = url.removePrefix("voicejournal-size:").toIntOrNull()
                    if (size != null) {
                        val start = parsed.getSpanStart(span)
                        val end = parsed.getSpanEnd(span)
                        parsed.removeSpan(span)
                        if (start in 0..end && end <= parsed.length) {
                            parsed.setSpan(
                                AbsoluteSizeSpan(size, true),
                                start,
                                end,
                                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                            )
                        }
                    }
                } else if (url == "voicejournal-page-break:1") {
                    val start = parsed.getSpanStart(span)
                    val end = parsed.getSpanEnd(span)
                    parsed.removeSpan(span)
                    if (start in 0..end && end <= parsed.length) {
                        parsed.replace(start, end, PAGE_BREAK_MARKER)
                    }
                }
            }

            // Pass 2: remove zero-width alignment tokens from bottom to top and apply per-line AlignmentSpan
            val alignUrlSpans = parsed.getSpans(0, parsed.length, URLSpan::class.java)
                .filter { it.url?.startsWith("voicejournal-align:") == true }
                .sortedByDescending { parsed.getSpanStart(it) }
            for (span in alignUrlSpans) {
                val alignKey = span.url?.removePrefix("voicejournal-align:").orEmpty()
                val alignment = when (alignKey.lowercase()) {
                    "center" -> android.text.Layout.Alignment.ALIGN_CENTER
                    "end", "right" -> android.text.Layout.Alignment.ALIGN_OPPOSITE
                    else -> android.text.Layout.Alignment.ALIGN_NORMAL
                }
                val start = parsed.getSpanStart(span)
                val end = parsed.getSpanEnd(span)
                parsed.removeSpan(span)
                if (start in 0..end && end <= parsed.length) {
                    parsed.delete(start, end)
                    if (alignment != android.text.Layout.Alignment.ALIGN_NORMAL) {
                        val safeOffset = start.coerceIn(0, parsed.length)
                        val (lineStart, lineEnd) = lineBoundsAt(parsed, safeOffset)
                        applyAlignmentToLine(parsed, lineStart, lineEnd, alignment)
                    }
                }
            }

            upgradeBoldSpans(parsed)
            editable = parsed
            activeTypingFontSizeSp = null
            activeTypingAlignment = null
            activeTypingAlignAnchor = -1
            activeTypingAlignArmedUnfocused = false
            clearActiveTypingSpanStyles()
            currentFontSizeSp = 16
            clearHistory()
            pushToEditor()
            refreshStateSnapshot()
        } finally {
            isProgrammaticChange = false
        }
    }

    fun toHtml(): String {
        val current = currentEditable()
        if (current.isEmpty()) return ""

        val temp = SpannableStringBuilder(current)
        // Strip any legacy BulletSpans and transient BibleReferenceSpans before serializing
        temp.getSpans(0, temp.length, BulletSpan::class.java).forEach { temp.removeSpan(it) }
        temp.getSpans(0, temp.length, BibleReferenceSpan::class.java).forEach { temp.removeSpan(it) }

        // Collect per-line non-normal alignments and replace with zero-width bridge tokens so
        // AlignmentSpan survives HtmlCompat.toHtml/fromHtml without interfering with other spans
        val lineAlignMarkers = mutableListOf<Pair<Int, String>>()
        val alignSpans = temp.getSpans(0, temp.length, AlignmentSpan::class.java)
        if (alignSpans.isNotEmpty()) {
            val lineStarts = collectLineRanges(temp)
            for ((lineStart, lineEnd) in lineStarts) {
                val lineAlign = alignmentForLine(temp, lineStart, lineEnd)
                if (lineAlign == android.text.Layout.Alignment.ALIGN_CENTER) {
                    lineAlignMarkers.add(lineStart to "center")
                } else if (lineAlign == android.text.Layout.Alignment.ALIGN_OPPOSITE) {
                    lineAlignMarkers.add(lineStart to "end")
                }
            }
            alignSpans.forEach { temp.removeSpan(it) }
            // Insert markers from bottom to top so earlier offsets stay valid
            for ((lineStart, alignKey) in lineAlignMarkers.sortedByDescending { it.first }) {
                temp.insert(lineStart, ALIGN_MARKER_TOKEN)
                temp.setSpan(
                    URLSpan("voicejournal-align:$alignKey"),
                    lineStart,
                    lineStart + ALIGN_MARKER_TOKEN.length,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }

        var breakSearchFrom = 0
        while (true) {
            val breakIdx = temp.toString().indexOf(PAGE_BREAK_MARKER, breakSearchFrom)
            if (breakIdx < 0) break
            temp.replace(breakIdx, breakIdx + PAGE_BREAK_MARKER.length, PAGE_BREAK_TOKEN)
            temp.setSpan(
                URLSpan("voicejournal-page-break:1"),
                breakIdx,
                breakIdx + PAGE_BREAK_TOKEN.length,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            breakSearchFrom = breakIdx + PAGE_BREAK_TOKEN.length
        }

        val sizeSpans = temp.getSpans(0, temp.length, AbsoluteSizeSpan::class.java)
        for (span in sizeSpans) {
            val start = temp.getSpanStart(span)
            val end = temp.getSpanEnd(span)
            if (start in 0..end && end <= temp.length) {
                temp.removeSpan(span)
                temp.setSpan(
                    URLSpan("voicejournal-size:${span.size}"),
                    start,
                    end,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }

        val baseHtml = HtmlCompat.toHtml(temp, HtmlCompat.TO_HTML_PARAGRAPH_LINES_CONSECUTIVE)
        val withFontSizes = baseHtml.replace(
            Regex("""<a href="voicejournal-size:(\d+)"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL)
        ) { match ->
            val size = match.groupValues[1]
            val content = match.groupValues[2]
            "<span style=\"font-size:${size}px;\" data-font-size=\"$size\">$content</span>"
        }
        val withAlignments = withFontSizes.replace(
            Regex("""<a href="voicejournal-align:(center|end)"[^>]*>.*?</a>""", RegexOption.DOT_MATCHES_ALL)
        ) { match ->
            val align = match.groupValues[1]
            """<span data-voicejournal-align="$align"></span>"""
        }
        val withPageBreaks = withAlignments.replace(
            Regex("""<a href="voicejournal-page-break:1"[^>]*>.*?</a>""", RegexOption.DOT_MATCHES_ALL),
            """<span data-voicejournal-page-break="true"></span>"""
        )
        return withPageBreaks
    }

    fun setText(text: String) {
        isProgrammaticChange = true
        try {
            editable = SpannableStringBuilder(text)
            activeTypingFontSizeSp = null
            activeTypingAlignment = null
            activeTypingAlignAnchor = -1
            activeTypingAlignArmedUnfocused = false
            clearActiveTypingSpanStyles()
            currentFontSizeSp = 16
            clearHistory()
            pushToEditor()
            refreshStateSnapshot()
        } finally {
            isProgrammaticChange = false
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val previous = undoStack.removeLast()
        val current = captureSnapshot()
        redoStack.addLast(current)
        restoreSnapshot(previous)
        updateHistoryFlags()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val next = redoStack.removeLast()
        val current = captureSnapshot()
        undoStack.addLast(current)
        restoreSnapshot(next)
        updateHistoryFlags()
    }

    fun toggleSpanStyle(style: SpanStyle) {
        val decoration = style.textDecoration
        if (style.fontWeight == FontWeight.Bold) {
            toggleTypefaceStyle(Typeface.BOLD)
        }
        if (style.fontStyle == FontStyle.Italic) {
            toggleTypefaceStyle(Typeface.ITALIC)
        }
        if (decoration != null) {
            if (decoration.contains(androidx.compose.ui.text.style.TextDecoration.Underline)) {
                toggleMarkerSpan(UnderlineSpan::class.java) { UnderlineSpan() }
            }
            if (decoration.contains(androidx.compose.ui.text.style.TextDecoration.LineThrough)) {
                toggleMarkerSpan(StrikethroughSpan::class.java) { StrikethroughSpan() }
            }
        }
        if (style.color != Color.Unspecified) {
            toggleForegroundColor(style.color)
        }
        refreshStateSnapshot()
    }

    fun setTextColor(color: Color?) {
        val resolvedArgb = color?.takeIf { it != Color.Unspecified }?.toArgb()
        val editor = boundEditor
        val target: Spannable = editor?.text ?: editable
        val (rawStart, rawEnd) = liveSelection(target.length)
        val hasHighlight = rawStart != rawEnd

        if (!hasHighlight) {
            activeTypingColorArgb = resolvedArgb ?: COLOR_NONE_SENTINEL
            activeTypingStyleAnchor = rawEnd
            activeTypingStyleStart = rawEnd
            activeTypingStyleArmedUnfocused = editor != null && !editor.hasFocus()
            refreshStateSnapshot()
            return
        }

        recordInlineStyleUndoSnapshot()
        applyColorSpan(target, rawStart, rawEnd, resolvedArgb)
        activeTypingColorArgb = resolvedArgb ?: COLOR_NONE_SENTINEL
        activeTypingStyleAnchor = rawEnd
        activeTypingStyleStart = rawEnd
        activeTypingStyleArmedUnfocused = false
        syncAfterInPlaceSpanEdit(target, rawStart, rawEnd)
        refreshStateSnapshot()
    }

    fun toggleParagraphStyle(style: ParagraphStyle) {
        val alignment = when (style.textAlign) {
            TextAlign.Center -> android.text.Layout.Alignment.ALIGN_CENTER
            TextAlign.End, TextAlign.Right -> android.text.Layout.Alignment.ALIGN_OPPOSITE
            else -> android.text.Layout.Alignment.ALIGN_NORMAL
        }
        applyParagraphAlignment(alignment)
        refreshStateSnapshot()
    }

    fun addLink(text: String, url: String) {
        val normalizedUrl = if (url.startsWith("http://") || url.startsWith("https://")) {
            url
        } else {
            "https://$url"
        }
        val content = currentEditable()
        val start = selectionStart.coerceIn(0, content.length)
        val end = selectionEnd.coerceIn(start, content.length)
        if (text.isNotBlank()) {
            content.replace(start, end, text)
            content.setSpan(
                URLSpan(normalizedUrl),
                start,
                start + text.length,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        } else if (start != end) {
            content.setSpan(URLSpan(normalizedUrl), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        applyEditableToEditor(content)
        refreshStateSnapshot()
    }

    fun toggleOrderedList() {
        applyListType(ordered = true)
    }

    fun toggleUnorderedList() {
        applyListType(ordered = false)
    }

    fun applyActiveTypingStyle(editable: Editable, start: Int, end: Int) {
        if (start >= end) return
        val insertedText = editable.subSequence(start, end).toString()

        // If user just typed newline(s) (or tapped a lower empty line), keep active typing styles/alignment armed
        if (insertedText.all { it == '\n' }) {
            if (activeTypingAlignment != null) activeTypingAlignAnchor = end
            if (hasAnyActiveTypingSpanStyle()) {
                activeTypingStyleAnchor = end
                activeTypingStyleStart = end
                activeTypingStyleArmedUnfocused = false
            }
            return
        }

        val size = activeTypingFontSizeSp
        if (size != null && size != 16) {
            val existing = editable.getSpans(start, end, AbsoluteSizeSpan::class.java)
            existing.forEach { editable.removeSpan(it) }
            editable.setSpan(
                AbsoluteSizeSpan(size, true),
                start,
                end,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }

        // Apply active typing character styles (or inherit contiguous style from immediately preceding char on same line).
        // When an IME replaces a composing word starting before where the user toggled Bold/etc.,
        // only style the newly typed suffix starting at activeTypingStyleStart.
        val styleStart = if (hasAnyActiveTypingSpanStyle() && activeTypingStyleStart in (start + 1) until end) {
            activeTypingStyleStart
        } else {
            start
        }
        val canInheritFromPrev = styleStart > 0 && editable[styleStart - 1] != '\n'
        val targetBold = activeTypingBold ?: if (canInheritFromPrev) {
            isTypefaceStyleActiveAtCursor(editable, styleStart, Typeface.BOLD)
        } else null
        if (targetBold != null) {
            applyTypefaceStyleSpan(editable, styleStart, end, Typeface.BOLD, targetBold)
        }

        val targetItalic = activeTypingItalic ?: if (canInheritFromPrev) {
            isTypefaceStyleActiveAtCursor(editable, styleStart, Typeface.ITALIC)
        } else null
        if (targetItalic != null) {
            applyTypefaceStyleSpan(editable, styleStart, end, Typeface.ITALIC, targetItalic)
        }

        val targetUnderline = activeTypingUnderline ?: if (canInheritFromPrev) {
            isMarkerSpanActiveAtCursor(editable, styleStart, UnderlineSpan::class.java)
        } else null
        if (targetUnderline != null) {
            applyMarkerSpan(editable, styleStart, end, UnderlineSpan::class.java, targetUnderline) { UnderlineSpan() }
        }

        val targetStrike = activeTypingStrikethrough ?: if (canInheritFromPrev) {
            isMarkerSpanActiveAtCursor(editable, styleStart, StrikethroughSpan::class.java)
        } else null
        if (targetStrike != null) {
            applyMarkerSpan(editable, styleStart, end, StrikethroughSpan::class.java, targetStrike) { StrikethroughSpan() }
        }

        val targetColor = activeTypingColorArgb ?: if (canInheritFromPrev) {
            colorAtCursor(editable, styleStart)
        } else null
        if (targetColor != null) {
            if (targetColor == COLOR_NONE_SENTINEL) {
                applyColorSpan(editable, styleStart, end, null)
            } else {
                applyColorSpan(editable, styleStart, end, targetColor)
            }
        }

        if (hasAnyActiveTypingSpanStyle()) {
            activeTypingStyleAnchor = end
            activeTypingStyleArmedUnfocused = false
        }
        boundEditor?.invalidate()

        val activeAlign = activeTypingAlignment ?: return

        val (lineStart, _) = lineBoundsAt(editable, start)
        val (_, endLineEnd) = lineBoundsAt(editable, (end - 1).coerceAtLeast(start))
        val hasPrefix = start > lineStart
        val hasSuffix = end < endLineEnd
        val prefixAlign = if (hasPrefix) alignmentForLine(editable, lineStart, start) else activeAlign
        val suffixAlign = if (hasSuffix) alignmentForLine(editable, end, endLineEnd) else activeAlign
        val needPrefixSplit = hasPrefix && prefixAlign != activeAlign
        val needSuffixSplit = hasSuffix && suffixAlign != activeAlign

        if (needPrefixSplit || needSuffixSplit) {
            isProgrammaticChange = true
            try {
                var alignedStart = start
                var alignedEnd = end

                if (needSuffixSplit) {
                    editable.insert(alignedEnd, "\n")
                    applyAlignmentToLine(editable, alignedEnd + 1, endLineEnd + 1, suffixAlign)
                }
                if (needPrefixSplit) {
                    editable.insert(alignedStart, "\n")
                    applyAlignmentToLine(editable, lineStart, alignedStart, prefixAlign)
                    alignedStart += 1
                    alignedEnd += 1
                }

                for ((ls, le) in collectSelectedLineRanges(editable, alignedStart, alignedEnd)) {
                    if (editable.subSequence(ls, le).toString() == PAGE_BREAK_TOKEN) continue
                    applyAlignmentToLine(editable, ls, le, activeAlign)
                }
                val newCursor = alignedEnd.coerceAtMost(editable.length)
                activeTypingAlignAnchor = newCursor
                if (hasAnyActiveTypingSpanStyle()) {
                    activeTypingStyleAnchor = newCursor
                }
                selectionStart = newCursor
                selectionEnd = newCursor
                boundEditor?.setSelection(newCursor)
            } finally {
                isProgrammaticChange = false
            }
            boundEditor?.invalidate()
            boundEditor?.requestLayout()
            return
        }

        // Line was empty or already matches activeAlign: ensure inserted line(s) carry activeAlign
        for ((ls, le) in collectSelectedLineRanges(editable, start, end)) {
            if (editable.subSequence(ls, le).toString() == PAGE_BREAK_TOKEN) continue
            applyAlignmentToLine(editable, ls, le, activeAlign)
        }
        activeTypingAlignAnchor = end
        boundEditor?.invalidate()
        boundEditor?.requestLayout()
    }

    fun setFontSize(sizeSp: Int) {
        val target: Spannable = boundEditor?.text ?: editable
        val textLength = target.length

        val selStart = selectionStart.coerceIn(0, textLength)
        val selEnd = selectionEnd.coerceIn(0, textLength)
        val hasHighlight = selStart != selEnd

        if (hasHighlight) {
            // Apply ONLY to the highlighted word, phrase, or sentence
            val start = minOf(selStart, selEnd)
            val end = maxOf(selStart, selEnd)

            val existingSpans = target.getSpans(start, end, AbsoluteSizeSpan::class.java)
            existingSpans.forEach { target.removeSpan(it) }
            target.setSpan(
                AbsoluteSizeSpan(sizeSp, true),
                start,
                end,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            boundEditor?.setSelection(start, end)
            selectionStart = start
            selectionEnd = end
        }

        // Set active font size for all subsequent typed letters and maintain current size
        currentFontSizeSp = sizeSp
        activeTypingFontSizeSp = sizeSp
        currentHeadingStyle = HeadingStyle.values().firstOrNull { it.sizeSp == sizeSp } ?: HeadingStyle.BODY_1
        editable = SpannableStringBuilder(target)
        refreshStateSnapshot()
    }

    fun setHeadingStyle(heading: HeadingStyle) {
        val target: Spannable = boundEditor?.text ?: editable
        val textLength = target.length
        val selStart = selectionStart.coerceIn(0, textLength)
        val selEnd = selectionEnd.coerceIn(0, textLength)
        val hasHighlight = selStart != selEnd

        if (hasHighlight) {
            val start = minOf(selStart, selEnd)
            val end = maxOf(selStart, selEnd)
            val existingSizes = target.getSpans(start, end, AbsoluteSizeSpan::class.java)
            existingSizes.forEach { target.removeSpan(it) }
            target.setSpan(
                AbsoluteSizeSpan(heading.sizeSp, true),
                start,
                end,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            applyTypefaceStyleSpan(target, start, end, Typeface.BOLD, heading.isBold)
            boundEditor?.setSelection(start, end)
            selectionStart = start
            selectionEnd = end
        }

        currentHeadingStyle = heading
        currentFontSizeSp = heading.sizeSp
        activeTypingFontSizeSp = heading.sizeSp
        activeTypingBold = heading.isBold
        activeTypingStyleAnchor = maxOf(selStart, selEnd)
        activeTypingStyleStart = maxOf(selStart, selEnd)
        activeTypingStyleArmedUnfocused = !hasHighlight && boundEditor != null && !boundEditor!!.hasFocus()
        editable = SpannableStringBuilder(target)
        refreshStateSnapshot()
    }

    fun toggleChecklistLine() {
        val content = currentEditable()
        val cursor = selectionEnd.coerceIn(0, content.length)
        val (lineStart, lineEnd) = lineBoundsAt(content, cursor)
        val lineText = content.subSequence(lineStart, lineEnd).toString()
        val newCursor: Int

        if (lineText.startsWith(CHECKLIST_UNCHECKED_PREFIX)) {
            content.replace(lineStart, lineStart + 2, CHECKLIST_CHECKED_PREFIX)
            if (lineEnd > lineStart + 2) {
                content.setSpan(
                    StrikethroughSpan(),
                    lineStart + 2,
                    lineEnd,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            newCursor = cursor.coerceIn(lineStart + 2, content.length)
        } else if (lineText.startsWith(CHECKLIST_CHECKED_PREFIX)) {
            content.delete(lineStart, lineStart + 2)
            val spans = content.getSpans(lineStart, (lineEnd - 2).coerceAtLeast(lineStart), StrikethroughSpan::class.java)
            spans.forEach { content.removeSpan(it) }
            newCursor = (cursor - 2).coerceIn(lineStart, content.length)
        } else {
            // Strip any existing ordered/bulleted prefix before applying checklist prefix
            val existingPrefixLen = detectListPrefixLength(lineText)
            if (existingPrefixLen > 0) {
                content.delete(lineStart, lineStart + existingPrefixLen)
            }
            content.getSpans(lineStart, (lineEnd - existingPrefixLen).coerceAtLeast(lineStart), BulletSpan::class.java)
                .forEach { content.removeSpan(it) }
            content.insert(lineStart, CHECKLIST_UNCHECKED_PREFIX)
            val delta = CHECKLIST_UNCHECKED_PREFIX.length - existingPrefixLen
            newCursor = if (cursor <= lineStart + existingPrefixLen) {
                lineStart + CHECKLIST_UNCHECKED_PREFIX.length
            } else {
                (cursor + delta).coerceIn(lineStart + CHECKLIST_UNCHECKED_PREFIX.length, content.length)
            }
        }
        applyEditableToEditor(content, newCursor)
        refreshStateSnapshot()
    }

    /**
     * Handles Enter inside an ordered list, bulleted list, or checklist:
     * - Empty item (prefix only) -> exits list by removing the prefix.
     * - Non-empty item -> inserts newline + next list marker (and renumbers following ordered items).
     * Returns true if the Enter key was handled.
     */
    internal fun handleListEnter(onPageBoundary: Boolean = false): Boolean {
        val content = currentEditable()
        val cursor = selectionEnd.coerceIn(0, content.length)
        val (lineStart, lineEnd) = lineBoundsAt(content, cursor)
        val lineText = content.subSequence(lineStart, lineEnd).toString()

        val orderedMatch = ORDERED_LIST_LINE_REGEX.find(lineText)
        val isBullet = lineText.startsWith(UNORDERED_LIST_PREFIX)
        val isCheck = lineText.startsWith(CHECKLIST_UNCHECKED_PREFIX) || lineText.startsWith(CHECKLIST_CHECKED_PREFIX)
        if (orderedMatch == null && !isBullet && !isCheck) return false

        val prefixLen = when {
            orderedMatch != null -> orderedMatch.value.length
            else -> 2
        }
        val afterPrefix = lineText.substring(prefixLen)

        // Pressing Enter on an empty list item exits list mode cleanly
        if (afterPrefix.isBlank() && cursor >= lineStart + prefixLen) {
            content.delete(lineStart, lineEnd)
            content.getSpans(lineStart, lineStart, StrikethroughSpan::class.java).forEach { content.removeSpan(it) }
            applyEditableToEditor(content, lineStart)
            refreshStateSnapshot()
            return true
        }

        val nextPrefix = when {
            orderedMatch != null -> "${(orderedMatch.groupValues[1].toIntOrNull() ?: 1) + 1}. "
            isBullet -> UNORDERED_LIST_PREFIX
            else -> CHECKLIST_UNCHECKED_PREFIX
        }

        val separator = if (onPageBoundary) PAGE_BREAK_MARKER else "\n"
        val insertion = separator + nextPrefix
        val selStartSafe = minOf(selectionStart, selectionEnd).coerceIn(0, content.length)
        val selEndSafe = maxOf(selectionStart, selectionEnd).coerceIn(selStartSafe, content.length)
        content.replace(selStartSafe, selEndSafe, insertion)
        val newCursor = selStartSafe + insertion.length

        // Ensure new unchecked checklist line does not inherit strikethrough from a checked item
        if (isCheck) {
            val newLineStart = selStartSafe + separator.length
            val newLineEnd = content.toString().indexOf('\n', newLineStart).let { if (it == -1) content.length else it }
            content.getSpans(newLineStart, newLineEnd, StrikethroughSpan::class.java).forEach { content.removeSpan(it) }
        }

        // If inserting in the middle of an ordered list, renumber subsequent consecutive items
        if (orderedMatch != null && !onPageBoundary) {
            val nextNum = (orderedMatch.groupValues[1].toIntOrNull() ?: 1) + 2
            renumberFollowingOrderedItems(content, newCursor, nextNum)
        }

        applyEditableToEditor(content, newCursor)
        refreshStateSnapshot()
        return true
    }

    /**
     * Handles Backspace when the cursor sits directly at the end of a list prefix ("1. |", "• |", "☐ |", "☑ |"):
     * removes the entire list prefix cleanly in one press.
     */
    internal fun handleListBackspace(): Boolean {
        if (selectionStart != selectionEnd) return false
        val content = currentEditable()
        val cursor = selectionEnd.coerceIn(0, content.length)
        val (lineStart, lineEnd) = lineBoundsAt(content, cursor)
        val lineText = content.subSequence(lineStart, lineEnd).toString()
        val prefixLen = detectListPrefixLength(lineText)
        if (prefixLen <= 0 || cursor != lineStart + prefixLen) return false

        content.delete(lineStart, lineStart + prefixLen)
        content.getSpans(lineStart, (lineEnd - prefixLen).coerceAtLeast(lineStart), StrikethroughSpan::class.java)
            .forEach { content.removeSpan(it) }
        applyEditableToEditor(content, lineStart)
        refreshStateSnapshot()
        return true
    }

    fun toggleChecklistAtOffset(offset: Int): Boolean {
        val content = currentEditable()
        if (offset < 0 || offset > content.length) return false
        val lineStart = content.toString().lastIndexOf('\n', offset - 1).let { if (it == -1) 0 else it + 1 }
        val lineEnd = content.toString().indexOf('\n', lineStart).let { if (it == -1) content.length else it }
        val lineText = content.subSequence(lineStart, lineEnd).toString()

        if (lineText.startsWith(CHECKLIST_UNCHECKED_PREFIX)) {
            content.replace(lineStart, lineStart + 2, CHECKLIST_CHECKED_PREFIX)
            if (lineEnd > lineStart + 2) {
                content.setSpan(
                    StrikethroughSpan(),
                    lineStart + 2,
                    lineEnd,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            applyEditableToEditor(content, offset)
            refreshStateSnapshot()
            return true
        } else if (lineText.startsWith(CHECKLIST_CHECKED_PREFIX)) {
            content.replace(lineStart, lineStart + 2, CHECKLIST_UNCHECKED_PREFIX)
            val spans = content.getSpans(lineStart, lineEnd, StrikethroughSpan::class.java)
            spans.forEach { content.removeSpan(it) }
            applyEditableToEditor(content, offset)
            refreshStateSnapshot()
            return true
        }
        return false
    }

    fun focusToEnd() {
        boundEditor?.let { editor ->
            val len = editor.text?.length ?: 0
            editor.setSelection(len)
            editor.requestFocus()
            editor.post {
                val imm = editor.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.showSoftInput(editor, InputMethodManager.SHOW_IMPLICIT)
            }
        }
    }

    fun insertPageBreak() {
        val content = currentEditable()
        val insertAt = selectionEnd.coerceIn(0, content.length)
        content.insert(insertAt, PAGE_BREAK_MARKER)
        applyEditableToEditor(content, insertAt + PAGE_BREAK_MARKER.length)
        refreshStateSnapshot()
    }

    fun clearPageBreaks() {
        val content = currentEditable()
        var start = content.toString().indexOf(PAGE_BREAK_MARKER)
        while (start >= 0) {
            content.delete(start, start + PAGE_BREAK_MARKER.length)
            start = content.toString().indexOf(PAGE_BREAK_MARKER)
        }
        applyEditableToEditor(content)
        refreshStateSnapshot()
    }

    fun removeCurrentPageBreak() {
        val content = currentEditable()
        val cursor = selectionEnd.coerceIn(0, content.length)
        val offsets = pageBreakOffsets()
        val breakIndex = offsets.lastOrNull { it < cursor } ?: offsets.firstOrNull() ?: return
        content.delete(breakIndex, breakIndex + PAGE_BREAK_MARKER.length)
        applyEditableToEditor(content, breakIndex.coerceAtMost(content.length))
        refreshStateSnapshot()
    }

    fun pageBreakCount(): Int {
        return currentEditable().toString().split(PAGE_BREAK_MARKER).size - 1
    }

    fun pageCount(): Int {
        return pageBreakCount() + 1
    }

    fun currentPageIndex(): Int {
        val cursor = selectionEnd.coerceIn(0, currentEditable().length)
        return pageBreakOffsets().count { it < cursor }
    }

    fun pageBreakOffsets(): List<Int> {
        val content = currentEditable().toString()
        val offsets = mutableListOf<Int>()
        var searchFrom = 0
        while (true) {
            val breakIndex = content.indexOf(PAGE_BREAK_MARKER, searchFrom)
            if (breakIndex < 0) break
            offsets.add(breakIndex)
            searchFrom = breakIndex + PAGE_BREAK_MARKER.length
        }
        return offsets
    }

    fun pageRanges(): List<IntRange> {
        val content = currentEditable().toString()
        val ranges = mutableListOf<IntRange>()
        var start = 0
        var searchFrom = 0
        while (true) {
            val breakIndex = content.indexOf(PAGE_BREAK_MARKER, searchFrom)
            if (breakIndex < 0) {
                ranges.add(start..content.length)
                break
            }
            ranges.add(start until breakIndex)
            start = breakIndex + PAGE_BREAK_MARKER.length
            searchFrom = start
        }
        return ranges
    }

    fun normalizePageMarkers() {
        val content = currentEditable()
        val normalized = content.toString()
            .replace("\r\n", "\n")
            .replace(Regex("\n{3,}"), "\n\n")
        if (normalized == content.toString()) return
        editable = SpannableStringBuilder(normalized)
        applyEditableToEditor(editable)
        refreshStateSnapshot()
    }

    fun currentPageRange(): IntRange? {
        val index = currentPageIndex()
        return pageRanges().getOrNull(index)
    }

    fun goToPage(pageIndex: Int) {
        if (pageIndex <= 0) {
            applyEditableToEditor(currentEditable(), 0)
            refreshStateSnapshot()
            return
        }
        val offsets = pageBreakOffsets()
        if (pageIndex > offsets.size) return
        val targetStart = offsets[pageIndex - 1] + PAGE_BREAK_MARKER.length
        applyEditableToEditor(currentEditable(), targetStart)
        refreshStateSnapshot()
    }

    fun goToNextPage() {
        goToPage(currentPageIndex() + 1)
    }

    fun goToPreviousPage() {
        goToPage((currentPageIndex() - 1).coerceAtLeast(0))
    }

    internal fun bindEditor(editor: AppCompatEditText) {
        if (boundEditor === editor) return
        boundEditor = editor
        if (editable.isNotEmpty() || !editor.text.isNullOrEmpty()) {
            applyEditableToEditor(editable)
        }
    }

    internal fun onEditorContentChanged(text: Editable?, start: Int, end: Int) {
        val newContent = SpannableStringBuilder(text ?: "")
        val contentChanged = !isContentEquivalent(editable, newContent)
        if (!isHistoryMuted) {
            val previous = Snapshot(
                content = SpannableStringBuilder(editable),
                selectionStart = selectionStart,
                selectionEnd = selectionEnd
            )
            if (contentChanged) {
                undoStack.addLast(previous)
                if (undoStack.size > 100) {
                    undoStack.removeFirst()
                }
                redoStack.clear()
            }
            updateHistoryFlags()
        }
        editable = newContent
        val safeStart = start.coerceAtLeast(0)
        val safeEnd = end.coerceAtLeast(0)
        selectionStart = safeStart
        selectionEnd = safeEnd
        if (!isProgrammaticChange) {
            if (activeTypingAlignment != null) {
                if (contentChanged) {
                    activeTypingAlignAnchor = safeEnd
                    activeTypingAlignArmedUnfocused = false
                } else if (safeStart == safeEnd && activeTypingAlignArmedUnfocused) {
                    activeTypingAlignAnchor = safeEnd
                    activeTypingAlignArmedUnfocused = false
                } else if (safeStart != safeEnd || safeEnd != activeTypingAlignAnchor) {
                    activeTypingAlignment = null
                    activeTypingAlignAnchor = -1
                    activeTypingAlignArmedUnfocused = false
                }
            }
            if (hasAnyActiveTypingSpanStyle()) {
                if (contentChanged) {
                    activeTypingStyleAnchor = safeEnd
                    activeTypingStyleArmedUnfocused = false
                } else if (safeStart == safeEnd && activeTypingStyleArmedUnfocused) {
                    activeTypingStyleAnchor = safeEnd
                    activeTypingStyleStart = safeEnd
                    activeTypingStyleArmedUnfocused = false
                } else if (safeStart != safeEnd || safeEnd != activeTypingStyleAnchor) {
                    clearActiveTypingSpanStyles()
                }
            }
        }
        refreshStateSnapshot()
    }

    private fun applyListType(ordered: Boolean) {
        val content = currentEditable()
        val rawSelStart = minOf(selectionStart, selectionEnd).coerceIn(0, content.length)
        val rawSelEnd = maxOf(selectionStart, selectionEnd).coerceIn(rawSelStart, content.length)
        val hasRange = rawSelStart != rawSelEnd

        val affectedLines = collectSelectedLineRanges(content, rawSelStart, rawSelEnd)
            .filter { (ls, le) -> content.subSequence(ls, le).toString() != PAGE_BREAK_TOKEN }
        if (affectedLines.isEmpty()) return

        val allAlreadyTarget = affectedLines.all { (ls, le) ->
            val lineText = content.subSequence(ls, le).toString()
            if (ordered) ORDERED_LIST_LINE_REGEX.containsMatchIn(lineText)
            else lineText.startsWith(UNORDERED_LIST_PREFIX)
        }

        // Determine starting number for ordered list by inspecting the immediately preceding line
        var nextNumber = 1
        if (ordered && !allAlreadyTarget) {
            val firstLineStart = affectedLines.first().first
            if (firstLineStart > 0) {
                val prevLineEnd = firstLineStart - 1
                val (prevStart, _) = lineBoundsAt(content, prevLineEnd)
                val prevText = content.subSequence(prevStart, prevLineEnd).toString()
                val prevMatch = ORDERED_LIST_LINE_REGEX.find(prevText)
                if (prevMatch != null) {
                    nextNumber = (prevMatch.groupValues[1].toIntOrNull() ?: 0) + 1
                }
            }
        }

        var newSelStart = rawSelStart
        var newSelEnd = rawSelEnd
        var cumulativeDelta = 0

        for ((origLineStart, origLineEnd) in affectedLines) {
            val lineStart = origLineStart + cumulativeDelta
            val lineEnd = origLineEnd + cumulativeDelta
            val lineText = content.subSequence(lineStart, lineEnd).toString()
            val existingPrefixLen = detectListPrefixLength(lineText)

            // Always remove any legacy BulletSpans on this line so we never render double bullets
            content.getSpans(lineStart, lineEnd, BulletSpan::class.java).forEach { content.removeSpan(it) }
            if (lineText.startsWith(CHECKLIST_CHECKED_PREFIX)) {
                content.getSpans(lineStart, lineEnd, StrikethroughSpan::class.java).forEach { content.removeSpan(it) }
            }

            val replacement = when {
                allAlreadyTarget -> ""
                ordered -> "${nextNumber++}. "
                else -> UNORDERED_LIST_PREFIX
            }

            if (existingPrefixLen > 0) {
                content.replace(lineStart, lineStart + existingPrefixLen, replacement)
            } else if (replacement.isNotEmpty()) {
                content.insert(lineStart, replacement)
            }

            val delta = replacement.length - existingPrefixLen
            val afterNewPrefix = lineStart + replacement.length

            if (rawSelStart >= origLineStart) {
                newSelStart = if (rawSelStart <= origLineStart + existingPrefixLen) {
                    afterNewPrefix
                } else {
                    (newSelStart + delta).coerceAtLeast(afterNewPrefix)
                }
            }
            if (rawSelEnd >= origLineStart) {
                newSelEnd = if (rawSelEnd <= origLineStart + existingPrefixLen) {
                    afterNewPrefix
                } else {
                    (newSelEnd + delta).coerceAtLeast(afterNewPrefix)
                }
            }
            cumulativeDelta += delta
        }

        // If we turned on/modified an ordered list, renumber any consecutive ordered lines right below
        if (ordered && !allAlreadyTarget) {
            val lastLineEnd = affectedLines.last().second + cumulativeDelta
            renumberFollowingOrderedItems(content, lastLineEnd, nextNumber)
        }

        val finalStart = newSelStart.coerceIn(0, content.length)
        val finalEnd = if (hasRange) newSelEnd.coerceIn(finalStart, content.length) else finalStart
        applyEditableToEditor(content, finalStart, finalEnd)
        refreshStateSnapshot()
    }

    private fun toggleForegroundColor(color: Color) {
        val colorArgb = color.toArgb()
        val editor = boundEditor
        val target: Spannable = editor?.text ?: editable
        val (rawStart, rawEnd) = liveSelection(target.length)
        val hasHighlight = rawStart != rawEnd

        if (!hasHighlight) {
            val currentColor = activeTypingColorArgb?.takeUnless { it == COLOR_NONE_SENTINEL }
                ?: if (activeTypingColorArgb == COLOR_NONE_SENTINEL) null else colorAtCursor(target, rawEnd)
            activeTypingColorArgb = if (currentColor == colorArgb) COLOR_NONE_SENTINEL else colorArgb
            activeTypingStyleAnchor = rawEnd
            activeTypingStyleStart = rawEnd
            activeTypingStyleArmedUnfocused = editor != null && !editor.hasFocus()
            return
        }

        val matchingIntervals = target.getSpans(rawStart, rawEnd, ForegroundColorSpan::class.java)
            .filter { it.foregroundColor == colorArgb }
            .map { target.getSpanStart(it) to target.getSpanEnd(it) }
        val isFullyColored = isRangeCoveredByRanges(rawStart, rawEnd, matchingIntervals)
        val nextColor = if (isFullyColored) null else colorArgb
        recordInlineStyleUndoSnapshot()
        applyColorSpan(target, rawStart, rawEnd, nextColor)
        activeTypingColorArgb = nextColor ?: COLOR_NONE_SENTINEL
        activeTypingStyleAnchor = rawEnd
        activeTypingStyleStart = rawEnd
        activeTypingStyleArmedUnfocused = false
        syncAfterInPlaceSpanEdit(target, rawStart, rawEnd)
    }

    private fun applyParagraphAlignment(alignment: android.text.Layout.Alignment) {
        val content = currentEditable()
        var (rawStart, rawEnd) = liveSelection(content.length)
        val hasHighlight = rawStart != rawEnd

        activeTypingAlignment = alignment

        if (!hasHighlight) {
            // Do NOT retroactively align existing text; arm alignment for subsequent typed words
            activeTypingAlignAnchor = rawEnd
            activeTypingAlignArmedUnfocused = boundEditor != null && !boundEditor!!.hasFocus()
            currentTextAlign = layoutAlignmentToTextAlign(alignment)
            return
        }
        activeTypingAlignArmedUnfocused = false

        // Apply ONLY to the highlighted words/lines. If the highlight starts or ends mid-line
        // on a line whose alignment differs from the target, isolate the highlighted words onto
        // their own line(s) so unhighlighted prefix/suffix words keep their original alignment.
        val (firstLineStart, _) = lineBoundsAt(content, rawStart)
        val effectiveEnd = if (rawEnd > rawStart && content[rawEnd - 1] == '\n') rawEnd - 1 else rawEnd
        val (_, initialLastLineEnd) = lineBoundsAt(content, effectiveEnd)
        var lastLineEnd = initialLastLineEnd

        val origFirstAlign = if (rawStart > firstLineStart) {
            alignmentForLine(content, firstLineStart, rawStart)
        } else {
            alignment
        }
        val origLastAlign = if (rawEnd < lastLineEnd) {
            alignmentForLine(content, rawEnd, lastLineEnd)
        } else {
            alignment
        }

        if (rawStart > firstLineStart && origFirstAlign != alignment) {
            content.insert(rawStart, "\n")
            applyAlignmentToLine(content, firstLineStart, rawStart, origFirstAlign)
            rawStart += 1
            rawEnd += 1
            lastLineEnd += 1
        }

        if (rawEnd < lastLineEnd && content[rawEnd] != '\n' && origLastAlign != alignment) {
            content.insert(rawEnd, "\n")
            applyAlignmentToLine(content, rawEnd + 1, lastLineEnd + 1, origLastAlign)
        }

        val selectedLines = collectSelectedLineRanges(content, rawStart, rawEnd)
        for ((lineStart, lineEnd) in selectedLines) {
            if (content.subSequence(lineStart, lineEnd).toString() == PAGE_BREAK_TOKEN) continue
            applyAlignmentToLine(content, lineStart, lineEnd, alignment)
        }

        activeTypingAlignAnchor = rawEnd
        applyEditableToEditor(content, rawStart, rawEnd)
        boundEditor?.invalidate()
        boundEditor?.requestLayout()
    }

    private fun applyAlignmentToLine(
        target: Spannable,
        lineStart: Int,
        lineEnd: Int,
        alignment: android.text.Layout.Alignment
    ) {
        val safeStart = lineStart.coerceIn(0, target.length)
        val safeEnd = lineEnd.coerceIn(safeStart, target.length)
        val existingSpans = target.getSpans(safeStart, safeEnd, AlignmentSpan::class.java)
        for (span in existingSpans) {
            val sStart = target.getSpanStart(span)
            val sEnd = target.getSpanEnd(span)
            // Only modify spans that actually intersect this line's character span
            if (sEnd < safeStart || sStart > safeEnd) continue
            if (safeStart < safeEnd && (sEnd == safeStart || sStart == safeEnd)) continue
            val existingAlign = span.alignment
            target.removeSpan(span)
            // Preserve non-empty portions of a multi-line span on lines outside [safeStart, safeEnd]
            if (sStart < safeStart) {
                val beforeEnd = (safeStart - 1).coerceAtLeast(sStart)
                if (beforeEnd > sStart && existingAlign != android.text.Layout.Alignment.ALIGN_NORMAL) {
                    target.setSpan(
                        AlignmentSpan.Standard(existingAlign),
                        sStart,
                        beforeEnd,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            }
            if (sEnd > safeEnd) {
                val afterStart = (safeEnd + 1).coerceAtMost(sEnd)
                if (sEnd > afterStart && existingAlign != android.text.Layout.Alignment.ALIGN_NORMAL) {
                    target.setSpan(
                        AlignmentSpan.Standard(existingAlign),
                        afterStart,
                        sEnd,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            }
        }

        if (alignment != android.text.Layout.Alignment.ALIGN_NORMAL && safeStart < safeEnd) {
            target.setSpan(
                AlignmentSpan.Standard(alignment),
                safeStart,
                safeEnd,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
    }

    private fun alignmentForLine(
        content: Spanned,
        lineStart: Int,
        lineEnd: Int
    ): android.text.Layout.Alignment {
        val safeStart = lineStart.coerceIn(0, content.length)
        val safeEnd = lineEnd.coerceIn(safeStart, content.length)
        if (safeStart == safeEnd) {
            return android.text.Layout.Alignment.ALIGN_NORMAL
        }
        val spans = content.getSpans(safeStart, safeEnd, AlignmentSpan::class.java)
        val matching = spans.lastOrNull { span ->
            val sStart = content.getSpanStart(span)
            val sEnd = content.getSpanEnd(span)
            sStart < safeEnd && sEnd > safeStart
        }
        return matching?.alignment ?: android.text.Layout.Alignment.ALIGN_NORMAL
    }

    private fun layoutAlignmentToTextAlign(alignment: android.text.Layout.Alignment): TextAlign {
        return when (alignment) {
            android.text.Layout.Alignment.ALIGN_CENTER -> TextAlign.Center
            android.text.Layout.Alignment.ALIGN_OPPOSITE -> TextAlign.End
            else -> TextAlign.Start
        }
    }

    private fun lineBoundsAt(content: CharSequence, offset: Int): Pair<Int, Int> {
        val safeOffset = offset.coerceIn(0, content.length)
        val str = content.toString()
        val lineStart = if (safeOffset == 0) 0 else str.lastIndexOf('\n', safeOffset - 1).let { if (it == -1) 0 else it + 1 }
        val lineEnd = str.indexOf('\n', safeOffset).let { if (it == -1) content.length else it }
        return lineStart to lineEnd
    }

    private fun collectLineRanges(content: CharSequence): List<Pair<Int, Int>> {
        val str = content.toString()
        val ranges = mutableListOf<Pair<Int, Int>>()
        var start = 0
        while (start <= str.length) {
            val nl = str.indexOf('\n', start)
            if (nl == -1) {
                ranges.add(start to str.length)
                break
            } else {
                ranges.add(start to nl)
                start = nl + 1
            }
        }
        return ranges
    }

    private fun collectSelectedLineRanges(
        content: CharSequence,
        selStart: Int,
        selEnd: Int
    ): List<Pair<Int, Int>> {
        val safeStart = selStart.coerceIn(0, content.length)
        val safeEnd = selEnd.coerceIn(safeStart, content.length)
        val str = content.toString()
        val firstLineStart = if (safeStart == 0) 0 else str.lastIndexOf('\n', safeStart - 1).let { if (it == -1) 0 else it + 1 }
        // If a range selection ends right at the start of the next line (immediately after '\n'), don't include that trailing line
        val effectiveEnd = if (safeEnd > safeStart && str[safeEnd - 1] == '\n') safeEnd - 1 else safeEnd
        val lastLineEnd = str.indexOf('\n', effectiveEnd).let { if (it == -1) content.length else it }

        val ranges = mutableListOf<Pair<Int, Int>>()
        var pos = firstLineStart
        while (pos <= lastLineEnd) {
            val nl = str.indexOf('\n', pos)
            if (nl == -1 || nl >= lastLineEnd) {
                ranges.add(pos to lastLineEnd)
                break
            } else {
                ranges.add(pos to nl)
                pos = nl + 1
            }
        }
        return ranges
    }

    private fun detectListPrefixLength(lineText: String): Int {
        ORDERED_LIST_LINE_REGEX.find(lineText)?.let { return it.value.length }
        if (lineText.startsWith(UNORDERED_LIST_PREFIX)) return UNORDERED_LIST_PREFIX.length
        if (lineText.startsWith(CHECKLIST_UNCHECKED_PREFIX)) return CHECKLIST_UNCHECKED_PREFIX.length
        if (lineText.startsWith(CHECKLIST_CHECKED_PREFIX)) return CHECKLIST_CHECKED_PREFIX.length
        return 0
    }

    private fun renumberFollowingOrderedItems(
        content: SpannableStringBuilder,
        fromOffset: Int,
        startNumber: Int
    ) {
        var nextNum = startNumber
        var pos = content.toString().indexOf('\n', fromOffset.coerceIn(0, content.length))
        while (pos != -1 && pos + 1 <= content.length) {
            val lineStart = pos + 1
            val lineEnd = content.toString().indexOf('\n', lineStart).let { if (it == -1) content.length else it }
            val lineText = content.subSequence(lineStart, lineEnd).toString()
            val match = ORDERED_LIST_LINE_REGEX.find(lineText) ?: break
            val desired = "${nextNum++}. "
            if (match.value != desired) {
                content.replace(lineStart, lineStart + match.value.length, desired)
                pos = content.toString().indexOf('\n', lineStart + desired.length)
            } else {
                pos = content.toString().indexOf('\n', lineEnd)
            }
        }
    }

    private fun hasAnyActiveTypingSpanStyle(): Boolean =
        activeTypingBold != null ||
            activeTypingItalic != null ||
            activeTypingUnderline != null ||
            activeTypingStrikethrough != null ||
            activeTypingColorArgb != null

    private fun clearActiveTypingSpanStyles() {
        activeTypingBold = null
        activeTypingItalic = null
        activeTypingUnderline = null
        activeTypingStrikethrough = null
        activeTypingColorArgb = null
        activeTypingStyleAnchor = -1
        activeTypingStyleStart = -1
        activeTypingStyleArmedUnfocused = false
    }

    private fun liveSelection(maxLen: Int): Pair<Int, Int> {
        val stateStart = selectionStart.coerceIn(0, maxLen)
        val stateEnd = selectionEnd.coerceIn(0, maxLen)
        if (stateStart != stateEnd) {
            return minOf(stateStart, stateEnd) to maxOf(stateStart, stateEnd)
        }
        val editor = boundEditor
        if (editor != null && editor.selectionStart >= 0 && editor.selectionEnd >= 0 &&
            editor.selectionStart != editor.selectionEnd
        ) {
            val es = editor.selectionStart.coerceIn(0, maxLen)
            val ee = editor.selectionEnd.coerceIn(0, maxLen)
            return minOf(es, ee) to maxOf(es, ee)
        }
        return stateStart to stateEnd
    }

    private fun recordInlineStyleUndoSnapshot() {
        if (isHistoryMuted) return
        undoStack.addLast(captureSnapshot())
        if (undoStack.size > 100) {
            undoStack.removeFirst()
        }
        redoStack.clear()
        updateHistoryFlags()
    }

    private fun syncAfterInPlaceSpanEdit(target: Spannable, rawStart: Int, rawEnd: Int) {
        isProgrammaticChange = true
        try {
            val editor = boundEditor
            if (editor != null) {
                val textLen = editor.text?.length ?: 0
                val safeStart = rawStart.coerceIn(0, textLen)
                val safeEnd = rawEnd.coerceIn(safeStart, textLen)
                editor.setSelection(safeStart, safeEnd)
                editable = SpannableStringBuilder(editor.text ?: target)
                selectionStart = safeStart
                selectionEnd = safeEnd
                editor.invalidate()
                editor.requestLayout()
            } else {
                editable = SpannableStringBuilder(target)
                val safeStart = rawStart.coerceIn(0, editable.length)
                val safeEnd = rawEnd.coerceIn(safeStart, editable.length)
                selectionStart = safeStart
                selectionEnd = safeEnd
            }
        } finally {
            isProgrammaticChange = false
        }
    }

    private fun toggleTypefaceStyle(targetStyle: Int) {
        val editor = boundEditor
        val target: Spannable = editor?.text ?: editable
        val (rawStart, rawEnd) = liveSelection(target.length)
        val hasHighlight = rawStart != rawEnd

        if (!hasHighlight) {
            // Do NOT alter or select existing characters; toggle armed style for subsequent typed text
            val currentlyActive = when (targetStyle) {
                Typeface.BOLD -> activeTypingBold ?: isTypefaceStyleActiveAtCursor(target, rawEnd, Typeface.BOLD)
                Typeface.ITALIC -> activeTypingItalic ?: isTypefaceStyleActiveAtCursor(target, rawEnd, Typeface.ITALIC)
                else -> false
            }
            val nextEnabled = !currentlyActive
            when (targetStyle) {
                Typeface.BOLD -> activeTypingBold = nextEnabled
                Typeface.ITALIC -> activeTypingItalic = nextEnabled
            }
            activeTypingStyleAnchor = rawEnd
            activeTypingStyleStart = rawEnd
            activeTypingStyleArmedUnfocused = editor != null && !editor.hasFocus()
            return
        }

        val isFullyActive = isRangeCoveredByTypefaceStyle(target, rawStart, rawEnd, targetStyle)
        val nextEnabled = !isFullyActive
        recordInlineStyleUndoSnapshot()
        applyTypefaceStyleSpan(target, rawStart, rawEnd, targetStyle, nextEnabled)
        when (targetStyle) {
            Typeface.BOLD -> activeTypingBold = nextEnabled
            Typeface.ITALIC -> activeTypingItalic = nextEnabled
        }
        activeTypingStyleAnchor = rawEnd
        activeTypingStyleStart = rawEnd
        activeTypingStyleArmedUnfocused = false
        syncAfterInPlaceSpanEdit(target, rawStart, rawEnd)
    }

    private fun <T : Any> toggleMarkerSpan(clazz: Class<T>, factory: () -> T) {
        val editor = boundEditor
        val target: Spannable = editor?.text ?: editable
        val (rawStart, rawEnd) = liveSelection(target.length)
        val hasHighlight = rawStart != rawEnd

        if (!hasHighlight) {
            val currentlyActive = when (clazz) {
                UnderlineSpan::class.java -> activeTypingUnderline ?: isMarkerSpanActiveAtCursor(target, rawEnd, clazz)
                StrikethroughSpan::class.java -> activeTypingStrikethrough ?: isMarkerSpanActiveAtCursor(target, rawEnd, clazz)
                else -> false
            }
            val nextEnabled = !currentlyActive
            when (clazz) {
                UnderlineSpan::class.java -> activeTypingUnderline = nextEnabled
                StrikethroughSpan::class.java -> activeTypingStrikethrough = nextEnabled
            }
            activeTypingStyleAnchor = rawEnd
            activeTypingStyleStart = rawEnd
            activeTypingStyleArmedUnfocused = editor != null && !editor.hasFocus()
            return
        }

        val isFullyActive = isRangeCoveredBySpan(target, rawStart, rawEnd, clazz)
        val nextEnabled = !isFullyActive
        recordInlineStyleUndoSnapshot()
        applyMarkerSpan(target, rawStart, rawEnd, clazz, nextEnabled, factory)
        when (clazz) {
            UnderlineSpan::class.java -> activeTypingUnderline = nextEnabled
            StrikethroughSpan::class.java -> activeTypingStrikethrough = nextEnabled
        }
        activeTypingStyleAnchor = rawEnd
        activeTypingStyleStart = rawEnd
        activeTypingStyleArmedUnfocused = false
        syncAfterInPlaceSpanEdit(target, rawStart, rawEnd)
    }

    private fun createTypefaceSpan(style: Int): StyleSpan {
        return if ((style and Typeface.BOLD) != 0) BoldStyleSpan(style) else StyleSpan(style)
    }

    private fun applyTypefaceStyleSpan(
        target: Spannable,
        start: Int,
        end: Int,
        targetStyle: Int,
        enable: Boolean
    ) {
        val safeStart = start.coerceIn(0, target.length)
        val safeEnd = end.coerceIn(safeStart, target.length)
        if (safeStart >= safeEnd) return

        val otherStyle = if (targetStyle == Typeface.BOLD) Typeface.ITALIC else Typeface.BOLD
        val queryStart = if (enable) (safeStart - 1).coerceAtLeast(0) else safeStart
        val queryEnd = if (enable) (safeEnd + 1).coerceAtMost(target.length) else safeEnd
        val spans = target.getSpans(queryStart, queryEnd, StyleSpan::class.java)

        var mergedStart = safeStart
        var mergedEnd = safeEnd

        for (span in spans) {
            val sStart = target.getSpanStart(span)
            val sEnd = target.getSpanEnd(span)
            if (sStart < 0 || sEnd <= sStart) continue
            val origStyle = span.style
            val carriesTarget = origStyle == targetStyle || origStyle == Typeface.BOLD_ITALIC
            if (!carriesTarget) continue

            val overlaps = sStart < safeEnd && sEnd > safeStart
            val touchesExact = enable && origStyle == targetStyle && (sEnd == safeStart || sStart == safeEnd)
            if (!overlaps && !touchesExact) continue

            if (enable && origStyle == targetStyle) {
                target.removeSpan(span)
                if (sStart < mergedStart) mergedStart = sStart
                if (sEnd > mergedEnd) mergedEnd = sEnd
                continue
            }

            if (!overlaps) continue
            target.removeSpan(span)
            if (sStart < safeStart) {
                target.setSpan(createTypefaceSpan(origStyle), sStart, safeStart, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            if (sEnd > safeEnd) {
                target.setSpan(createTypefaceSpan(origStyle), safeEnd, sEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            if (origStyle == Typeface.BOLD_ITALIC) {
                val overlapStart = maxOf(sStart, safeStart)
                val overlapEnd = minOf(sEnd, safeEnd)
                if (overlapStart < overlapEnd) {
                    target.setSpan(createTypefaceSpan(otherStyle), overlapStart, overlapEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
        }

        if (enable) {
            target.setSpan(
                createTypefaceSpan(targetStyle),
                mergedStart,
                mergedEnd,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
    }

    private fun <T : Any> applyMarkerSpan(
        target: Spannable,
        start: Int,
        end: Int,
        clazz: Class<T>,
        enable: Boolean,
        factory: () -> T
    ) {
        val safeStart = start.coerceIn(0, target.length)
        val safeEnd = end.coerceIn(safeStart, target.length)
        if (safeStart >= safeEnd) return

        val queryStart = if (enable) (safeStart - 1).coerceAtLeast(0) else safeStart
        val queryEnd = if (enable) (safeEnd + 1).coerceAtMost(target.length) else safeEnd
        val spans = target.getSpans(queryStart, queryEnd, clazz)

        var mergedStart = safeStart
        var mergedEnd = safeEnd

        for (span in spans) {
            if ((target.getSpanFlags(span) and Spanned.SPAN_COMPOSING) != 0) continue
            val sStart = target.getSpanStart(span)
            val sEnd = target.getSpanEnd(span)
            if (sStart < 0 || sEnd <= sStart) continue

            val overlaps = sStart < safeEnd && sEnd > safeStart
            val touches = enable && (sEnd == safeStart || sStart == safeEnd)
            if (!overlaps && !touches) continue

            target.removeSpan(span)
            if (enable) {
                if (sStart < mergedStart) mergedStart = sStart
                if (sEnd > mergedEnd) mergedEnd = sEnd
            } else {
                if (sStart < safeStart) {
                    target.setSpan(factory(), sStart, safeStart, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                if (sEnd > safeEnd) {
                    target.setSpan(factory(), safeEnd, sEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
        }

        if (enable) {
            target.setSpan(factory(), mergedStart, mergedEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    private fun applyColorSpan(
        target: Spannable,
        start: Int,
        end: Int,
        colorArgb: Int?
    ) {
        val safeStart = start.coerceIn(0, target.length)
        val safeEnd = end.coerceIn(safeStart, target.length)
        if (safeStart >= safeEnd) return

        val queryStart = if (colorArgb != null) (safeStart - 1).coerceAtLeast(0) else safeStart
        val queryEnd = if (colorArgb != null) (safeEnd + 1).coerceAtMost(target.length) else safeEnd
        val spans = target.getSpans(queryStart, queryEnd, ForegroundColorSpan::class.java)

        var mergedStart = safeStart
        var mergedEnd = safeEnd

        for (span in spans) {
            val sStart = target.getSpanStart(span)
            val sEnd = target.getSpanEnd(span)
            if (sStart < 0 || sEnd <= sStart) continue
            val origColor = span.foregroundColor

            val overlaps = sStart < safeEnd && sEnd > safeStart
            val touchesSameColor = colorArgb != null && origColor == colorArgb && (sEnd == safeStart || sStart == safeEnd)
            if (!overlaps && !touchesSameColor) continue

            if (colorArgb != null && origColor == colorArgb) {
                target.removeSpan(span)
                if (sStart < mergedStart) mergedStart = sStart
                if (sEnd > mergedEnd) mergedEnd = sEnd
                continue
            }

            if (!overlaps) continue
            target.removeSpan(span)
            if (sStart < safeStart) {
                target.setSpan(ForegroundColorSpan(origColor), sStart, safeStart, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            if (sEnd > safeEnd) {
                target.setSpan(ForegroundColorSpan(origColor), safeEnd, sEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }

        if (colorArgb != null) {
            target.setSpan(
                ForegroundColorSpan(colorArgb),
                mergedStart,
                mergedEnd,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
    }

    private fun isRangeCoveredByTypefaceStyle(content: Spanned, start: Int, end: Int, targetStyle: Int): Boolean {
        val intervals = content.getSpans(start, end, StyleSpan::class.java)
            .filter { it.style == targetStyle || it.style == Typeface.BOLD_ITALIC }
            .map { content.getSpanStart(it) to content.getSpanEnd(it) }
        return isRangeCoveredByRanges(start, end, intervals)
    }

    private fun <T : Any> isRangeCoveredBySpan(content: Spanned, start: Int, end: Int, clazz: Class<T>): Boolean {
        val intervals = content.getSpans(start, end, clazz)
            .filter { (content.getSpanFlags(it) and Spanned.SPAN_COMPOSING) == 0 }
            .map { content.getSpanStart(it) to content.getSpanEnd(it) }
        return isRangeCoveredByRanges(start, end, intervals)
    }

    private fun isRangeCoveredByRanges(start: Int, end: Int, intervals: List<Pair<Int, Int>>): Boolean {
        if (start >= end || intervals.isEmpty()) return false
        val sorted = intervals
            .map { (s, e) -> maxOf(s, start) to minOf(e, end) }
            .filter { (s, e) -> s < e }
            .sortedBy { it.first }
        var coveredUntil = start
        for ((s, e) in sorted) {
            if (s > coveredUntil) return false
            if (e > coveredUntil) coveredUntil = e
            if (coveredUntil >= end) return true
        }
        return coveredUntil >= end
    }

    private fun isTypefaceStyleActiveAtCursor(content: Spanned, cursor: Int, targetStyle: Int): Boolean {
        if (content.isEmpty() || cursor <= 0 || cursor > content.length) return false
        if (content[cursor - 1] == '\n') return false
        val idx = cursor - 1
        return content.getSpans(idx, cursor, StyleSpan::class.java).any { span ->
            val sStart = content.getSpanStart(span)
            val sEnd = content.getSpanEnd(span)
            sStart <= idx && sEnd >= cursor && (span.style == targetStyle || span.style == Typeface.BOLD_ITALIC)
        }
    }

    private fun <T : Any> isMarkerSpanActiveAtCursor(content: Spanned, cursor: Int, clazz: Class<T>): Boolean {
        if (content.isEmpty() || cursor <= 0 || cursor > content.length) return false
        if (content[cursor - 1] == '\n') return false
        val idx = cursor - 1
        return content.getSpans(idx, cursor, clazz).any { span ->
            if ((content.getSpanFlags(span) and Spanned.SPAN_COMPOSING) != 0) return@any false
            val sStart = content.getSpanStart(span)
            val sEnd = content.getSpanEnd(span)
            sStart <= idx && sEnd >= cursor
        }
    }

    private fun colorAtCursor(content: Spanned, cursor: Int): Int? {
        if (content.isEmpty() || cursor <= 0 || cursor > content.length) return null
        if (content[cursor - 1] == '\n') return null
        val idx = cursor - 1
        return content.getSpans(idx, cursor, ForegroundColorSpan::class.java)
            .lastOrNull { span ->
                val sStart = content.getSpanStart(span)
                val sEnd = content.getSpanEnd(span)
                sStart <= idx && sEnd >= cursor
            }
            ?.foregroundColor
    }

    private fun pushToEditor() {
        applyEditableToEditor(editable)
    }

    private fun applyEditableToEditor(
        content: SpannableStringBuilder,
        cursorPosition: Int
    ) {
        applyEditableToEditor(content, cursorPosition, cursorPosition)
    }

    private fun applyEditableToEditor(
        content: SpannableStringBuilder,
        selectionStartPos: Int = selectionStart,
        selectionEndPos: Int = selectionEnd
    ) {
        isProgrammaticChange = true
        try {
            if (bibleReferenceLinksEnabled) {
                applyBibleReferenceSpans(content)
            } else {
                clearBibleReferenceSpans(content)
            }
            boundEditor?.let { editor ->
                val current = editor.text
                if (current != null && current !== content) {
                    editor.setText(content, TextView.BufferType.EDITABLE)
                }
                val textLen = editor.text?.length ?: 0
                val safeStart = selectionStartPos.coerceIn(0, textLen)
                val safeEnd = selectionEndPos.coerceIn(0, textLen)
                val minPos = minOf(safeStart, safeEnd)
                val maxPos = maxOf(safeStart, safeEnd)
                editor.setSelection(minPos, maxPos)
                editable = SpannableStringBuilder(editor.text ?: content)
                selectionStart = minPos
                selectionEnd = maxPos
                return
            }
            editable = SpannableStringBuilder(content)
            val textLen = editable.length
            val safeStart = selectionStartPos.coerceIn(0, textLen)
            val safeEnd = selectionEndPos.coerceIn(0, textLen)
            selectionStart = minOf(safeStart, safeEnd)
            selectionEnd = maxOf(safeStart, safeEnd)
        } finally {
            isProgrammaticChange = false
        }
    }

    private fun refreshStateSnapshot() {
        val content = currentEditable()
        annotatedString = AnnotatedString(content.toString())
        currentSpanStyle = extractCurrentSpanStyle(content)

        // Sync list-type and paragraph alignment flags with the actual line under the cursor
        val cursor = if (selectionStart != selectionEnd && selectionEnd > 0 && selectionEnd <= content.length && content[selectionEnd - 1] == '\n') {
            (selectionEnd - 1).coerceIn(0, content.length)
        } else {
            selectionEnd.coerceIn(0, content.length)
        }
        val (lineStart, lineEnd) = lineBoundsAt(content, cursor)
        val lineText = content.subSequence(lineStart, lineEnd).toString()
        isOrderedList = ORDERED_LIST_LINE_REGEX.containsMatchIn(lineText)
        isUnorderedList = lineText.startsWith(UNORDERED_LIST_PREFIX)
        isChecklist = lineText.startsWith(CHECKLIST_UNCHECKED_PREFIX) || lineText.startsWith(CHECKLIST_CHECKED_PREFIX)

        val lineAlign = alignmentForLine(content, lineStart, lineEnd)
        currentTextAlign = if (activeTypingAlignment != null && selectionStart == selectionEnd) {
            layoutAlignmentToTextAlign(activeTypingAlignment!!)
        } else {
            layoutAlignmentToTextAlign(lineAlign)
        }
    }

    private fun extractCurrentSpanStyle(content: SpannableStringBuilder): SpanStyle {
        val hasHighlight = selectionStart != selectionEnd && content.isNotEmpty()
        val bold: Boolean
        val italic: Boolean
        val underline: Boolean
        val strike: Boolean
        val colorArgb: Int?

        if (hasHighlight) {
            val selStart = minOf(selectionStart, selectionEnd).coerceIn(0, content.length)
            val selEnd = maxOf(selectionStart, selectionEnd).coerceIn(selStart, content.length)
            val sizeSpans = content.getSpans(selStart, selEnd, AbsoluteSizeSpan::class.java)
            if (sizeSpans.isNotEmpty()) {
                val size = sizeSpans.last().size
                currentFontSizeSp = size
                currentHeadingStyle = HeadingStyle.values().firstOrNull { h -> h.sizeSp == size } ?: HeadingStyle.BODY_1
            } else {
                currentFontSizeSp = 16
                currentHeadingStyle = HeadingStyle.BODY_1
            }
            bold = isRangeCoveredByTypefaceStyle(content, selStart, selEnd, Typeface.BOLD)
            italic = isRangeCoveredByTypefaceStyle(content, selStart, selEnd, Typeface.ITALIC)
            underline = isRangeCoveredBySpan(content, selStart, selEnd, UnderlineSpan::class.java)
            strike = isRangeCoveredBySpan(content, selStart, selEnd, StrikethroughSpan::class.java)
            colorArgb = content.getSpans(selStart, selEnd, ForegroundColorSpan::class.java)
                .lastOrNull { span ->
                    content.getSpanStart(span) < selEnd && content.getSpanEnd(span) > selStart
                }
                ?.foregroundColor
        } else {
            val cursor = selectionEnd.coerceIn(0, content.length)
            if (activeTypingFontSizeSp != null) {
                currentFontSizeSp = activeTypingFontSizeSp!!
                currentHeadingStyle = HeadingStyle.values().firstOrNull { h -> h.sizeSp == currentFontSizeSp } ?: HeadingStyle.BODY_1
            } else if (content.isNotEmpty() && cursor > 0) {
                val idx = (cursor - 1).coerceIn(0, content.length - 1)
                val sizeSpans = content.getSpans(idx, (idx + 1).coerceAtMost(content.length), AbsoluteSizeSpan::class.java)
                if (sizeSpans.isNotEmpty()) {
                    val size = sizeSpans.last().size
                    currentFontSizeSp = size
                    currentHeadingStyle = HeadingStyle.values().firstOrNull { h -> h.sizeSp == size } ?: HeadingStyle.BODY_1
                } else {
                    currentFontSizeSp = 16
                    currentHeadingStyle = HeadingStyle.BODY_1
                }
            } else {
                currentFontSizeSp = 16
                currentHeadingStyle = HeadingStyle.BODY_1
            }

            bold = activeTypingBold ?: isTypefaceStyleActiveAtCursor(content, cursor, Typeface.BOLD)
            italic = activeTypingItalic ?: isTypefaceStyleActiveAtCursor(content, cursor, Typeface.ITALIC)
            underline = activeTypingUnderline ?: isMarkerSpanActiveAtCursor(content, cursor, UnderlineSpan::class.java)
            strike = activeTypingStrikethrough ?: isMarkerSpanActiveAtCursor(content, cursor, StrikethroughSpan::class.java)
            colorArgb = when (val activeColor = activeTypingColorArgb) {
                null -> colorAtCursor(content, cursor)
                COLOR_NONE_SENTINEL -> null
                else -> activeColor
            }
        }

        val textDecoration = when {
            underline && strike -> androidx.compose.ui.text.style.TextDecoration.combine(
                listOf(
                    androidx.compose.ui.text.style.TextDecoration.Underline,
                    androidx.compose.ui.text.style.TextDecoration.LineThrough
                )
            )
            underline -> androidx.compose.ui.text.style.TextDecoration.Underline
            strike -> androidx.compose.ui.text.style.TextDecoration.LineThrough
            else -> null
        }
        return SpanStyle(
            fontWeight = if (bold) FontWeight.Bold else null,
            fontStyle = if (italic) FontStyle.Italic else null,
            textDecoration = textDecoration,
            color = colorArgb?.let { Color(it) } ?: Color.Unspecified
        )
    }

    private fun currentEditable(): SpannableStringBuilder {
        return boundEditor?.text?.let { SpannableStringBuilder(it) } ?: editable
    }

    private fun clearHistory() {
        undoStack.clear()
        redoStack.clear()
        updateHistoryFlags()
    }

    private fun captureSnapshot(): Snapshot {
        return Snapshot(
            content = SpannableStringBuilder(currentEditable()),
            selectionStart = selectionStart,
            selectionEnd = selectionEnd
        )
    }

    private fun restoreSnapshot(snapshot: Snapshot) {
        isHistoryMuted = true
        activeTypingAlignment = null
        activeTypingAlignAnchor = -1
        activeTypingAlignArmedUnfocused = false
        clearActiveTypingSpanStyles()
        applyEditableToEditor(snapshot.content, snapshot.selectionStart, snapshot.selectionEnd)
        selectionStart = snapshot.selectionStart
        selectionEnd = snapshot.selectionEnd
        isHistoryMuted = false
        refreshStateSnapshot()
    }

    private fun isContentEquivalent(a: SpannableStringBuilder, b: SpannableStringBuilder): Boolean {
        return HtmlCompat.toHtml(a, HtmlCompat.TO_HTML_PARAGRAPH_LINES_CONSECUTIVE) ==
                HtmlCompat.toHtml(b, HtmlCompat.TO_HTML_PARAGRAPH_LINES_CONSECUTIVE)
    }

    private fun updateHistoryFlags() {
        canUndo = undoStack.isNotEmpty()
        canRedo = redoStack.isNotEmpty()
    }
}

data class RichTextEditorColors(
    val textColor: Color = Color.Unspecified,
    val containerColor: Color = Color.Transparent,
    val focusedIndicatorColor: Color = Color.Transparent,
    val unfocusedIndicatorColor: Color = Color.Transparent
)

object RichTextEditorDefaults {
    fun richTextEditorColors(
        textColor: Color = Color.Unspecified,
        containerColor: Color = Color.Transparent,
        focusedIndicatorColor: Color = Color.Transparent,
        unfocusedIndicatorColor: Color = Color.Transparent
    ): RichTextEditorColors {
        return RichTextEditorColors(
            textColor = textColor,
            containerColor = containerColor,
            focusedIndicatorColor = focusedIndicatorColor,
            unfocusedIndicatorColor = unfocusedIndicatorColor
        )
    }
}

@Composable
fun RichTextEditor(
    state: RichTextState,
    modifier: Modifier = Modifier,
    placeholder: (@Composable () -> Unit)? = null,
    colors: RichTextEditorColors = RichTextEditorDefaults.richTextEditorColors(),
    readOnly: Boolean = false,
    paperStyle: NotePaperStyle = NotePaperStyle.LINED,
    drawingBlocks: List<NoteBlock> = emptyList(),
    drawingEnabled: Boolean = false,
    drawingTool: CanvasDrawingTool = CanvasDrawingTool.PEN,
    drawingColorArgb: Long = 0xFF000000,
    drawingStrokeWidthDp: Float = 4f,
    drawingAlpha: Float = 1f,
    onStrokeDrawn: ((pageIndex: Int, normalizedPoints: List<Pair<Float, Float>>, colorArgb: Long, strokeWidthPx: Float, alpha: Float, tool: String) -> Unit)? = null,
    onEraseStroke: ((pageIndex: Int, normalizedX: Float, normalizedY: Float, normalizedRadius: Float) -> Unit)? = null,
    onScrollChanged: ((scrollX: Int, scrollY: Int) -> Unit)? = null,
    onBibleReferenceClick: ((BibleReference) -> Unit)? = null,
    bibleReferenceLinksEnabled: Boolean = onBibleReferenceClick != null
) {
    val focusManager = LocalFocusManager.current

    Box(modifier = modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                RichEditText(context).apply {
                    contentDescription = "Notebook Canvas Editor"
                    movementMethod = ArrowKeyMovementMethod.getInstance()
                    linksClickable = true
                    gravity = Gravity.TOP or Gravity.START
                    setTextColor(
                        if (colors.textColor == Color.Unspecified) currentTextColor else colors.textColor.toArgb()
                    )
                    background = null
                    isFocusable = !readOnly
                    isFocusableInTouchMode = !readOnly
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                    onFocusGained = {
                        focusManager.clearFocus()
                    }
                    onChecklistToggleRequested = { offset ->
                        state.toggleChecklistAtOffset(offset)
                    }
                    onScrollListener = onScrollChanged
                    this.onBibleReferenceClick = if (bibleReferenceLinksEnabled) onBibleReferenceClick else null
                    this.paperStyle = paperStyle
                    this.drawingBlocks = drawingBlocks
                    this.drawingEnabled = drawingEnabled
                    this.drawingTool = drawingTool
                    this.drawingColorArgb = drawingColorArgb
                    this.drawingStrokeWidthDp = drawingStrokeWidthDp
                    this.drawingAlpha = drawingAlpha
                    this.onStrokeDrawn = onStrokeDrawn
                    this.onEraseStroke = onEraseStroke

                    addTextChangedListener(object : TextWatcher {
                        private var insertStart = 0
                        private var insertCount = 0

                        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                            insertStart = start
                            insertCount = count
                        }
                        override fun afterTextChanged(s: Editable?) {
                            if (s != null && !state.isProgrammaticChange) {
                                if (insertCount > 0) {
                                    val end = (insertStart + insertCount).coerceAtMost(s.length)
                                    state.applyActiveTypingStyle(s, insertStart, end)
                                }
                                if (state.bibleReferenceLinksEnabled) {
                                    applyBibleReferenceSpans(s)
                                } else {
                                    clearBibleReferenceSpans(s)
                                }
                            }
                            state.onEditorContentChanged(s, selectionStart, selectionEnd)
                        }
                    })

                    onSelectionChangedListener = { selStart, selEnd ->
                        state.onEditorContentChanged(text, selStart, selEnd)
                    }
                    state.setBibleReferenceLinksEnabled(bibleReferenceLinksEnabled)
                    state.bindEditor(this)
                    this.richTextState = state
                }
            },
            update = { editText ->
                val desiredFocusable = !readOnly
                if (editText.isFocusable != desiredFocusable) {
                    editText.isFocusable = desiredFocusable
                }
                if (editText.isFocusableInTouchMode != desiredFocusable) {
                    editText.isFocusableInTouchMode = desiredFocusable
                }
                val desiredGravity = Gravity.TOP or Gravity.START
                if (editText.gravity != desiredGravity) {
                    editText.gravity = desiredGravity
                }
                if (colors.textColor != Color.Unspecified) {
                    val desiredColor = colors.textColor.toArgb()
                    if (editText.currentTextColor != desiredColor) {
                        editText.setTextColor(desiredColor)
                    }
                }
                val desiredCursorVisible = !readOnly && !drawingEnabled
                if (editText.isCursorVisible != desiredCursorVisible) {
                    editText.isCursorVisible = desiredCursorVisible
                }
                editText.onChecklistToggleRequested = { offset ->
                    state.toggleChecklistAtOffset(offset)
                }
                editText.onScrollListener = onScrollChanged
                state.setBibleReferenceLinksEnabled(bibleReferenceLinksEnabled)
                editText.onBibleReferenceClick = if (bibleReferenceLinksEnabled) onBibleReferenceClick else null
                editText.paperStyle = paperStyle
                editText.drawingBlocks = drawingBlocks
                editText.drawingEnabled = drawingEnabled
                editText.drawingTool = drawingTool
                editText.drawingColorArgb = drawingColorArgb
                editText.drawingStrokeWidthDp = drawingStrokeWidthDp
                editText.drawingAlpha = drawingAlpha
                editText.onStrokeDrawn = onStrokeDrawn
                editText.onEraseStroke = onEraseStroke
                if (editText.richTextState !== state) {
                    state.bindEditor(editText)
                    editText.richTextState = state
                    editText.requestLayout()
                    editText.invalidate()
                }
            }
        )
        if (placeholder != null && state.annotatedString.text.isBlank()) {
            val startPad = if (paperStyle == NotePaperStyle.LINED) 48.dp else 18.dp
            val topPad = if (paperStyle == NotePaperStyle.LINED) 38.dp else 24.dp
            Box(modifier = Modifier.padding(start = startPad, end = 18.dp, top = topPad)) {
                placeholder()
            }
        }
    }
}

@Composable
fun PagedRichTextEditor(
    state: RichTextState,
    modifier: Modifier = Modifier,
    placeholder: (@Composable () -> Unit)? = null,
    colors: RichTextEditorColors = RichTextEditorDefaults.richTextEditorColors(),
    readOnly: Boolean = false,
    pageHeight: Dp = 1000.dp,
    pageGap: Dp = 24.dp
) {
    val density = LocalDensity.current
    Box(modifier = modifier) {
        RichTextEditor(
            state = state,
            modifier = Modifier.fillMaxSize(),
            placeholder = placeholder,
            colors = colors,
            readOnly = readOnly
        )
        Text(
            text = "Page ${state.pageCount()}",
            modifier = Modifier.padding(8.dp),
            color = Color(0x99000000)
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pageHeightPx = with(density) { pageHeight.toPx() }
            val gapPx = with(density) { pageGap.toPx() }
            var y = pageHeightPx
            val pageStroke = Stroke(width = 2f)
            while (y < size.height) {
                drawRoundRect(
                    color = Color(0x22000000),
                    topLeft = Offset(0f, y - pageHeightPx),
                    size = Size(size.width, pageHeightPx),
                    style = pageStroke
                )
                y += pageHeightPx + gapPx
            }
        }
    }
}

@Composable
fun RichText(
    state: RichTextState,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle.Default,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            TextView(context).apply {
                movementMethod = LinkMovementMethod.getInstance()
                linksClickable = true
                setLineSpacing(0f, 1.1f)
            }
        },
        update = { textView ->
            val previewSpanned = SpannableStringBuilder(
                HtmlCompat.fromHtml(state.toHtml(), HtmlCompat.FROM_HTML_MODE_LEGACY)
            ).also { upgradeBoldSpans(it) }
            textView.text = previewSpanned
            style.color.takeIf { it != Color.Unspecified }?.let { textView.setTextColor(it.toArgb()) }
            textView.textSize = style.fontSize.resolveSpOrFallback(16f)
            textView.maxLines = maxLines
            textView.ellipsize = if (overflow == TextOverflow.Ellipsis) android.text.TextUtils.TruncateAt.END else null
            textView.gravity = when (style.textAlign) {
                TextAlign.Center -> Gravity.CENTER_HORIZONTAL
                TextAlign.End, TextAlign.Right -> Gravity.END
                else -> Gravity.START
            }
            textView.typeface = when (style.fontWeight) {
                FontWeight.Bold -> Typeface.DEFAULT_BOLD
                else -> Typeface.DEFAULT
            }
            textView.setPadding(0, 0, 0, 0)
        }
    )
}

private fun TextUnit.resolveSpOrFallback(fallback: Float): Float {
    return if (isSpecified) value else fallback
}

internal class RichEditText(context: Context) : AppCompatEditText(context) {
    companion object {
        const val LINES_PER_PAGE = 15
        const val PAGE_LINE_STRIDE = LINES_PER_PAGE + 2
    }

    var onSelectionChangedListener: ((Int, Int) -> Unit)? = null
    var onChecklistToggleRequested: ((Int) -> Boolean)? = null
    var onFocusGained: (() -> Unit)? = null
    var onScrollListener: ((Int, Int) -> Unit)? = null
    var onPageBreakAutoInserted: (() -> Unit)? = null
    var onBibleReferenceClick: ((BibleReference) -> Unit)? = null

    var richTextState: RichTextState? = null

    var paperStyle: NotePaperStyle = NotePaperStyle.LINED
        set(value) {
            if (field == value) return
            field = value
            if (viewInitialized) {
                applyPaperPadding()
                requestLayout()
                invalidate()
            }
        }

    var drawingBlocks: List<NoteBlock> = emptyList()
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }
    var drawingEnabled: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            isCursorVisible = !value
            invalidate()
        }
    var drawingTool: CanvasDrawingTool = CanvasDrawingTool.PEN
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }
    var drawingColorArgb: Long = 0xFF000000
    var drawingStrokeWidthDp: Float = 4f
    var drawingAlpha: Float = 1f

    var onStrokeDrawn: ((pageIndex: Int, normalizedPoints: List<Pair<Float, Float>>, colorArgb: Long, strokeWidthPx: Float, alpha: Float, tool: String) -> Unit)? = null
    var onEraseStroke: ((pageIndex: Int, normalizedX: Float, normalizedY: Float, normalizedRadius: Float) -> Unit)? = null

    private val density = context.resources.displayMetrics.density
    val fixedLineHeight: Int = (38f * density).roundToInt()
    private val headerMarginPx: Int = (20f * density).roundToInt()
    private val topPadPx: Int = headerMarginPx
    private val bottomPadPx: Int = (20f * density).roundToInt()
    val bottomScrollPaddingPx: Int = (180f * density).roundToInt()
    val floatingOverlayClearancePx: Int = (140f * density).roundToInt()
    private val plainHorizontalPadPx: Int = (18f * density).roundToInt()
    private val linedLeftPadPx: Int = (48f * density).roundToInt()
    private val rightPadPx: Int = (18f * density).roundToInt()
    private val baselineLiftPx: Int = (4f * density).roundToInt()
    private var linedTextTopPadPx: Int = headerMarginPx

    // Guarantee exact multi-page stride: pageHeightPx + pageGapPx == PAGE_LINE_STRIDE * fixedLineHeight
    val pageContentHeight: Int = LINES_PER_PAGE * fixedLineHeight
    val pageHeightPx: Int = pageContentHeight + headerMarginPx + bottomPadPx
    val pageGapPx: Int = (PAGE_LINE_STRIDE * fixedLineHeight - pageHeightPx).coerceAtLeast((16f * density).roundToInt())

    private val cardInsetPx: Float = 8f * density
    private val cardCornerRadiusPx: Float = 8f * density
    private val marginLineOffsetFromCardPx: Float = 34f * density
    private val punchHoleOffsetFromCardPx: Float = 17f * density
    private val punchHoleRadiusPx: Float = 4.2f * density
    private val scrollbarTouchWidthPx: Float = 24f * density
    private val scrollbarBottomClearancePx: Float = 56f * density
    private val scrollbarTopMarginPx: Float = 8f * density
    private val scrollbarRightMarginPx: Float = 3f * density
    private val scrollbarWidthPx: Float = 5f * density
    private val scrollbarDraggingWidthPx: Float = 7f * density

    private var downX = 0f
    private var downY = 0f
    private var lastTouchY = 0f
    private var isDragging = false
    private var isScrollbarDragging = false
    private var downTime = 0L
    private var pendingBibleRef: BibleReference? = null
    private var pendingLinkTap = false
    private var isTwoFingerScrolling = false
    private var lastTwoFingerY = 0f
    private var viewInitialized = false

    fun getMaxScrollY(): Int {
        val pages = getTotalPages()
        val totalH = pages * pageHeightPx + (pages - 1) * pageGapPx + bottomScrollPaddingPx
        return maxOf(0, totalH - height)
    }

    override fun scrollTo(x: Int, y: Int) {
        val clampedY = y.coerceIn(0, getMaxScrollY())
        super.scrollTo(x, clampedY)
    }

    override fun bringPointIntoView(offset: Int): Boolean {
        if (!viewInitialized || drawingEnabled || height <= 0) return false
        val prevScrollY = scrollY
        ensureCursorVisible(offset)
        return scrollY != prevScrollY
    }

    fun ensureCursorVisible(targetOffset: Int = selectionEnd) {
        if (!viewInitialized || drawingEnabled || height <= 0) return
        if (isDragging || isScrollbarDragging) return
        val l = layout ?: return
        val textLen = text?.length ?: 0
        val selEnd = if (targetOffset >= 0) targetOffset else selectionEnd
        if (selEnd < 0 || l.lineCount <= 0) return
        val cursor = selEnd.coerceIn(0, textLen)
        val line = l.getLineForOffset(cursor).coerceIn(0, l.lineCount - 1)
        val lineTop = totalPaddingTop + l.getLineTop(line)
        val lineBottom = totalPaddingTop + maxOf(l.getLineBottom(line), l.getLineTop(line) + fixedLineHeight)

        val effectiveBottomClearance = floatingOverlayClearancePx
            .coerceAtMost((height - fixedLineHeight - topPadPx).coerceAtLeast(0))
        val visibleTop = scrollY + topPadPx
        val visibleBottom = scrollY + height - effectiveBottomClearance

        if (lineTop < visibleTop) {
            val targetY = (lineTop - topPadPx).coerceIn(0, getMaxScrollY())
            if (targetY != scrollY) {
                scrollTo(scrollX, targetY)
            }
        } else if (lineBottom > visibleBottom) {
            val availableBand = (height - effectiveBottomClearance - topPadPx - (lineBottom - lineTop)).coerceAtLeast(0)
            val comfortPx = availableBand.coerceAtMost((12f * density).roundToInt())
            val targetY = (lineBottom + comfortPx - (height - effectiveBottomClearance)).coerceIn(0, getMaxScrollY())
            if (targetY != scrollY) {
                scrollTo(scrollX, targetY)
            }
        }
    }

    private fun scrollFromScrollbarY(touchY: Float) {
        val maxScroll = getMaxScrollY()
        if (maxScroll <= 0 || height <= 0) return
        val trackTop = scrollbarTopMarginPx
        val trackBottom = (height - scrollbarBottomClearancePx).coerceAtLeast(trackTop + 1f)
        val trackHeight = (trackBottom - trackTop).coerceAtLeast(1f)
        val totalContentHeight = (height + maxScroll).toFloat().coerceAtLeast(1f)
        val minThumbHeight = (40f * density).coerceAtMost(trackHeight)
        val thumbHeight = (trackHeight * (height.toFloat() / totalContentHeight)).coerceIn(minThumbHeight, trackHeight)
        val thumbTravel = (trackHeight - thumbHeight).coerceAtLeast(1f)
        val fraction = ((touchY - trackTop - thumbHeight / 2f) / thumbTravel).coerceIn(0f, 1f)
        scrollTo(scrollX, (fraction * maxScroll).roundToInt())
        invalidate()
    }

    private val activeStroke = mutableListOf<Pair<Float, Float>>()
    private var activeStrokePageIndex = 0
    private val cardRect = android.graphics.RectF()
    private val cardPath = android.graphics.Path()
    private val strokePath = android.graphics.Path()
    private val scrollbarTrackRect = android.graphics.RectF()
    private val scrollbarThumbRect = android.graphics.RectF()

    private val pageCardPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.FILL
    }
    private val pageCardBorderPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 1f * density
    }
    private val ruledLinePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 1f * density
    }
    private val headerRulePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 1.25f * density
    }
    private val marginLinePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 1.25f * density
    }
    private val punchHolePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.FILL
    }
    private val punchRimPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 0.75f * density
    }
    private val pageCounterPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 10f * density
        textAlign = android.graphics.Paint.Align.RIGHT
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    private val strokePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND
    }
    private val scrollbarTrackPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.FILL
    }
    private val scrollbarThumbPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.FILL
    }

    private fun applyPaperPadding() {
        val leftPad = if (paperStyle == NotePaperStyle.LINED) linedLeftPadPx else plainHorizontalPadPx
        val topPad = if (paperStyle == NotePaperStyle.LINED) linedTextTopPadPx else headerMarginPx
        setPadding(leftPad, topPad, rightPadPx, bottomPadPx)
    }

    init {
        isVerticalScrollBarEnabled = false
        isHorizontalScrollBarEnabled = false
        includeFontPadding = false
        gravity = Gravity.TOP or Gravity.START
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        val fm = paint.fontMetricsInt
        val fontHeight = (fm.descent - fm.ascent).coerceAtLeast(1)
        val extra = (fixedLineHeight - fontHeight).coerceAtLeast(0)
        setLineSpacing(extra.toFloat(), 1.0f)
        // Position Line 0's baseline exactly baselineLiftPx above Ruled Line 0 so text rests on the line
        linedTextTopPadPx = (headerMarginPx + fixedLineHeight - baselineLiftPx - (-fm.ascent))
            .coerceAtLeast(headerMarginPx)
        applyPaperPadding()
        viewInitialized = true
    }

    fun getTotalPages(): Int {
        val statePages = richTextState?.pageCount() ?: 1
        val l = layout
        val lPages = if (l != null && l.lineCount > 0) {
            ((l.lineCount - 1) / PAGE_LINE_STRIDE) + 1
        } else 1
        return maxOf(statePages, lPages, 1)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val pages = getTotalPages()
        val totalH = pages * pageHeightPx + (pages - 1) * pageGapPx + bottomScrollPaddingPx
        val w = measuredWidth
        val hMode = MeasureSpec.getMode(heightMeasureSpec)
        val hSize = MeasureSpec.getSize(heightMeasureSpec)
        val h = when (hMode) {
            MeasureSpec.EXACTLY -> hSize
            MeasureSpec.AT_MOST -> minOf(maxOf(measuredHeight, totalH), hSize)
            else -> maxOf(measuredHeight, totalH)
        }
        setMeasuredDimension(w, h)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (!viewInitialized) return
        if (h > 0 && oldh > 0 && h < oldh && !drawingEnabled) {
            ensureCursorVisible()
            post { ensureCursorVisible() }
        } else if (scrollY > getMaxScrollY()) {
            scrollTo(scrollX, getMaxScrollY())
        }
    }

    override fun onTextChanged(text: CharSequence?, start: Int, lengthBefore: Int, lengthAfter: Int) {
        super.onTextChanged(text, start, lengthBefore, lengthAfter)
        if (viewInitialized && height > 0 && !drawingEnabled) {
            ensureCursorVisible()
            post { ensureCursorVisible() }
        }
    }

    override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
        super.onScrollChanged(l, t, oldl, oldt)
        onScrollListener?.invoke(l, t)
    }

    override fun onFocusChanged(gainFocus: Boolean, direction: Int, previouslyFocusedRect: android.graphics.Rect?) {
        val prevSelStart = selectionStart
        val prevSelEnd = selectionEnd
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect)
        if (gainFocus && selectionStart < 0 && prevSelStart >= 0 && prevSelEnd >= 0 && !text.isNullOrEmpty()) {
            val len = text!!.length
            setSelection(prevSelStart.coerceIn(0, len), prevSelEnd.coerceIn(0, len))
        }
    }

    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection? {
        val baseConnection = super.onCreateInputConnection(outAttrs) ?: return null
        return object : InputConnectionWrapper(baseConnection, true) {
            override fun commitText(text: CharSequence?, newCursorPosition: Int): Boolean {
                if (text == "\n") {
                    if (handleEnterKey()) return true
                }
                return super.commitText(text, newCursorPosition)
            }

            override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
                if (beforeLength == 1 && afterLength == 0) {
                    if (handleBackspaceKey()) return true
                }
                return super.deleteSurroundingText(beforeLength, afterLength)
            }

            override fun sendKeyEvent(event: KeyEvent?): Boolean {
                if (event?.action == KeyEvent.ACTION_DOWN) {
                    if (event.keyCode == KeyEvent.KEYCODE_ENTER && handleEnterKey()) return true
                    if (event.keyCode == KeyEvent.KEYCODE_DEL && handleBackspaceKey()) return true
                }
                return super.sendKeyEvent(event)
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            if (event.keyCode == KeyEvent.KEYCODE_ENTER) {
                if (handleEnterKey()) return true
            } else if (event.keyCode == KeyEvent.KEYCODE_DEL) {
                if (handleBackspaceKey()) return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun handleEnterKey(): Boolean {
        val st = richTextState ?: return false
        val currentText = text ?: return false
        val cursor = selectionEnd.coerceIn(0, currentText.length)
        val pageIndex = st.currentPageIndex()
        val pageRanges = st.pageRanges()
        val currentRange = pageRanges.getOrNull(pageIndex) ?: (0..currentText.length)

        val l = layout
        val lineOnPage = if (l != null && cursor in 0..currentText.length) {
            val startLine = l.getLineForOffset(currentRange.first.coerceIn(0, currentText.length))
            val cursorLine = l.getLineForOffset(cursor)
            cursorLine - startLine
        } else {
            val pageSub = currentText.subSequence(currentRange.first.coerceIn(0, currentText.length), cursor).toString()
            pageSub.count { it == '\n' }
        }

        val onPageBoundary = lineOnPage >= LINES_PER_PAGE - 1 // 14 means 15th line (0-indexed)
        val pagesBefore = st.pageCount()
        if (st.handleListEnter(onPageBoundary = onPageBoundary)) {
            requestLayout()
            invalidate()
            if (st.pageCount() > pagesBefore) {
                onPageBreakAutoInserted?.invoke()
                post {
                    val nextPageIndex = pageIndex + 1
                    val nextY = nextPageIndex * (pageHeightPx + pageGapPx)
                    scrollTo(0, nextY)
                    ensureCursorVisible()
                }
            } else {
                ensureCursorVisible()
                post { ensureCursorVisible() }
            }
            return true
        }

        if (onPageBoundary) {
            st.insertPageBreak()
            onPageBreakAutoInserted?.invoke()
            requestLayout()
            invalidate()
            post {
                val nextPageIndex = pageIndex + 1
                val nextY = nextPageIndex * (pageHeightPx + pageGapPx)
                scrollTo(0, nextY)
                ensureCursorVisible()
            }
            return true
        }
        return false
    }

    private fun handleBackspaceKey(): Boolean {
        val st = richTextState ?: return false
        val cursor = selectionEnd
        val marker = PAGE_BREAK_MARKER
        val content = text?.toString() ?: ""
        if (cursor >= marker.length && content.regionMatches(cursor - marker.length, marker, 0, marker.length)) {
            st.removeCurrentPageBreak()
            requestLayout()
            invalidate()
            return true
        }
        if (st.handleListBackspace()) {
            requestLayout()
            invalidate()
            return true
        }
        return false
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val actionMasked = event.actionMasked
        if (isScrollbarDragging) {
            when (actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    scrollFromScrollbarY(event.y)
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isScrollbarDragging = false
                    invalidate()
                    return true
                }
            }
            return true
        }
        if (
            actionMasked == MotionEvent.ACTION_DOWN &&
            event.pointerCount == 1 &&
            getMaxScrollY() > 0 &&
            event.x >= width - scrollbarTouchWidthPx &&
            event.y >= scrollbarTopMarginPx &&
            event.y <= (height - scrollbarBottomClearancePx).coerceAtLeast(scrollbarTopMarginPx)
        ) {
            isScrollbarDragging = true
            isDragging = false
            isPressed = false
            cancelLongPress()
            parent?.requestDisallowInterceptTouchEvent(true)
            scrollFromScrollbarY(event.y)
            return true
        }

        if (drawingEnabled) {
            parent?.requestDisallowInterceptTouchEvent(true)
            val action = event.actionMasked

            // 2-finger vertical scrolling while in drawing mode
            if (event.pointerCount >= 2) {
                val avgY = (event.getY(0) + event.getY(1)) / 2f
                when (action) {
                    MotionEvent.ACTION_POINTER_DOWN -> {
                        activeStroke.clear()
                        isTwoFingerScrolling = true
                        lastTwoFingerY = avgY
                        invalidate()
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (!isTwoFingerScrolling) {
                            activeStroke.clear()
                            isTwoFingerScrolling = true
                            lastTwoFingerY = avgY
                        } else {
                            val dy = lastTwoFingerY - avgY
                            lastTwoFingerY = avgY
                            val maxScroll = getMaxScrollY()
                            if (maxScroll > 0) {
                                val newScrollY = (scrollY + dy.toInt()).coerceIn(0, maxScroll)
                                scrollTo(scrollX, newScrollY)
                            }
                        }
                    }
                    MotionEvent.ACTION_POINTER_UP -> {
                        // Keep scrolling state until all fingers lift to prevent stray marks
                        isTwoFingerScrolling = true
                    }
                }
                return true
            }

            if (isTwoFingerScrolling) {
                if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    isTwoFingerScrolling = false
                }
                return true
            }

            val totalPages = getTotalPages()
            val contentWidth = (width - paddingLeft - paddingRight).toFloat().coerceAtLeast(1f)
            val padL = paddingLeft.toFloat()

            val canvasX = event.x + scrollX
            val canvasY = event.y + scrollY

            val singlePageTotal = (pageHeightPx + pageGapPx).toFloat().coerceAtLeast(1f)
            val touchedPage = (canvasY / singlePageTotal).toInt().coerceIn(0, totalPages - 1)
            val pageTop = touchedPage * singlePageTotal
            val nx = ((canvasX - padL) / contentWidth).coerceIn(0f, 1f)
            val ny = ((canvasY - pageTop - topPadPx) / pageContentHeight.toFloat()).coerceIn(0f, 1f)

            when (action) {
                MotionEvent.ACTION_DOWN -> {
                    if (drawingTool == CanvasDrawingTool.ERASER) {
                        val eraserRadius = (drawingStrokeWidthDp * 2.5f * density / contentWidth).coerceAtLeast(0.015f)
                        onEraseStroke?.invoke(touchedPage, nx, ny, eraserRadius)
                    } else {
                        activeStrokePageIndex = touchedPage
                        activeStroke.clear()
                        activeStroke.add(nx to ny)
                    }
                    invalidate()
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (drawingTool == CanvasDrawingTool.ERASER) {
                        val eraserRadius = (drawingStrokeWidthDp * 2.5f * density / contentWidth).coerceAtLeast(0.015f)
                        onEraseStroke?.invoke(touchedPage, nx, ny, eraserRadius)
                    } else {
                        // Lock stroke coordinates to activeStrokePageIndex (clamped 0f..1f)
                        val lockedPage = activeStrokePageIndex.coerceIn(0, totalPages - 1)
                        val lockedPageTop = lockedPage * singlePageTotal
                        val lockedNy = ((canvasY - lockedPageTop - topPadPx) / pageContentHeight.toFloat()).coerceIn(0f, 1f)
                        activeStroke.add(nx to lockedNy)
                        invalidate()
                    }
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    if (drawingTool != CanvasDrawingTool.ERASER && activeStroke.size > 1) {
                        onStrokeDrawn?.invoke(
                            activeStrokePageIndex,
                            activeStroke.toList(),
                            drawingColorArgb,
                            drawingStrokeWidthDp * density,
                            drawingAlpha,
                            drawingTool.name
                        )
                    }
                    activeStroke.clear()
                    invalidate()
                    return true
                }
                MotionEvent.ACTION_CANCEL -> {
                    activeStroke.clear()
                    invalidate()
                    return true
                }
            }
            return true
        }

        val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat().coerceAtLeast(24f)

        if (!isFocusable) {
            val maxScroll = getMaxScrollY()
            if (maxScroll <= 0) {
                // Full-height read-only preview inside a parent scroll container (e.g. PreviewScreen verticalScroll):
                // never block parent scrolling; only intercept a tap directly on a Bible reference or URLSpan.
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        val hitBible = if (linksClickable && onBibleReferenceClick != null) {
                            findBibleReferenceAt(event.x, event.y)
                        } else null
                        val hitUrl = if (linksClickable && hitBible == null) {
                            findUrlSpanAt(event.x, event.y)
                        } else null
                        if (hitBible != null || hitUrl != null) {
                            pendingLinkTap = true
                            pendingBibleRef = hitBible
                            downX = event.x
                            downY = event.y
                            downTime = System.currentTimeMillis()
                            return true
                        }
                        pendingLinkTap = false
                        pendingBibleRef = null
                        return false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (!pendingLinkTap) return false
                        val dx = Math.abs(event.x - downX)
                        val dy = Math.abs(event.y - downY)
                        if (dx <= touchSlop && dy <= touchSlop) {
                            return true
                        }
                        pendingLinkTap = false
                        pendingBibleRef = null
                        return false
                    }
                    MotionEvent.ACTION_UP -> {
                        val dx = Math.abs(event.x - downX)
                        val dy = Math.abs(event.y - downY)
                        val dt = System.currentTimeMillis() - downTime
                        val wasLinkTap = pendingLinkTap
                        val savedBible = pendingBibleRef
                        pendingLinkTap = false
                        pendingBibleRef = null
                        if (wasLinkTap && linksClickable && dx <= touchSlop && dy <= touchSlop && dt < 550) {
                            if (onBibleReferenceClick != null) {
                                val hitBible = findBibleReferenceAt(event.x, event.y) ?: savedBible
                                if (hitBible != null) {
                                    onBibleReferenceClick?.invoke(hitBible)
                                    return true
                                }
                            }
                            findUrlSpanAt(event.x, event.y)?.let { span ->
                                span.onClick(this)
                                return true
                            }
                        }
                        return false
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        pendingLinkTap = false
                        pendingBibleRef = null
                        return false
                    }
                    else -> return false
                }
            }
            // Bounded read-only viewport: allow vertical drag scrolling + URLSpan/BibleReference taps without opening keyboard
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    downY = event.y
                    lastTouchY = event.y
                    isDragging = false
                    downTime = System.currentTimeMillis()
                    pendingBibleRef = if (linksClickable && onBibleReferenceClick != null) {
                        findBibleReferenceAt(event.x, event.y)
                    } else null
                    parent?.requestDisallowInterceptTouchEvent(true)
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dy = lastTouchY - event.y
                    lastTouchY = event.y
                    if (Math.abs(event.y - downY) > touchSlop || isDragging) {
                        isDragging = true
                        pendingBibleRef = null
                        val newScrollY = (scrollY + dy.toInt()).coerceIn(0, maxScroll)
                        scrollTo(scrollX, newScrollY)
                        return true
                    }
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    val dx = Math.abs(event.x - downX)
                    val dy = Math.abs(event.y - downY)
                    val dt = System.currentTimeMillis() - downTime
                    val savedBible = pendingBibleRef
                    pendingBibleRef = null
                    if (!isDragging && linksClickable && dx <= touchSlop && dy <= touchSlop && dt < 550) {
                        val bibleRef = if (onBibleReferenceClick != null) {
                            findBibleReferenceAt(event.x, event.y) ?: savedBible
                        } else null
                        if (bibleRef != null) {
                            onBibleReferenceClick?.invoke(bibleRef)
                        } else {
                            findUrlSpanAt(event.x, event.y)?.onClick(this)
                        }
                    }
                    isDragging = false
                    return true
                }
                MotionEvent.ACTION_CANCEL -> {
                    isDragging = false
                    pendingBibleRef = null
                    return true
                }
            }
            return false
        }

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                lastTouchY = event.y
                isDragging = false
                downTime = System.currentTimeMillis()
                pendingBibleRef = if (linksClickable && onBibleReferenceClick != null) {
                    findBibleReferenceAt(event.x, event.y)
                } else null
                if (getMaxScrollY() > 0) {
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
                if (pendingBibleRef != null) {
                    // Intercept before super.onTouchEvent so AppCompatEditText never grabs focus or opens the IME
                    return true
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val dy = lastTouchY - event.y
                lastTouchY = event.y
                val maxScroll = getMaxScrollY()
                if (maxScroll > 0 && (Math.abs(event.y - downY) > touchSlop || isDragging)) {
                    if (!isDragging) {
                        val wasBibleIntercepted = pendingBibleRef != null
                        isDragging = true
                        pendingBibleRef = null
                        if (!wasBibleIntercepted) {
                            isPressed = false
                            cancelLongPress()
                            val cancelEvent = MotionEvent.obtain(event).apply {
                                action = MotionEvent.ACTION_CANCEL
                            }
                            super.onTouchEvent(cancelEvent)
                            cancelEvent.recycle()
                        }
                    }
                    val newScrollY = (scrollY + dy.toInt()).coerceIn(0, maxScroll)
                    scrollTo(scrollX, newScrollY)
                    return true
                }
                if (pendingBibleRef != null) {
                    return true
                }
            }
            MotionEvent.ACTION_UP -> {
                val savedBible = pendingBibleRef
                pendingBibleRef = null
                if (isDragging) {
                    isDragging = false
                    return true
                }
                val dx = Math.abs(event.x - downX)
                val dy = Math.abs(event.y - downY)
                val dt = System.currentTimeMillis() - downTime
                val isTap = dx <= touchSlop && dy <= touchSlop && dt < 550

                if (isTap) {
                    // Cleanly terminate super's pending touch state when super saw ACTION_DOWN
                    if (savedBible == null) {
                        isPressed = false
                        cancelLongPress()
                        val cancelEvent = MotionEvent.obtain(event).apply {
                            action = MotionEvent.ACTION_CANCEL
                        }
                        super.onTouchEvent(cancelEvent)
                        cancelEvent.recycle()
                    }

                    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager

                    // Check Bible reference link FIRST (before requesting focus / popping up soft keyboard)
                    if (linksClickable && onBibleReferenceClick != null) {
                        val hitBible = findBibleReferenceAt(event.x, event.y) ?: savedBible
                        if (hitBible != null) {
                            clearFocus()
                            val token = windowToken ?: rootView?.windowToken
                            if (token != null) {
                                imm?.hideSoftInputFromWindow(token, 0)
                            }
                            onBibleReferenceClick?.invoke(hitBible)
                            return true
                        }
                    }

                    if (!hasFocus()) {
                        onFocusGained?.invoke()
                        requestFocus()
                    }
                    imm?.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)

                    val x = (event.x + scrollX - totalPaddingLeft).coerceAtLeast(0f)
                    val y = (event.y + scrollY - totalPaddingTop).coerceAtLeast(0f)
                    val l = layout

                    // Check if tapped near checklist checkbox (first 3 chars of line) or directly on a URLSpan
                    if (l != null && !text.isNullOrEmpty() && y <= l.height) {
                        val line = l.getLineForVertical(y.toInt()).coerceIn(0, (l.lineCount - 1).coerceAtLeast(0))
                        val lineStart = l.getLineStart(line)
                        val offset = l.getOffsetForHorizontal(line, x).coerceIn(0, text!!.length)
                        if (offset <= lineStart + 3 && onChecklistToggleRequested?.invoke(offset) == true) {
                            return true
                        }
                        if (linksClickable) {
                            findUrlSpanAt(event.x, event.y)?.let { hitSpan ->
                                hitSpan.onClick(this)
                                return true
                            }
                        }
                    }

                    // Tapped on notebook lines
                    val currentText = text ?: SpannableStringBuilder()
                    val lHeight = fixedLineHeight.coerceAtLeast(1)
                    val totalPages = getTotalPages()
                    val totalAllowedLines = (totalPages - 1) * PAGE_LINE_STRIDE + LINES_PER_PAGE

                    val rawTargetLine = ((event.y + scrollY - headerMarginPx).coerceAtLeast(0f) / lHeight).toInt().coerceAtLeast(0)
                    val targetLine = rawTargetLine.coerceIn(0, totalAllowedLines - 1)

                    if (l != null && !text.isNullOrEmpty() && y <= l.height) {
                        val line = l.getLineForVertical(y.toInt()).coerceIn(0, (l.lineCount - 1).coerceAtLeast(0))
                        val offset = l.getOffsetForHorizontal(line, x).coerceIn(0, text!!.length)
                        setSelection(offset)
                        ensureCursorVisible()
                        post { ensureCursorVisible() }
                        return true
                    }

                    if (l == null || currentText.isEmpty()) {
                        if (targetLine > 0) {
                            val pad = StringBuilder()
                            repeat(targetLine) { pad.append("\n") }
                            currentText.append(pad.toString())
                            if (text !== currentText) {
                                setText(currentText)
                            }
                        }
                        val targetOffset = currentText.length
                        setSelection(targetOffset)
                        ensureCursorVisible()
                        post { ensureCursorVisible() }
                        return true
                    } else if (y > l.height) {
                        val currentLineCount = l.lineCount
                        val linesBelow = targetLine - currentLineCount + 1
                        if (linesBelow > 0) {
                            val pad = StringBuilder()
                            repeat(linesBelow) { pad.append("\n") }
                            currentText.append(pad.toString())
                            if (text !== currentText) {
                                setText(currentText)
                            }
                        }
                        val targetOffset = currentText.length
                        setSelection(targetOffset)
                        ensureCursorVisible()
                        post { ensureCursorVisible() }
                        return true
                    }
                    return true
                }
                if (savedBible != null) {
                    return true
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                val wasBibleIntercepted = pendingBibleRef != null
                pendingBibleRef = null
                if (isDragging) {
                    isDragging = false
                    return true
                }
                if (wasBibleIntercepted) {
                    return true
                }
            }
        }
        return super.onTouchEvent(event)
    }

    internal fun findBibleReferenceAt(eventX: Float, eventY: Float): BibleReference? {
        val l = layout ?: return null
        val spanned = text ?: return null
        if (spanned.isEmpty()) return null

        val rawX = eventX + scrollX - totalPaddingLeft
        val rawY = eventY + scrollY - totalPaddingTop
        val verticalSlopPx = 8f * resources.displayMetrics.density
        val horizontalSlopPx = 10f * resources.displayMetrics.density
        if (rawY < -verticalSlopPx || rawY > l.height + verticalSlopPx) return null

        val line = l.getLineForVertical(rawY.toInt().coerceIn(0, (l.height - 1).coerceAtLeast(0)))
            .coerceIn(0, (l.lineCount - 1).coerceAtLeast(0))
        val lineStart = l.getLineStart(line)
        val lineVisibleEnd = l.getLineVisibleEnd(line)
        if (lineVisibleEnd <= lineStart) return null

        fun matchCandidate(refStart: Int, refEnd: Int, ref: BibleReference): BibleReference? {
            if (refEnd <= lineStart || refStart >= lineVisibleEnd) return null
            val segStart = refStart.coerceIn(lineStart, lineVisibleEnd)
            val segEnd = refEnd.coerceIn(lineStart, lineVisibleEnd)
            if (segStart >= segEnd) return null

            val leftX = l.getPrimaryHorizontal(segStart)
            val rightX = if (segEnd >= lineVisibleEnd) {
                l.getLineRight(line)
            } else {
                l.getPrimaryHorizontal(segEnd)
            }
            val minX = minOf(leftX, rightX) - horizontalSlopPx
            val maxX = maxOf(leftX, rightX) + horizontalSlopPx
            return if (rawX in minX..maxX) ref else null
        }

        // First check attached BibleReferenceSpans overlapping this line
        val attachedSpans = spanned.getSpans(lineStart, lineVisibleEnd, BibleReferenceSpan::class.java)
        for (span in attachedSpans) {
            val s = spanned.getSpanStart(span)
            val e = spanned.getSpanEnd(span)
            if (s in 0 until e && e <= spanned.length) {
                matchCandidate(s, e, span.reference)?.let { return it }
            }
        }

        // Single-line parser fallback so freshly typed / IME composing references are clickable immediately
        val lineSlice = spanned.subSequence(lineStart, lineVisibleEnd)
        for (ref in BibleReferenceParser.findAll(lineSlice)) {
            val absStart = lineStart + ref.startIndex
            val absEnd = lineStart + ref.endIndex
            val adjusted = ref.copy(startIndex = absStart, endIndex = absEnd)
            matchCandidate(absStart, absEnd, adjusted)?.let { return it }
        }
        return null
    }

    private fun findUrlSpanAt(eventX: Float, eventY: Float): URLSpan? {
        val l = layout ?: return null
        val spanned = text ?: return null
        if (spanned.isEmpty()) return null
        val x = (eventX + scrollX - totalPaddingLeft).coerceAtLeast(0f)
        val y = (eventY + scrollY - totalPaddingTop).coerceAtLeast(0f)
        if (y > l.height) return null
        val line = l.getLineForVertical(y.toInt()).coerceIn(0, (l.lineCount - 1).coerceAtLeast(0))
        if (x > l.getLineRight(line)) return null
        val offset = l.getOffsetForHorizontal(line, x).coerceIn(0, spanned.length)
        val urlSpans = spanned.getSpans(offset, offset, URLSpan::class.java)
        return urlSpans.firstOrNull { span ->
            val spanStart = spanned.getSpanStart(span)
            val spanEnd = spanned.getSpanEnd(span)
            offset in spanStart until spanEnd
        }
    }

    override fun onDraw(canvas: android.graphics.Canvas) {
        val totalPages = getTotalPages()
        val contentWidth = (width - paddingLeft - paddingRight).toFloat().coerceAtLeast(1f)
        val padL = paddingLeft.toFloat()

        val isLined = paperStyle == NotePaperStyle.LINED
        // Theme-aware backdrop & physical notebook paper colors
        val isDark = ((currentTextColor and 0x00FFFFFF) > 0x888888)
        val backdropColor = if (isDark) 0xFF222226.toInt() else 0xFFE8E4DE.toInt()
        if (isDark) {
            pageCardPaint.color = 0xFF161618.toInt()
            pageCardBorderPaint.color = 0x33FFFFFF
            ruledLinePaint.color = 0x26A8C7FA
            headerRulePaint.color = 0x38A8C7FA
            marginLinePaint.color = 0x3CE57373
            punchHolePaint.color = backdropColor
            punchRimPaint.color = 0x33FFFFFF
            pageCounterPaint.color = 0x66FFFFFF
        } else {
            pageCardPaint.color = if (isLined) 0xFFFFFDF7.toInt() else 0xFFFFFFFF.toInt()
            pageCardBorderPaint.color = 0x24000000
            ruledLinePaint.color = 0x335C85B8
            headerRulePaint.color = 0x455C85B8
            marginLinePaint.color = 0x4AD9534F
            punchHolePaint.color = backdropColor
            punchRimPaint.color = 0x26000000
            pageCounterPaint.color = 0x55000000
        }

        // 1. Fill backdrop behind page cards
        canvas.drawColor(backdropColor)

        val cardLeft = cardInsetPx
        val cardRight = (width - cardInsetPx).coerceAtLeast(cardLeft + 1f)
        val marginLineX = cardLeft + marginLineOffsetFromCardPx
        val punchX = cardLeft + punchHoleOffsetFromCardPx
        val textLayout = layout
        val currentStr = text?.toString().orEmpty()

        // 2. Render each page card: fill -> clip -> ruled lines & margin -> paper-layer strokes -> counter -> restore -> border
        for (p in 0 until totalPages) {
            val pageTop = p * (pageHeightPx + pageGapPx).toFloat()
            val pageBottom = pageTop + pageHeightPx.toFloat()

            cardRect.set(cardLeft, pageTop, cardRight, pageBottom)
            cardPath.reset()
            cardPath.addRoundRect(cardRect, cardCornerRadiusPx, cardCornerRadiusPx, android.graphics.Path.Direction.CW)

            canvas.drawPath(cardPath, pageCardPaint)

            canvas.save()
            canvas.clipPath(cardPath)

            if (isLined) {
                val ruledTop = pageTop + headerMarginPx
                val ruledBottom = pageBottom - bottomPadPx + baselineLiftPx

                // Top header rule separating notebook header band from ruled body
                canvas.drawLine(cardLeft, ruledTop, cardRight, ruledTop, headerRulePaint)

                // Collect baseline-snapped horizontal lines for any real text lines on this page
                // so normal text AND larger headings sit flush on their ruled line without slicing.
                val drawnLineYs = mutableListOf<Float>()
                if (textLayout != null && textLayout.lineCount > 0) {
                    val minRuleY = ruledTop + (12f * density)
                    val maxRuleY = ruledBottom + (2f * density)
                    for (i in 0 until textLayout.lineCount) {
                        val lineStart = textLayout.getLineStart(i).coerceIn(0, currentStr.length)
                        val lineEnd = textLayout.getLineEnd(i).coerceIn(lineStart, currentStr.length)
                        if (currentStr.substring(lineStart, lineEnd).trim() == PAGE_BREAK_TOKEN) continue
                        val ruleY = totalPaddingTop + textLayout.getLineBaseline(i).toFloat() + baselineLiftPx
                        if (ruleY in minRuleY..maxRuleY) {
                            if (drawnLineYs.isEmpty() || ruleY - drawnLineYs.last() >= (14f * density)) {
                                drawnLineYs.add(ruleY)
                            }
                        }
                    }
                }

                // Fill any remaining blank lines on this page at exact fixedLineHeight intervals
                var nextY = if (drawnLineYs.isNotEmpty()) {
                    drawnLineYs.last() + fixedLineHeight.toFloat()
                } else {
                    ruledTop + fixedLineHeight.toFloat()
                }
                val pageMaxGridY = ruledTop + LINES_PER_PAGE * fixedLineHeight.toFloat() + 1f
                while (nextY <= pageMaxGridY && drawnLineYs.size < LINES_PER_PAGE) {
                    drawnLineYs.add(nextY)
                    nextY += fixedLineHeight.toFloat()
                }

                for (lineY in drawnLineYs) {
                    canvas.drawLine(cardLeft, lineY, cardRight, lineY, ruledLinePaint)
                }

                // Classic vertical notebook left margin line
                canvas.drawLine(marginLineX, pageTop, marginLineX, pageBottom, marginLinePaint)

                // Subtle physical notebook binder punch holes in the left margin strip
                val holeFractions = floatArrayOf(0.16f, 0.50f, 0.84f)
                for (frac in holeFractions) {
                    val cy = pageTop + pageHeightPx * frac
                    canvas.drawCircle(punchX, cy, punchHoleRadiusPx, punchHolePaint)
                    canvas.drawCircle(punchX, cy, punchHoleRadiusPx, punchRimPaint)
                }
            }

            // Paper-layer drawing strokes behind text (highlighter -> pen -> active stroke)
            drawDrawingStrokesForPage(canvas, p, totalPages, pageTop, padL, contentWidth, isHighlighter = true)
            drawDrawingStrokesForPage(canvas, p, totalPages, pageTop, padL, contentWidth, isHighlighter = false)
            if (activeStroke.size >= 2 && activeStrokePageIndex.coerceIn(0, totalPages - 1) == p) {
                drawActiveStrokeForPage(canvas, pageTop, padL, contentWidth)
            }

            // Subtle bottom-right page counter inside the card
            canvas.drawText(
                "${p + 1}/$totalPages",
                cardRight - (10f * density),
                pageBottom - (6f * density),
                pageCounterPaint
            )

            canvas.restore()

            // 1dp rounded border on top of clipped card
            canvas.drawPath(cardPath, pageCardBorderPaint)
        }

        // 3. Draw text, spans, cursor LAST so text always renders crisp on top of drawings
        super.onDraw(canvas)

        // 4. Draw always-visible, theme-aware vertical scrollbar along the right edge
        drawVerticalScrollbar(canvas, isDark)
    }

    private fun drawVerticalScrollbar(canvas: android.graphics.Canvas, isDark: Boolean) {
        val maxScroll = getMaxScrollY()
        if (maxScroll <= 0 || height <= 0 || width <= 0) return

        val trackTop = scrollY + scrollbarTopMarginPx
        val trackBottom = scrollY + (height - scrollbarBottomClearancePx)
        val trackHeight = trackBottom - trackTop
        if (trackHeight <= 4f * density) return

        val barWidth = if (isScrollbarDragging) scrollbarDraggingWidthPx else scrollbarWidthPx
        val barRight = scrollX + width - scrollbarRightMarginPx
        val barLeft = barRight - barWidth
        val cornerRadius = barWidth / 2f

        val totalContentHeight = (height + maxScroll).toFloat().coerceAtLeast(1f)
        val minThumbHeight = (40f * density).coerceAtMost(trackHeight)
        val thumbHeight = (trackHeight * (height.toFloat() / totalContentHeight)).coerceIn(minThumbHeight, trackHeight)
        val scrollFraction = (scrollY.toFloat() / maxScroll.toFloat()).coerceIn(0f, 1f)
        val thumbTravel = (trackHeight - thumbHeight).coerceAtLeast(0f)
        val thumbTop = trackTop + scrollFraction * thumbTravel
        val thumbBottom = thumbTop + thumbHeight

        if (isDark) {
            scrollbarTrackPaint.color = 0x28FFFFFF
            scrollbarThumbPaint.color = if (isScrollbarDragging) 0xCCFFFFFF.toInt() else 0x88FFFFFF.toInt()
        } else {
            scrollbarTrackPaint.color = 0x1F000000
            scrollbarThumbPaint.color = if (isScrollbarDragging) 0xB3000000.toInt() else 0x73000000.toInt()
        }

        scrollbarTrackRect.set(barLeft, trackTop, barRight, trackBottom)
        canvas.drawRoundRect(scrollbarTrackRect, cornerRadius, cornerRadius, scrollbarTrackPaint)

        scrollbarThumbRect.set(barLeft, thumbTop, barRight, thumbBottom)
        canvas.drawRoundRect(scrollbarThumbRect, cornerRadius, cornerRadius, scrollbarThumbPaint)
    }

    private fun drawDrawingStrokesForPage(
        canvas: android.graphics.Canvas,
        pageIndex: Int,
        totalPages: Int,
        pageTop: Float,
        padL: Float,
        contentWidth: Float,
        isHighlighter: Boolean
    ) {
        if (drawingBlocks.isEmpty()) return

        for (block in drawingBlocks) {
            val tool = block.drawingTool ?: "PEN"
            val isToolHighlighter = tool.equals("HIGHLIGHTER", ignoreCase = true)
            if (isToolHighlighter != isHighlighter) continue

            val p = (block.canvasPageIndex ?: 0).coerceIn(0, totalPages - 1)
            if (p != pageIndex) continue

            val points = decodeDrawingPath(block.drawingPath)
            if (points.size < 2) continue

            val strokeColorInt = block.drawingColor?.toInt() ?: 0xFF000000.toInt()
            val baseAlpha = (block.drawingAlpha ?: 1f).coerceIn(0.05f, 1f)
            val alpha = if (isToolHighlighter) (baseAlpha * 0.45f).coerceIn(0.1f, 0.6f) else baseAlpha
            val colorWithAlpha = (strokeColorInt and 0x00FFFFFF) or ((alpha * 255).toInt() shl 24)

            strokePaint.color = colorWithAlpha
            strokePaint.strokeWidth = (block.drawingStrokeWidth ?: (4f * density)).coerceAtLeast(1f)

            drawSmoothStroke(canvas, points, pageTop, padL, contentWidth)
        }
    }

    private fun drawActiveStrokeForPage(
        canvas: android.graphics.Canvas,
        pageTop: Float,
        padL: Float,
        contentWidth: Float
    ) {
        if (activeStroke.size < 2) return

        val isHighlighter = drawingTool == CanvasDrawingTool.HIGHLIGHTER
        val baseAlpha = drawingAlpha.coerceIn(0.05f, 1f)
        val alpha = if (isHighlighter) (baseAlpha * 0.45f).coerceIn(0.1f, 0.6f) else baseAlpha
        val colorInt = drawingColorArgb.toInt()
        val colorWithAlpha = (colorInt and 0x00FFFFFF) or ((alpha * 255).toInt() shl 24)

        strokePaint.color = colorWithAlpha
        strokePaint.strokeWidth = (drawingStrokeWidthDp * density).coerceAtLeast(1f)

        drawSmoothStroke(canvas, activeStroke, pageTop, padL, contentWidth)
    }

    private fun drawSmoothStroke(
        canvas: android.graphics.Canvas,
        points: List<Pair<Float, Float>>,
        pageTop: Float,
        padL: Float,
        contentWidth: Float
    ) {
        if (points.size < 2) return
        strokePath.reset()
        val firstX = padL + (points[0].first * contentWidth)
        val firstY = pageTop + topPadPx + (points[0].second * pageContentHeight)
        strokePath.moveTo(firstX, firstY)

        if (points.size == 2) {
            val secondX = padL + (points[1].first * contentWidth)
            val secondY = pageTop + topPadPx + (points[1].second * pageContentHeight)
            strokePath.lineTo(secondX, secondY)
        } else {
            for (i in 1 until points.size - 1) {
                val curX = padL + (points[i].first * contentWidth)
                val curY = pageTop + topPadPx + (points[i].second * pageContentHeight)
                val nextX = padL + (points[i + 1].first * contentWidth)
                val nextY = pageTop + topPadPx + (points[i + 1].second * pageContentHeight)
                val midX = (curX + nextX) / 2f
                val midY = (curY + nextY) / 2f
                strokePath.quadTo(curX, curY, midX, midY)
            }
            val lastX = padL + (points.last().first * contentWidth)
            val lastY = pageTop + topPadPx + (points.last().second * pageContentHeight)
            strokePath.lineTo(lastX, lastY)
        }

        canvas.drawPath(strokePath, strokePaint)
    }

    override fun onSelectionChanged(selStart: Int, selEnd: Int) {
        super.onSelectionChanged(selStart, selEnd)
        onSelectionChangedListener?.invoke(selStart, selEnd)
        if (viewInitialized && height > 0 && !drawingEnabled) {
            ensureCursorVisible()
        }
    }
}
