package com.aivo.shared.automation

import org.junit.Assert.*
import org.junit.Test

class WorkflowContractsTest {
    private fun workflow(
        risk: WorkflowActionRisk = WorkflowActionRisk.READ_ONLY,
        enabled: Boolean = true,
        actions: List<WorkflowAction> = listOf(WorkflowAction("notifications.read", risk = risk))
    ) = AivoWorkflow(
        id = "daily-summary",
        accountId = "account-1",
        name = "Daily summary",
        enabled = enabled,
        trigger = WorkflowTrigger(WorkflowTriggerType.SCHEDULED, scheduleExpression = "0 9 * * *"),
        actions = actions
    )

    @Test fun scheduledTriggerRequiresExpression() {
        assertThrows(IllegalArgumentException::class.java) { WorkflowTrigger(WorkflowTriggerType.SCHEDULED) }
    }

    @Test fun eventTriggerRequiresEventKey() {
        assertThrows(IllegalArgumentException::class.java) { WorkflowTrigger(WorkflowTriggerType.EVENT) }
    }

    @Test fun sensitiveActionWaitsForExplicitConfirmation() {
        val decision = WorkflowPolicy.prepare(workflow(WorkflowActionRisk.SENSITIVE), "account-1", "run-1", 100, false)
        assertTrue(decision is WorkflowStartDecision.AwaitingConfirmation)
        assertEquals(WorkflowRunStatus.PENDING_APPROVAL, (decision as WorkflowStartDecision.AwaitingConfirmation).run.status)
    }

    @Test fun confirmedSensitiveActionCanStart() {
        val decision = WorkflowPolicy.prepare(workflow(WorkflowActionRisk.SENSITIVE), "account-1", "run-1", 100, true)
        assertTrue(decision is WorkflowStartDecision.Ready)
    }

    @Test fun accountMismatchIsRejected() {
        val decision = WorkflowPolicy.prepare(workflow(), "another-account", "run-1", 100, false)
        assertEquals("ACCOUNT_MISMATCH", (decision as WorkflowStartDecision.Rejected).reason)
    }

    @Test fun disabledWorkflowIsRejected() {
        val decision = WorkflowPolicy.prepare(workflow(enabled = false), "account-1", "run-1", 100, false)
        assertEquals("WORKFLOW_DISABLED", (decision as WorkflowStartDecision.Rejected).reason)
    }

    @Test fun runCanFinishAndPreservesProgress() {
        val started = (WorkflowPolicy.prepare(workflow(), "account-1", "run-1", 100, false) as WorkflowStartDecision.Ready).run
        val finished = WorkflowPolicy.finish(started, WorkflowRunStatus.SUCCEEDED, 200, 1)
        assertEquals(WorkflowRunStatus.SUCCEEDED, finished.status)
        assertEquals(1, finished.completedActions)
    }

    @Test fun failedRunRequiresFailureCode() {
        val started = (WorkflowPolicy.prepare(workflow(), "account-1", "run-1", 100, false) as WorkflowStartDecision.Ready).run
        assertThrows(IllegalArgumentException::class.java) {
            WorkflowPolicy.finish(started, WorkflowRunStatus.FAILED, 200, 0)
        }
    }


    @Test fun triggerRejectsConflictingOrUnboundedMetadata() {
        assertThrows(IllegalArgumentException::class.java) {
            WorkflowTrigger(WorkflowTriggerType.EVENT, eventKey = "message.received", scheduleExpression = "0 9 * * *")
        }
        assertThrows(IllegalArgumentException::class.java) {
            WorkflowTrigger(WorkflowTriggerType.EVENT, eventKey = "x".repeat(129))
        }
    }

    @Test fun duplicateActionIdsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            workflow(actions = listOf(WorkflowAction("notify"), WorkflowAction("notify")))
        }
    }

    @Test fun successfulRunCannotSkipActions() {
        val started = (WorkflowPolicy.prepare(workflow(actions = listOf(WorkflowAction("a"), WorkflowAction("b"))), "account-1", "run-1", 100, false) as WorkflowStartDecision.Ready).run
        assertThrows(IllegalArgumentException::class.java) {
            WorkflowPolicy.finish(started, WorkflowRunStatus.SUCCEEDED, 200, 1)
        }
    }

    @Test fun progressCannotExceedWorkflowSize() {
        val started = (WorkflowPolicy.prepare(workflow(), "account-1", "run-1", 100, false) as WorkflowStartDecision.Ready).run
        assertThrows(IllegalArgumentException::class.java) {
            WorkflowPolicy.finish(started, WorkflowRunStatus.FAILED, 200, 2, "ACTION_FAILED")
        }
    }

    @Test fun terminalRunCannotBeFinishedTwice() {
        val started = (WorkflowPolicy.prepare(workflow(), "account-1", "run-1", 100, false) as WorkflowStartDecision.Ready).run
        val finished = WorkflowPolicy.finish(started, WorkflowRunStatus.SUCCEEDED, 200, 1)
        assertThrows(IllegalArgumentException::class.java) {
            WorkflowPolicy.finish(finished, WorkflowRunStatus.CANCELLED, 300, 1)
        }
    }
}
