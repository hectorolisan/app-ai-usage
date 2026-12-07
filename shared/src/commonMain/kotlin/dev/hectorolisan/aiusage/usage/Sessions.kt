package dev.hectorolisan.aiusage.usage

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

@Serializable
enum class AgentState(
    val label: String,
) {
    Thinking("Pensando"),
    Working("Usando herramienta"),
    Waiting("Esperando permiso"),
    Done("Terminado"),
    Idle("Inactivo"),
}

/** What a transcript says about its session, without time-based adjustments. */
@Serializable
data class SessionSnapshot(
    val agent: Agent,
    val sessionId: String,
    val project: String,
    val model: String,
    val lastActivity: Long,
    val state: AgentState,
    val tool: String? = null,
    val title: String? = null,
    val tokens: Tokens = Tokens(),
)

const val WAITING_AFTER_MS = 30_000L
const val LIVE_FOR_MS = 10 * 60_000L

/** Snapshot adjusted to [now]: a tool pending too long likely waits for approval; old sessions go idle. */
fun SessionSnapshot.at(now: Long): SessionSnapshot {
    val age = now - lastActivity
    return when {
        age > LIVE_FOR_MS -> {
            copy(state = AgentState.Idle)
        }

        state == AgentState.Working && agent == Agent.Claude && age > WAITING_AFTER_MS -> {
            copy(
                state = AgentState.Waiting,
            )
        }

        else -> {
            this
        }
    }
}

/** Sessions active in the last [LIVE_FOR_MS], most recent first. */
fun liveSessions(
    snapshots: List<SessionSnapshot>,
    now: Long,
): List<SessionSnapshot> =
    snapshots
        .map { it.at(now) }
        .filter { it.state != AgentState.Idle }
        .sortedByDescending { it.lastActivity }

private val LOCAL_COMMAND = Regex("""^\s*<(command-name|local-command-)""")

/** Slash commands run locally (`/login`, `/list-agents`…) and their meta lines never reach the model. */
private fun isLocalCommand(o: JsonObject): Boolean {
    if (o.str("type") != "user") return false
    if (o.str("isMeta") == "true") return true
    val content = o.obj("message")?.get("content") ?: return false
    val text =
        (content as? JsonPrimitive)?.content
            ?: (content as? JsonArray)
                ?.firstNotNullOfOrNull { runCatching { it.jsonObject.str("text") }.getOrNull() }
    return text != null && LOCAL_COMMAND.containsMatchIn(text)
}

object ClaudeSession {
    fun snapshot(lines: List<String>): SessionSnapshot? {
        var state: AgentState? = null
        var tool: String? = null
        var last = 0L
        var sessionId = ""
        var project = "?"
        var model = ""
        var title: String? = null
        for (line in lines) {
            val o = parseLine(line) ?: continue
            when (o.str("type")) {
                "custom-title" -> {
                    title = o.str("customTitle") ?: title
                }

                "user", "assistant" -> {
                    if (o.str("isSidechain") == "true" || isLocalCommand(o)) continue
                    val ts = parseTime(o.str("timestamp")) ?: continue
                    last = maxOf(last, ts)
                    sessionId = o.str("sessionId") ?: sessionId
                    project = o.str("cwd")?.let(::projectName) ?: project
                    val msg = o.obj("message") ?: continue
                    val content = msg["content"] as? JsonArray
                    val kinds = content?.mapNotNull { runCatching { it.jsonObject }.getOrNull() }.orEmpty()
                    if (o.str("type") == "user") {
                        state = AgentState.Thinking
                        tool = null
                    } else {
                        msg.str("model")?.takeUnless { it.startsWith("<") }?.let { model = it }
                        val toolUse = kinds.lastOrNull { it.str("type") == "tool_use" }
                        when {
                            toolUse != null -> {
                                state = AgentState.Working
                                tool = toolUse.str("name")
                            }

                            msg.str("stop_reason") == "end_turn" -> {
                                state = AgentState.Done
                                tool = null
                            }

                            else -> {
                                state = AgentState.Thinking
                            }
                        }
                    }
                }
            }
        }
        val s = state ?: return null
        val tokens = ClaudeParser.parse(lines.asSequence()).fold(Tokens()) { a, e -> a + e.tokens }
        return SessionSnapshot(Agent.Claude, sessionId, project, model, last, s, tool, title, tokens)
    }
}

object CodexSession {
    fun snapshot(lines: List<String>): SessionSnapshot? {
        var state: AgentState? = null
        var tool: String? = null
        var last = 0L
        for (line in lines) {
            val o = parseLine(line) ?: continue
            val payload = o.obj("payload") ?: continue
            val ts = parseTime(o.str("timestamp")) ?: continue
            val next =
                when (o.str("type") to payload.str("type")) {
                    "event_msg" to "turn_started", "event_msg" to "task_started", "event_msg" to "user_message" -> {
                        AgentState.Thinking
                    }

                    "event_msg" to "exec_approval_request", "event_msg" to "apply_patch_approval_request",
                    "event_msg" to "request_user_input",
                    -> {
                        AgentState.Waiting
                    }

                    "event_msg" to "turn_complete", "event_msg" to "task_complete" -> {
                        AgentState.Done
                    }

                    "response_item" to "function_call", "response_item" to "custom_tool_call",
                    "response_item" to "local_shell_call",
                    -> {
                        AgentState.Working
                    }

                    "response_item" to "function_call_output", "response_item" to "reasoning" -> {
                        AgentState.Thinking
                    }

                    else -> {
                        null
                    }
                } ?: continue
            state = next
            tool = if (next == AgentState.Working) payload.str("name") ?: "shell" else null
            last = maxOf(last, ts)
        }
        val s = state ?: return null
        val events = CodexParser.parse(lines.asSequence())
        val meta = lines.firstNotNullOfOrNull { l -> parseLine(l)?.takeIf { it.str("type") == "session_meta" } }
        val sessionId = meta?.obj("payload")?.str("id") ?: events.lastOrNull()?.sessionId ?: ""
        return SessionSnapshot(
            agent = Agent.Codex,
            sessionId = sessionId,
            project = events.lastOrNull()?.project ?: projectName(meta?.obj("payload")?.str("cwd")),
            model = events.lastOrNull()?.model ?: "",
            lastActivity = last,
            state = s,
            tool = tool,
            tokens = events.fold(Tokens()) { a, e -> a + e.tokens },
        )
    }
}
