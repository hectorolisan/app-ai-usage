package dev.hectorolisan.aiusage.usage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ParsersTest {
    private fun claudeLine(
        id: String,
        out: Long,
        model: String = "claude-opus-5-5",
    ) = """{"type":"assistant","timestamp":"2026-12-07T10:00:00.000Z","sessionId":"s1",""" +
        """"cwd":"C:\\Users\\me\\Dev\\app","requestId":"r-$id","message":{"id":"$id","model":"$model",""" +
        """"usage":{"input_tokens":2,"cache_creation_input_tokens":100,"cache_read_input_tokens":1000,""" +
        """"output_tokens":$out}}}"""

    @Test
    fun claudeDedupesSplitResponsesKeepingLast() {
        val events = ClaudeParser.parse(sequenceOf(claudeLine("m1", 10), claudeLine("m1", 50), claudeLine("m2", 5)))
        assertEquals(2, events.size)
        assertEquals(50, events[0].tokens.output)
        assertEquals(Tokens(2, 50, 1000, 100), events[0].tokens)
        assertEquals("app", events[0].project)
        assertEquals("s1", events[0].sessionId)
    }

    @Test
    fun claudeSkipsSyntheticAndGarbage() {
        val events =
            ClaudeParser.parse(
                sequenceOf("not json", """{"type":"user","usage":1}""", claudeLine("m3", 1, "<synthetic>")),
            )
        assertTrue(events.isEmpty())
    }

    @Test
    fun codexReadsTokenCountWithContext() {
        val lines =
            sequenceOf(
                """{"timestamp":"2026-12-07T09:00:00Z","type":"session_meta","payload":{"id":"t1","cwd":"/home/me/proj"}}""",
                """{"timestamp":"2026-12-07T09:00:01Z","type":"turn_context","payload":{"cwd":"/home/me/proj","model":"gpt-5.5-codex"}}""",
                """{"timestamp":"2026-12-07T09:00:02Z","type":"event_msg","payload":{"type":"token_count","info":null}}""",
                """{"timestamp":"2026-12-07T09:00:03Z","type":"event_msg","payload":{"type":"token_count","info":""" +
                    """{"total_token_usage":{},"last_token_usage":{"input_tokens":1200,"cached_input_tokens":1000,""" +
                    """"output_tokens":30,"reasoning_output_tokens":10,"total_tokens":1230}}}}""",
            )
        val events = CodexParser.parse(lines)
        assertEquals(1, events.size)
        val e = events.single()
        assertEquals(Agent.Codex, e.agent)
        assertEquals("gpt-5.5-codex", e.model)
        assertEquals("proj", e.project)
        assertEquals("t1", e.sessionId)
        assertEquals(Tokens(input = 200, output = 30, cacheRead = 1000), e.tokens)
    }

    @Test
    fun projectNameHandlesBothSeparators() {
        assertEquals("app", projectName("C:\\Users\\me\\app\\"))
        assertEquals("app", projectName("/home/me/app"))
        assertEquals("?", projectName(null))
    }
}
