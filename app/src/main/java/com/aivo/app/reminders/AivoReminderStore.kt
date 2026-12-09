package com.aivo.app.reminders

import android.content.Context
import com.aivo.app.security.AndroidKeystoreStorage
import com.aivo.shared.storage.SecretAlias
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class AivoReminder(
    val id: String,
    val title: String,
    val dueAtEpochMillis: Long,
    val recurrence: String = "none",
    val isCompleted: Boolean = false,
    val completedAtEpochMillis: Long? = null
)

class AivoReminderStore(context: Context) {
    private val secureStorage = AndroidKeystoreStorage(context.applicationContext)
    private val alias = SecretAlias.from("aivo.reminders.v1")
    private val gson = Gson()
    private val listType = object : TypeToken<List<AivoReminder>>() {}.type

    @Synchronized
    fun load(): List<AivoReminder> {
        val bytes = secureStorage.read(alias) ?: return emptyList()
        return try {
            gson.fromJson<List<AivoReminder>>(String(bytes, Charsets.UTF_8), listType) ?: emptyList()
        } catch (error: Exception) {
            throw IllegalStateException("Encrypted reminder data could not be read.", error)
        } finally {
            bytes.fill(0)
        }
    }

    @Synchronized
    fun save(reminders: List<AivoReminder>) {
        require(reminders.size <= MAX_REMINDERS) { "AIVO supports up to $MAX_REMINDERS reminders." }
        val bytes = gson.toJson(reminders).toByteArray(Charsets.UTF_8)
        try {
            secureStorage.write(alias, bytes)
        } finally {
            bytes.fill(0)
        }
    }

    companion object {
        const val MAX_REMINDERS = 500
    }
}
