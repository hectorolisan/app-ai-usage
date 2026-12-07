package dev.hectorolisan.aiusage.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.hectorolisan.aiusage.formatTokens
import dev.hectorolisan.aiusage.goliat.Goliat
import dev.hectorolisan.aiusage.usage.AgentState
import dev.hectorolisan.aiusage.usage.SessionSnapshot

@Composable
fun stateColor(state: AgentState): Color {
    val c = AppTheme.colors
    return when (state) {
        AgentState.Thinking -> c.brand
        AgentState.Working -> c.success
        AgentState.Waiting -> c.warning
        AgentState.Done, AgentState.Idle -> c.mutedForeground
    }
}

/** "hace 12 s", "hace 3 min". */
fun formatAgo(
    at: Long,
    now: Long,
): String {
    val s = ((now - at) / 1000).coerceAtLeast(0)
    return if (s < 60) "hace $s s" else "hace ${s / 60} min"
}

@Composable
private fun SessionRow(
    s: SessionSnapshot,
    now: Long,
) {
    val c = AppTheme.colors
    HRow(gap = 12) {
        Goliat(s.state, 36.dp)
        SessionInfo(s, now, Modifier.weight(1f))
    }
}

@Composable
private fun SessionInfo(
    s: SessionSnapshot,
    now: Long,
    modifier: Modifier,
) {
    val c = AppTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        HRow {
            Dot(agentColor(s.agent))
            Text(
                s.project,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(formatTokens(s.tokens.total), style = MaterialTheme.typography.labelMedium)
        }
        s.title?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = c.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        HRow(gap = 6) {
            Dot(stateColor(s.state), 6)
            Text(
                s.state.label + (s.tool?.let { " · $it" } ?: ""),
                style = labelStyle(),
                color = stateColor(s.state),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text("${s.model} · ${formatAgo(s.lastActivity, now)}", style = labelStyle(), color = c.mutedForeground)
    }
}

@Composable
fun SessionsCard(
    sessions: List<SessionSnapshot>,
    now: Long,
    modifier: Modifier = Modifier,
) {
    Card(modifier, "Agentes activos · ${sessions.size}") {
        if (sessions.isEmpty()) EmptyText("Ningún agente trabajando ahora mismo")
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            sessions.forEachIndexed { i, s ->
                if (i > 0) HorizontalDivider(color = AppTheme.colors.border)
                SessionRow(s, now)
            }
        }
    }
}
