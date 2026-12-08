package dev.hectorolisan.aiusage

import kotlinx.serialization.json.Json

const val SYNC_PORT = 47821
const val DASHBOARD_PATH = "/api/dashboard"
const val HOST_KEY = "host"
const val TOKEN_KEY = "token"
const val SYNC_KEY = "sync"

val SyncJson = Json { ignoreUnknownKeys = true }

fun encodeDashboard(d: Dashboard): String = SyncJson.encodeToString(Dashboard.serializer(), d)

fun decodeDashboard(body: String): Dashboard = SyncJson.decodeFromString(Dashboard.serializer(), body)

/** Constant-time check of an `Authorization: Bearer <token>` header. */
fun isAuthorized(
    header: String?,
    token: String,
): Boolean {
    val given = header?.removePrefix("Bearer ")?.trim() ?: return false
    if (given.length != token.length || token.isEmpty()) return false
    var diff = 0
    for (i in token.indices) diff = diff or (given[i].code xor token[i].code)
    return diff == 0
}

/** "192.168.1.5" or "192.168.1.5:47821" → base URL. */
fun syncUrl(host: String): String {
    val h = host.trim().removePrefix("http://").trimEnd('/')
    return "http://" + if (h.contains(':')) h else "$h:$SYNC_PORT"
}

/** Pairing code shown on desktop: hex, grouped for reading aloud. */
fun formatCode(token: String): String = token.chunked(4).joinToString(" ")

fun normalizeCode(input: String): String = input.filter { it.isLetterOrDigit() }.lowercase()
