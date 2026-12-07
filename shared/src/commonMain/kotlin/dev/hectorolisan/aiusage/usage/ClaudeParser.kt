package dev.hectorolisan.aiusage.usage

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.time.Instant

internal val json = Json { ignoreUnknownKeys = true }

internal fun JsonObject.str(key: String) = this[key]?.let { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull() }

internal fun JsonObject.long(key: String) =
    this[key]?.let { runCatching { it.jsonPrimitive.longOrNull }.getOrNull() } ?: 0L

internal fun JsonObject.obj(key: String) = this[key]?.let { runCatching { it.jsonObject }.getOrNull() }

internal fun parseLine(line: String): JsonObject? =
    if (line.isBlank()) null else runCatching { json.parseToJsonElement(line).jsonObject }.getOrNull()

internal fun parseTime(iso: String?): Long? =
    iso?.let { runCatching { Instant.parse(it).toEpochMilliseconds() }.getOrNull() }

/**
 * Claude Code transcripts (`~/.claude/projects/<project>/<session>.jsonl`).
 * One API response is split in several `assistant` lines with the same `message.id` + `requestId`;
 * the last one wins.
 */
object ClaudeParser {
    fun parse(lines: Sequence<String>): List<UsageEvent> {
        val byKey = LinkedHashMap<String, UsageEvent>()
        for (line in lines) {
            if (!line.contains("\"usage\"")) continue
            val o = parseLine(line) ?: continue
            if (o.str("type") != "assistant") continue
            val msg = o.obj("message") ?: continue
            val usage = msg.obj("usage") ?: continue
            val model = msg.str("model") ?: continue
            if (model.startsWith("<")) continue
            val ts = parseTime(o.str("timestamp")) ?: continue
            val key = "${msg.str("id")}:${o.str("requestId")}"
            byKey[key] =
                UsageEvent(
                    agent = Agent.Claude,
                    timestamp = ts,
                    model = model,
                    sessionId = o.str("sessionId") ?: "",
                    project = projectName(o.str("cwd")),
                    tokens =
                        Tokens(
                            input = usage.long("input_tokens"),
                            output = usage.long("output_tokens"),
                            cacheRead = usage.long("cache_read_input_tokens"),
                            cacheWrite = usage.long("cache_creation_input_tokens"),
                        ),
                )
        }
        return byKey.values.toList()
    }
}
