package com.cnote.app.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.ByteBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@Serializable
private data class VaultPayload(
    val lockHash: String? = null,
    val lockSalt: String? = null,
    val securityAnswerHash: String? = null,
    val securityAnswerSalt: String? = null
)

/**
 * Encrypts salted credential hashes at rest using an Android Keystore AES-256-GCM key.
 */
class SecurityVault(context: Context) {

    private val vaultFile: File = File(File(context.filesDir, "security").apply { mkdirs() }, "vault.enc")
    private val json = Json { ignoreUnknownKeys = true }

    @Synchronized
    fun saveLockCredential(rawCredential: String) {
        val hashed = PasswordHasher.hashSecret(rawCredential)
        val current = readPayload()
        writePayload(current.copy(lockHash = hashed.hashBase64, lockSalt = hashed.saltBase64))
    }

    @Synchronized
    fun clearLockCredential() {
        val current = readPayload()
        writePayload(current.copy(lockHash = null, lockSalt = null))
    }

    @Synchronized
    fun hasLockCredential(): Boolean {
        val payload = readPayload()
        return !payload.lockHash.isNullOrBlank() && !payload.lockSalt.isNullOrBlank()
    }

    @Synchronized
    fun verifyLockCredential(rawCredential: String): Boolean {
        val payload = readPayload()
        val hash = payload.lockHash ?: return false
        val salt = payload.lockSalt ?: return false
        return PasswordHasher.verifySecret(rawCredential, SaltedHash(hash, salt))
    }

    @Synchronized
    fun saveSecurityAnswer(rawAnswer: String) {
        val normalized = rawAnswer.trim().lowercase()
        val hashed = PasswordHasher.hashSecret(normalized)
        val current = readPayload()
        writePayload(
            current.copy(
                securityAnswerHash = hashed.hashBase64,
                securityAnswerSalt = hashed.saltBase64
            )
        )
    }

    @Synchronized
    fun clearSecurityAnswer() {
        val current = readPayload()
        writePayload(current.copy(securityAnswerHash = null, securityAnswerSalt = null))
    }

    @Synchronized
    fun hasSecurityAnswer(): Boolean {
        val payload = readPayload()
        return !payload.securityAnswerHash.isNullOrBlank() && !payload.securityAnswerSalt.isNullOrBlank()
    }

    @Synchronized
    fun verifySecurityAnswer(rawAnswer: String): Boolean {
        val payload = readPayload()
        val hash = payload.securityAnswerHash ?: return false
        val salt = payload.securityAnswerSalt ?: return false
        return PasswordHasher.verifySecret(rawAnswer.trim().lowercase(), SaltedHash(hash, salt))
    }

    private fun readPayload(): VaultPayload {
        if (!vaultFile.exists()) return VaultPayload()
        return runCatching {
            val bytes = vaultFile.readBytes()
            val buffer = ByteBuffer.wrap(bytes)
            val ivLength = buffer.int
            val iv = ByteArray(ivLength)
            buffer.get(iv)
            val ciphertext = ByteArray(buffer.remaining())
            buffer.get(ciphertext)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            val plaintext = cipher.doFinal(ciphertext)
            json.decodeFromString<VaultPayload>(plaintext.decodeToString())
        }.getOrDefault(VaultPayload())
    }

    private fun writePayload(payload: VaultPayload) {
        val plaintext = json.encodeToString(payload).encodeToByteArray()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)

        val buffer = ByteBuffer.allocate(4 + iv.size + ciphertext.size)
        buffer.putInt(iv.size)
        buffer.put(iv)
        buffer.put(ciphertext)
        vaultFile.writeBytes(buffer.array())
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "cnote_security_vault_aes256"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
    }
}
