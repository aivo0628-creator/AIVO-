package com.aivo.app.documents

import android.content.Context
import com.aivo.app.security.AndroidKeystoreStorage
import com.aivo.shared.documents.DocumentLibraryStore
import com.aivo.shared.documents.DocumentMetadata
import com.aivo.shared.documents.DocumentSearchQuery
import com.aivo.shared.storage.SecretAlias
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/**
 * Account-scoped encrypted document index. Only metadata and the persisted SAF URI
 * are stored here; document bytes and extracted text are never copied into preferences.
 */
class AndroidEncryptedDocumentLibraryStore(
    context: Context,
    private val secureStorage: AndroidKeystoreStorage = AndroidKeystoreStorage(context)
) : DocumentLibraryStore {
    private val gson = Gson()
    private val indexType = object : TypeToken<DocumentIndex>() {}.type

    @Synchronized
    override fun list(accountId: String, limit: Int): List<DocumentMetadata> {
        require(limit in 1..200) { "Document list limit must be between 1 and 200." }
        return readIndex(accountId).documents
            .sortedByDescending { it.importedAtEpochMillis }
            .take(limit)
    }

    @Synchronized
    override fun find(accountId: String, documentId: String): DocumentMetadata? {
        require(documentId.isNotBlank()) { "Document ID must not be blank." }
        return readIndex(accountId).documents.firstOrNull { it.id == documentId }
    }

    @Synchronized
    override fun search(accountId: String, query: DocumentSearchQuery): List<DocumentMetadata> {
        val needle = query.text.trim()
        return readIndex(accountId).documents
            .filter { it.displayName.contains(needle, ignoreCase = true) || it.mimeType.contains(needle, ignoreCase = true) }
            .sortedByDescending { it.importedAtEpochMillis }
            .take(query.limit)
    }

    @Synchronized
    override fun upsert(accountId: String, document: DocumentMetadata) {
        require(accountId.isNotBlank()) { "Account ID must not be blank." }
        require(document.accountId == accountId) { "Document account does not match the selected account." }
        val current = readIndex(accountId)
        val exists = current.documents.any { it.id == document.id }
        require(exists || current.documents.size < MAX_DOCUMENTS_PER_ACCOUNT) {
            "Document library limit reached; delete an item before importing another."
        }
        val updated = current.documents.filterNot { it.id == document.id } + document
        writeIndex(accountId, DocumentIndex(updated))
    }

    @Synchronized
    override fun delete(accountId: String, documentId: String) {
        require(documentId.isNotBlank()) { "Document ID must not be blank." }
        val current = readIndex(accountId)
        val updated = current.documents.filterNot { it.id == documentId }
        if (updated.size != current.documents.size) writeIndex(accountId, DocumentIndex(updated))
    }

    private fun readIndex(accountId: String): DocumentIndex {
        require(accountId.isNotBlank()) { "Account ID must not be blank." }
        val bytes = secureStorage.read(aliasFor(accountId)) ?: return DocumentIndex()
        require(bytes.size <= MAX_INDEX_BYTES) { "Encrypted document index exceeds its size limit." }
        return try {
            gson.fromJson<DocumentIndex>(String(bytes, StandardCharsets.UTF_8), indexType) ?: DocumentIndex()
        } catch (error: RuntimeException) {
            throw IllegalStateException("Encrypted document index could not be decoded.", error)
        }
    }

    private fun writeIndex(accountId: String, index: DocumentIndex) {
        val bytes = gson.toJson(index).toByteArray(StandardCharsets.UTF_8)
        require(bytes.size <= MAX_INDEX_BYTES) { "Document index exceeds its encrypted storage limit." }
        secureStorage.write(aliasFor(accountId), bytes)
    }

    private fun aliasFor(accountId: String): SecretAlias {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(accountId.toByteArray(StandardCharsets.UTF_8))
            .take(16)
            .joinToString("") { "%02x".format(it) }
        return SecretAlias.from("document-index-$digest")
    }

    private data class DocumentIndex(val documents: List<DocumentMetadata> = emptyList())

    private companion object {
        const val MAX_DOCUMENTS_PER_ACCOUNT = 1_000
        const val MAX_INDEX_BYTES = 2 * 1024 * 1024
    }
}
