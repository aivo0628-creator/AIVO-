package com.aivo.shared.communication

import org.junit.Assert.*
import org.junit.Test

class CommunicationContractsTest {
    private fun draft(
        status: EmailDraftStatus = EmailDraftStatus.DRAFT,
        revision: Long = 1
    ) = EmailDraft(
        draftId = "draft-1",
        accountId = "account-1",
        revision = revision,
        recipients = listOf("person@example.com"),
        subject = "Meeting notes",
        body = "Please review the attached notes.",
        createdAtEpochMillis = 100,
        updatedAtEpochMillis = 100,
        status = status
    )

    private fun approval(revision: Long = 1) = EmailSendApproval(
        approvalId = "approval-1",
        accountId = "account-1",
        draftId = "draft-1",
        approvedRevision = revision,
        approvedAtEpochMillis = 200,
        expiresAtEpochMillis = 500
    )

    @Test fun calendarEventRequiresValidTimeRange() {
        assertThrows(IllegalArgumentException::class.java) {
            CalendarEvent("event-1", "account-1", "Review", 200, 200, "UTC")
        }
    }

    @Test fun calendarEventBoundsOptionalFields() {
        assertThrows(IllegalArgumentException::class.java) {
            CalendarEvent("event-1", "account-1", "Review", 100, 200, "UTC", notes = "x".repeat(4_001))
        }
    }

    @Test fun reminderOffsetIsBoundedAndCalculated() {
        assertEquals(3_600_000L, CalendarReminder(1, CalendarReminderUnit.HOURS).offsetMillis)
        assertThrows(IllegalArgumentException::class.java) { CalendarReminder(0, CalendarReminderUnit.MINUTES) }
        assertThrows(IllegalArgumentException::class.java) { CalendarReminder(10_081, CalendarReminderUnit.MINUTES) }
    }

    @Test fun emailDraftRequiresRecipientsAndValidAddress() {
        assertThrows(IllegalArgumentException::class.java) {
            draft().copy(recipients = emptyList())
        }
        assertThrows(IllegalArgumentException::class.java) {
            draft().copy(recipients = listOf("not-an-email"))
        }
    }

    @Test fun emailDraftRejectsDuplicateRecipientsAcrossToAndCc() {
        assertThrows(IllegalArgumentException::class.java) {
            draft().copy(cc = listOf("person@example.com"))
        }
    }

    @Test fun emailDraftEnforcesContentBounds() {
        assertThrows(IllegalArgumentException::class.java) { draft().copy(subject = " ") }
        assertThrows(IllegalArgumentException::class.java) { draft().copy(body = "x".repeat(40_001)) }
    }

    @Test fun sendingRequiresApprovedDraft() {
        val result = EmailSendPolicy.authorize(draft(), "account-1", approval(), 300)
        assertEquals("DRAFT_NOT_APPROVED", (result as EmailSendDecision.Rejected).reason)
    }

    @Test fun sendingRequiresExplicitApproval() {
        val result = EmailSendPolicy.authorize(draft(EmailDraftStatus.APPROVED), "account-1", null, 300)
        assertEquals("APPROVAL_REQUIRED", (result as EmailSendDecision.Rejected).reason)
    }

    @Test fun approvedDraftCanBeAuthorizedWithinApprovalWindow() {
        val result = EmailSendPolicy.authorize(draft(EmailDraftStatus.APPROVED), "account-1", approval(), 300)
        assertTrue(result is EmailSendDecision.Authorized)
    }

    @Test fun approvalCannotCrossAccountsOrDrafts() {
        val result = EmailSendPolicy.authorize(
            draft(EmailDraftStatus.APPROVED),
            "account-1",
            approval().copy(accountId = "account-2"),
            300
        )
        assertEquals("APPROVAL_SCOPE_MISMATCH", (result as EmailSendDecision.Rejected).reason)
    }

    @Test fun editingDraftInvalidatesPriorApproval() {
        val result = EmailSendPolicy.authorize(
            draft(EmailDraftStatus.APPROVED, revision = 2),
            "account-1",
            approval(revision = 1),
            300
        )
        assertEquals("DRAFT_CHANGED_AFTER_APPROVAL", (result as EmailSendDecision.Rejected).reason)
    }

    @Test fun expiredApprovalIsRejected() {
        val result = EmailSendPolicy.authorize(
            draft(EmailDraftStatus.APPROVED),
            "account-1",
            approval(),
            500
        )
        assertEquals("APPROVAL_EXPIRED_OR_NOT_YET_VALID", (result as EmailSendDecision.Rejected).reason)
    }

    @Test fun accountMismatchIsRejected() {
        val result = EmailSendPolicy.authorize(draft(EmailDraftStatus.APPROVED), "other-account", approval(), 300)
        assertEquals("ACCOUNT_MISMATCH", (result as EmailSendDecision.Rejected).reason)
    }
}
