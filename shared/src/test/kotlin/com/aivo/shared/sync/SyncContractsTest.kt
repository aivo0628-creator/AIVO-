package com.aivo.shared.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class SyncContractsTest {
    private fun event(
        accountId: String = "account-1",
        deviceId: String = UUID.randomUUID().toString(),
        sequence: Long = 2L,
        version: Int = SyncEnvelope.CURRENT_PROTOCOL_VERSION
    ) = SyncEnvelope(
        protocolVersion = version,
        eventId = UUID.randomUUID().toString(),
        idempotencyKey = UUID.randomUUID().toString(),
        accountId = accountId,
        sourceDeviceId = deviceId,
        sequenceNumber = sequence,
        createdAtEpochMillis = 1_000L,
        expiresAtEpochMillis = 10_000L,
        eventType = SyncEventType.TASK_PROGRESS,
        payloadJson = """{"status":"running"}"""
    )

    @Test
    fun acceptsVersionedEventForExpectedAccountDeviceAndSequence() {
        val deviceId = UUID.randomUUID().toString()
        val result = SyncProtocolPolicy.validateIncoming(
            event(deviceId = deviceId),
            expectedAccountId = "account-1",
            expectedDeviceId = deviceId,
            lastAcceptedSequence = 1L,
            nowEpochMillis = 2_000L
        )
        assertEquals(SyncValidationResult.Accepted, result)
    }

    @Test
    fun rejectsAccountDeviceAndReplayMismatches() {
        val deviceId = UUID.randomUUID().toString()
        assertTrue(SyncProtocolPolicy.validateIncoming(event(deviceId = deviceId), "other-account", deviceId, 1, 2_000) is SyncValidationResult.Rejected)
        assertTrue(SyncProtocolPolicy.validateIncoming(event(deviceId = deviceId), "account-1", UUID.randomUUID().toString(), 1, 2_000) is SyncValidationResult.Rejected)
        assertTrue(SyncProtocolPolicy.validateIncoming(event(deviceId = deviceId), "account-1", deviceId, 2, 2_000) is SyncValidationResult.Rejected)
    }

    @Test
    fun rejectsEventsOutsideValidityWindow() {
        val deviceId = UUID.randomUUID().toString()
        assertTrue(SyncProtocolPolicy.validateIncoming(event(deviceId = deviceId), "account-1", deviceId, 1, 999) is SyncValidationResult.Rejected)
        assertTrue(SyncProtocolPolicy.validateIncoming(event(deviceId = deviceId), "account-1", deviceId, 1, 10_001) is SyncValidationResult.Rejected)
    }

    @Test
    fun rejectsUnsupportedVersionAndExcessivePayloadLifetime() {
        try {
            event(version = 2)
            throw AssertionError("Unsupported protocol version should be rejected.")
        } catch (_: IllegalArgumentException) { }

        try {
            SyncEnvelope(
                1, UUID.randomUUID().toString(), UUID.randomUUID().toString(), "account-1",
                UUID.randomUUID().toString(), 1, 1, SyncEnvelope.MAX_EVENT_LIFETIME_MILLIS + 2,
                SyncEventType.SETTING_UPDATE, "{}"
            )
            throw AssertionError("Excessive event lifetime should be rejected.")
        } catch (_: IllegalArgumentException) { }
    }
}
