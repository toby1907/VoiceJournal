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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
 * Editorial open-Bible & cross medallion emblem for Bible Home & Navigation Drawer.
 * Scales cleanly from compact drawer badges (34dp) to the main hero crest (112dp+).
 */
@Composable
fun BibleCrossLogo(
    size: Dp = 92.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.50f
        val showFineDetail = w >= 110f

        val goldHighlight = Color(0xFFD69F4C)
        val warmGold = Color(0xFFB57A25)
        val umber = BibleTheme.PrimaryUmber
        val umberDark = BibleTheme.PrimaryUmberDark
        val ivoryPage = Color(0xFFFFFCF7)
        val pageShade = Color(0xFFF6E6D3)
        val ribbonRed = BibleTheme.WordsOfJesusRed

        // 1. Soft radial parchment-gold halo behind emblem
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    BibleTheme.SoftPeach.copy(alpha = 0.85f),
                    BibleTheme.SoftPeach.copy(alpha = 0.28f),
                    Color.Transparent
                ),
                center = Offset(cx, h * 0.46f),
                radius = w * 0.50f
            ),
            radius = w * 0.50f,
            center = Offset(cx, h * 0.46f)
        )

        // Delicate outer crest ring when shown at hero size
        if (showFineDetail) {
            drawCircle(
                color = BibleTheme.WarmBorder.copy(alpha = 0.72f),
                radius = w * 0.465f,
                center = Offset(cx, h * 0.49f),
                style = Stroke(width = (w * 0.011f).coerceAtLeast(1.2f))
            )
            drawCircle(
                color = goldHighlight.copy(alpha = 0.22f),
                radius = w * 0.43f,
                center = Offset(cx, h * 0.49f),
                style = Stroke(width = (w * 0.006f).coerceAtLeast(0.8f))
            )
        }

        // 2. Subtle warm light rays radiating behind the cross intersection
        val rayOrigin = Offset(cx, h * 0.31f)
        val rayStroke = (w * 0.014f).coerceAtLeast(1.2f)
        val rayAngles = listOf(-145.0, -115.0, -65.0, -35.0, 20.0, 160.0)
        for (deg in rayAngles) {
            val rad = Math.toRadians(deg)
            val innerR = w * 0.12f
            val outerR = w * 0.26f
            drawLine(
                color = goldHighlight.copy(alpha = 0.38f),
                start = Offset(
                    rayOrigin.x + (kotlin.math.cos(rad) * innerR).toFloat(),
                    rayOrigin.y + (kotlin.math.sin(rad) * innerR).toFloat()
                ),
                end = Offset(
                    rayOrigin.x + (kotlin.math.cos(rad) * outerR).toFloat(),
                    rayOrigin.y + (kotlin.math.sin(rad) * outerR).toFloat()
                ),
                strokeWidth = rayStroke,
                cap = StrokeCap.Round
            )
        }

        // 3. Sculpted classic cross rising cleanly from behind the open spine
        val crossBrush = Brush.verticalGradient(
            colors = listOf(warmGold, umber, umberDark),
            startY = h * 0.13f,
            endY = h * 0.64f
        )
        val vBarW = w * 0.088f
        val hBarH = h * 0.082f
        val cornerR = CornerRadius(w * 0.022f, w * 0.022f)

        // Vertical beam
        drawRoundRect(
            brush = crossBrush,
            topLeft = Offset(cx - vBarW / 2f, h * 0.13f),
            size = Size(vBarW, h * 0.50f),
            cornerRadius = cornerR
        )
        // Horizontal beam
        drawRoundRect(
            brush = crossBrush,
            topLeft = Offset(cx - w * 0.175f, h * 0.275f),
            size = Size(w * 0.35f, hBarH),
            cornerRadius = cornerR
        )

        // Inner gold highlight line inside cross for tactile depth
        if (showFineDetail) {
            val innerStroke = (w * 0.011f).coerceAtLeast(1.1f)
            drawLine(
                color = goldHighlight.copy(alpha = 0.55f),
                start = Offset(cx, h * 0.16f),
                end = Offset(cx, h * 0.56f),
                strokeWidth = innerStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = goldHighlight.copy(alpha = 0.55f),
                start = Offset(cx - w * 0.145f, h * 0.316f),
                end = Offset(cx + w * 0.145f, h * 0.316f),
                strokeWidth = innerStroke,
                cap = StrokeCap.Round
            )
        }

        // 4. Hardcover book binding cradle beneath open pages
        val bindingStroke = (w * 0.026f).coerceAtLeast(2.0f)
        val bindingPath = Path().apply {
            moveTo(w * 0.13f, h * 0.77f)
            quadraticBezierTo(w * 0.31f, h * 0.74f, cx, h * 0.815f)
            quadraticBezierTo(w * 0.69f, h * 0.74f, w * 0.87f, h * 0.77f)
            lineTo(w * 0.855f, h * 0.815f)
            quadraticBezierTo(w * 0.69f, h * 0.785f, cx, h * 0.855f)
            quadraticBezierTo(w * 0.31f, h * 0.785f, w * 0.145f, h * 0.815f)
            close()
        }
        drawPath(path = bindingPath, color = umberDark)

        // 5. Layered underside page thickness (soft warm cream shadow)
        val pageThicknessPath = Path().apply {
            moveTo(cx, h * 0.805f)
            cubicTo(w * 0.40f, h * 0.72f, w * 0.25f, h * 0.72f, w * 0.155f, h * 0.755f)
            lineTo(w * 0.175f, h * 0.69f)
            cubicTo(w * 0.28f, h * 0.66f, w * 0.42f, h * 0.67f, cx, h * 0.75f)
            cubicTo(w * 0.58f, h * 0.67f, w * 0.72f, h * 0.66f, w * 0.825f, h * 0.69f)
            lineTo(w * 0.845f, h * 0.755f)
            cubicTo(w * 0.75f, h * 0.72f, w * 0.60f, h * 0.72f, cx, h * 0.805f)
            close()
        }
        drawPath(path = pageThicknessPath, color = pageShade)
        drawPath(
            path = pageThicknessPath,
            color = BibleTheme.WarmBorder,
            style = Stroke(width = (w * 0.012f).coerceAtLeast(1.0f), join = StrokeJoin.Round)
        )

        // 6. Open front scripture pages (gracefully arched ivory spread)
        val pageOutlineStroke = (w * 0.022f).coerceAtLeast(1.6f)
        val leftPage = Path().apply {
            moveTo(cx, h * 0.755f)
            cubicTo(w * 0.41f, h * 0.675f, w * 0.28f, h * 0.68f, w * 0.175f, h * 0.715f)
            lineTo(w * 0.21f, h * 0.56f)
            cubicTo(w * 0.31f, h * 0.535f, w * 0.425f, h * 0.55f, cx, h * 0.625f)
            close()
        }
        val rightPage = Path().apply {
            moveTo(cx, h * 0.755f)
            cubicTo(w * 0.59f, h * 0.675f, w * 0.72f, h * 0.68f, w * 0.825f, h * 0.715f)
            lineTo(w * 0.79f, h * 0.56f)
            cubicTo(w * 0.69f, h * 0.535f, w * 0.575f, h * 0.55f, cx, h * 0.625f)
            close()
        }

        drawPath(path = leftPage, color = ivoryPage)
        drawPath(path = rightPage, color = ivoryPage)

        // Subtle gutter shadow down center spine
        drawLine(
            color = BibleTheme.WarmBorder.copy(alpha = 0.85f),
            start = Offset(cx, h * 0.625f),
            end = Offset(cx, h * 0.755f),
            strokeWidth = (w * 0.020f).coerceAtLeast(1.4f),
            cap = StrokeCap.Round
        )

        // Subtle curved scripture text hints on open pages at larger sizes
        if (showFineDetail) {
            val textLineColor = BibleTheme.WarmBorder.copy(alpha = 0.85f)
            val textLineStroke = (w * 0.011f).coerceAtLeast(1.0f)
            val lineOffsets = listOf(0.038f, 0.075f, 0.112f)
            for (dy in lineOffsets) {
                val leftLine = Path().apply {
                    moveTo(w * 0.245f, h * (0.575f + dy))
                    quadraticBezierTo(w * 0.35f, h * (0.565f + dy), w * 0.445f, h * (0.615f + dy))
                }
                val rightLine = Path().apply {
                    moveTo(w * 0.555f, h * (0.615f + dy))
                    quadraticBezierTo(w * 0.65f, h * (0.565f + dy), w * 0.755f, h * (0.575f + dy))
                }
                drawPath(leftLine, color = textLineColor, style = Stroke(width = textLineStroke, cap = StrokeCap.Round))
                drawPath(rightLine, color = textLineColor, style = Stroke(width = textLineStroke, cap = StrokeCap.Round))
            }
        }

        // Crisp umber outlines for open pages
        drawPath(
            path = leftPage,
            color = umber,
            style = Stroke(width = pageOutlineStroke, join = StrokeJoin.Round)
        )
        drawPath(
            path = rightPage,
            color = umber,
            style = Stroke(width = pageOutlineStroke, join = StrokeJoin.Round)
        )

        // 7. Classic crimson ribbon bookmark draping from the spine with notched tail
        val ribbonPath = Path().apply {
            moveTo(cx - w * 0.028f, h * 0.765f)
            lineTo(cx + w * 0.028f, h * 0.765f)
            lineTo(cx + w * 0.028f, h * 0.915f)
            lineTo(cx, h * 0.885f)
            lineTo(cx - w * 0.028f, h * 0.915f)
            close()
        }
        drawPath(path = ribbonPath, color = ribbonRed)

        // Center spine clasp dot
        drawCircle(
            color = umber,
            radius = bindingStroke * 0.65f,
            center = Offset(cx, h * 0.765f)
        )
    }
}
