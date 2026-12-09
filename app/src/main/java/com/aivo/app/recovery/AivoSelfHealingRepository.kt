package com.aivo.app.recovery

import android.content.Context
import com.aivo.app.security.AndroidKeystoreStorage
import com.aivo.shared.recovery.AivoFailureCategory
import com.aivo.shared.recovery.AivoRecoveryAction
import com.aivo.shared.recovery.AivoSelfHealingEngine
import com.aivo.shared.storage.SecretAlias
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

data class AivoRecoveryEvent(
    val eventId: String,
    val category: AivoFailureCategory,
    val action: AivoRecoveryAction,
    val retryCount: Int,
    val occurredAtEpochMillis: Long,
    val explanationCode: String
)

object AivoSelfHealingRepository {
    private const val MAX_EVENTS = 200
    private val gson = Gson()
    private val type = object : TypeToken<List<AivoRecoveryEvent>>() {}.type
    private val alias = SecretAlias.from("aivo.self_healing.events.v1")
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun recordAsync(context: Context, category: AivoFailureCategory, retryCount: Int = 0) {
        ioScope.launch { runCatching { record(context.applicationContext, category, retryCount) } }
    }

    @Synchronized
    fun record(context: Context, category: AivoFailureCategory, retryCount: Int = 0) {
        val plan = AivoSelfHealingEngine.plan(category, retryCount)
        val events = load(context)
        val updated = (events + AivoRecoveryEvent(
            eventId = UUID.randomUUID().toString(),
            category = category,
            action = plan.action,
            retryCount = retryCount,
            occurredAtEpochMillis = System.currentTimeMillis(),
            explanationCode = plan.explanationCode
        )).takeLast(MAX_EVENTS)
        save(context, updated)
    }

    @Synchronized
    fun load(context: Context): List<AivoRecoveryEvent> {
        val bytes = AndroidKeystoreStorage(context.applicationContext).read(alias) ?: return emptyList()
        return try {
            gson.fromJson<List<AivoRecoveryEvent>>(String(bytes, Charsets.UTF_8), type) ?: emptyList()
        } finally {
            bytes.fill(0)
        }
    }

    @Synchronized
    private fun save(context: Context, events: List<AivoRecoveryEvent>) {
        val bytes = gson.toJson(events).toByteArray(Charsets.UTF_8)
        try {
            AndroidKeystoreStorage(context.applicationContext).write(alias, bytes)
        } finally {
            bytes.fill(0)
        }
    }
}
