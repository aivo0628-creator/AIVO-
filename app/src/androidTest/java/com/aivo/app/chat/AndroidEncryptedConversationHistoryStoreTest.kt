package com.aivo.app.chat

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aivo.app.security.AndroidKeystoreStorage
import com.aivo.shared.chat.AivoLocale
import com.aivo.shared.chat.ChatMessage
import com.aivo.shared.chat.ConversationSearchQuery
import com.aivo.shared.chat.ConversationStatus
import com.aivo.shared.chat.ConversationSummary
import com.aivo.shared.chat.MessageRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue\nimport org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class AndroidEncryptedConversationHistoryStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val storage = AndroidKeystoreStorage(context)
    private val store = AndroidEncryptedConversationHistoryStore(context, storage)

    @Test
    fun persistsEncryptedHistoryAndScopesItToAccount() {
        val suffix = UUID.randomUUID().toString()
        val accountA = "account-a-$suffix"
        val accountB = "account-b-$suffix"
        val conversationId = "conversation-$suffix"
        val secretText = "private-chat-content-$suffix"
        val summary = ConversationSummary(
            id = conversationId,
            title = "Private title $suffix",
            createdAtEpochMillis = 100,
            updatedAtEpochMillis = 200,
            status = ConversationStatus.ACTIVE,
            messageCount = 1
        )
        val message = ChatMessage(
            id = "message-$suffix",
            role = MessageRole.USER,
            content = secretText,
            createdAtEpochMillis = 150,
            locale = AivoLocale.ENGLISH
        )

        assertThrows(IllegalArgumentException::class.java) {\n            store.save(accountA, summary.copy(messageCount = 2), listOf(message))\n        }\n        assertTrue(store.list(accountA).isEmpty())\n\n        store.save(accountA, summary, listOf(message))

        assertEquals(listOf(summary), store.list(accountA))
        assertEquals(listOf(message), store.find(accountA, conversationId))
        assertTrue(store.search(accountA, ConversationSearchQuery(secretText)).isNotEmpty())
        assertTrue(store.find(accountB, conversationId).isEmpty())
        assertTrue(store.list(accountB).isEmpty())
        assertTrue(store.export(accountA, conversationId).contains(secretText))

        val preferenceValues = context.getSharedPreferences(
            "aivo_encrypted_secrets",
            Context.MODE_PRIVATE
        ).all.values
        assertFalse(preferenceValues.any { it.toString().contains(secretText) })
        assertFalse(preferenceValues.any { it.toString().contains(summary.title) })

        store.delete(accountA, conversationId)
        assertTrue(store.find(accountA, conversationId).isEmpty())
    }
}
