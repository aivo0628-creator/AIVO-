package com.aivo.shared.chat

enum class MessageRole {
    USER,
    ASSISTANT,
    SYSTEM
}

enum class AivoLocale(val languageTag: String, val isRightToLeft: Boolean) {
    ENGLISH("en", false),
    URDU("ur", true),
    HINDI("hi", false)
}

data class AttachmentDescriptor(
    val fileName: String,
    val mediaType: String,
    val sizeBytes: Long
) {
    init {
        require(fileName.isNotBlank()) { "Attachment file name must not be blank." }
        require('/' !in fileName && '\\' !in fileName) { "Attachment file name must not contain path separators." }
        require(mediaType.matches(Regex("[A-Za-z0-9.+-]+/[A-Za-z0-9.+-]+"))) {
            "Attachment media type must be a valid type/subtype value."
        }
        require(sizeBytes in 0..(100L * 1024 * 1024)) { "Attachment exceeds the 100 MiB contract limit." }
    }
}

data class ChatMessage(
    val id: String,
    val role: MessageRole,
    val content: String,
    val createdAtEpochMillis: Long,
    val locale: AivoLocale,
    val attachments: List<AttachmentDescriptor> = emptyList()
) {
    init {
        require(id.isNotBlank()) { "Message ID must not be blank." }
        require(content.isNotBlank() || attachments.isNotEmpty()) {
            "A message must contain text or at least one attachment."
        }
        require(createdAtEpochMillis >= 0) { "Message timestamp must not be negative." }
    }
}

data class ChatRequest(
    val conversationId: String,
    val messages: List<ChatMessage>,
    val locale: AivoLocale
) {
    init {
        require(conversationId.isNotBlank()) { "Conversation ID must not be blank." }
        require(messages.isNotEmpty()) { "A chat request must contain at least one message." }
    }
}
