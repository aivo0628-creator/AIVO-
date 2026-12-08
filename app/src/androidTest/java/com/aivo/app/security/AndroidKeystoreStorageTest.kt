package com.aivo.app.security

import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aivo.shared.storage.SecretAlias
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNotEquals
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
        assertNotEquals(Base64.encodeToString(secret, Base64.NO_WRAP), storedValue)
        assertNull(storedValue?.let { String(Base64.decode(it, Base64.NO_WRAP)) }
            ?.takeIf { it == secret.decodeToString() })

        storage.delete(alias)
        assertNull(storage.read(alias))
    }
}
