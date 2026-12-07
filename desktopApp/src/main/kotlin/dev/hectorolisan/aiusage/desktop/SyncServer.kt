package dev.hectorolisan.aiusage.desktop

import dev.hectorolisan.aiusage.DASHBOARD_PATH
import dev.hectorolisan.aiusage.Dashboard
import dev.hectorolisan.aiusage.SYNC_PORT
import dev.hectorolisan.aiusage.encodeDashboard
import dev.hectorolisan.aiusage.isAuthorized
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.SecureRandom

fun newToken(): String = ByteArray(8).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }

/** LAN IPv4 addresses the phone can reach. */
fun lanAddresses(): List<String> =
    runCatching {
        NetworkInterface
            .getNetworkInterfaces()
            .toList()
            .filter { it.isUp && !it.isLoopback && !it.isVirtual }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .filter { it.isSiteLocalAddress }
            .map { it.hostAddress }
            .sortedBy { if (it.startsWith("192.168.")) 0 else 1 }
    }.getOrDefault(emptyList())

/** Serves the current [Dashboard] as JSON to paired devices (Bearer token). */
class SyncServer(
    private val token: String,
    private val dashboard: () -> Dashboard,
    private val port: Int = SYNC_PORT,
) {
    private var server: EmbeddedServer<*, *>? = null

    fun start() {
        server =
            embeddedServer(CIO, port = port, host = "0.0.0.0") {
                routing {
                    get("/health") { call.respondText("ok") }
                    get(DASHBOARD_PATH) {
                        if (!isAuthorized(call.request.headers[HttpHeaders.Authorization], token)) {
                            call.respondText("unauthorized", status = HttpStatusCode.Unauthorized)
                        } else {
                            call.respondText(encodeDashboard(dashboard()), ContentType.Application.Json)
                        }
                    }
                }
            }.start(wait = false)
    }

    fun stop() {
        server?.stop(500, 1000)
        server = null
    }
}
