package com.aivo.shared.recovery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AivoSelfHealingEngineTest {
    @Test
    fun networkRetriesUseBoundedExponentialBackoff() {
        assertEquals(1_000L, AivoSelfHealingEngine.plan(AivoFailureCategory.NETWORK_UNAVAILABLE, 0).retryAfterMillis)
        assertEquals(2_000L, AivoSelfHealingEngine.plan(AivoFailureCategory.NETWORK_UNAVAILABLE, 1).retryAfterMillis)
        assertEquals(4_000L, AivoSelfHealingEngine.plan(AivoFailureCategory.NETWORK_UNAVAILABLE, 2).retryAfterMillis)
        val exhausted = AivoSelfHealingEngine.plan(AivoFailureCategory.NETWORK_UNAVAILABLE, 3)
        assertEquals(AivoRecoveryAction.REPORT_ONLY, exhausted.action)
        assertTrue(exhausted.requiresUserAction)
    }

    @Test
    fun encryptedStorageFailuresStopAndPreserveData() {
        listOf(
            AivoFailureCategory.ENCRYPTED_STORAGE_READ_FAILED,
            AivoFailureCategory.ENCRYPTED_STORAGE_WRITE_FAILED,
            AivoFailureCategory.ENCRYPTED_DATA_CORRUPT
        ).forEach { category ->
            val plan = AivoSelfHealingEngine.plan(category, 0)
            assertEquals(AivoRecoveryAction.STOP_AND_PRESERVE_DATA, plan.action)
            assertTrue(plan.preservesUserData)
            assertTrue(plan.requiresUserAction)
        }
    }

    @Test
    fun permissionAndProviderFailuresRequireExplicitUserAction() {
        assertEquals(
            AivoRecoveryAction.OPEN_APP_SETTINGS,
            AivoSelfHealingEngine.plan(AivoFailureCategory.PERMISSION_DENIED, 0).action
        )
        assertEquals(
            AivoRecoveryAction.CONFIGURE_PROVIDER,
            AivoSelfHealingEngine.plan(AivoFailureCategory.BACKEND_NOT_CONFIGURED, 0).action
        )
        assertEquals(
            AivoRecoveryAction.REENTER_BACKUP_PASSPHRASE,
            AivoSelfHealingEngine.plan(AivoFailureCategory.BACKUP_AUTHENTICATION_FAILED, 0).action
        )
    }

    @Test
    fun noPlanDeletesOrOverwritesUserData() {
        AivoFailureCategory.entries.forEach { category ->
            val plan = AivoSelfHealingEngine.plan(category, 0)
            assertTrue(plan.preservesUserData)
            assertFalse(plan.action.name.contains("DELETE"))
            assertFalse(plan.action.name.contains("OVERWRITE"))
        }
    }
}
