package dev.hectorolisan.aiusage.usage

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class Limit(
    val label: String,
    val percent: Double,
    val resetsAt: Long? = null,
    val windowMinutes: Long? = null,
)

@Serializable
data class AgentLimits(
    val agent: Agent,
    val limits: List<Limit> = emptyList(),
    val updatedAt: Long = 0,
    val error: String? = null,
)

private fun JsonObject.double(key: String) =
    this[key]?.let { runCatching { it.jsonPrimitive.doubleOrNull }.getOrNull() }

private fun windowLabel(minutes: Long?): String =
    when (minutes) {
        null -> "Límite"
        300L -> "Sesión 5 h"
        10_080L -> "Semanal"
        else -> if (minutes % 1440 == 0L) "${minutes / 1440} d" else "${minutes / 60} h"
    }

/**
 * Response of `GET api.anthropic.com/api/oauth/usage` (undocumented, used by Claude Code `/usage`).
 * New shape: `limits[] {kind, percent, resets_at, scope.model.display_name}`; legacy: `five_hour` / `seven_day`.
 */
object ClaudeLimitsParser {
    fun parse(body: String): List<Limit> {
        val root = parseLine(body.replace('\n', ' ')) ?: return emptyList()
        val list = mutableListOf<Limit>()
        (root["limits"] as? JsonArray)?.forEach { el ->
            val l = runCatching { el.jsonObject }.getOrNull() ?: return@forEach
            val model = l.obj("scope")?.obj("model")?.str("display_name")
            val (label, window) =
                when (val kind = l.str("kind")) {
                    "session" -> "Sesión 5 h" to 300L
                    "weekly_all" -> "Semanal" to 10_080L
                    "weekly_scoped" -> "Semanal · ${model ?: "modelo"}" to 10_080L
                    else -> (kind ?: "Límite") to null
                }
            list += Limit(label, l.double("percent") ?: 0.0, parseTime(l.str("resets_at")), window)
        }
        if (list.isEmpty()) {
            for ((key, label, window) in listOf(
                Triple("five_hour", "Sesión 5 h", 300L),
                Triple("seven_day", "Semanal", 10_080L),
            )) {
                val o = root.obj(key) ?: continue
                list += Limit(label, o.double("utilization") ?: 0.0, parseTime(o.str("resets_at")), window)
            }
        }
        return list
    }
}

/** Latest `rate_limits` snapshot in a Codex rollout (`primary` / `secondary`, `resets_at` in seconds). */
fun codexLimits(lines: Sequence<String>): Pair<Long, List<Limit>>? {
    var latest: Pair<Long, List<Limit>>? = null
    for (line in lines) {
        if (!line.contains("rate_limits")) continue
        val o = parseLine(line) ?: continue
        val rl = o.obj("payload")?.obj("rate_limits") ?: continue
        val ts = parseTime(o.str("timestamp")) ?: continue
        val limits =
            listOf("primary", "secondary").mapNotNull { key ->
                val w = rl.obj(key) ?: return@mapNotNull null
                val minutes = w["window_minutes"]?.let { runCatching { it.jsonPrimitive.content.toLong() }.getOrNull() }
                val resets =
                    w["resets_at"]?.let {
                        runCatching { it.jsonPrimitive.content.toLong() * 1000 }.getOrNull()
                    }
                Limit(windowLabel(minutes), w.double("used_percent") ?: 0.0, resets, minutes)
            }
        if (limits.isNotEmpty() && ts >= (latest?.first ?: 0)) latest = ts to limits
    }
    return latest
}
