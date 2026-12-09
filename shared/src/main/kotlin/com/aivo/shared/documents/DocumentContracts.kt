package com.aivo.shared.documents

enum class DocumentFormat(val mimeTypes: Set<String>, val extensions: Set<String>) {
    PDF(setOf("application/pdf"), setOf("pdf")),
    DOCX(setOf("application/vnd.openxmlformats-officedocument.wordprocessingml.document"), setOf("docx")),
    TXT(setOf("text/plain"), setOf("txt")),
    MARKDOWN(setOf("text/markdown", "text/plain"), setOf("md", "markdown")),
    CSV(setOf("text/csv", "text/plain"), setOf("csv")),
    IMAGE(setOf("image/jpeg", "image/png", "image/webp"), setOf("jpg", "jpeg", "png", "webp"));

    companion object {
        fun fromMimeType(value: String?): DocumentFormat? {
            val normalized = value?.substringBefore(';')?.trim()?.lowercase() ?: return null
            return entries.firstOrNull { normalized in it.mimeTypes }
        }

        fun fromFileName(value: String): DocumentFormat? {
            val extension = value.substringAfterLast('.', "").lowercase()
            return entries.firstOrNull { extension in it.extensions }
        }
    }
}

enum class DocumentProcessingState {
    IMPORTED,
    QUEUED,
    PROCESSING,
    READY,
    UNSUPPORTED,
    FAILED
}

data class DocumentMetadata(
    val id: String,
    val accountId: String,
    val displayName: String,
    val mimeType: String,
    val format: DocumentFormat,
    val sizeBytes: Long,
    val importedAtEpochMillis: Long,
    val modifiedAtEpochMillis: Long? = null,
    val processingState: DocumentProcessingState = DocumentProcessingState.IMPORTED,
    val contentSha256: String? = null,
    val contentUri: String? = null
) {
    init {
        require(id.isNotBlank() && id.length <= 128) { "Document ID must contain 1–128 characters." }
        require(accountId.isNotBlank() && accountId.length <= 128) { "Account ID must contain 1–128 characters." }
        require(displayName.isNotBlank() && displayName.length <= 255) { "Document name must contain 1–255 characters." }
        require(mimeType.isNotBlank() && mimeType.length <= 128) { "MIME type must contain 1–128 characters." }
        require(sizeBytes in 0..(100L * 1024 * 1024)) { "Document size must not exceed 100 MiB." }
        require(importedAtEpochMillis >= 0) { "Import timestamp must not be negative." }
        require(modifiedAtEpochMillis == null || modifiedAtEpochMillis >= 0) { "Modified timestamp must not be negative." }
        require(contentSha256 == null || contentSha256.matches(Regex("[a-fA-F0-9]{64}"))) { "Content hash must be SHA-256 hex." }
        require(contentUri == null || (contentUri.length <= 2_048 && contentUri.startsWith("content://"))) { "Document URI must be a bounded SAF content URI." }
    }
}

data class DocumentSearchQuery(val text: String, val limit: Int = 50) {
    init {
        require(text.isNotBlank() && text.length <= 500) { "Document search query must contain 1–500 characters." }
        require(limit in 1..200) { "Document search limit must be between 1 and 200." }
    }
}

data class DocumentCitation(val documentId: String, val page: Int? = null, val excerpt: String? = null) {
    init {
        require(documentId.isNotBlank() && documentId.length <= 128) { "Citation document ID is invalid." }
        require(page == null || page >= 1) { "Citation page numbers start at 1." }
        require(excerpt == null || excerpt.length <= 1_000) { "Citation excerpt must not exceed 1,000 characters." }
    }
}

data class DocumentSummary(
    val documentId: String,
    val summary: String,
    val citations: List<DocumentCitation>,
    val generatedAtEpochMillis: Long
) {
    init {
        require(documentId.isNotBlank() && documentId.length <= 128) { "Summary document ID is invalid." }
        require(summary.isNotBlank() && summary.length <= 20_000) { "Document summary must contain 1–20,000 characters." }
        require(citations.size <= 100) { "A summary cannot contain more than 100 citations." }
        require(generatedAtEpochMillis >= 0) { "Summary timestamp must not be negative." }
        require(citations.all { it.documentId == documentId }) { "Summary citations must refer to the summarized document." }
    }
}

/**
 * Metadata-only index. Implementations must scope every operation to accountId,
 * protect metadata at rest, and never persist extracted private document text
 * outside an explicitly encrypted content store.
 */
interface DocumentLibraryStore {
    fun list(accountId: String, limit: Int = 50): List<DocumentMetadata>
    fun find(accountId: String, documentId: String): DocumentMetadata?
    fun search(accountId: String, query: DocumentSearchQuery): List<DocumentMetadata>
    fun upsert(accountId: String, document: DocumentMetadata)
    fun delete(accountId: String, documentId: String)
}
