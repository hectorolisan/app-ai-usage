package dev.hectorolisan.aiusage.desktop

import dev.hectorolisan.aiusage.usage.Agent
import dev.hectorolisan.aiusage.usage.ClaudeParser
import dev.hectorolisan.aiusage.usage.CodexParser
import dev.hectorolisan.aiusage.usage.UsageEvent
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** Where each agent keeps its data; env overrides like the CLIs themselves. */
data class AgentDirs(
    val claude: File,
    val codex: File,
) {
    companion object {
        fun fromEnv(
            env: Map<String, String> = System.getenv(),
            home: File = File(System.getProperty("user.home")),
        ) = AgentDirs(
            claude = env["CLAUDE_CONFIG_DIR"]?.let(::File) ?: File(home, ".claude"),
            codex = env["CODEX_HOME"]?.let(::File) ?: File(home, ".codex"),
        )
    }
}

/** Reads transcripts modified in the last [maxAgeDays]; files are re-parsed only when size or mtime change. */
class UsageScanner(
    private val dirs: AgentDirs,
    private val maxAgeDays: Int = 8,
) {
    private data class Cached(
        val mtime: Long,
        val size: Long,
        val events: List<UsageEvent>,
    )

    private val cache = ConcurrentHashMap<String, Cached>()

    fun files(now: Long = System.currentTimeMillis()): List<Pair<Agent, File>> {
        val cutoff = now - maxAgeDays * 86_400_000L

        fun walk(
            root: File,
            agent: Agent,
        ) = root
            .walkTopDown()
            .filter { it.isFile && it.extension == "jsonl" && it.lastModified() >= cutoff }
            .map { agent to it }
            .toList()
        return walk(File(dirs.claude, "projects"), Agent.Claude) + walk(File(dirs.codex, "sessions"), Agent.Codex)
    }

    fun scan(now: Long = System.currentTimeMillis()): List<UsageEvent> {
        val files = files(now)
        val live = files.map { it.second.path }.toSet()
        cache.keys.retainAll(live)
        return files.flatMap { (agent, file) -> read(agent, file) }
    }

    private fun read(
        agent: Agent,
        file: File,
    ): List<UsageEvent> {
        val mtime = file.lastModified()
        val size = file.length()
        cache[file.path]?.takeIf { it.mtime == mtime && it.size == size }?.let { return it.events }
        val events =
            runCatching {
                file.useLines(Charsets.UTF_8) { lines ->
                    when (agent) {
                        Agent.Claude -> ClaudeParser.parse(lines)
                        Agent.Codex -> CodexParser.parse(lines)
                    }
                }
            }.getOrDefault(emptyList())
        cache[file.path] = Cached(mtime, size, events)
        return events
    }
}
