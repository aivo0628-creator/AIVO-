package com.aivo.app.recovery

import androidx.test.platform.app.InstrumentationRegistry
import com.aivo.shared.recovery.AivoFailureCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AivoSelfHealingRepositoryTest {
    @Test
    fun storesOnlyEncryptedRecoveryCodesAndTimestamps() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val before = AivoSelfHealingRepository.load(context).size
        AivoSelfHealingRepository.record(context, AivoFailureCategory.NETWORK_UNAVAILABLE)
        val events = AivoSelfHealingRepository.load(context)
        assertEquals((before + 1).coerceAtMost(200), events.size)
        assertEquals(AivoFailureCategory.NETWORK_UNAVAILABLE, events.last().category)

        val preferences = context.getSharedPreferences("aivo_encrypted_secrets", android.content.Context.MODE_PRIVATE)
        val storedValues = preferences.all.values.joinToString("|")
        assertFalse(storedValues.contains("NETWORK_UNAVAILABLE"))
    }
}
