package dev.hectorolisan.aiusage.ui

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
    fun masksSecretsKeepingShape() {
        assertEquals("•••.•••.•.••:•••••", mask("192.168.1.20:47821"))
        assertEquals("•••• ••••", mask("ab12 cd34"))
    }
}
