package com.aivo.app.workspace

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import com.aivo.app.security.AndroidKeystoreStorage
import com.aivo.shared.developer.DeveloperTaskCapability
import com.aivo.shared.workspace.WorkspaceEventKind
import com.aivo.shared.workspace.WorkspaceExecutionEvent
import com.aivo.shared.workspace.WorkspaceTaskSnapshot
import com.aivo.shared.workspace.WorkspaceTaskState
import com.aivo.shared.workspace.WorkspaceTaskStep
import com.aivo.shared.workspace.WorkspaceStepState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest
import java.util.UUID

class AndroidEncryptedWorkspaceTaskRepositoryTest {
    private fun id() = UUID.randomUUID().toString()

    @Test
    fun encryptsTaskStateAndIsolatesAccountsAndEventHistory() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("aivo_encrypted_secrets", Context.MODE_PRIVATE)
        val account = "workspace-test-" + System.currentTimeMillis()
        val repo = AndroidEncryptedWorkspaceTaskRepository(context, AndroidKeystoreStorage(context))
        val taskId = id()
        val task = WorkspaceTaskSnapshot(
            taskId = taskId,
            accountId = account,
            title = "Private source build",
            state = WorkspaceTaskState.RUNNING,
            steps = listOf(WorkspaceTaskStep(id(), "Build", "Run project build")),
            updatedAtEpochMillis = System.currentTimeMillis(),
            lastEventSequence = 0,
            requestedCapabilities = setOf(DeveloperTaskCapability.RUN_TESTS),
            approvalRequired = false
        )
        repo.save(task)
        assertEquals(task, repo.get(account, taskId))
        assertNull(repo.get("other-account", taskId))
        val event = WorkspaceExecutionEvent(id(), taskId, 1, WorkspaceEventKind.STEP_STARTED, "Build started", createdAtEpochMillis = System.currentTimeMillis())
        repo.appendEvent(account, event)
        assertEquals(listOf(event), repo.events(account, taskId))
        assertTrue(repo.events("other-account", taskId).isEmpty())
        assertTrue(runCatching { repo.appendEvent(account, event) }.isFailure)

        val alias = "workspace-index-" + MessageDigest.getInstance("SHA-256")
            .digest(account.toByteArray())
            .take(16)
            .joinToString("") { "%02x".format(it) }
        val encrypted = prefs.getString(alias, "") ?: ""
        assertTrue(encrypted.isNotEmpty())
        assertTrue(!encrypted.contains("Private source build"))
        assertTrue(!encrypted.contains("Build started"))
    }

    @Test
    fun rejectsBackwardTaskSequenceAndInvalidBounds() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repo = AndroidEncryptedWorkspaceTaskRepository(context)
        val account = "workspace-bound-" + System.currentTimeMillis()
        val task = WorkspaceTaskSnapshot(
            taskId = id(), accountId = account, title = "Task",
            state = WorkspaceTaskState.RUNNING,
            steps = listOf(WorkspaceTaskStep(id(), "Step", "Details")),
            updatedAtEpochMillis = 100, lastEventSequence = 3,
            requestedCapabilities = setOf(DeveloperTaskCapability.INSPECT_WORKSPACE),
            approvalRequired = false
        )
        repo.save(task)
        assertTrue(runCatching { repo.save(task.copy(lastEventSequence = 2)) }.isFailure)
        assertTrue(runCatching { repo.list(account, 101) }.isFailure)
    }
}
