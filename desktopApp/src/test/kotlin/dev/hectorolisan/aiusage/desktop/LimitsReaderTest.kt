package dev.hectorolisan.aiusage.desktop

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class LimitsReaderTest {
    private fun dirs(): AgentDirs {
        val root = Files.createTempDirectory("limits").toFile()
        return AgentDirs(File(root, "claude").apply { mkdirs() }, File(root, "codex"))
    }

    @Test
    fun claudeThrottlesAndKeepsLastValuesOnError() {
        val d = dirs()
        File(d.claude, ".credentials.json").writeText("""{"claudeAiOauth":{"accessToken":"tok","expiresAt":1}}""")
        var calls = 0
        var status = 200
        val reader =
            LimitsReader(d, minIntervalMs = 1000) { token ->
                calls++
                assertEquals("tok", token)
                status to """{"five_hour":{"utilization":12}}"""
            }
        assertEquals(
            12.0,
            reader
                .claude(10_000)
                .limits
                .single()
                .percent,
        )
        reader.claude(10_500)
        assertEquals(1, calls)
        status = 401
        val failed = reader.claude(20_000)
        assertNotNull(failed.error)
        assertEquals(12.0, failed.limits.single().percent)
    }

    @Test
    fun claudeWithoutCredentials() {
        val reader = LimitsReader(dirs()) { error("must not fetch") }
        assertNotNull(reader.claude(1_000_000).error)
        assertNull(readClaudeToken(File("/nope")))
    }
}
