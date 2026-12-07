package dev.hectorolisan.aiusage.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.hectorolisan.aiusage.formatUntil
import dev.hectorolisan.aiusage.usage.AgentLimits
import dev.hectorolisan.aiusage.usage.Limit
import kotlin.math.roundToInt

@Composable
fun limitColor(percent: Double): Color {
    val c = AppTheme.colors
    return when {
        percent >= 90 -> c.destructive
        percent >= 70 -> c.warning
        else -> c.brand
    }
}

@Composable
private fun LimitRow(
    limit: Limit,
    now: Long,
) {
    val c = AppTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        HRow {
            Text(limit.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Text("${limit.percent.roundToInt()}%", style = MaterialTheme.typography.labelMedium)
        }
        val color = limitColor(limit.percent)
        Canvas(Modifier.fillMaxWidth().height(6.dp)) {
            drawRoundRect(c.muted, cornerRadius = CornerRadius(3f))
            val w = size.width * (limit.percent / 100).coerceIn(0.0, 1.0).toFloat()
            drawRoundRect(color, size = Size(w, size.height), cornerRadius = CornerRadius(3f))
        }
        limit.resetsAt?.let {
            Text("Se reinicia en ${formatUntil(it, now)}", style = labelStyle(), color = c.mutedForeground)
        }
    }
}

@Composable
fun LimitsCard(
    limits: AgentLimits,
    now: Long,
    modifier: Modifier = Modifier,
) {
    val c = AppTheme.colors
    Card(modifier, "Límites · ${limits.agent.label}") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (limits.limits.isEmpty() && limits.error == null) EmptyText("Sin datos todavía")
            limits.limits.forEach { LimitRow(it, now) }
            limits.error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = c.warning) }
        }
    }
}
