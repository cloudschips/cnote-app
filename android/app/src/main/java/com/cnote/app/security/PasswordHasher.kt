package com.cnote.app.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class SaltedHash(
    val hashBase64: String,
    val saltBase64: String
)

object PasswordHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    fun hashSecret(rawSecret: String): SaltedHash {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val derived = deriveKey(rawSecret, salt)
        return SaltedHash(
            hashBase64 = Base64.getEncoder().encodeToString(derived),
            saltBase64 = Base64.getEncoder().encodeToString(salt)
        )
    }

    fun verifySecret(rawSecret: String, expected: SaltedHash): Boolean {
        val salt = runCatching { Base64.getDecoder().decode(expected.saltBase64) }.getOrNull()
            ?: return false
        val expectedBytes = runCatching { Base64.getDecoder().decode(expected.hashBase64) }.getOrNull()
            ?: return false
        val actualBytes = deriveKey(rawSecret, salt)
        return MessageDigest.isEqual(actualBytes, expectedBytes)
    }

    private fun deriveKey(secret: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(secret.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
