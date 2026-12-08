package com.aivo.shared.storage

/**
 * Validated logical key for a secret stored by a platform secure-storage adapter.
 * The alias is metadata only and must never contain the secret itself.
 */
@JvmInline
value class SecretAlias private constructor(val value: String) {
    companion object {
        fun from(value: String): SecretAlias {
            require(value.matches(Regex("[a-z0-9][a-z0-9._-]{0,63}"))) {
                "Secret alias must be 1–64 lowercase letters, digits, dots, underscores, or hyphens."
            }
            return SecretAlias(value)
        }
    }
}

/**
 * Platform adapter contract. Implementations must use OS-backed secure storage
 * (Android Keystore, Windows Credential Manager/DPAPI, or an equivalent vault).
 * Never implement this contract with plaintext files or source-controlled values.
 */
interface SecureStorage {
    fun read(alias: SecretAlias): ByteArray?
    fun write(alias: SecretAlias, secret: ByteArray)
    fun delete(alias: SecretAlias)
}
