package dev.hectorolisan.aiusage

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Keys derived from the pairing code. The code never travels: requests carry [auth] and
 * responses are AES-GCM sealed, so a LAN sniffer gets neither the code nor the dashboard.
 */
class SyncKeys private constructor(
    val auth: String,
    private val enc: SecretKeySpec,
) {
    fun seal(plain: String): ByteArray {
        val nonce = ByteArray(NONCE).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance(AES).apply { init(Cipher.ENCRYPT_MODE, enc, GCMParameterSpec(TAG_BITS, nonce)) }
        return nonce + cipher.doFinal(plain.encodeToByteArray())
    }

    /** Throws if the data was not sealed with the same code or was tampered with. */
    fun open(sealed: ByteArray): String {
        require(sealed.size > NONCE) { "short payload" }
        val cipher =
            Cipher.getInstance(AES).apply {
                init(Cipher.DECRYPT_MODE, enc, GCMParameterSpec(TAG_BITS, sealed, 0, NONCE))
            }
        return cipher.doFinal(sealed, NONCE, sealed.size - NONCE).decodeToString()
    }

    companion object {
        private const val AES = "AES/GCM/NoPadding"
        private const val NONCE = 12
        private const val TAG_BITS = 128

        // Slow derivation so a captured payload can't be brute-forced offline against the 64-bit code.
        private const val ITERATIONS = 100_000

        fun derive(token: String): SyncKeys {
            val spec = PBEKeySpec(token.toCharArray(), "ai-usage-sync-v1".encodeToByteArray(), ITERATIONS, 512)
            val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            val auth = bytes.copyOfRange(0, 32).joinToString("") { "%02x".format(it) }
            return SyncKeys(auth, SecretKeySpec(bytes.copyOfRange(32, 64), "AES"))
        }
    }
}
