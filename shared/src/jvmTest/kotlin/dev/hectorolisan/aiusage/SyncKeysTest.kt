package dev.hectorolisan.aiusage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals

class SyncKeysTest {
    private val keys = SyncKeys.derive("0123456789abcdef")

    @Test
    fun sealsAndOpens() {
        val sealed = keys.seal("hola")
        assertFalse(sealed.decodeToString().contains("hola"))
        assertEquals("hola", SyncKeys.derive("0123456789abcdef").open(sealed))
    }

    @Test
    fun authIsStableAndHidesCode() {
        assertEquals(keys.auth, SyncKeys.derive("0123456789abcdef").auth)
        assertNotEquals(keys.auth, SyncKeys.derive("0123456789abcdee").auth)
        assertFalse(keys.auth.contains("0123456789abcdef"))
    }

    @Test
    fun rejectsWrongCodeAndTampering() {
        val sealed = keys.seal("hola")
        assertFailsWith<Exception> { SyncKeys.derive("fedcba9876543210").open(sealed) }
        sealed[sealed.lastIndex] = (sealed.last() + 1).toByte()
        assertFailsWith<Exception> { keys.open(sealed) }
    }
}
