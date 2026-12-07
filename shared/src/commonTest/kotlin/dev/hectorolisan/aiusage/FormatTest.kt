package dev.hectorolisan.aiusage

import kotlin.test.Test
import kotlin.test.assertEquals

class FormatTest {
    @Test
    fun formatsTokens() {
        assertEquals("950", formatTokens(950))
        assertEquals("1K", formatTokens(1_000))
        assertEquals("1.2K", formatTokens(1_234))
        assertEquals("3.5M", formatTokens(3_456_789))
        assertEquals("1.1B", formatTokens(1_100_000_000))
    }

    @Test
    fun formatsTimeUntil() {
        val m = 60_000L
        assertEquals("ahora", formatUntil(0, 5))
        assertEquals("42 min", formatUntil(42 * m, 0))
        assertEquals("2 h 05 min", formatUntil(125 * m, 0))
        assertEquals("3 d 4 h", formatUntil((3 * 1440 + 4 * 60) * m, 0))
    }
}
