package com.aivo.app.backup

import com.aivo.app.reminders.AivoReminder
import java.util.UUID

data class AivoBackupSettings(
    val language: String,
    val persona: String,
    val theme: String,
    val reminderNotificationsEnabled: Boolean,
    val messagingNotificationsEnabled: Boolean
)

data class AivoBackupBundle(
    val formatVersion: Int,
    val backupId: String,
    val createdAtEpochMillis: Long,
    val reminders: List<AivoReminder>,
    val settings: AivoBackupSettings
) {
    fun validate() {
        require(formatVersion == CURRENT_FORMAT_VERSION) { "Unsupported AIVO backup bundle version." }
        require(runCatching { UUID.fromString(backupId) }.isSuccess) { "Backup ID is invalid." }
        require(createdAtEpochMillis > 0) { "Backup timestamp is invalid." }
        require(reminders.size <= MAX_REMINDERS) { "Backup contains too many reminders." }
        require(reminders.map { it.id }.distinct().size == reminders.size) { "Backup contains duplicate reminder IDs." }
        reminders.forEach { reminder ->
            require(runCatching { UUID.fromString(reminder.id) }.isSuccess) { "Reminder ID is invalid." }
            require(reminder.title.isNotBlank() && reminder.title.length <= 120) { "Reminder title is invalid." }
            require(reminder.dueAtEpochMillis > 0) { "Reminder due time is invalid." }
            require(reminder.recurrence in setOf("none", "daily", "weekly")) { "Reminder recurrence is invalid." }
            require(!reminder.isCompleted || (reminder.completedAtEpochMillis ?: 0L) > 0) {
                "Completed reminder timestamp is invalid."
            }
        }
        require(settings.language in setOf("en", "ur", "hi")) { "Backup language is invalid." }
        require(settings.persona in setOf("male", "female")) { "Backup persona is invalid." }
        require(settings.theme in setOf("dark", "light")) { "Backup theme is invalid." }
    }

    companion object {
        const val CURRENT_FORMAT_VERSION = 1
        const val MAX_REMINDERS = 500
    }
}
