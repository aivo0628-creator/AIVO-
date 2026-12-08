package com.aivo.app.security

import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aivo.shared.storage.SecretAlias
import org.junit.Assert.assertArrayEquals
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
}
