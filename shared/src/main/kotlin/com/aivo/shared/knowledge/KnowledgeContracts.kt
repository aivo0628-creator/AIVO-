package com.aivo.shared.knowledge

enum class KnowledgeApproval {
    PENDING,
    APPROVED
}

/**
 * A user-owned note. Only APPROVED notes may be included in assistant retrieval.
 * Implementations must encrypt note content at rest and scope every operation by accountId.
 */
data class KnowledgeNote(
    val id: String,
    val accountId: String,
    val title: String,
    val content: String,
    val category: String,
    val tags: Set<String> = emptySet(),
    val approval: KnowledgeApproval = KnowledgeApproval.PENDING,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val approvedAtEpochMillis: Long? = null
) {
    init {
        require(id.isNotBlank() && id.length <= 128) { "Note ID must contain 1–128 characters." }
        require(accountId.isNotBlank() && accountId.length <= 128) { "Account ID must contain 1–128 characters." }
        require(title.isNotBlank() && title.length <= 200) { "Note title must contain 1–200 characters." }
        require(content.isNotBlank() && content.length <= MAX_NOTE_CONTENT_CHARS) {
            "Note content must contain 1–20,000 characters."
        }
        require(category.isNotBlank() && category.length <= 80) { "Category must contain 1–80 characters." }
        require(tags.size <= 30 && tags.all { it.isNotBlank() && it.length <= 40 }) {
            "A note may have up to 30 non-empty tags of at most 40 characters."
        }
        require(createdAtEpochMillis >= 0 && updatedAtEpochMillis >= createdAtEpochMillis) {
            "Note timestamps are invalid."
        }
        require(
            if (approval == KnowledgeApproval.APPROVED) approvedAtEpochMillis != null &&
                approvedAtEpochMillis >= createdAtEpochMillis &&
                approvedAtEpochMillis <= updatedAtEpochMillis
            else approvedAtEpochMillis == null
        ) { "Approval timestamp must match the note approval state." }
    }

    companion object {
        const val MAX_NOTE_CONTENT_CHARS = 20_000
    }
}

data class KnowledgeSearchQuery(
    val text: String,
    val limit: Int = 20,
    val approvedOnly: Boolean = false
) {
    init {
        require(text.isNotBlank() && text.length <= 300) { "Search text must contain 1–300 characters." }
        require(limit in 1..100) { "Search limit must be between 1 and 100." }
    }
}

data class KnowledgeRetrievalRequest(
    val accountId: String,
    val query: String,
    val maxNotes: Int = 5,
    val maxContextChars: Int = 8_000
) {
    init {
        require(accountId.isNotBlank() && accountId.length <= 128) { "Account ID is invalid." }
        require(query.isNotBlank() && query.length <= 500) { "Retrieval query must contain 1–500 characters." }
        require(maxNotes in 1..20) { "Retrieval note limit must be between 1 and 20." }
        require(maxContextChars in 500..20_000) { "Retrieval context limit must be between 500 and 20,000 characters." }
    }
}

data class KnowledgeContext(
    val notes: List<KnowledgeNote>,
    val contextText: String
) {
    init {
        require(notes.size <= 20) { "Knowledge context contains too many notes." }
        require(notes.all { it.approval == KnowledgeApproval.APPROVED }) {
            "Unapproved notes cannot enter assistant context."
        }
        require(contextText.length <= 20_000) { "Knowledge context exceeds its maximum size." }
    }
}

/** Account-scoped library port. Export returns only notes belonging to the requested account. */
interface KnowledgeLibraryStore {
    fun list(accountId: String, limit: Int = 100): List<KnowledgeNote>
    fun find(accountId: String, noteId: String): KnowledgeNote?
    fun search(accountId: String, query: KnowledgeSearchQuery): List<KnowledgeNote>
    fun upsert(accountId: String, note: KnowledgeNote)
    fun approve(accountId: String, noteId: String, approvedAtEpochMillis: Long): KnowledgeNote?
    fun delete(accountId: String, noteId: String)
    fun exportApproved(accountId: String, limit: Int = 100): List<KnowledgeNote>
}

/** Deterministic, bounded context assembly; unapproved notes are always excluded. */
object KnowledgeContextBuilder {
    fun build(
        request: KnowledgeRetrievalRequest,
        candidates: List<KnowledgeNote>
    ): KnowledgeContext {
        val terms = request.query.lowercase().split(Regex("\\s+")).filter { it.length >= 2 }.distinct()
        val ranked = candidates.asSequence()
            .filter { it.accountId == request.accountId && it.approval == KnowledgeApproval.APPROVED }
            .map { note ->
                val searchable = listOf(note.title, note.content, note.category, note.tags.joinToString(" "))
                    .joinToString(" ").lowercase()
                val score = terms.count { searchable.contains(it) }
                note to score
            }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<KnowledgeNote, Int>> { it.second }
                .thenByDescending { it.first.updatedAtEpochMillis })
            .take(request.maxNotes)
            .map { it.first }
            .toList()

        val selected = mutableListOf<KnowledgeNote>()
        val chunks = mutableListOf<String>()
        var used = 0
        for (note in ranked) {
            val chunk = "[${note.category}] ${note.title}\n${note.content}"
            val separator = if (chunks.isEmpty()) 0 else 2
            if (used + separator + chunk.length > request.maxContextChars) continue
            selected += note
            chunks += chunk
            used += separator + chunk.length
        }
        return KnowledgeContext(selected, chunks.joinToString("\n\n"))
    }
}
