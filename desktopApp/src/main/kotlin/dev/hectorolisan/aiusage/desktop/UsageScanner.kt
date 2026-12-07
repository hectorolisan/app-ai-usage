package dev.hectorolisan.aiusage.desktop

import dev.hectorolisan.aiusage.usage.Agent
import dev.hectorolisan.aiusage.usage.ClaudeParser
import dev.hectorolisan.aiusage.usage.ClaudeSession
import dev.hectorolisan.aiusage.usage.CodexParser
import dev.hectorolisan.aiusage.usage.CodexSession
import dev.hectorolisan.aiusage.usage.SessionSnapshot
import dev.hectorolisan.aiusage.usage.UsageEvent
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** Where each agent keeps its data; env overrides like the CLIs themselves. */
data class AgentDirs(
    val claude: File,
    val codex: File,
) {
    /** Agents whose data folder exists on this machine. */
    fun installed(): List<Agent> =
        buildList {
            if (claude.isDirectory) add(Agent.Claude)
            if (codex.isDirectory) add(Agent.Codex)
        }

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
        val session: SessionSnapshot?,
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

    data class Result(
        val events: List<UsageEvent>,
        val sessions: List<SessionSnapshot>,
    )

    fun scan(now: Long = System.currentTimeMillis()): Result {
        val files = files(now)
        val live = files.map { it.second.path }.toSet()
        cache.keys.retainAll(live)
        val read = files.map { (agent, file) -> read(agent, file) }
        return Result(read.flatMap { it.events }, read.mapNotNull { it.session })
    }

    private fun read(
        agent: Agent,
        file: File,
    ): Cached {
        val mtime = file.lastModified()
        val size = file.length()
        cache[file.path]?.takeIf { it.mtime == mtime && it.size == size }?.let { return it }
        val lines = runCatching { file.readLines(Charsets.UTF_8) }.getOrDefault(emptyList())
        // subagent transcripts count for usage but are not sessions of their own
        val isSubagent = file.parentFile?.name == "subagents"
        val cached =
            when (agent) {
                Agent.Claude -> {
                    Cached(
                        mtime,
                        size,
                        ClaudeParser.parse(lines.asSequence()),
                        if (isSubagent) null else ClaudeSession.snapshot(lines),
                    )
                }

                Agent.Codex -> {
                    Cached(mtime, size, CodexParser.parse(lines.asSequence()), CodexSession.snapshot(lines))
                }
            }
        cache[file.path] = cached
        return cached
    }
}
