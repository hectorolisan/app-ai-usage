package dev.hectorolisan.aiusage.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.hectorolisan.aiusage.Dashboard

@Composable
fun DashboardScreen(dashboard: Dashboard) {
    val usage = dashboard.usage
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > 760.dp
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SessionsCard(dashboard.sessions, dashboard.updatedAt, Modifier.fillMaxWidth())
            if (wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    TotalsCard("Hoy", usage.today, Modifier.weight(1f))
                    TotalsCard("Semana", usage.week, Modifier.weight(1f))
                    DailyChart(usage.days, Modifier.weight(2f))
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    TotalsCard("Hoy", usage.today, Modifier.weight(1f))
                    TotalsCard("Semana", usage.week, Modifier.weight(1f))
                }
                DailyChart(usage.days, Modifier.fillMaxWidth())
            }
            if (dashboard.limits.isNotEmpty()) {
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        dashboard.limits.forEach { LimitsCard(it, dashboard.updatedAt, Modifier.weight(1f)) }
                    }
                } else {
                    dashboard.limits.forEach { LimitsCard(it, dashboard.updatedAt, Modifier.fillMaxWidth()) }
                }
            }
            ModelsCard(usage, Modifier.fillMaxWidth())
        }
    }
}
