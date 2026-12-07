package com.aivo.shared.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatContractsTest {
    @Test
    fun supportedLocalesDeclareUrduRightToLeft() {
        assertFalse(AivoLocale.ENGLISH.isRightToLeft)
        assertTrue(AivoLocale.URDU.isRightToLeft)
        assertFalse(AivoLocale.HINDI.isRightToLeft)
        assertEquals("ur", AivoLocale.URDU.languageTag)
    }

    @Test
    fun attachmentOnlyMessageIsValid() {
        val attachment = AttachmentDescriptor("notes.txt", "text/plain", 12)
        val message = ChatMessage("m-1", MessageRole.USER, "", 100, AivoLocale.ENGLISH, listOf(attachment))
        assertEquals(1, message.attachments.size)
    }

    @Test(expected = IllegalArgumentException::class)
    fun attachmentPathSeparatorsAreRejected() {
        AttachmentDescriptor("../secret.txt", "text/plain", 12)
    }

    @Test(expected = IllegalArgumentException::class)
    fun oversizedAttachmentIsRejected() {
        AttachmentDescriptor("large.bin", "application/octet-stream", 100L * 1024 * 1024 + 1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun emptyMessageWithoutAttachmentIsRejected() {
        ChatMessage("m-2", MessageRole.USER, " ", 100, AivoLocale.URDU)
    }

    @Test(expected = IllegalArgumentException::class)
    fun emptyConversationRequestIsRejected() {
        ChatRequest("c-1", emptyList(), AivoLocale.ENGLISH)
    }
}
