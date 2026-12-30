package pl.pum.topspot.data.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class HashedPassword(
    val hash: String,
    val salt: String
)

/**
 * Lokalne hashowanie haseł algorytmem PBKDF2WithHmacSHA256 z losowym saltem
 */
object PasswordHasher {

    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    private val secureRandom = SecureRandom()
    private val encoder = Base64.getEncoder()
    private val decoder = Base64.getDecoder()

    fun hashPassword(password: String): HashedPassword {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        val hash = pbkdf2(password, salt)
        return HashedPassword(
            hash = encoder.encodeToString(hash),
            salt = encoder.encodeToString(salt)
        )
    }

    fun verifyPassword(password: String, storedHash: String, storedSalt: String): Boolean {
        return try {
            val salt = decoder.decode(storedSalt)
            val expectedHash = decoder.decode(storedHash)
            val actualHash = pbkdf2(password, salt)
            MessageDigest.isEqual(expectedHash, actualHash)
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun pbkdf2(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
