package dev.hectorolisan.aiusage.desktop

import dev.hectorolisan.aiusage.usage.Agent
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class UsageScannerTest {
    private val claudeLine =
        """{"type":"assistant","timestamp":"2026-12-07T10:00:00Z","sessionId":"s","requestId":"r",""" +
            """"message":{"id":"m","model":"claude-x","usage":{"input_tokens":1,"output_tokens":2}}}"""

    @Test
    fun readsBothAgentsAndRefreshesChangedFiles() {
        val root = Files.createTempDirectory("aiusage").toFile()
        val dirs = AgentDirs(File(root, "claude"), File(root, "codex"))
        val claudeFile = File(dirs.claude, "projects/p/s.jsonl").apply { parentFile.mkdirs() }
        claudeFile.writeText(claudeLine + "\n")
        File(dirs.codex, "sessions/2026/12/07/rollout-a.jsonl").apply {
            parentFile.mkdirs()
            writeText(
                """{"timestamp":"2026-12-07T10:00:00Z","type":"event_msg","payload":{"type":"token_count",""" +
                    """"info":{"last_token_usage":{"input_tokens":5,"output_tokens":1}}}}""" + "\n",
            )
        }
        val scanner = UsageScanner(dirs)
        val first = scanner.scan().events
        assertEquals(setOf(Agent.Claude, Agent.Codex), first.map { it.agent }.toSet())
        assertEquals(listOf(Agent.Claude), scanner.scan().sessions.map { it.agent })

        claudeFile.appendText(claudeLine.replace("\"id\":\"m\"", "\"id\":\"m2\"") + "\n")
        assertEquals(3, scanner.scan().events.size)
        root.deleteRecursively()
    }

    @Test
    fun detectsInstalledAgents() {
        val root = Files.createTempDirectory("agents").toFile()
        val dirs = AgentDirs(File(root, "claude"), File(root, "codex"))
        assertEquals(emptyList(), dirs.installed())
        dirs.codex.mkdirs()
        assertEquals(listOf(Agent.Codex), dirs.installed())
        dirs.claude.mkdirs()
        assertEquals(listOf(Agent.Claude, Agent.Codex), dirs.installed())
        root.deleteRecursively()
    }

    @Test
    fun envOverridesDirs() {
        val dirs = AgentDirs.fromEnv(mapOf("CODEX_HOME" to "/x/codex"), File("/home/me"))
        assertEquals(File("/home/me/.claude"), dirs.claude)
        assertEquals(File("/x/codex"), dirs.codex)
    }
}
