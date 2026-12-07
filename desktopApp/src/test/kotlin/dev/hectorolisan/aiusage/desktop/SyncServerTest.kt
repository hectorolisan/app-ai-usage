package dev.hectorolisan.aiusage.desktop

import dev.hectorolisan.aiusage.DASHBOARD_PATH
import dev.hectorolisan.aiusage.Dashboard
import dev.hectorolisan.aiusage.SyncKeys
import dev.hectorolisan.aiusage.decodeDashboard
import java.net.ServerSocket
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import kotlin.test.Test
import kotlin.test.assertEquals

class SyncServerTest {
    @Test
    fun servesDashboardOnlyWithToken() {
        val port = ServerSocket(0).use { it.localPort }
        var current = "secret"
        val server = SyncServer({ current }, { Dashboard(updatedAt = 42) }, port).apply { start() }
        try {
            val client = HttpClient.newHttpClient()

            fun get(auth: String?): HttpResponse<ByteArray> {
                val b = HttpRequest.newBuilder(URI("http://127.0.0.1:$port$DASHBOARD_PATH"))
                auth?.let { b.header("Authorization", it) }
                return client.send(b.build(), HttpResponse.BodyHandlers.ofByteArray())
            }
            assertEquals(401, get(null).statusCode())
            assertEquals(401, get("Bearer nope").statusCode())
            assertEquals(401, get("Bearer secret").statusCode())
            val secret = SyncKeys.derive("secret")
            val ok = get("Bearer ${secret.auth}")
            assertEquals(200, ok.statusCode())
            assertEquals(42, decodeDashboard(secret.open(ok.body())).updatedAt)
            current = "rotated"
            val rotated = SyncKeys.derive("rotated")
            assertEquals(401, get("Bearer ${secret.auth}").statusCode())
            assertEquals(200, get("Bearer ${rotated.auth}").statusCode())
            repeat(10) { assertEquals(401, get("Bearer nope").statusCode()) }
            assertEquals(429, get("Bearer ${rotated.auth}").statusCode())
        } finally {
            server.stop()
        }
    }

    @Test
    fun throttleBlocksPerAddressAndExpires() {
        val t = AuthThrottle(max = 3, windowMs = 1000)
        repeat(3) { t.fail("a", 0) }
        assert(t.blocked("a", 500))
        assert(!t.blocked("b", 500))
        assert(!t.blocked("a", 1500))
        t.fail("c", 0)
        t.reset("c")
        assert(!t.blocked("c", 0))
    }

    @Test
    fun tokensAreRandomHex() {
        val a = newToken()
        assertEquals(16, a.length)
        assert(a.all { it in "0123456789abcdef" })
        assert(a != newToken())
    }
}
