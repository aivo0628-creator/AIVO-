package com.aivo.app.security

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AivoSecurityAuditLogTest {
    @Test
    fun storesSecurityEventTypesEncryptedWithoutPlaintextEventNames() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        AivoSecurityAuditLog.record(context, AivoSecurityEventType.APP_LOCK_ENABLED)
        AivoSecurityAuditLog.record(context, AivoSecurityEventType.MESSAGING_NOTIFICATIONS_DISABLED)

        val events = AivoSecurityAuditLog.load(context)
        assertEquals(2, events.size)
        assertEquals(AivoSecurityEventType.APP_LOCK_ENABLED, events.first().type)
        assertEquals(AivoSecurityEventType.MESSAGING_NOTIFICATIONS_DISABLED, events.last().type)

        val preferences = context.getSharedPreferences("aivo_encrypted_secrets", android.content.Context.MODE_PRIVATE)
        val storedValues = preferences.all.values.joinToString("|")
        assertFalse(storedValues.contains("APP_LOCK_ENABLED"))
        assertFalse(storedValues.contains("MESSAGING_NOTIFICATIONS_DISABLED"))
    }
}
