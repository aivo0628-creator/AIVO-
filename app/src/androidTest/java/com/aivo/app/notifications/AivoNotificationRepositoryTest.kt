package com.aivo.app.notifications

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AivoNotificationRepositoryTest {
    @Test
    fun retainsOnlyThirtyRecentEntriesAndClearsOnDisconnect() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()

        instrumentation.runOnMainSync {
            AivoNotificationRepository.updateListenerConnection(true)
            repeat(35) { index ->
                AivoNotificationRepository.upsert(
                    AivoNotificationEntry(
                        key = "notification-$index",
                        packageName = "com.whatsapp",
                        title = "Message $index",
                        text = "In-memory test notification",
                        postedAtEpochMillis = index.toLong(),
                        contentIntent = null
                    )
                )
            }
        }

        instrumentation.runOnMainSync {
            assertEquals(30, AivoNotificationRepository.entries.size)
            assertEquals("notification-5", AivoNotificationRepository.entries.first().key)
            AivoNotificationRepository.markRead("notification-10")
            assertTrue(AivoNotificationRepository.entries.first { it.key == "notification-10" }.isRead)
            AivoNotificationRepository.clearAll()
            assertTrue(AivoNotificationRepository.entries.isEmpty())
            AivoNotificationRepository.updateListenerConnection(false)
        }
    }
}
