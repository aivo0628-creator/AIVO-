package com.aivo.app.backup

import com.aivo.app.reminders.AivoReminder
import org.junit.Assert.assertThrows
import org.junit.Test
import java.util.UUID

class AivoBackupBundleTest {
    private fun bundle(settings: AivoBackupSettings = AivoBackupSettings("en", "male", "dark", true, true)) =
        AivoBackupBundle(
            formatVersion = 1,
            backupId = UUID.randomUUID().toString(),
            createdAtEpochMillis = 1_000L,
            reminders = listOf(AivoReminder(UUID.randomUUID().toString(), "Pay bill", 5_000L)),
            settings = settings
        )

    @Test
    fun validatesReminderAndPreferenceBackupContents() {
        bundle().validate()
    }

    @Test
    fun rejectsUnsupportedSettingsAndInvalidReminderMetadata() {
        assertThrows(IllegalArgumentException::class.java) {
            bundle(AivoBackupSettings("xx", "male", "dark", true, true)).validate()
        }
        val invalid = bundle().copy(
            reminders = listOf(AivoReminder("bad-id", "", -1L))
        )
        assertThrows(IllegalArgumentException::class.java) { invalid.validate() }
    }
}
