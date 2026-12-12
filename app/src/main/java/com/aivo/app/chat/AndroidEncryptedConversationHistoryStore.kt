package com.aivo.app.chat

import android.content.Context
import com.aivo.app.security.AndroidKeystoreStorage
import com.aivo.shared.chat.ChatMessage
import com.aivo.shared.chat.ConversationHistoryStore
import com.aivo.shared.chat.ConversationSearchQuery
import com.aivo.shared.chat.ConversationSummary
import com.aivo.shared.storage.SecretAlias
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/**
 * Account-scoped chat history encrypted as a single AES-GCM payload by Android Keystore.
 *
 * Preference keys reveal only a one-way account digest. Conversation titles, message
 * content, attachments and timestamps are all inside the authenticated ciphertext.
 * This adapter is intentionally synchronous; callers should invoke it off the main thread.
 */
class AndroidEncryptedConversationHistoryStore(
    context: Context,
    private val secureStorage: AndroidKeystoreStorage = AndroidKeystoreStorage(context)
) : ConversationHistoryStore {
    private val gson = Gson()
    private val accountDataType = object : TypeToken<AccountHistory>() {}.type

    @Synchronized
    override fun list(accountId: String, limit: Int): List<ConversationSummary> {
        require(limit in 1..200) { "List limit must be between 1 and 200." }
        return readAccount(accountId).conversations
            .sortedByDescending { it.summary.updatedAtEpochMillis }
            .take(limit)
            .map { it.summary }
    }

    @Synchronized
    override fun find(accountId: String, conversationId: String): List<ChatMessage> {
        require(conversationId.isNotBlank()) { "Conversation ID must not be blank." }
        return readAccount(accountId).conversations
            .firstOrNull { it.summary.id == conversationId }
            ?.messages
            .orEmpty()
    }

    @Synchronized
    override fun search(
        accountId: String,
        query: ConversationSearchQuery
    ): List<ConversationSummary> {
        val needle = query.text.trim()
        if (needle.isEmpty()) return emptyList()
        return readAccount(accountId).conversations
            .filter { record ->
                record.summary.title.contains(needle, ignoreCase = true) ||
                    record.messages.any { it.content.contains(needle, ignoreCase = true) }
            }
            .sortedByDescending { it.summary.updatedAtEpochMillis }
            .take(query.limit)
            .map { it.summary }
    }

    @Synchronized
    override fun save(
        accountId: String,
        conversation: ConversationSummary,
        messages: List<ChatMessage>
    ) {
        require(accountId.isNotBlank()) { "Account ID must not be blank." }
        require(messages.size <= MAX_MESSAGES_PER_CONVERSATION) {
            "Conversation exceeds the local history message limit."
        }
        require(conversation.messageCount == messages.size) {
            "Conversation message count must match the supplied message list."
        }
        require(messages.map { it.id }.distinct().size == messages.size) {
            "Message IDs must be unique within a conversation."
        }
        val history = readAccount(accountId)
        val alreadyExists = history.conversations.any { it.summary.id == conversation.id }
        require(alreadyExists || history.conversations.size < MAX_CONVERSATIONS_PER_ACCOUNT) {
            "Account has reached the local conversation limit; delete a conversation before adding another."
        }
        val record = StoredConversation(conversation, messages.toList())
        val updated = history.conversations
            .filterNot { it.summary.id == conversation.id }
            .plus(record)
            .sortedByDescending { it.summary.updatedAtEpochMillis }
        writeAccount(accountId, AccountHistory(updated))
    }

    @Synchronized
    override fun delete(accountId: String, conversationId: String) {
        require(conversationId.isNotBlank()) { "Conversation ID must not be blank." }
        val history = readAccount(accountId)
        val remaining = history.conversations.filterNot { it.summary.id == conversationId }
        if (remaining.size != history.conversations.size) {
            writeAccount(accountId, AccountHistory(remaining))
        }
    }

    @Synchronized
    override fun export(accountId: String, conversationId: String): String {
        require(conversationId.isNotBlank()) { "Conversation ID must not be blank." }
        val record = readAccount(accountId).conversations
            .firstOrNull { it.summary.id == conversationId }
            ?: throw NoSuchElementException("Conversation was not found for this account.")
        return gson.toJson(record)
    }

    private fun readAccount(accountId: String): AccountHistory {
        require(accountId.isNotBlank()) { "Account ID must not be blank." }
        val bytes = secureStorage.read(aliasFor(accountId)) ?: return AccountHistory()
        return try {
            gson.fromJson<AccountHistory>(String(bytes, StandardCharsets.UTF_8), accountDataType)
                ?: AccountHistory()
        } catch (error: RuntimeException) {
            throw IllegalStateException("Encrypted conversation history could not be decoded.", error)
        }
    }

    private fun writeAccount(accountId: String, history: AccountHistory) {
        val json = gson.toJson(history)
        secureStorage.write(
            aliasFor(accountId),
            json.toByteArray(StandardCharsets.UTF_8)
        )
    }

    private fun aliasFor(accountId: String): SecretAlias {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(accountId.toByteArray(StandardCharsets.UTF_8))
            .take(16)
            .joinToString("") { "%02x".format(it) }
        return SecretAlias.from("chat-history-$digest")
    }

    private data class AccountHistory(
        val conversations: List<StoredConversation> = emptyList()
    )

    private data class StoredConversation(
        val summary: ConversationSummary,
        val messages: List<ChatMessage>
    )

    private companion object {
        const val MAX_CONVERSATIONS_PER_ACCOUNT = 500
        const val MAX_MESSAGES_PER_CONVERSATION = 10_000
        const val MAX_ACCOUNT_PAYLOAD_BYTES = 10 * 1024 * 1024
    }
}
