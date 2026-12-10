package com.aivo.app.knowledge

import android.content.Context
import com.aivo.app.security.AndroidKeystoreStorage
import com.aivo.shared.knowledge.KnowledgeApproval
import com.aivo.shared.knowledge.KnowledgeLibraryStore
import com.aivo.shared.knowledge.KnowledgeNote
import com.aivo.shared.knowledge.KnowledgeSearchQuery
import com.aivo.shared.storage.SecretAlias
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/** AES-GCM encrypted, account-isolated knowledge note repository. */
class AndroidEncryptedKnowledgeLibraryStore(
    context: Context,
    private val secureStorage: AndroidKeystoreStorage = AndroidKeystoreStorage(context)
) : KnowledgeLibraryStore {
    private val gson = Gson()
    private val indexType = object : TypeToken<KnowledgeIndex>() {}.type

    @Synchronized
    override fun list(accountId: String, limit: Int): List<KnowledgeNote> {
        require(limit in 1..100) { "Knowledge list limit must be between 1 and 100." }
        return read(accountId).notes.sortedByDescending { it.updatedAtEpochMillis }.take(limit)
    }

    @Synchronized
    override fun find(accountId: String, noteId: String): KnowledgeNote? {
        require(noteId.isNotBlank()) { "Note ID must not be blank." }
        return read(accountId).notes.firstOrNull { it.id == noteId }
    }

    @Synchronized
    override fun search(accountId: String, query: KnowledgeSearchQuery): List<KnowledgeNote> {
        val needle = query.text.trim()
        return read(accountId).notes.asSequence()
            .filter { !query.approvedOnly || it.approval == KnowledgeApproval.APPROVED }
            .filter {
                listOf(it.title, it.content, it.category, it.tags.joinToString(" "))
                    .any { field -> field.contains(needle, ignoreCase = true) }
            }
            .sortedByDescending { it.updatedAtEpochMillis }
            .take(query.limit)
            .toList()
    }

    @Synchronized
    override fun upsert(accountId: String, note: KnowledgeNote) {
        require(accountId.isNotBlank() && note.accountId == accountId) {
            "Knowledge note account does not match the selected account."
        }
        val current = read(accountId)
        val existing = current.notes.firstOrNull { it.id == note.id }
        require(existing != null || current.notes.size < MAX_NOTES) {
            "Knowledge library limit reached; delete a note before adding another."
        }
        val contentChanged = existing != null && (
            existing.title != note.title || existing.content != note.content ||
                existing.category != note.category || existing.tags != note.tags
            )
        val safeNote = if (contentChanged && existing?.approval == KnowledgeApproval.APPROVED) {
            note.copy(approval = KnowledgeApproval.PENDING, approvedAtEpochMillis = null)
        } else note
        write(accountId, KnowledgeIndex(current.notes.filterNot { it.id == note.id } + safeNote))
    }

    @Synchronized
    override fun approve(accountId: String, noteId: String, approvedAtEpochMillis: Long): KnowledgeNote? {
        require(approvedAtEpochMillis >= 0) { "Approval time must not be negative." }
        val current = read(accountId)
        val target = current.notes.firstOrNull { it.id == noteId } ?: return null
        val approved = target.copy(
            approval = KnowledgeApproval.APPROVED,
            updatedAtEpochMillis = maxOf(target.updatedAtEpochMillis, approvedAtEpochMillis),
            approvedAtEpochMillis = maxOf(target.createdAtEpochMillis, approvedAtEpochMillis)
        )
        write(accountId, KnowledgeIndex(current.notes.map { if (it.id == noteId) approved else it }))
        return approved
    }

    @Synchronized
    override fun delete(accountId: String, noteId: String) {
        require(noteId.isNotBlank()) { "Note ID must not be blank." }
        val current = read(accountId)
        val remaining = current.notes.filterNot { it.id == noteId }
        if (remaining.size != current.notes.size) write(accountId, KnowledgeIndex(remaining))
    }

    @Synchronized
    override fun exportApproved(accountId: String, limit: Int): List<KnowledgeNote> {
        require(limit in 1..100) { "Export limit must be between 1 and 100." }
        return read(accountId).notes
            .filter { it.approval == KnowledgeApproval.APPROVED }
            .sortedByDescending { it.updatedAtEpochMillis }
            .take(limit)
    }

    private fun read(accountId: String): KnowledgeIndex {
        require(accountId.isNotBlank() && accountId.length <= 128) { "Account ID is invalid." }
        val bytes = secureStorage.read(aliasFor(accountId)) ?: return KnowledgeIndex()
        require(bytes.size <= MAX_INDEX_BYTES) { "Encrypted knowledge index exceeds its size limit." }
        return try {
            gson.fromJson<KnowledgeIndex>(String(bytes, StandardCharsets.UTF_8), indexType)
                ?: KnowledgeIndex()
        } catch (error: RuntimeException) {
            throw IllegalStateException("Encrypted knowledge index could not be decoded.", error)
        }.also { index ->
            require(index.notes.size <= MAX_NOTES) { "Knowledge index contains too many notes." }
            require(index.notes.all { it.accountId == accountId }) { "Knowledge index account mismatch." }
        }
    }

    private fun write(accountId: String, index: KnowledgeIndex) {
        require(index.notes.size <= MAX_NOTES) { "Knowledge library limit reached." }
        val bytes = gson.toJson(index).toByteArray(StandardCharsets.UTF_8)
        require(bytes.size <= MAX_INDEX_BYTES) { "Knowledge index exceeds its encrypted storage limit." }
        secureStorage.write(aliasFor(accountId), bytes)
    }

    private fun aliasFor(accountId: String): SecretAlias {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(accountId.toByteArray(StandardCharsets.UTF_8))
            .take(16)
            .joinToString("") { "%02x".format(it) }
        return SecretAlias.from("knowledge-index-$digest")
    }

    private data class KnowledgeIndex(val notes: List<KnowledgeNote> = emptyList())

    private companion object {
        const val MAX_NOTES = 500
        const val MAX_INDEX_BYTES = 2 * 1024 * 1024
    }
}
