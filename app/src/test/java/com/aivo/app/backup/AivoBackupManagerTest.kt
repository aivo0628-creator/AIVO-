package com.aivo.app.backup

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class AivoBackupManagerTest {
    @Test
    fun encryptsAndRestoresPayloadWithUserPassphrase() {
        val payload = """{"backupVersion":1,"reminders":[{"title":"private"}]}""".toByteArray()
        val encrypted = AivoBackupManager.encrypt(payload, "a-long-unique-passphrase".toCharArray())
        assertFalse(encrypted.contentEquals(payload))
        assertArrayEquals(payload, AivoBackupManager.decrypt(encrypted, "a-long-unique-passphrase".toCharArray()))
    }

    @Test
    fun rejectsWrongPassphraseAndModifiedCiphertext() {
        val encrypted = AivoBackupManager.encrypt("sensitive backup".toByteArray(), "correct-horse-battery".toCharArray())
        assertThrows(SecurityException::class.java) {
            AivoBackupManager.decrypt(encrypted, "incorrect-horse-battery".toCharArray())
        }
        val modified = encrypted.copyOf().also { it[it.lastIndex] = (it.last().toInt() xor 1).toByte() }
        assertThrows(SecurityException::class.java) {
            AivoBackupManager.decrypt(modified, "correct-horse-battery".toCharArray())
        }
    }

    @Test
    fun rejectsWeakPassphrasesAndInvalidBackupHeaders() {
        assertThrows(IllegalArgumentException::class.java) {
            AivoBackupManager.encrypt(byteArrayOf(1), "short".toCharArray())
        }
        assertThrows(IllegalArgumentException::class.java) {
            AivoBackupManager.decrypt(byteArrayOf(1, 2, 3), "long-enough-passphrase".toCharArray())
        }
    }
}
