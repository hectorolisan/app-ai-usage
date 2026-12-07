package dev.hectorolisan.aiusage.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.hectorolisan.aiusage.Dashboard

@Composable
fun DashboardScreen(
    dashboard: Dashboard,
    header: @Composable ColumnScope.() -> Unit = {},
    footer: @Composable ColumnScope.() -> Unit = {},
) {
    val usage = dashboard.usage
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > 760.dp
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            header()
            if (dashboard.agents.isEmpty() && dashboard.updatedAt > 0) {
                Card(Modifier.fillMaxWidth(), "Sin agentes") {
                    EmptyText("No se ha encontrado Claude Code (~/.claude) ni Codex (~/.codex) en este equipo.")
                }
            }
            SessionsCard(dashboard.sessions, dashboard.updatedAt, Modifier.fillMaxWidth())
            if (wide) {
                Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(16.dp)) {
                    TotalsCard("Hoy", usage.today, dashboard.agents, Modifier.weight(1f).fillMaxHeight())
                    TotalsCard("Semana", usage.week, dashboard.agents, Modifier.weight(1f).fillMaxHeight())
                    DailyChart(usage.days, Modifier.weight(2f).fillMaxHeight())
                }
            } else {
                Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(16.dp)) {
                    TotalsCard("Hoy", usage.today, dashboard.agents, Modifier.weight(1f).fillMaxHeight())
                    TotalsCard("Semana", usage.week, dashboard.agents, Modifier.weight(1f).fillMaxHeight())
                }
                DailyChart(usage.days, Modifier.fillMaxWidth())
            }
            ModelsCard(usage, Modifier.fillMaxWidth())
            footer()
        }
    }
}
