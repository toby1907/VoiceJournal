package com.example.voicejournal.bible.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.voicejournal.bible.data.BibleHighlightColor
import com.example.voicejournal.bible.domain.BibleReference
import com.example.voicejournal.ui.main.AddVoiceNote.components.SetStatusBarContentColor

object BibleTheme {
    val Background = Color(0xFFFFF9F3)
    val BarGradientTop = Color(0xFFFCE8D2)
    val BarGradientBottom = Color(0xFFFFF9F3)
    val BottomBarBackground = Color(0xFFFDF0E2)

    val PrimaryUmber = Color(0xFF7A4A0B)
    val PrimaryUmberDark = Color(0xFF5D3706)
    val SoftPeach = Color(0xFFFDE1C3)
    val MutedCream = Color(0xFFFAF1E7)
    val WarmBorder = Color(0xFFE3D2BE)
    val DividerColor = Color(0xFFE7D8C7)

    val TextPrimary = Color(0xFF21160B)
    val TextSecondary = Color(0xFF6B5947)
    val TextMuted = Color(0xFFAF9F8E)
    val LogoOlive = Color(0xFF5B6B47)
    val WordsOfJesusRed = Color(0xFFB3261E)

    val TopBarBrush: Brush = Brush.verticalGradient(
        colors = listOf(BarGradientTop, BarGradientBottom)
    )

    data class HighlightPalette(
        val cardFill: Color,
        val quoteFill: Color,
        val border: Color,
        val accent: Color,
        val dot: Color
    )

    fun highlightPalette(color: BibleHighlightColor): HighlightPalette = when (color) {
        BibleHighlightColor.BLUE -> HighlightPalette(
            cardFill = Color(0xFFEFF6FE),
            quoteFill = Color(0xFFCDE1F9),
            border = Color(0xFFBAD5F4),
            accent = Color(0xFF2B62A1),
            dot = Color(0xFF3E8BE0)
        )
        BibleHighlightColor.RED -> HighlightPalette(
            cardFill = Color(0xFFFDF2F2),
            quoteFill = Color(0xFFF8D4D4),
            border = Color(0xFFF2C2C2),
            accent = Color(0xFFA63A3A),
            dot = Color(0xFFD95B5B)
        )
        BibleHighlightColor.AMBER -> HighlightPalette(
            cardFill = Color(0xFFFEF7EE),
            quoteFill = Color(0xFFFDE0B8),
            border = Color(0xFFF1CE9F),
            accent = Color(0xFF8C530A),
            dot = Color(0xFFD68D36)
        )
        BibleHighlightColor.GREEN -> HighlightPalette(
            cardFill = Color(0xFFF3FAEE),
            quoteFill = Color(0xFFD8ECC5),
            border = Color(0xFFC0DFAA),
            accent = Color(0xFF3B6E1C),
            dot = Color(0xFF5A9E32)
        )
    }
}

object BibleRoutes {
    const val HOME = "bible/home"
    const val READER_PATTERN = "bible/reader/{bookId}/{chapter}?startVerse={startVerse}&endVerse={endVerse}"
    const val BOOKMARKS = "bible/bookmarks"
    const val SEARCH = "bible/search"
    const val LANGUAGES = "bible/languages"

    fun reader(
        bookId: Int,
        chapter: Int,
        startVerse: Int = -1,
        endVerse: Int = -1
    ): String {
        return "bible/reader/$bookId/$chapter?startVerse=$startVerse&endVerse=$endVerse"
    }

    fun fromReference(reference: BibleReference): String {
        return reader(
            bookId = reference.bookId,
            chapter = reference.chapter,
            startVerse = reference.startVerse,
            endVerse = reference.endVerse
        )
    }
}

@Composable
fun BibleTopBarContainer(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    SetStatusBarContentColor(
        darkIcons = true,
        navigationBarColor = BibleTheme.BottomBarBackground,
        darkNavigationBarIcons = true
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(BibleTheme.TopBarBrush)
            .statusBarsPadding(),
        content = content
    )
}

/**
 * Custom vector emblem matching the Figma open-book & cross graphic on HomeScreen & NavigationDrawer.
 */
@Composable
fun BibleCrossLogo(
    size: Dp = 92.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = (w * 0.032f).coerceAtLeast(2.2f)
        val olive = BibleTheme.LogoOlive

        // Subtle soft shadow behind cross
        drawLine(
            color = olive.copy(alpha = 0.14f),
            start = Offset(w * 0.54f, h * 0.42f),
            end = Offset(w * 0.68f, h * 0.30f),
            strokeWidth = strokeW * 3.8f,
            cap = StrokeCap.Round
        )

        // Vertical beam of cross
        drawLine(
            color = olive,
            start = Offset(w * 0.50f, h * 0.10f),
            end = Offset(w * 0.50f, h * 0.78f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )

        // Horizontal beam of cross
        drawLine(
            color = olive,
            start = Offset(w * 0.30f, h * 0.28f),
            end = Offset(w * 0.70f, h * 0.28f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )

        // Open book pages (left fan)
        val leftBook = Path().apply {
            moveTo(w * 0.46f, h * 0.80f)
            lineTo(w * 0.18f, h * 0.67f)
            lineTo(w * 0.14f, h * 0.83f)
            close()
        }
        drawPath(
            path = leftBook,
            color = olive,
            style = Stroke(width = strokeW * 0.85f, join = StrokeJoin.Round)
        )
        drawLine(
            color = olive,
            start = Offset(w * 0.44f, h * 0.78f),
            end = Offset(w * 0.16f, h * 0.75f),
            strokeWidth = strokeW * 0.75f,
            cap = StrokeCap.Round
        )

        // Open book pages (right fan)
        val rightBook = Path().apply {
            moveTo(w * 0.54f, h * 0.80f)
            lineTo(w * 0.82f, h * 0.67f)
            lineTo(w * 0.86f, h * 0.83f)
            close()
        }
        drawPath(
            path = rightBook,
            color = olive,
            style = Stroke(width = strokeW * 0.85f, join = StrokeJoin.Round)
        )
        drawLine(
            color = olive,
            start = Offset(w * 0.56f, h * 0.78f),
            end = Offset(w * 0.84f, h * 0.75f),
            strokeWidth = strokeW * 0.75f,
            cap = StrokeCap.Round
        )

        // Book base line
        drawLine(
            color = olive,
            start = Offset(w * 0.12f, h * 0.89f),
            end = Offset(w * 0.88f, h * 0.89f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}
