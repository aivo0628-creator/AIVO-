package com.aivo.app.workspace

import android.content.Context
import com.aivo.app.security.AndroidKeystoreStorage
import com.aivo.shared.storage.SecretAlias
import com.aivo.shared.workspace.WorkspaceExecutionEvent
import com.aivo.shared.workspace.WorkspaceTaskRepository
import com.aivo.shared.workspace.WorkspaceTaskSnapshot
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/** Encrypted, account-isolated local task and execution-event repository. */
class AndroidEncryptedWorkspaceTaskRepository(
    context: Context,
    private val secureStorage: AndroidKeystoreStorage = AndroidKeystoreStorage(context)
) : WorkspaceTaskRepository {
    private val gson = Gson()
    private val indexType = object : TypeToken<WorkspaceIndex>() {}.type

    @Synchronized
    override fun get(accountId: String, taskId: String): WorkspaceTaskSnapshot? {
        require(taskId.isNotBlank()) { "Task ID must not be blank." }
        return read(accountId).tasks.firstOrNull { it.taskId == taskId }
    }

    @Synchronized
    override fun list(accountId: String, limit: Int): List<WorkspaceTaskSnapshot> {
        require(limit in 1..100) { "Task list limit must be between 1 and 100." }
        return read(accountId).tasks.sortedByDescending { it.updatedAtEpochMillis }.take(limit)
    }

    @Synchronized
    override fun save(snapshot: WorkspaceTaskSnapshot) {
        val current = read(snapshot.accountId)
        val existing = current.tasks.firstOrNull { it.taskId == snapshot.taskId }
        require(existing != null || current.tasks.size < MAX_TASKS) {
            "Task workspace limit reached; remove an old task before adding another."
        }
        val lastRecorded = current.events.filter { it.taskId == snapshot.taskId }
            .maxOfOrNull { it.sequence } ?: 0L
        require(snapshot.lastEventSequence >= maxOf(existing?.lastEventSequence ?: 0L, lastRecorded)) {
            "Task event sequence cannot move backwards."
        }
        write(snapshot.accountId, current.copy(
            tasks = current.tasks.filterNot { it.taskId == snapshot.taskId } + snapshot
        ))
    }

    @Synchronized
    override fun appendEvent(accountId: String, event: WorkspaceExecutionEvent) {
        val current = read(accountId)
        val task = current.tasks.firstOrNull { it.taskId == event.taskId }
            ?: throw IllegalArgumentException("Task does not exist in this account.")
        val history = current.events.filter { it.taskId == event.taskId }
        require(event.sequence > maxOf(task.lastEventSequence, history.maxOfOrNull { it.sequence } ?: 0L)) {
            "Execution event sequence must increase monotonically."
        }
        require(current.events.none { it.eventId == event.eventId }) { "Execution event ID already exists." }
        val updatedTask = task.copy(
            lastEventSequence = event.sequence,
            updatedAtEpochMillis = maxOf(task.updatedAtEpochMillis, event.createdAtEpochMillis)
        )
        val updatedEvents = (current.events + event).takeLast(MAX_EVENTS_PER_ACCOUNT)
        write(accountId, current.copy(
            tasks = current.tasks.map { if (it.taskId == event.taskId) updatedTask else it },
            events = updatedEvents
        ))
    }

    @Synchronized
    override fun events(accountId: String, taskId: String, afterSequence: Long, limit: Int): List<WorkspaceExecutionEvent> {
        require(taskId.isNotBlank()) { "Task ID must not be blank." }
        require(afterSequence >= 0) { "Event cursor cannot be negative." }
        require(limit in 1..200) { "Event limit must be between 1 and 200." }
        return read(accountId).events.asSequence()
            .filter { it.taskId == taskId && it.sequence > afterSequence }
            .sortedBy { it.sequence }
            .take(limit)
            .toList()
    }

    private fun read(accountId: String): WorkspaceIndex {
        require(accountId.isNotBlank() && accountId.length <= 128) { "Account ID is invalid." }
        val bytes = secureStorage.read(aliasFor(accountId)) ?: return WorkspaceIndex()
        require(bytes.size <= MAX_INDEX_BYTES) { "Encrypted task workspace exceeds its size limit." }
        return try {
            gson.fromJson<WorkspaceIndex>(String(bytes, StandardCharsets.UTF_8), indexType) ?: WorkspaceIndex()
        } catch (error: RuntimeException) {
            throw IllegalStateException("Encrypted task workspace could not be decoded.", error)
        }.also { index ->
            require(index.tasks.size <= MAX_TASKS && index.events.size <= MAX_EVENTS_PER_ACCOUNT) {
                "Task workspace exceeds its record limits."
            }
            require(index.tasks.all { it.accountId == accountId }) { "Task workspace account mismatch." }
        }
    }

    private fun write(accountId: String, index: WorkspaceIndex) {
        require(index.tasks.size <= MAX_TASKS && index.events.size <= MAX_EVENTS_PER_ACCOUNT) {
            "Task workspace record limit reached."
        }
        val bytes = gson.toJson(index).toByteArray(StandardCharsets.UTF_8)
        require(bytes.size <= MAX_INDEX_BYTES) { "Task workspace exceeds its encrypted storage limit." }
        secureStorage.write(aliasFor(accountId), bytes)
    }

    private fun aliasFor(accountId: String): SecretAlias {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(accountId.toByteArray(StandardCharsets.UTF_8))
            .take(16)
            .joinToString("") { "%02x".format(it) }
        return SecretAlias.from("workspace-index-$digest")
    }

    private data class WorkspaceIndex(
        val tasks: List<WorkspaceTaskSnapshot> = emptyList(),
        val events: List<WorkspaceExecutionEvent> = emptyList()
    )

    private companion object {
        const val MAX_TASKS = 100
        const val MAX_EVENTS_PER_ACCOUNT = 500
        const val MAX_INDEX_BYTES = 2 * 1024 * 1024
    }
}
