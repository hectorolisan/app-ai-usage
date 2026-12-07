package dev.hectorolisan.aiusage.desktop

import dev.hectorolisan.aiusage.usage.Agent
import dev.hectorolisan.aiusage.usage.AgentLimits
import dev.hectorolisan.aiusage.usage.ClaudeLimitsParser
import dev.hectorolisan.aiusage.usage.codexLimits
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermissions
import java.time.Duration

/** claude.ai sign-in stored by the `claude` CLI in `.credentials.json` → `claudeAiOauth`. */
data class ClaudeOAuth(
    val accessToken: String,
    val refreshToken: String?,
    val expiresAt: Long,
    val scopes: List<String>,
    val refreshExpiresAt: Long? = null,
)

data class TokenRefresh(
    val accessToken: String,
    val refreshToken: String?,
    val expiresInSec: Long,
    val refreshExpiresInSec: Long? = null,
)

private fun credentialsFile(claudeDir: File) = File(claudeDir, ".credentials.json")

private fun JsonObject.text(key: String) = (this[key] as? JsonPrimitive)?.content?.ifBlank { null }

fun readClaudeOAuth(claudeDir: File): ClaudeOAuth? =
    runCatching {
        val o = Json.parseToJsonElement(credentialsFile(claudeDir).readText()).jsonObject["claudeAiOauth"]!!.jsonObject
        ClaudeOAuth(
            accessToken = o.text("accessToken") ?: return null,
            refreshToken = o.text("refreshToken"),
            expiresAt = (o["expiresAt"] as? JsonPrimitive)?.longOrNull ?: 0,
            scopes = (o["scopes"] as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty(),
        )
    }.getOrNull()

fun readClaudeToken(claudeDir: File): String? = readClaudeOAuth(claudeDir)?.accessToken

/** Writes the refreshed tokens back, keeping every other field, so the CLI keeps working with them. */
fun saveClaudeOAuth(
    claudeDir: File,
    auth: ClaudeOAuth,
) {
    val file = credentialsFile(claudeDir)
    val root = Json.parseToJsonElement(file.readText()).jsonObject
    val old = root["claudeAiOauth"]?.jsonObject ?: JsonObject(emptyMap())
    val oauth =
        buildJsonObject {
            put("accessToken", auth.accessToken)
            auth.refreshToken?.let { put("refreshToken", it) }
            put("expiresAt", auth.expiresAt)
            auth.refreshExpiresAt?.let { put("refreshTokenExpiresAt", it) }
        }
    val updated = JsonObject(root + ("claudeAiOauth" to JsonObject(old + oauth)))
    val tmp = File(claudeDir, ".credentials.json.tmp").toPath()
    Files.deleteIfExists(tmp)
    // Owner-only before any secret is written; Windows keeps the profile folder ACL.
    if ("posix" in tmp.fileSystem.supportedFileAttributeViews()) {
        Files.createFile(tmp, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))
    }
    Files.writeString(tmp, updated.toString())
    Files.move(tmp, file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
}

fun parseTokenRefresh(body: String): TokenRefresh {
    val o = Json.parseToJsonElement(body).jsonObject
    return TokenRefresh(
        accessToken = o.text("access_token") ?: error("respuesta sin access_token"),
        refreshToken = o.text("refresh_token"),
        expiresInSec = (o["expires_in"] as? JsonPrimitive)?.longOrNull ?: 3600,
        refreshExpiresInSec = (o["refresh_token_expires_in"] as? JsonPrimitive)?.longOrNull,
    )
}

/** Usage limits: Claude from its OAuth usage endpoint (throttled, token auto-refreshed), Codex from the newest rollout. */
class LimitsReader(
    private val dirs: AgentDirs,
    private val minIntervalMs: Long = 180_000,
    private val fetch: (String) -> Pair<Int, String> = ::httpGet,
    private val refresh: (ClaudeOAuth) -> TokenRefresh = ::httpRefresh,
) {
    private var claude = AgentLimits(Agent.Claude)
    private var lastFetch = 0L

    private fun refreshed(
        auth: ClaudeOAuth,
        now: Long,
    ): ClaudeOAuth {
        val r = refresh(auth)
        val next =
            ClaudeOAuth(
                r.accessToken,
                r.refreshToken ?: auth.refreshToken,
                now + r.expiresInSec * 1000,
                auth.scopes,
                r.refreshExpiresInSec?.let { now + it * 1000 },
            )
        saveClaudeOAuth(dirs.claude, next)
        return next
    }

    private fun load(now: Long): AgentLimits {
        var auth =
            readClaudeOAuth(dirs.claude)
                ?: return claude
                    .copy(error = "Sin token de claude.ai: inicia sesión con `claude` → /login en una terminal")
        if (auth.refreshToken != null && auth.expiresAt - now < REFRESH_MARGIN_MS) auth = refreshed(auth, now)
        var (status, body) = fetch(auth.accessToken)
        if (status == 401 && auth.refreshToken != null) {
            auth = refreshed(auth, now)
            fetch(auth.accessToken).let { (s, b) ->
                status = s
                body = b
            }
        }
        return when (status) {
            200 -> AgentLimits(Agent.Claude, ClaudeLimitsParser.parse(body), now)
            401 -> claude.copy(error = "Sesión caducada: vuelve a hacer /login en `claude`")
            429 -> claude.copy(error = "Demasiadas peticiones, reintentando")
            else -> claude.copy(error = "HTTP $status")
        }
    }

    fun claude(now: Long): AgentLimits {
        if (now - lastFetch < minIntervalMs) return claude
        lastFetch = now
        // Fixed text only: exception messages may quote credential JSON or local paths, and this is served on the LAN.
        claude =
            runCatching { load(now) }.getOrElse {
                System.err.println("Limits: Claude update failed: ${it::class.simpleName}")
                claude.copy(error = "No se pudo actualizar los límites")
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
        private const val REFRESH_MARGIN_MS = 5 * 60_000L

        // Same OAuth client and token endpoint as the `claude` CLI.
        private const val TOKEN_URL = "https://platform.claude.com/v1/oauth/token"
        private const val CLIENT_ID = "9d1c250a-e61b-44d9-88ed-5944d1962f5e"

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

        fun httpRefresh(auth: ClaudeOAuth): TokenRefresh {
            val body =
                buildJsonObject {
                    put("grant_type", "refresh_token")
                    put("refresh_token", auth.refreshToken)
                    put("client_id", CLIENT_ID)
                    if (auth.scopes.isNotEmpty()) put("scope", auth.scopes.joinToString(" "))
                }
            val req =
                HttpRequest
                    .newBuilder(URI(TOKEN_URL))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(30))
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                    .build()
            val res = client.send(req, HttpResponse.BodyHandlers.ofString())
            check(res.statusCode() == 200) { "renovación del token HTTP ${res.statusCode()}" }
            return parseTokenRefresh(res.body())
        }
    }
}
