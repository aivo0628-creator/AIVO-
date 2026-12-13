package com.aivo.app.security

import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aivo.shared.storage.SecretAlias
import javax.crypto.AEADBadTagException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AndroidKeystoreStorageTest {
    @Test
    fun encryptsReadsAndDeletesSecretWithoutPersistingPlaintext() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = AndroidKeystoreStorage(context)
        val alias = SecretAlias.from("instrumentation.test.secret")
        val secret = "test-only-aivo-secret".toByteArray()

        storage.delete(alias)
        storage.write(alias, secret)

        assertArrayEquals(secret, storage.read(alias))
        val storedValue = context.getSharedPreferences(
            "aivo_encrypted_secrets",
            Context.MODE_PRIVATE
        ).getString(alias.value, null)
        assertNotNull(storedValue)
        assertNotEquals(Base64.encodeToString(secret, Base64.NO_WRAP), storedValue)
        assertNotEquals(secret.decodeToString(), String(Base64.decode(storedValue!!, Base64.NO_WRAP)))

        storage.delete(alias)
        assertNull(storage.read(alias))
    }
    @Test
    fun rejectsCiphertextTampering() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = AndroidKeystoreStorage(context)
        val alias = SecretAlias.from("instrumentation.test.tampered")
        try {
            storage.delete(alias)
            storage.write(alias, "integrity-protected".toByteArray())
            val preferences = context.getSharedPreferences("aivo_encrypted_secrets", Context.MODE_PRIVATE)
            val encoded = requireNotNull(preferences.getString(alias.value, null))
            val payload = Base64.decode(encoded, Base64.NO_WRAP)
            payload[payload.lastIndex] = (payload.last().toInt() xor 0x01).toByte()
            preferences.edit().putString(alias.value, Base64.encodeToString(payload, Base64.NO_WRAP)).commit()

            assertThrows(AEADBadTagException::class.java) { storage.read(alias) }
        } finally {
            storage.delete(alias)
        }
    }

    @Test
    fun rejectsPayloadShorterThanGcmIvAndAuthenticationTag() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = AndroidKeystoreStorage(context)
        val alias = SecretAlias.from("instrumentation.test.truncated")
        try {
            context.getSharedPreferences("aivo_encrypted_secrets", Context.MODE_PRIVATE)
                .edit()
                .putString(alias.value, Base64.encodeToString(ByteArray(28), Base64.NO_WRAP))
                .commit()

            assertThrows(IllegalStateException::class.java) { storage.read(alias) }
        } finally {
            storage.delete(alias)
        }
    }
}
