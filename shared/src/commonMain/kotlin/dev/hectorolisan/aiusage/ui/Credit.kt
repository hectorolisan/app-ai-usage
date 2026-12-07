package dev.hectorolisan.aiusage.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

// Pixel heart rows (x ranges, inclusive) from the shared credit SVG, 13x12 grid.
private val HEART_ROWS =
    listOf(
        listOf(2..4, 8..10),
        listOf(1..5, 7..11),
        listOf(0..12),
        listOf(0..12),
        listOf(0..12),
        listOf(1..11),
        listOf(2..10),
        listOf(3..9),
        listOf(4..8),
        listOf(5..7),
        listOf(6..6),
    )

private fun canaryColor(x: Int) =
    when {
        x < 4 -> Color.White
        x < 9 -> Color(0xFF0768A9)
        else -> Color(0xFFFFCC00)
    }

@Composable
private fun Heart() {
    Canvas(Modifier.size(13.dp, 12.dp)) {
        val px = size.width / 13f
        HEART_ROWS.forEachIndexed { y, ranges ->
            ranges.forEach { range ->
                range.forEach { x ->
                    drawRect(canaryColor(x), Offset(x * px, y * px), Size(px, px))
                }
            }
        }
    }
}

@Composable
fun Credit(modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val style =
        TextStyle(fontFamily = AppTheme.mono, fontSize = 11.sp, letterSpacing = 0.1.em, color = colors.mutedForeground)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Heart()
        Text(
            buildAnnotatedString {
                append("Desarrollado por ")
                withLink(
                    LinkAnnotation.Url(
                        "https://hectorolisan.dev/",
                        TextLinkStyles(
                            style = SpanStyle(textDecoration = TextDecoration.Underline),
                            hoveredStyle =
                                SpanStyle(
                                    color = colors.foreground,
                                    textDecoration = TextDecoration.Underline,
                                ),
                        ),
                    ),
                ) { append("hectorolisan") }
            },
            style = style,
        )
    }
}
