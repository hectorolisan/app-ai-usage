package dev.hectorolisan.aiusage.usage

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class AggregateTest {
    private val tz = TimeZone.of("Atlantic/Canary")

    private fun ev(
        iso: String,
        out: Long,
        agent: Agent = Agent.Claude,
        model: String = "m",
    ) = UsageEvent(agent, Instant.parse(iso).toEpochMilliseconds(), model, "s", "p", Tokens(output = out))

    @Test
    fun bucketsByLocalDayAndWindow() {
        val now = Instant.parse("2026-12-07T12:00:00Z").toEpochMilliseconds()
        val events =
            listOf(
                ev("2026-12-07T08:00:00Z", 10),
                ev("2026-12-07T09:00:00Z", 5, Agent.Codex, "gpt"),
                ev("2026-12-06T23:30:00Z", 7),
                ev("2026-12-01T10:00:00Z", 3),
                ev("2026-11-30T10:00:00Z", 1000),
            )
        val s = summarize(events, now, tz)
        assertEquals(10, s.today[Agent.Claude]?.output)
        assertEquals(5, s.today[Agent.Codex]?.output)
        assertEquals(20, s.week[Agent.Claude]?.output)
        assertEquals(7, s.days.size)
        assertEquals("2026-12-01", s.days.first().date)
        assertEquals("2026-12-07", s.days.last().date)
        assertEquals(7, s.days[5].total)
        assertEquals(listOf("m", "gpt"), s.models.map { it.model })
    }
}
