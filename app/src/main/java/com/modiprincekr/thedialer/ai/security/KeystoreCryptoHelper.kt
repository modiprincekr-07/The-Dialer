package com.modiprincekr.thedialer.ai.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed local encryption helper using AndroidKeyStore AES-256-GCM.
 *
 * Zero external crypto dependencies (`security-crypto` deprecated library intentionally avoided).
 * Every operation fails safely via [runCatching] so keystore quirks or OEM updates never lock
 * the user out or wipe legacy plaintext credentials before verified round-trip migration.
 */
object KeystoreCryptoHelper {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "thedialer_local_master_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_LENGTH_BYTES = 12
    private const val TAG_LENGTH_BITS = 128
    private const val PREFIX_V1 = "enc_v1:"

    fun isEncrypted(stored: String?): Boolean =
        stored != null && stored.startsWith(PREFIX_V1)

    fun encryptString(plain: String): String? {
        if (plain.isEmpty()) return ""
        val encrypted = encryptBytes(plain.toByteArray(Charsets.UTF_8)) ?: return null
        return PREFIX_V1 + Base64.encodeToString(encrypted, Base64.NO_WRAP)
    }

    fun decryptOrPlaintext(stored: String?): String? {
        if (stored == null) return null
        if (stored.isEmpty()) return ""
        if (!isEncrypted(stored)) return stored
        val payload = runCatching {
            Base64.decode(stored.removePrefix(PREFIX_V1), Base64.NO_WRAP)
        }.getOrNull() ?: return null
        val decrypted = decryptBytes(payload) ?: return null
        return String(decrypted, Charsets.UTF_8)
    }

    fun encryptBytes(plain: ByteArray): ByteArray? = runCatching {
        val key = getOrCreateSecretKey() ?: return@runCatching null
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        if (iv == null || iv.size != IV_LENGTH_BYTES) return@runCatching null
        val cipherBytes = cipher.doFinal(plain)
        ByteArray(IV_LENGTH_BYTES + cipherBytes.size).also { out ->
            System.arraycopy(iv, 0, out, 0, IV_LENGTH_BYTES)
            System.arraycopy(cipherBytes, 0, out, IV_LENGTH_BYTES, cipherBytes.size)
        }
    }.getOrNull()

    fun decryptBytes(payload: ByteArray): ByteArray? {
        if (payload.size <= IV_LENGTH_BYTES) return null
        return runCatching {
            val key = getOrCreateSecretKey() ?: return@runCatching null
            val iv = payload.copyOfRange(0, IV_LENGTH_BYTES)
            val cipherBytes = payload.copyOfRange(IV_LENGTH_BYTES, payload.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
            cipher.doFinal(cipherBytes)
        }.getOrNull()
    }

    fun selfTest(): Boolean = runCatching {
        val probe = "thedialer_ks_probe_ok"
        val enc = encryptString(probe) ?: return@runCatching false
        enc != probe && isEncrypted(enc) && decryptOrPlaintext(enc) == probe
    }.getOrDefault(false)

    @Synchronized
    private fun getOrCreateSecretKey(): SecretKey? = runCatching {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = (ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
        if (existing != null) return@runCatching existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        generator.generateKey()
    }.getOrNull()
}
