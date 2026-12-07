package dev.hectorolisan.aiusage.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.hectorolisan.aiusage.usage.Agent

val CardShape = RoundedCornerShape(8.dp)

@Composable
fun Card(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = AppTheme.colors
    Column(
        modifier
            .background(c.card, CardShape)
            .border(1.dp, c.border, CardShape)
            .padding(16.dp),
    ) {
        if (title != null) {
            Text(title.uppercase(), style = labelStyle(), color = c.mutedForeground)
            Box(Modifier.size(8.dp))
        }
        content()
    }
}

@Composable
fun labelStyle() = TextStyle(fontFamily = AppTheme.mono, fontSize = 11.sp, letterSpacing = 0.1.em)

@Composable
fun Dot(
    color: Color,
    size: Int = 8,
) {
    Box(Modifier.size(size.dp).background(color, CircleShape))
}

/** Fixed per-agent colors, readable in both themes. */
fun agentColor(agent: Agent): Color =
    when (agent) {
        Agent.Claude -> Color(0xFFD97757)
        Agent.Codex -> Color(0xFF51A2FF)
    }

@Composable
fun EmptyText(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.mutedForeground)
}

/** Row with centered items and a fixed gap. */
@Composable
fun HRow(
    modifier: Modifier = Modifier,
    gap: Int = 8,
    content: @Composable RowScope.() -> Unit,
) {
    Row(modifier, Arrangement.spacedBy(gap.dp), Alignment.CenterVertically, content)
}
