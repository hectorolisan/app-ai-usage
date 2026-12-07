package dev.hectorolisan.aiusage.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.hectorolisan.aiusage.Dashboard

@Composable
fun DashboardScreen(
    dashboard: Dashboard,
    header: @Composable ColumnScope.() -> Unit = {},
    footer: @Composable ColumnScope.() -> Unit = {},
) {
    val usage = dashboard.usage
    val today = @Composable { m: Modifier -> TotalsCard("Hoy", usage.today, dashboard.agents, m) }
    val week = @Composable { m: Modifier -> TotalsCard("Semana", usage.week, dashboard.agents, m) }
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        BoxWithConstraints(Modifier.widthIn(max = MAX_WIDTH).fillMaxWidth().padding(20.dp)) {
            val layout = layoutFor(maxWidth)
            Column(verticalArrangement = Arrangement.spacedBy(GAP)) {
                header()
                if (dashboard.agents.isEmpty() && dashboard.updatedAt > 0) {
                    Card(Modifier.fillMaxWidth(), "Sin agentes") {
                        EmptyText("No se ha encontrado Claude Code (~/.claude) ni Codex (~/.codex) en este equipo.")
                    }
                }
                SessionsCard(dashboard.sessions, dashboard.updatedAt, Modifier.fillMaxWidth())
                if (dashboard.limits.isNotEmpty()) {
                    if (layout == Layout.Narrow) {
                        dashboard.limits.forEach { LimitsCard(it, dashboard.updatedAt, Modifier.fillMaxWidth()) }
                    } else {
                        Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(GAP)) {
                            dashboard.limits.forEach {
                                LimitsCard(it, dashboard.updatedAt, Modifier.weight(1f).fillMaxHeight())
                            }
                        }
                    }
                }
                when (layout) {
                    Layout.Wide -> {
                        Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(GAP)) {
                            today(Modifier.weight(1f).fillMaxHeight())
                            week(Modifier.weight(1f).fillMaxHeight())
                            DailyChart(usage.days, Modifier.weight(2f).fillMaxHeight())
                        }
                    }

                    Layout.Medium -> {
                        Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(GAP)) {
                            today(Modifier.weight(1f).fillMaxHeight())
                            week(Modifier.weight(1f).fillMaxHeight())
                        }
                        DailyChart(usage.days, Modifier.fillMaxWidth())
                    }

                    Layout.Narrow -> {
                        today(Modifier.fillMaxWidth())
                        week(Modifier.fillMaxWidth())
                        DailyChart(usage.days, Modifier.fillMaxWidth())
                    }
                }
                ModelsCard(usage, Modifier.fillMaxWidth())
                footer()
            }
        }
    }
}

private val GAP = 16.dp
val MAX_WIDTH = 1200.dp

enum class Layout { Narrow, Medium, Wide }

/** Totals cards need ~260dp each to keep their three columns readable. */
fun layoutFor(width: Dp): Layout =
    when {
        width >= 1040.dp -> Layout.Wide
        width >= 560.dp -> Layout.Medium
        else -> Layout.Narrow
    }
