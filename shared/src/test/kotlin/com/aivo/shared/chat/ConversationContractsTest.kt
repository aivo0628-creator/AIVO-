package com.aivo.shared.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ConversationContractsTest {
    @Test
    fun conversationSummaryValidatesTimestampsAndCounts() {
        val item = ConversationSummary("c-1", "AIVO chat", 100, 120, messageCount = 3)
        assertEquals(3, item.messageCount)
    }

    @Test
    fun searchQueryAcceptsBoundedLimit() {
        assertEquals(25, ConversationSearchQuery("hello", 25).limit)
    }

    @Test
    fun searchQueryCanBeEmptyForRecentConversationListing() {
        assertEquals("", ConversationSearchQuery("").text)
    }

    @Test
    fun deliveryStatusesCoverOfflineAndFailureStates() {
        assertEquals(
            listOf("PENDING", "SENT", "DELIVERED", "FAILED"),
            MessageDeliveryStatus.values().map { it.name }
        )
    }

    @Test
    fun conversationStatusSupportsArchiving() {
        assertEquals(2, ConversationStatus.values().size)
    }

    @Test
    fun rejectsUnboundedSearchLimit() {
        assertThrows(IllegalArgumentException::class.java) {
            ConversationSearchQuery("history", 201)
        }
    }

    @Test
    fun rejectsTimestampBeforeCreation() {
        assertThrows(IllegalArgumentException::class.java) {
            ConversationSummary("c-2", "Invalid", 100, 99)
        }
    }
}
