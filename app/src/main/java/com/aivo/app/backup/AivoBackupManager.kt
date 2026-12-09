package com.aivo.app.backup

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object AivoBackupManager {
    private val random = SecureRandom()
    private val magic = "AIVOBKP1".toByteArray(Charsets.US_ASCII)
    private const val FORMAT_VERSION = 1
    private const val KDF_ITERATIONS = 310_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val HEADER_BYTES = 8 + 4 + 4 + SALT_BYTES + IV_BYTES
    const val MAX_PASSPHRASE_LENGTH = 128
    const val MIN_PASSPHRASE_LENGTH = 12
    const val MAX_PAYLOAD_BYTES = 50 * 1024 * 1024
    const val MAX_BACKUP_FILE_BYTES = 64 * 1024 * 1024

    fun encrypt(payload: ByteArray, passphrase: CharArray): ByteArray {
        validateInputs(payload, passphrase)
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val header = ByteBuffer.allocate(HEADER_BYTES).order(ByteOrder.BIG_ENDIAN)
            .put(magic)
            .putInt(FORMAT_VERSION)
            .putInt(KDF_ITERATIONS)
            .put(salt)
            .put(iv)
            .array()
        val key = deriveKey(passphrase, salt)
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            cipher.updateAAD(header)
            val ciphertext = cipher.doFinal(payload)
            require(header.size + ciphertext.size <= MAX_BACKUP_FILE_BYTES) { "Encrypted backup exceeds the file size limit." }
            header + ciphertext
        } finally {
            key.encoded.fill(0)
        }
    }

    fun decrypt(backup: ByteArray, passphrase: CharArray): ByteArray {
        require(passphrase.size in MIN_PASSPHRASE_LENGTH..MAX_PASSPHRASE_LENGTH) {
            "Backup passphrase must contain 12–128 characters."
        }
        require(backup.size in (HEADER_BYTES + 16)..MAX_BACKUP_FILE_BYTES) { "Backup file size is invalid." }
        val buffer = ByteBuffer.wrap(backup).order(ByteOrder.BIG_ENDIAN)
        val foundMagic = ByteArray(magic.size)
        buffer.get(foundMagic)
        require(foundMagic.contentEquals(magic)) { "This is not an AIVO backup file." }
        val version = buffer.int
        require(version == FORMAT_VERSION) { "Unsupported AIVO backup version." }
        val iterations = buffer.int
        require(iterations == KDF_ITERATIONS) { "Unsupported backup key-derivation settings." }
        val salt = ByteArray(SALT_BYTES)
        buffer.get(salt)
        val iv = ByteArray(IV_BYTES)
        buffer.get(iv)
        val header = backup.copyOfRange(0, HEADER_BYTES)
        val ciphertext = backup.copyOfRange(HEADER_BYTES, backup.size)
        val key = deriveKey(passphrase, salt)
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            cipher.updateAAD(header)
            cipher.doFinal(ciphertext).also {
                require(it.size <= MAX_PAYLOAD_BYTES) { "Restored backup payload exceeds the supported limit." }
            }
        } catch (error: AEADBadTagException) {
            throw SecurityException("Backup passphrase is incorrect or the backup file was modified.", error)
        } finally {
            key.encoded.fill(0)
        }
    }

    private fun validateInputs(payload: ByteArray, passphrase: CharArray) {
        require(payload.isNotEmpty() && payload.size <= MAX_PAYLOAD_BYTES) { "Backup payload size is invalid." }
        require(passphrase.size in MIN_PASSPHRASE_LENGTH..MAX_PASSPHRASE_LENGTH) {
            "Backup passphrase must contain 12–128 characters."
        }
    }

    private fun deriveKey(passphrase: CharArray, salt: ByteArray): SecretKeySpec {
        val passwordCopy = passphrase.copyOf()
        val spec = PBEKeySpec(passwordCopy, salt, KDF_ITERATIONS, KEY_BITS)
        return try {
            val encoded = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
            SecretKeySpec(encoded, "AES").also { encoded.fill(0) }
        } finally {
            spec.clearPassword()
            passwordCopy.fill('\u0000')
        }
    }
}
