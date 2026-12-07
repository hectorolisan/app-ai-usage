package dev.hectorolisan.aiusage.usage

/**
 * Codex rollouts (`~/.codex/sessions/YYYY/MM/DD/rollout-*.jsonl`).
 * Lines are `{timestamp, type, payload}`; usage comes from `event_msg` / `token_count`
 * (`info.last_token_usage`), model and cwd from the latest `turn_context`.
 */
object CodexParser {
    fun parse(lines: Sequence<String>): List<UsageEvent> {
        val events = mutableListOf<UsageEvent>()
        var sessionId = ""
        var cwd: String? = null
        var model = "codex"
        for (line in lines) {
            val o = parseLine(line) ?: continue
            val payload = o.obj("payload") ?: continue
            when (o.str("type")) {
                "session_meta" -> {
                    sessionId = payload.str("id") ?: sessionId
                    cwd = payload.str("cwd") ?: cwd
                }

                "turn_context" -> {
                    model = payload.str("model") ?: model
                    cwd = payload.str("cwd") ?: cwd
                }

                "event_msg" -> {
                    if (payload.str("type") != "token_count") continue
                    val last = payload.obj("info")?.obj("last_token_usage") ?: continue
                    val ts = parseTime(o.str("timestamp")) ?: continue
                    val cached = last.long("cached_input_tokens")
                    events +=
                        UsageEvent(
                            agent = Agent.Codex,
                            timestamp = ts,
                            model = model,
                            sessionId = sessionId,
                            project = projectName(cwd),
                            tokens =
                                Tokens(
                                    // input_tokens includes the cached part
                                    input = (last.long("input_tokens") - cached).coerceAtLeast(0),
                                    output = last.long("output_tokens"),
                                    cacheRead = cached,
                                    cacheWrite = last.long("cache_write_input_tokens"),
                                ),
                        )
                }
            }
        }
        return events
    }
}
