package com.aivo.app.security

import android.content.Context
import com.aivo.shared.storage.SecretAlias
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

enum class AivoSecurityEventType {
    APP_LOCK_ENABLED,
    APP_LOCK_DISABLED,
    REMINDER_NOTIFICATIONS_ENABLED,
    REMINDER_NOTIFICATIONS_DISABLED,
    MESSAGING_NOTIFICATIONS_ENABLED,
    MESSAGING_NOTIFICATIONS_DISABLED,
    LOCK_SCREEN_STATUS_ENABLED,
    LOCK_SCREEN_STATUS_DISABLED,
    HEALTH_CONNECT_READ_PERMISSION_GRANTED,
    CLEANER_FOLDER_ACCESS_GRANTED,
    CLEANER_FILES_DELETED,
    VIDEO_PROJECT_IMPORTED,
    VIDEO_PROJECT_DELETED,
    BACKGROUND_STATUS_STARTED,
    BACKGROUND_STATUS_STOPPED,
    NOTIFICATION_ACCESS_SETTINGS_OPENED
}

data class AivoSecurityAuditEvent(
    val eventId: String,
    val type: AivoSecurityEventType,
    val occurredAtEpochMillis: Long
) {
    init {
        require(eventId.matches(Regex("[a-fA-F0-9-]{16,64}")))
        require(occurredAtEpochMillis > 0)
    }
}

object AivoSecurityAuditLog {
    private const val MAX_EVENTS = 500
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun recordAsync(context: Context, type: AivoSecurityEventType) {
        ioScope.launch { runCatching { record(context.applicationContext, type) } }
    }
    private val gson = Gson()
    private val listType = object : TypeToken<List<AivoSecurityAuditEvent>>() {}.type
    private val alias = SecretAlias.from("aivo.security.audit.v1")

    @Synchronized
    fun record(context: Context, type: AivoSecurityEventType) {
        val events = load(context)
        val updated = (events + AivoSecurityAuditEvent(
            eventId = UUID.randomUUID().toString(),
            type = type,
            occurredAtEpochMillis = System.currentTimeMillis()
        )).takeLast(MAX_EVENTS)
        save(context, updated)
    }

    @Synchronized
    fun load(context: Context): List<AivoSecurityAuditEvent> {
        val bytes = AndroidKeystoreStorage(context.applicationContext).read(alias) ?: return emptyList()
        return try {
            gson.fromJson<List<AivoSecurityAuditEvent>>(String(bytes, Charsets.UTF_8), listType) ?: emptyList()
        } catch (error: Exception) {
            throw IllegalStateException("Encrypted security audit log could not be read.", error)
        } finally {
            bytes.fill(0)
        }
    }

    @Synchronized
    private fun save(context: Context, events: List<AivoSecurityAuditEvent>) {
        require(events.size <= MAX_EVENTS)
        val bytes = gson.toJson(events).toByteArray(Charsets.UTF_8)
        try {
            AndroidKeystoreStorage(context.applicationContext).write(alias, bytes)
        } finally {
            bytes.fill(0)
        }
    }
}
