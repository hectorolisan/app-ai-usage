package dev.hectorolisan.aiusage.desktop

import dev.hectorolisan.aiusage.DASHBOARD_PATH
import dev.hectorolisan.aiusage.Dashboard
import dev.hectorolisan.aiusage.SYNC_PORT
import dev.hectorolisan.aiusage.SyncKeys
import dev.hectorolisan.aiusage.encodeDashboard
import dev.hectorolisan.aiusage.isAuthorized
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.origin
import io.ktor.server.response.respondBytes
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap

fun newToken(): String = ByteArray(8).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }

/** LAN IPv4 address the phone can reach: the one used for outbound traffic, so virtual adapters are skipped. */
fun lanAddress(): String? =
    runCatching {
        DatagramSocket().use {
            it.connect(InetAddress.getByName("8.8.8.8"), 53)
            (it.localAddress as? Inet4Address)?.takeIf { a -> a.isSiteLocalAddress }?.hostAddress
        }
    }.getOrNull() ?: fallbackAddress()

private fun fallbackAddress(): String? =
    runCatching {
        NetworkInterface
            .getNetworkInterfaces()
            .toList()
            .filter { it.isUp && !it.isLoopback && !it.isVirtual }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .filter { it.isSiteLocalAddress }
            .map { it.hostAddress }
            .minByOrNull { if (it.startsWith("192.168.")) 0 else 1 }
    }.getOrNull()

/** Blocks an address for [windowMs] after [max] wrong codes. */
class AuthThrottle(
    private val max: Int = 10,
    private val windowMs: Long = 60_000,
) {
    private val failures = ConcurrentHashMap<String, Pair<Long, Int>>()

    fun blocked(
        ip: String,
        now: Long,
    ): Boolean {
        val (start, count) = failures[ip] ?: return false
        if (now - start > windowMs) failures.remove(ip)
        return now - start <= windowMs && count >= max
    }

    fun fail(
        ip: String,
        now: Long,
    ) {
        failures.compute(ip) { _, f ->
            if (f == null || now - f.first > windowMs) now to 1 else f.first to f.second + 1
        }
    }

    fun reset(ip: String) {
        failures.remove(ip)
    }
}

/** Serves the current [Dashboard] sealed with keys derived from the pairing code (read on every request). */
class SyncServer(
    private val token: () -> String,
    private val dashboard: () -> Dashboard,
    private val port: Int = SYNC_PORT,
) {
    private var server: EmbeddedServer<*, *>? = null
    private val throttle = AuthThrottle()

    @Volatile private var cached: Pair<String, SyncKeys>? = null

    private fun keys(): SyncKeys {
        val t = token()
        cached?.let { (k, v) -> if (k == t) return v }
        return SyncKeys.derive(t).also { cached = t to it }
    }

    fun start() {
        server =
            embeddedServer(CIO, port = port, host = "0.0.0.0") {
                routing {
                    get("/health") { call.respondText("ok") }
                    get(DASHBOARD_PATH) {
                        val ip = call.request.origin.remoteHost
                        val now = System.currentTimeMillis()
                        when {
                            throttle.blocked(ip, now) -> {
                                call.respondText("too many attempts", status = HttpStatusCode.TooManyRequests)
                            }

                            token().isEmpty() ||
                                !isAuthorized(call.request.headers[HttpHeaders.Authorization], keys().auth) -> {
                                throttle.fail(ip, now)
                                System.err.println("Sync: rejected code from $ip")
                                call.respondText("unauthorized", status = HttpStatusCode.Unauthorized)
                            }

                            else -> {
                                throttle.reset(ip)
                                call
                                    .respondBytes(
                                        keys().seal(encodeDashboard(dashboard())),
                                        ContentType.Application.OctetStream,
                                    )
                            }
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
