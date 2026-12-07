package dev.hectorolisan.aiusage.usage

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

private fun Long.localDate(tz: TimeZone): LocalDate = Instant.fromEpochMilliseconds(this).toLocalDateTime(tz).date

private fun Iterable<UsageEvent>.byAgent(): Map<Agent, Tokens> =
    groupBy { it.agent }.mapValues { (_, list) -> list.fold(Tokens()) { acc, e -> acc + e.tokens } }

/** Today, rolling 7-day window, one bucket per day (oldest first) and per-model totals for the window. */
fun summarize(
    events: List<UsageEvent>,
    now: Long,
    tz: TimeZone,
    days: Int = 7,
): UsageSummary {
    val today = now.localDate(tz)
    val first = today.minus(DatePeriod(days = days - 1))
    val byDate = events.groupBy { it.timestamp.localDate(tz) }.filterKeys { it in first..today }
    val window = byDate.values.flatten()
    return UsageSummary(
        today = byDate[today].orEmpty().byAgent(),
        week = window.byAgent(),
        days =
            (days - 1 downTo 0).map { back ->
                val date = today.minus(DatePeriod(days = back))
                DayUsage(date.toString(), byDate[date].orEmpty().byAgent())
            },
        models =
            window
                .groupBy { it.agent to it.model }
                .map { (key, list) -> ModelUsage(key.first, key.second, list.fold(Tokens()) { a, e -> a + e.tokens }) }
                .sortedByDescending { it.tokens.total },
    )
}
