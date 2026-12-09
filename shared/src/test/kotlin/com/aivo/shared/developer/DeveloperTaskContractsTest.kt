package com.aivo.shared.developer

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class DeveloperTaskContractsTest {
    private fun request(vararg capabilities: DeveloperTaskCapability) = DeveloperTaskRequest(
        taskId = UUID.randomUUID().toString(),
        workspaceId = UUID.randomUUID().toString(),
        title = "Create a sample project",
        instructions = "Create the project files and run the tests.",
        createdAtEpochMillis = 1_000L,
        expiresAtEpochMillis = 10_000L,
        requestedCapabilities = capabilities.toSet()
    )

    @Test
    fun readOnlyInspectionCanStartAfterSignatureVerification() {
        val task = request(DeveloperTaskCapability.INSPECT_WORKSPACE)
        assertTrue(DeveloperTaskPolicy.canStart(true, task, null, 2_000L))
        assertFalse(DeveloperTaskPolicy.canStart(false, task, null, 2_000L))
        assertFalse(DeveloperTaskPolicy.canStart(true, task, null, 10_000L))
    }

    @Test
    fun fileModificationAndShellExecutionRequireExplicitApproval() {
        val task = request(DeveloperTaskCapability.INSPECT_WORKSPACE, DeveloperTaskCapability.MODIFY_FILES)
        assertTrue(DeveloperTaskPolicy.requiresUserApproval(task.requestedCapabilities))
        assertFalse(DeveloperTaskPolicy.canStart(true, task, null, 2_000L))
        val approval = DeveloperTaskApproval(
            taskId = task.taskId,
            approvedCapabilities = task.requestedCapabilities,
            approvedAtEpochMillis = 1_500L,
            expiresAtEpochMillis = 5_000L
        )
        assertTrue(DeveloperTaskPolicy.canStart(true, task, approval, 2_000L))
        assertFalse(DeveloperTaskPolicy.canStart(true, task, approval, 5_000L))
    }

    @Test
    fun approvalMustCoverEveryRequestedCapability() {
        val task = request(DeveloperTaskCapability.MODIFY_FILES, DeveloperTaskCapability.RUN_TESTS)
        val partialApproval = DeveloperTaskApproval(
            taskId = task.taskId,
            approvedCapabilities = setOf(DeveloperTaskCapability.MODIFY_FILES),
            approvedAtEpochMillis = 1_500L,
            expiresAtEpochMillis = 5_000L
        )
        assertFalse(DeveloperTaskPolicy.canStart(true, task, partialApproval, 2_000L))
    }

    @Test
    fun progressRejectsUnsafeChangedFilePathsAndInvalidSuccessPercent() {
        val taskId = UUID.randomUUID().toString()
        try {
            DeveloperTaskProgress(taskId, DeveloperTaskStatus.RUNNING, 30, "Build", "Running", listOf("../secret.txt"), 2_000L)
            throw AssertionError("Unsafe path should be rejected.")
        } catch (_: IllegalArgumentException) { }

        try {
            DeveloperTaskProgress(taskId, DeveloperTaskStatus.SUCCEEDED, 90, "Done", "Finished", emptyList(), 2_000L)
            throw AssertionError("Success must be 100 percent.")
        } catch (_: IllegalArgumentException) { }

        DeveloperTaskProgress(taskId, DeveloperTaskStatus.SUCCEEDED, 100, "Done", "Finished", listOf("src/Main.kt"), 2_000L)
    }

    @Test
    fun signedTaskRequiresSupportedAlgorithmAndNonEmptySignature() {
        val task = request(DeveloperTaskCapability.INSPECT_WORKSPACE)
        assertTrue(SignedDeveloperTask(task, "HMAC-SHA256", "c2lnbmF0dXJl").signatureBase64.isNotBlank())
        try {
            SignedDeveloperTask(task, "NONE", "signature")
            throw AssertionError("Unsupported algorithm should be rejected.")
        } catch (_: IllegalArgumentException) { }
    }
}
