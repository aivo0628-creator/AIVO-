package com.aivo.shared.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SecureStorageTest {
    @Test
    fun acceptsStableSecretAliases() {
        assertEquals("oauth.google.refresh", SecretAlias.from("oauth.google.refresh").value)
    }

    @Test
    fun rejectsBlankAliases() {
        assertThrows(IllegalArgumentException::class.java) { SecretAlias.from("") }
    }

    @Test
    fun rejectsAliasesContainingSecretsOrUnsafeCharacters() {
        assertThrows(IllegalArgumentException::class.java) { SecretAlias.from("OAuth Google Token") }
        assertThrows(IllegalArgumentException::class.java) { SecretAlias.from("../token") }
    }

    @Test
    fun rejectsAliasesLongerThan64Characters() {
        assertThrows(IllegalArgumentException::class.java) { SecretAlias.from("a".repeat(65)) }
    }
}
