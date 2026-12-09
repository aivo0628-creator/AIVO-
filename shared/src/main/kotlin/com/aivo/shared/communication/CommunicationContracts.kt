package com.aivo.shared.communication

enum class CalendarReminderUnit { MINUTES, HOURS, DAYS }

data class CalendarReminder(
    val amount: Int,
    val unit: CalendarReminderUnit
) {
    init { require(amount in 1..10_080) { "Reminder offset must be between 1 minute and 7 days." } }
    val offsetMillis: Long
        get() = amount.toLong() * when (unit) {
            CalendarReminderUnit.MINUTES -> 60_000L
            CalendarReminderUnit.HOURS -> 3_600_000L
            CalendarReminderUnit.DAYS -> 86_400_000L
        }
}

data class CalendarEvent(
    val eventId: String,
    val accountId: String,
    val title: String,
    val startAtEpochMillis: Long,
    val endAtEpochMillis: Long,
    val timeZoneId: String,
    val location: String? = null,
    val notes: String? = null,
    val reminder: CalendarReminder? = null
) {
    init {
        require(eventId.isNotBlank() && eventId.length <= 128)
        require(accountId.isNotBlank() && accountId.length <= 256)
        require(title.isNotBlank() && title.length <= 160)
        require(startAtEpochMillis > 0 && endAtEpochMillis > startAtEpochMillis)
        require(timeZoneId.isNotBlank() && timeZoneId.length <= 80)
        require(location == null || location.length <= 300)
        require(notes == null || notes.length <= 4_000)
    }
}

data class EmailDraft(
    val draftId: String,
    val accountId: String,
    val revision: Long,
    val recipients: List<String>,
    val cc: List<String> = emptyList(),
    val subject: String,
    val body: String,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val status: EmailDraftStatus = EmailDraftStatus.DRAFT
) {
    init {
        require(draftId.isNotBlank() && draftId.length <= 128)
        require(accountId.isNotBlank() && accountId.length <= 256)
        require(revision > 0)
        require(recipients.isNotEmpty() && recipients.size <= 50)
        require(cc.size <= 50)
        require((recipients + cc).distinct().size == recipients.size + cc.size)
        require((recipients + cc).all(::isValidEmailAddress))
        require(subject.isNotBlank() && subject.length <= 200)
        require(body.isNotBlank() && body.length <= 40_000)
        require(createdAtEpochMillis > 0 && updatedAtEpochMillis >= createdAtEpochMillis)
    }

    companion object {
        private fun isValidEmailAddress(value: String): Boolean =
            value.length <= 254 &&
                value == value.trim() &&
                Regex("^[A-Za-z0-9.!#$%&'*+/=?^`{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)+$").matches(value)
    }
}

enum class EmailDraftStatus { DRAFT, APPROVED }

data class EmailSendApproval(
    val approvalId: String,
    val accountId: String,
    val draftId: String,
    val approvedRevision: Long,
    val approvedAtEpochMillis: Long,
    val expiresAtEpochMillis: Long
) {
    init {
        require(approvalId.isNotBlank() && approvalId.length <= 128)
        require(accountId.isNotBlank() && accountId.length <= 256)
        require(draftId.isNotBlank() && draftId.length <= 128)
        require(approvedRevision > 0)
        require(approvedAtEpochMillis > 0 && expiresAtEpochMillis > approvedAtEpochMillis)
    }
}

sealed class EmailSendDecision {
    data class Authorized(val approval: EmailSendApproval) : EmailSendDecision()
    data class Rejected(val reason: String) : EmailSendDecision()
}

/** A send approval is valid only for the exact account, draft, revision and time window reviewed. */
object EmailSendPolicy {
    fun authorize(
        draft: EmailDraft,
        requestingAccountId: String,
        approval: EmailSendApproval?,
        nowEpochMillis: Long
    ): EmailSendDecision {
        if (requestingAccountId != draft.accountId) return EmailSendDecision.Rejected("ACCOUNT_MISMATCH")
        if (draft.status != EmailDraftStatus.APPROVED) return EmailSendDecision.Rejected("DRAFT_NOT_APPROVED")
        if (approval == null) return EmailSendDecision.Rejected("APPROVAL_REQUIRED")
        if (approval.accountId != draft.accountId || approval.draftId != draft.draftId) {
            return EmailSendDecision.Rejected("APPROVAL_SCOPE_MISMATCH")
        }
        if (approval.approvedRevision != draft.revision) return EmailSendDecision.Rejected("DRAFT_CHANGED_AFTER_APPROVAL")
        if (nowEpochMillis < approval.approvedAtEpochMillis || nowEpochMillis >= approval.expiresAtEpochMillis) {
            return EmailSendDecision.Rejected("APPROVAL_EXPIRED_OR_NOT_YET_VALID")
        }
        return EmailSendDecision.Authorized(approval)
    }
}

/** Provider adapters must never send without a validated, revision-bound approval. */
interface EmailGateway {
    suspend fun createDraft(draft: EmailDraft)
    suspend fun sendApproved(draft: EmailDraft, approval: EmailSendApproval)
}

interface CalendarGateway {
    suspend fun createEvent(event: CalendarEvent)
    suspend fun updateEvent(event: CalendarEvent)
}
