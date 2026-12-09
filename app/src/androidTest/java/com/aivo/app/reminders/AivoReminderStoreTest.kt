package com.aivo.app.reminders

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class AivoReminderStoreTest {
    @Test
    fun savesAndRestoresEncryptedReminderData() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = AivoReminderStore(context)
        val title = "private-reminder-${UUID.randomUUID()}"
        val reminder = AivoReminder(
            id = UUID.randomUUID().toString(),
            title = title,
            dueAtEpochMillis = System.currentTimeMillis() + 60_000L,
            recurrence = "daily"
        )

        store.save(listOf(reminder))

        val restored = store.load()
        assertEquals(listOf(reminder), restored)
        val preferences = context.getSharedPreferences("aivo_encrypted_secrets", android.content.Context.MODE_PRIVATE)
        val persistedValues = preferences.all.values.joinToString("|")
        assertFalse(persistedValues.contains(title))
        assertTrue(persistedValues.isNotBlank())

        store.save(emptyList())
    }

    @Test
    fun enforcesReminderCountLimit() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = AivoReminderStore(context)
        val tooMany = (0..AivoReminderStore.MAX_REMINDERS).map {
            AivoReminder(UUID.randomUUID().toString(), "Task $it", System.currentTimeMillis() + it)
        }
        try {
            store.save(tooMany)
            throw AssertionError("Expected reminder limit validation to fail.")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().contains("supports up to"))
        }
    }
}
