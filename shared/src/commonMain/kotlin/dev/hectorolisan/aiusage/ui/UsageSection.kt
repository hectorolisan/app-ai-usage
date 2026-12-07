package dev.hectorolisan.aiusage.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.hectorolisan.aiusage.formatTokens
import dev.hectorolisan.aiusage.usage.Agent
import dev.hectorolisan.aiusage.usage.DayUsage
import dev.hectorolisan.aiusage.usage.Tokens
import dev.hectorolisan.aiusage.usage.UsageSummary

private val WEEKDAYS = listOf("L", "M", "X", "J", "V", "S", "D")

/** "2026-12-07" → weekday initial (Spanish), without a date library in UI code. */
internal fun weekdayInitial(date: String): String {
    val (y, m, d) = date.split("-").map { it.toInt() }
    // Sakamoto's algorithm, 0 = Sunday
    val t = intArrayOf(0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4)
    val yy = if (m < 3) y - 1 else y
    val dow = (yy + yy / 4 - yy / 100 + yy / 400 + t[m - 1] + d) % 7
    return WEEKDAYS[(dow + 6) % 7]
}

@Composable
fun TotalsCard(
    title: String,
    totals: Map<Agent, Tokens>,
    agents: List<Agent>,
    modifier: Modifier = Modifier,
) {
    val c = AppTheme.colors
    Card(modifier, title) {
        val all = totals.values.fold(Tokens()) { a, t -> a + t }
        Text(formatTokens(all.total), style = MaterialTheme.typography.headlineLarge, color = c.brand)
        Text("tokens", style = labelStyle(), color = c.mutedForeground)
        Spacer(Modifier.weight(1f).heightIn(min = 16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            agents.forEach { agent ->
                val t = totals[agent] ?: Tokens()
                HRow {
                    Dot(agentColor(agent))
                    Text(agent.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text(formatTokens(t.total), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.border)
        Row {
            listOf(
                "Entrada" to all.input,
                "Salida" to all.output,
                "Caché" to all.cacheRead + all.cacheWrite,
            ).forEach { (label, value) ->
                Column(Modifier.weight(1f)) {
                    Text(label.uppercase(), style = labelStyle(), color = c.mutedForeground, maxLines = 1)
                    Text(formatTokens(value), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
fun DailyChart(
    days: List<DayUsage>,
    modifier: Modifier = Modifier,
) {
    val c = AppTheme.colors
    Card(modifier, "Últimos 7 días") {
        val max = (days.maxOfOrNull { it.total } ?: 0L).coerceAtLeast(1L)
        Canvas(Modifier.fillMaxWidth().height(140.dp)) {
            val slot = size.width / days.size.coerceAtLeast(1)
            val barW = slot * 0.56f
            days.forEachIndexed { i, day ->
                var top = size.height
                val x = i * slot + (slot - barW) / 2
                drawRoundRect(c.muted, Offset(x, 0f), Size(barW, size.height), CornerRadius(4f))
                Agent.entries.forEach { agent ->
                    val v = day.tokens[agent]?.total ?: 0L
                    if (v == 0L) return@forEach
                    val h = size.height * v / max
                    top -= h
                    drawRoundRect(agentColor(agent), Offset(x, top), Size(barW, h), CornerRadius(4f))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            days.forEach { day ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(weekdayInitial(day.date), style = labelStyle(), color = c.mutedForeground)
                    Text(
                        formatTokens(day.total),
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun ModelsCard(
    usage: UsageSummary,
    modifier: Modifier = Modifier,
) {
    val c = AppTheme.colors
    Card(modifier, "Modelos · 7 días") {
        if (usage.models.isEmpty()) EmptyText("Sin actividad")
        val max = (usage.models.maxOfOrNull { it.tokens.total } ?: 1L).coerceAtLeast(1L)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            usage.models.take(8).forEach { m ->
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Dot(agentColor(m.agent))
                        Text(
                            m.model,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(formatTokens(m.tokens.total), style = MaterialTheme.typography.labelMedium)
                    }
                    Canvas(Modifier.padding(top = 6.dp).fillMaxWidth().height(4.dp)) {
                        drawRoundRect(c.muted, cornerRadius = CornerRadius(2f))
                        drawRoundRect(
                            agentColor(m.agent),
                            size = Size(size.width * m.tokens.total / max, size.height),
                            cornerRadius = CornerRadius(2f),
                        )
                    }
                }
            }
        }
    }
}
