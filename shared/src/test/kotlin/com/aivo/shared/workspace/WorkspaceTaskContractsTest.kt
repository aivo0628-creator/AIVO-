package com.aivo.shared.workspace

import com.aivo.shared.developer.DeveloperTaskCapability
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class WorkspaceTaskContractsTest {
    private fun id() = UUID.randomUUID().toString()
    private fun step(
        state: WorkspaceStepState = WorkspaceStepState.PENDING,
        percent: Int = 0,
        approval: Boolean = false,
        approvedAt: Long? = null,
        evidence: String? = null
    ) = WorkspaceTaskStep(id(), "Build", "Build and verify", state, percent, approval, approvedAt, evidence)

    private fun snapshot(
        state: WorkspaceTaskState = WorkspaceTaskState.RUNNING,
        steps: List<WorkspaceTaskStep> = listOf(step())
    ) = WorkspaceTaskSnapshot(
        taskId = id(), accountId = "account-a", title = "AIVO build", state = state,
        steps = steps, updatedAtEpochMillis = 100, lastEventSequence = 1,
        requestedCapabilities = setOf(DeveloperTaskCapability.RUN_TESTS), approvalRequired = false
    )

    @Test
    fun progressIsDerivedFromBoundedSteps() {
        val result = snapshot(steps = listOf(
            step(WorkspaceStepState.COMPLETED, 100, evidence = "CI passed"),
            step(WorkspaceStepState.RUNNING, 50)
        ))
        assertEquals(75, result.progressPercent)
    }

    @Test
    fun completedTaskRequiresAllStepsCompleteOrSkippedAndEvidence() {
        assertTrue(runCatching {
            snapshot(WorkspaceTaskState.COMPLETED, listOf(
                step(WorkspaceStepState.COMPLETED, 100, evidence = "tests passed")
            ))
        }.isSuccess)
        assertFalse(runCatching {
            snapshot(WorkspaceTaskState.COMPLETED, listOf(step(WorkspaceStepState.RUNNING, 90)))
        }.isSuccess)
        assertFalse(runCatching {
            step(WorkspaceStepState.COMPLETED, 100)
        }.isSuccess)
    }

    @Test
    fun approvalGatesOnlyStepsThatRequireIt() {
        val required = step(approval = true)
        val granted = required.copy(approvedAtEpochMillis = 200)
        assertFalse(WorkspaceTaskPolicy.canExecuteStep(required, true, 300))
        assertFalse(WorkspaceTaskPolicy.canExecuteStep(granted, false, 300))
        assertFalse(WorkspaceTaskPolicy.canExecuteStep(granted, true, 199))
        assertTrue(WorkspaceTaskPolicy.canExecuteStep(granted, true, 300))
        assertTrue(WorkspaceTaskPolicy.canExecuteStep(step(), false, 300))
    }

    @Test
    fun eventsRejectUnsafePathsAndInvalidSequence() {
        val taskId = id()
        assertTrue(runCatching {
            WorkspaceExecutionEvent(id(), taskId, 1, WorkspaceEventKind.STEP_COMPLETED, "Verified", listOf("app/src/Main.kt"), 100)
        }.isSuccess)
        assertFalse(runCatching {
            WorkspaceExecutionEvent(id(), taskId, 0, WorkspaceEventKind.STEP_COMPLETED, "Verified", createdAtEpochMillis = 100)
        }.isSuccess)
        assertFalse(runCatching {
            WorkspaceExecutionEvent(id(), taskId, 1, WorkspaceEventKind.STEP_COMPLETED, "Unsafe", listOf("../secret"), 100)
        }.isSuccess)
    }

    @Test
    fun taskRejectsDuplicateStepsAndUnfinishedCompletion() {
        val duplicate = step()
        assertFalse(runCatching { snapshot(steps = listOf(duplicate, duplicate)) }.isSuccess)
        assertFalse(WorkspaceTaskPolicy.canMarkCompleted(snapshot()))
    }
}
