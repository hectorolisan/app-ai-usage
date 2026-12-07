package dev.hectorolisan.aiusage.goliat

import dev.hectorolisan.aiusage.usage.AgentState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GoliatTest {
    @Test
    fun parsesSvgCells() {
        assertEquals(listOf(Cell(20, 12, 3, 1), Cell(19, 13, 2, 1)), parseCells("M20 12h3v1h-3zM19 13h2v1h-2z"))
    }

    @Test
    fun spriteFitsTheGrid() {
        (BASE + THINKING.flatten()).flatMap { it.cells }.forEach {
            assertTrue(it.x >= 0 && it.y >= 0 && it.x + it.w <= GRID && it.y + it.h <= GRID, "$it")
        }
    }

    @Test
    fun framesPerState() {
        assertEquals(THINKING_MS[1], goliatFrame(AgentState.Thinking, 5).delayMs)
        assertEquals(listOf(0, -1), (0..1).map { goliatFrame(AgentState.Working, it).dy })
        val waitingOn = goliatFrame(AgentState.Waiting, 0).layers
        val waitingOff = goliatFrame(AgentState.Waiting, 1).layers
        assertEquals(waitingOn.size, waitingOff.size + 1)
        assertEquals(0.6f, goliatFrame(null, 0).alpha)
        assertEquals(BASE.size, goliatFrame(AgentState.Done, 0).layers.size)
    }

    @Test
    fun headlinePrefersAttention() {
        assertEquals(AgentState.Waiting, headlineState(listOf(AgentState.Done, AgentState.Waiting, AgentState.Working)))
        assertEquals(AgentState.Working, headlineState(listOf(AgentState.Thinking, AgentState.Working)))
        assertNull(headlineState(emptyList()))
    }
}
