package dev.hectorolisan.aiusage.usage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LimitsTest {
    @Test
    fun claudeNewShape() {
        val body =
            """{"limits":[{"kind":"session","percent":42.5,"resets_at":"2026-12-07T15:00:00Z"},""" +
                """{"kind":"weekly_all","percent":10},""" +
                """{"kind":"weekly_scoped","percent":3,"scope":{"model":{"display_name":"Opus"}}}]}"""
        val limits = ClaudeLimitsParser.parse(body)
        assertEquals(listOf("Sesión 5 h", "Semanal"), limits.map { it.label })
        assertEquals(42.5, limits[0].percent)
        assertEquals(1796655600000, limits[0].resetsAt)
        assertNull(limits[1].resetsAt)
    }

    @Test
    fun claudeLegacyShape() {
        val body = """{"five_hour":{"utilization":7.0,"resets_at":null},"seven_day":{"utilization":55}}"""
        val limits = ClaudeLimitsParser.parse(body)
        assertEquals(listOf(7.0, 55.0), limits.map { it.percent })
        assertEquals(listOf(300L, 10_080L), limits.map { it.windowMinutes })
    }

    @Test
    fun claudeGarbageIsEmpty() {
        assertEquals(emptyList(), ClaudeLimitsParser.parse("<html>"))
    }

    @Test
    fun codexKeepsLatestSnapshot() {
        fun line(
            ts: String,
            pct: Double,
        ) = """{"timestamp":"$ts","type":"event_msg","payload":{"type":"token_count","info":null,""" +
            """"rate_limits":{"primary":{"used_percent":$pct,"window_minutes":300,"resets_at":1796660000},""" +
            """"secondary":{"used_percent":3.0,"window_minutes":10080,"resets_at":null}}}}"""
        val (ts, limits) =
            codexLimits(
                sequenceOf(line("2026-12-07T10:00:00Z", 20.0), line("2026-12-07T11:00:00Z", 30.0)),
            )!!
        assertEquals(1796641200000, ts)
        assertEquals(listOf("Sesión 5 h", "Semanal"), limits.map { it.label })
        assertEquals(30.0, limits[0].percent)
        assertEquals(1796660000000, limits[0].resetsAt)
    }
}
