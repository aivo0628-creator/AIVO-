package com.aivo.shared.chat

enum class ConversationStatus {
    ACTIVE,
    ARCHIVED
}

enum class MessageDeliveryStatus {
    PENDING,
    SENT,
    DELIVERED,
    FAILED
}

data class ConversationSummary(
    val id: String,
    val title: String,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val status: ConversationStatus = ConversationStatus.ACTIVE,
    val messageCount: Int = 0
) {
    init {
        require(id.isNotBlank()) { "Conversation ID must not be blank." }
        require(title.isNotBlank()) { "Conversation title must not be blank." }
        require(createdAtEpochMillis >= 0) { "Creation timestamp must not be negative." }
        require(updatedAtEpochMillis >= createdAtEpochMillis) {
            "Updated timestamp cannot precede creation timestamp."
        }
        require(messageCount >= 0) { "Message count must not be negative." }
    }
}

data class ConversationSearchQuery(
    val text: String,
    val limit: Int = 50
) {
    init {
        require(limit in 1..200) { "Search limit must be between 1 and 200." }
    }
}

/**
 * Persistence boundary for chat history. Platform implementations must protect
 * private conversation content at rest and enforce account ownership on every call.
 */
interface ConversationHistoryStore {
    fun list(accountId: String, limit: Int = 50): List<ConversationSummary>
    fun find(accountId: String, conversationId: String): List<ChatMessage>
    fun search(accountId: String, query: ConversationSearchQuery): List<ConversationSummary>
    fun save(accountId: String, conversation: ConversationSummary, messages: List<ChatMessage>)
    fun delete(accountId: String, conversationId: String)
    fun export(accountId: String, conversationId: String): String
}
