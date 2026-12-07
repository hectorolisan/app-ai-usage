package dev.hectorolisan.aiusage.usage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class SessionsTest {
    private val t0 = Instant.parse("2026-12-07T10:00:00Z").toEpochMilliseconds()

    private fun claude(
        type: String,
        sec: Int,
        content: String = "[]",
        stop: String? = null,
    ) = """{"type":"$type","timestamp":"2026-12-07T10:00:${sec.toString().padStart(2, '0')}Z","sessionId":"s1",""" +
        """"cwd":"/dev/app","isSidechain":false,"requestId":"r$sec","message":{"id":"m$sec","model":"claude-x",""" +
        """"stop_reason":${stop?.let { "\"$it\"" } ?: "null"},"content":$content,""" +
        """"usage":{"input_tokens":1,"output_tokens":1}}}"""

    @Test
    fun claudeToolUseThenDone() {
        val tool = """[{"type":"tool_use","name":"Bash"}]"""
        val working =
            ClaudeSession.snapshot(
                listOf(
                    """{"type":"custom-title","customTitle":"Mi sesión"}""",
                    claude("user", 1),
                    claude("assistant", 2, tool, "tool_use"),
                ),
            )!!
        assertEquals(AgentState.Working, working.state)
        assertEquals("Bash", working.tool)
        assertEquals("Mi sesión", working.title)
        assertEquals("app", working.project)
        assertEquals("claude-x", working.model)

        val done =
            ClaudeSession.snapshot(
                listOf(
                    claude("assistant", 2, tool, "tool_use"),
                    claude("user", 3),
                    claude("assistant", 4, "[]", "end_turn"),
                ),
            )!!
        assertEquals(AgentState.Done, done.state)
        assertNull(done.tool)
        assertEquals(t0 + 4000, done.lastActivity)
        assertEquals(4, done.tokens.total)
    }

    @Test
    fun localCommandsAreNotSessionActivity() {
        val caveat = """{"type":"user","isMeta":true,"timestamp":"2026-12-07T10:00:01Z","message":{"content":"x"}}"""
        val login =
            """{"type":"user","timestamp":"2026-12-07T10:00:02Z","message":""" +
                """{"content":"<command-name>/login</command-name>"}}"""
        val stdout =
            """{"type":"user","timestamp":"2026-12-07T10:00:03Z","message":""" +
                """{"content":[{"type":"text","text":"<local-command-stdout>ok</local-command-stdout>"}]}}"""
        assertNull(ClaudeSession.snapshot(listOf(caveat, login, stdout)))
        val done = ClaudeSession.snapshot(listOf(claude("assistant", 0, "[]", "end_turn"), caveat, login, stdout))!!
        assertEquals(AgentState.Done, done.state)
        assertEquals(t0, done.lastActivity)
        val stopped = ClaudeSession.snapshot(listOf(claude("user", 0), claude("assistant", 1, "[]", "stop_sequence")))!!
        assertEquals(AgentState.Done, stopped.state)
    }

    @Test
    fun timeAdjustments() {
        val s = SessionSnapshot(Agent.Claude, "s", "p", "m", t0, AgentState.Working, "Bash")
        assertEquals(AgentState.Working, s.at(t0 + 5_000).state)
        assertEquals(AgentState.Waiting, s.at(t0 + WAITING_AFTER_MS + 1).state)
        assertEquals(AgentState.Idle, s.at(t0 + LIVE_FOR_MS + 1).state)
        val old = s.copy(sessionId = "old", lastActivity = t0 - LIVE_FOR_MS)
        assertEquals(listOf("s"), liveSessions(listOf(old, s), t0 + 1000).map { it.sessionId })
    }

    @Test
    fun codexStates() {
        fun line(
            sec: Int,
            type: String,
            payload: String,
        ) = """{"timestamp":"2026-12-07T10:00:0${sec}Z","type":"$type","payload":$payload}"""
        val base =
            listOf(
                line(0, "session_meta", """{"id":"c1","cwd":"/w/proj"}"""),
                line(1, "turn_context", """{"cwd":"/w/proj","model":"gpt-5.5"}"""),
                line(2, "event_msg", """{"type":"turn_started"}"""),
                line(3, "response_item", """{"type":"function_call","name":"shell"}"""),
            )
        val working = CodexSession.snapshot(base)!!
        assertEquals(AgentState.Working, working.state)
        assertEquals("c1", working.sessionId)
        assertEquals("proj", working.project)

        val waiting = CodexSession.snapshot(base + line(4, "event_msg", """{"type":"exec_approval_request"}"""))!!
        assertEquals(AgentState.Waiting, waiting.state)
        val done = CodexSession.snapshot(base + line(5, "event_msg", """{"type":"turn_complete"}"""))!!
        assertEquals(AgentState.Done, done.state)
        assertNull(CodexSession.snapshot(listOf(line(0, "session_meta", "{}"))))
    }
}
