package com.aivo.app.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.aivo.shared.storage.SecretAlias
import com.aivo.shared.storage.SecureStorage
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Android implementation of the shared secure-storage port.
 *
 * AES-256-GCM keys are generated and retained by Android Keystore. SharedPreferences
 * contains only Base64-encoded IV+ciphertext; the encryption key is never exported.
 */
class AndroidKeystoreStorage(context: Context) : SecureStorage {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    @Synchronized
    override fun read(alias: SecretAlias): ByteArray? {
        val encoded = preferences.getString(alias.value, null) ?: return null
        val payload = try {
            Base64.decode(encoded, Base64.NO_WRAP)
        } catch (error: IllegalArgumentException) {
            throw IllegalStateException("Stored secret payload is invalid.", error)
        }
        if (payload.size < GCM_IV_LENGTH_BYTES + GCM_TAG_LENGTH_BYTES) {
            throw IllegalStateException("Stored secret payload is truncated.")
        }

        val iv = payload.copyOfRange(0, GCM_IV_LENGTH_BYTES)
        val ciphertext = payload.copyOfRange(GCM_IV_LENGTH_BYTES, payload.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(alias), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    @Synchronized
    override fun write(alias: SecretAlias, secret: ByteArray) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey(alias))
        val encrypted = cipher.doFinal(secret)
        val payload = cipher.iv + encrypted
        val committed = preferences.edit()
            .putString(alias.value, Base64.encodeToString(payload, Base64.NO_WRAP))
            .commit()
        check(committed) { "Unable to persist encrypted secret payload." }
    }

    @Synchronized
    override fun delete(alias: SecretAlias) {
        val committed = preferences.edit().remove(alias.value).commit()
        check(committed) { "Unable to remove encrypted secret payload." }
        val keyStore = loadKeyStore()
        if (keyStore.containsAlias(alias.value)) {
            keyStore.deleteEntry(alias.value)
        }
    }

    private fun getOrCreateKey(alias: SecretAlias): SecretKey {
        val keyStore = loadKeyStore()
        val existing = keyStore.getKey(alias.value, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                alias.value,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun loadKeyStore(): KeyStore =
        KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val PREFERENCES_NAME = "aivo_encrypted_secrets"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_IV_LENGTH_BYTES = 12
        const val GCM_TAG_LENGTH_BITS = 128
        const val GCM_TAG_LENGTH_BYTES = GCM_TAG_LENGTH_BITS / 8
    }
}
