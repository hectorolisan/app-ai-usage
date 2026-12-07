package dev.hectorolisan.aiusage

import dev.hectorolisan.aiusage.usage.Agent
import dev.hectorolisan.aiusage.usage.AgentState
import dev.hectorolisan.aiusage.usage.SessionSnapshot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SyncTest {
    @Test
    fun dashboardRoundTrip() {
        val d =
            Dashboard(
                sessions = listOf(SessionSnapshot(Agent.Codex, "s", "p", "m", 1, AgentState.Waiting)),
                updatedAt = 9,
            )
        assertEquals(d, decodeDashboard(encodeDashboard(d)))
        assertEquals(9, decodeDashboard("""{"updatedAt":9,"future":true}""").updatedAt)
    }

    @Test
    fun authorization() {
        assertTrue(isAuthorized("Bearer abc123", "abc123"))
        assertFalse(isAuthorized("Bearer abc124", "abc123"))
        assertFalse(isAuthorized("Bearer abc", "abc123"))
        assertFalse(isAuthorized(null, "abc123"))
        assertFalse(isAuthorized("Bearer ", ""))
    }

    @Test
    fun urlsAndCodes() {
        assertEquals("http://192.168.1.5:$SYNC_PORT", syncUrl(" 192.168.1.5 "))
        assertEquals("http://pc.local:9000", syncUrl("http://pc.local:9000/"))
        assertEquals("ab12 cd34", formatCode("ab12cd34"))
        assertEquals("ab12cd34", normalizeCode("AB12 CD-34"))
    }
}
