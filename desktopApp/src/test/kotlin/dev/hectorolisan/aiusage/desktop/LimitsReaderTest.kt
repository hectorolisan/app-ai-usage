package dev.hectorolisan.aiusage.desktop

import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LimitsReaderTest {
    private fun dirs(): AgentDirs {
        val root = Files.createTempDirectory("limits").toFile()
        return AgentDirs(File(root, "claude").apply { mkdirs() }, File(root, "codex"))
    }

    @Test
    fun claudeThrottlesAndKeepsLastValuesOnError() {
        val d = dirs()
        File(d.claude, ".credentials.json").writeText("""{"claudeAiOauth":{"accessToken":"tok","expiresAt":1}}""")
        var calls = 0
        var status = 200
        val reader =
            LimitsReader(d, minIntervalMs = 1000, fetch = { token ->
                calls++
                assertEquals("tok", token)
                status to """{"five_hour":{"utilization":12}}"""
            })
        assertEquals(
            12.0,
            reader
                .claude(10_000)
                .limits
                .single()
                .percent,
        )
        reader.claude(10_500)
        assertEquals(1, calls)
        status = 401
        val failed = reader.claude(20_000)
        assertNotNull(failed.error)
        assertEquals(12.0, failed.limits.single().percent)
    }

    @Test
    fun claudeWithoutCredentials() {
        val reader = LimitsReader(dirs(), fetch = { error("must not fetch") })
        assertNotNull(reader.claude(1_000_000).error)
        assertNull(readClaudeToken(File("/nope")))
    }

    private fun creds(
        d: AgentDirs,
        expiresAt: Long,
    ) = File(d.claude, ".credentials.json").writeText(
        """{"mcpOAuth":{"x":1},"claudeAiOauth":{"accessToken":"old","refreshToken":"r1",""" +
            """"expiresAt":$expiresAt,"scopes":["user:inference"],"subscriptionType":"team"}}""",
    )

    @Test
    fun refreshesBeforeExpiryAndKeepsOtherFields() {
        val d = dirs()
        creds(d, expiresAt = 1_000_000 + 60_000)
        val tokens = mutableListOf<String>()
        val reader =
            LimitsReader(d, fetch = {
                tokens += it
                200 to """{"five_hour":{"utilization":3}}"""
            }) {
                assertEquals("r1", it.refreshToken)
                assertEquals(listOf("user:inference"), it.scopes)
                TokenRefresh("new", "r2", 3600)
            }
        assertEquals(
            3.0,
            reader
                .claude(1_000_000)
                .limits
                .single()
                .percent,
        )
        assertEquals(listOf("new"), tokens)
        val saved = readClaudeOAuth(d.claude)!!
        assertEquals(ClaudeOAuth("new", "r2", 1_000_000 + 3_600_000, listOf("user:inference")), saved)
        val text = File(d.claude, ".credentials.json").readText()
        assertTrue("mcpOAuth" in text && "subscriptionType" in text)
    }

    @Test
    fun refreshesOn401AndRetries() {
        val d = dirs()
        creds(d, expiresAt = Long.MAX_VALUE)
        var refreshes = 0
        val reader =
            LimitsReader(d, fetch = { if (it == "old") 401 to "" else 200 to """{"seven_day":{"utilization":9}}""" }) {
                refreshes++
                TokenRefresh("new", null, 60)
            }
        assertEquals(
            9.0,
            reader
                .claude(1_000_000)
                .limits
                .single()
                .percent,
        )
        assertEquals(1, refreshes)
        assertEquals("r1", readClaudeOAuth(d.claude)!!.refreshToken)
    }

    @Test
    fun errorNeverQuotesCredentials() {
        val d = dirs()
        creds(d, expiresAt = 0)
        val reader =
            LimitsReader(d, fetch = { 200 to "{}" }) {
                File(d.claude, ".credentials.json").writeText("""{"claudeAiOauth":{"refreshToken":"DUMMYSECRET""")
                TokenRefresh("new", null, 60)
            }
        val error = reader.claude(1_000_000).error!!
        assertTrue("DUMMYSECRET" !in error && d.claude.path !in error)
    }

    @Test
    fun savedCredentialsAreOwnerOnly() {
        val d = dirs()
        creds(d, expiresAt = 0)
        saveClaudeOAuth(d.claude, ClaudeOAuth("a", "b", 1, emptyList()))
        val path = File(d.claude, ".credentials.json").toPath()
        if ("posix" in path.fileSystem.supportedFileAttributeViews()) {
            assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(path)))
        }
        assertEquals("a", readClaudeToken(d.claude))
    }

    @Test
    fun parsesRefreshResponse() {
        assertEquals(
            TokenRefresh("a", "b", 28800, 86400),
            parseTokenRefresh(
                """{"access_token":"a","refresh_token":"b","expires_in":28800,"refresh_token_expires_in":86400}""",
            ),
        )
    }
}
