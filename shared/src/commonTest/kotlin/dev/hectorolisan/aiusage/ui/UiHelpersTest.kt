package dev.hectorolisan.aiusage.ui

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class UiHelpersTest {
    @Test
    fun spanishWeekdayInitials() {
        assertEquals("L", weekdayInitial("2026-12-07"))
        assertEquals("D", weekdayInitial("2026-12-06"))
        assertEquals("X", weekdayInitial("2026-01-07"))
        assertEquals("J", weekdayInitial("2024-02-29"))
    }

    @Test
    fun layoutBreakpoints() {
        assertEquals(Layout.Narrow, layoutFor(400.dp))
        assertEquals(Layout.Medium, layoutFor(760.dp))
        assertEquals(Layout.Wide, layoutFor(1160.dp))
    }
}
