package com.habitat.companion.v4.core.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.habitat.companion.v4.core.domain.repository.SecretVault
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed AndroidKeyStore AES-256-GCM vault storing the BYOK Gemini API key
 * strictly inside context.noBackupFilesDir (never backed up, never logged, never in prefs).
 */
class LocalSecretVault(context: Context) : SecretVault {
    private val secretFile: File = File(context.applicationContext.noBackupFilesDir, FILE_NAME)

    @Synchronized
    override fun saveApiKey(key: String) {
        val clean = key.trim()
        if (clean.isEmpty()) {
            clearApiKey()
            return
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(clean.toByteArray(Charsets.UTF_8))

        val parent = secretFile.parentFile
        if (parent != null && !parent.exists()) parent.mkdirs()

        val tempFile = File(secretFile.parentFile, "$FILE_NAME.tmp")
        tempFile.outputStream().use { out ->
            out.write(iv.size)
            out.write(iv)
            out.write(ciphertext)
            out.fd.sync()
        }
        if (!tempFile.renameTo(secretFile)) {
            secretFile.writeBytes(byteArrayOf(iv.size.toByte()) + iv + ciphertext)
            tempFile.delete()
        }
    }

    @Synchronized
    override fun readApiKey(): String? {
        if (!secretFile.exists() || !secretFile.isFile) return null
        return runCatching {
            val bytes = secretFile.readBytes()
            if (bytes.size < 2) return null
            val ivSize = bytes[0].toInt() and 0xFF
            if (ivSize !in 12..16 || bytes.size <= 1 + ivSize) return null
            val iv = bytes.copyOfRange(1, 1 + ivSize)
            val ciphertext = bytes.copyOfRange(1 + ivSize, bytes.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8).trim().takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    @Synchronized
    override fun hasApiKey(): Boolean = secretFile.exists() && secretFile.length() > 16

    @Synchronized
    override fun clearApiKey() {
        if (secretFile.exists()) {
            secretFile.delete()
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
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
        private const val KEY_ALIAS = "habitat_gemini_key_v1"
        private const val FILE_NAME = "gemini_key.enc"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
    }
}
