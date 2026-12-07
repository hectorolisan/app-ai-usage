package dev.hectorolisan.aiusage.usage

import kotlinx.serialization.Serializable

@Serializable
enum class Agent(
    val label: String,
) {
    Claude("Claude Code"),
    Codex("Codex"),
}

@Serializable
data class Tokens(
    val input: Long = 0,
    val output: Long = 0,
    val cacheRead: Long = 0,
    val cacheWrite: Long = 0,
) {
    val total: Long get() = input + output + cacheRead + cacheWrite

    operator fun plus(o: Tokens) =
        Tokens(input + o.input, output + o.output, cacheRead + o.cacheRead, cacheWrite + o.cacheWrite)
}

/** One model response with its token usage. */
@Serializable
data class UsageEvent(
    val agent: Agent,
    val timestamp: Long,
    val model: String,
    val sessionId: String,
    val project: String,
    val tokens: Tokens,
)

@Serializable
data class DayUsage(
    val date: String,
    val tokens: Map<Agent, Tokens>,
) {
    val total: Long get() = tokens.values.sumOf { it.total }
}

@Serializable
data class ModelUsage(
    val agent: Agent,
    val model: String,
    val tokens: Tokens,
)

@Serializable
data class UsageSummary(
    val today: Map<Agent, Tokens> = emptyMap(),
    val week: Map<Agent, Tokens> = emptyMap(),
    val days: List<DayUsage> = emptyList(),
    val models: List<ModelUsage> = emptyList(),
)

/** Last path segment of a cwd, for both separators. */
fun projectName(cwd: String?): String =
    cwd
        ?.trimEnd('/', '\\')
        ?.substringAfterLast('/')
        ?.substringAfterLast('\\')
        ?.ifBlank { null } ?: "?"
