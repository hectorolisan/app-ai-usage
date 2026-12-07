package dev.hectorolisan.aiusage.desktop

import dev.hectorolisan.aiusage.usage.Agent
import dev.hectorolisan.aiusage.usage.AgentLimits
import dev.hectorolisan.aiusage.usage.ClaudeLimitsParser
import dev.hectorolisan.aiusage.usage.codexLimits
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/** Access token of the claude.ai sign-in (`claudeAiOauth.accessToken`); never refreshed here. */
fun readClaudeToken(claudeDir: File): String? =
    runCatching {
        val root = Json.parseToJsonElement(File(claudeDir, ".credentials.json").readText()).jsonObject
        root["claudeAiOauth"]
            ?.jsonObject
            ?.get("accessToken")
            ?.jsonPrimitive
            ?.content
            ?.ifBlank { null }
    }.getOrNull()

/** Usage limits: Claude from its OAuth usage endpoint (throttled), Codex from the newest rollout. */
class LimitsReader(
    private val dirs: AgentDirs,
    private val minIntervalMs: Long = 180_000,
    private val fetch: (String) -> Pair<Int, String> = ::httpGet,
) {
    private var claude = AgentLimits(Agent.Claude)
    private var lastFetch = 0L

    fun claude(now: Long): AgentLimits {
        if (now - lastFetch < minIntervalMs) return claude
        lastFetch = now
        val token = readClaudeToken(dirs.claude)
        claude =
            if (token == null) {
                claude.copy(error = "Sin token de claude.ai: inicia sesión con `claude` → /login en una terminal")
            } else {
                runCatching {
                    val (status, body) = fetch(token)
                    when {
                        status == 200 -> AgentLimits(Agent.Claude, ClaudeLimitsParser.parse(body), now)
                        status == 401 -> claude.copy(error = "Token caducado: abre Claude Code para renovarlo")
                        status == 429 -> claude.copy(error = "Demasiadas peticiones, reintentando")
                        else -> claude.copy(error = "HTTP $status")
                    }
                }.getOrElse { claude.copy(error = "Sin conexión") }
            }
        return claude
    }

    fun codex(files: List<File>): AgentLimits {
        val newest =
            files
                .sortedByDescending { it.lastModified() }
                .firstNotNullOfOrNull { f -> runCatching { f.useLines { codexLimits(it) } }.getOrNull() }
        return AgentLimits(Agent.Codex, newest?.second.orEmpty(), newest?.first ?: 0)
    }

    companion object {
        private val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()

        fun httpGet(token: String): Pair<Int, String> {
            val req =
                HttpRequest
                    .newBuilder(URI("https://api.anthropic.com/api/oauth/usage"))
                    .header("Authorization", "Bearer $token")
                    .header("anthropic-beta", "oauth-2025-04-20")
                    .timeout(Duration.ofSeconds(15))
                    .GET()
                    .build()
            val res = client.send(req, HttpResponse.BodyHandlers.ofString())
            return res.statusCode() to res.body()
        }
    }
}
