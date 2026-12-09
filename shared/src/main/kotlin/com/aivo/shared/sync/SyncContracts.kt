package com.aivo.shared.sync

enum class SyncEventType {
    CHAT_MESSAGE_UPSERT,
    CHAT_MESSAGE_DELETE,
    CONVERSATION_UPSERT,
    TASK_PROGRESS,
    SETTING_UPDATE,
    DEVICE_PAIRING_STATE
}

enum class SyncAcknowledgementStatus {
    ACCEPTED,
    DUPLICATE,
    CONFLICT,
    REJECTED
}

data class SyncEnvelope(
    val protocolVersion: Int,
    val eventId: String,
    val idempotencyKey: String,
    val accountId: String,
    val sourceDeviceId: String,
    val sequenceNumber: Long,
    val createdAtEpochMillis: Long,
    val expiresAtEpochMillis: Long,
    val eventType: SyncEventType,
    val payloadJson: String
) {
    init {
        require(protocolVersion == CURRENT_PROTOCOL_VERSION) { "Unsupported sync protocol version." }
        require(eventId.matches(Regex("[a-fA-F0-9-]{16,64}"))) { "Sync event ID is invalid." }
        require(idempotencyKey.matches(Regex("[a-fA-F0-9-]{16,64}"))) { "Sync idempotency key is invalid." }
        require(accountId.isNotBlank() && accountId.length <= 128) { "Sync account ID is invalid." }
        require(sourceDeviceId.matches(Regex("[a-fA-F0-9-]{16,64}"))) { "Source device ID is invalid." }
        require(sequenceNumber > 0) { "Sync sequence number must be positive." }
        require(createdAtEpochMillis > 0 && expiresAtEpochMillis > createdAtEpochMillis) {
            "Sync event timestamps are invalid."
        }
        require(expiresAtEpochMillis - createdAtEpochMillis <= MAX_EVENT_LIFETIME_MILLIS) {
            "Sync event lifetime exceeds the supported limit."
        }
        require(payloadJson.isNotBlank() && payloadJson.length <= MAX_PAYLOAD_CHARS) {
            "Sync payload must contain 1–64,000 characters."
        }
    }

    companion object {
        const val CURRENT_PROTOCOL_VERSION = 1
        const val MAX_PAYLOAD_CHARS = 64_000
        const val MAX_EVENT_LIFETIME_MILLIS = 24L * 60L * 60L * 1000L
    }
}

data class SyncCursor(
    val accountId: String,
    val deviceId: String,
    val lastAcknowledgedSequence: Long,
    val updatedAtEpochMillis: Long
) {
    init {
        require(accountId.isNotBlank() && accountId.length <= 128)
        require(deviceId.matches(Regex("[a-fA-F0-9-]{16,64}")))
        require(lastAcknowledgedSequence >= 0)
        require(updatedAtEpochMillis > 0)
    }
}

data class SyncAcknowledgement(
    val eventId: String,
    val status: SyncAcknowledgementStatus,
    val serverSequence: Long?,
    val acknowledgedAtEpochMillis: Long
) {
    init {
        require(eventId.matches(Regex("[a-fA-F0-9-]{16,64}")))
        require(serverSequence == null || serverSequence > 0)
        require(acknowledgedAtEpochMillis > 0)
    }
}

sealed interface SyncValidationResult {
    data object Accepted : SyncValidationResult
    data class Rejected(val reason: String) : SyncValidationResult
}

object SyncProtocolPolicy {
    fun validateIncoming(
        event: SyncEnvelope,
        expectedAccountId: String,
        expectedDeviceId: String,
        lastAcceptedSequence: Long,
        nowEpochMillis: Long
    ): SyncValidationResult {
        if (event.accountId != expectedAccountId) return SyncValidationResult.Rejected("account_scope_mismatch")
        if (event.sourceDeviceId != expectedDeviceId) return SyncValidationResult.Rejected("device_scope_mismatch")
        if (event.sequenceNumber <= lastAcceptedSequence) return SyncValidationResult.Rejected("replayed_or_out_of_order_event")
        if (nowEpochMillis !in event.createdAtEpochMillis..event.expiresAtEpochMillis) {
            return SyncValidationResult.Rejected("event_expired_or_not_yet_valid")
        }
        return SyncValidationResult.Accepted
    }
}

interface SyncReplayProtectionStore {
    fun lastAcceptedSequence(accountId: String, deviceId: String): Long
    fun recordAccepted(event: SyncEnvelope)
}
