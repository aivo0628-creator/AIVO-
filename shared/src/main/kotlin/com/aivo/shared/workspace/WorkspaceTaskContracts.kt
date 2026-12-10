package com.aivo.shared.workspace

import com.aivo.shared.developer.DeveloperTaskCapability

enum class WorkspaceTaskState {
    PENDING,
    RUNNING,
    BLOCKED,
    COMPLETED,
    FAILED,
    CANCELLED
}

enum class WorkspaceStepState {
    PENDING,
    RUNNING,
    BLOCKED,
    COMPLETED,
    FAILED,
    SKIPPED
}

enum class WorkspaceEventKind {
    TASK_CREATED,
    STEP_STARTED,
    STEP_PROGRESS,
    STEP_COMPLETED,
    APPROVAL_REQUESTED,
    APPROVAL_GRANTED,
    TASK_BLOCKED,
    TASK_RESUMED,
    TASK_FAILED,
    TASK_COMPLETED,
    TASK_CANCELLED
}

data class WorkspaceTaskStep(
    val stepId: String,
    val title: String,
    val description: String,
    val state: WorkspaceStepState = WorkspaceStepState.PENDING,
    val progressPercent: Int = 0,
    val requiresApproval: Boolean = false,
    val approvedAtEpochMillis: Long? = null,
    val verificationEvidence: String? = null
) {
    init {
        require(stepId.matches(Regex("[a-fA-F0-9-]{16,64}"))) { "Step ID is invalid." }
        require(title.isNotBlank() && title.length <= 120) { "Step title must contain 1–120 characters." }
        require(description.length <= 2_000) { "Step description is too long." }
        require(progressPercent in 0..100) { "Step progress must be between 0 and 100." }
        require(approvedAtEpochMillis == null || approvedAtEpochMillis > 0) { "Approval timestamp is invalid." }
        require(verificationEvidence == null || verificationEvidence.length <= 2_000) {
            "Verification evidence is too long."
        }
        require(state != WorkspaceStepState.COMPLETED || progressPercent == 100) {
            "A completed step must report 100 percent."
        }
        require(state != WorkspaceStepState.COMPLETED || !verificationEvidence.isNullOrBlank()) {
            "A completed step requires verification evidence."
        }
        require(!requiresApproval || approvedAtEpochMillis == null || approvedAtEpochMillis > 0)
    }
}

data class WorkspaceExecutionEvent(
    val eventId: String,
    val taskId: String,
    val sequence: Long,
    val kind: WorkspaceEventKind,
    val message: String,
    val changedFiles: List<String> = emptyList(),
    val createdAtEpochMillis: Long
) {
    init {
        require(eventId.matches(Regex("[a-fA-F0-9-]{16,64}"))) { "Event ID is invalid." }
        require(taskId.matches(Regex("[a-fA-F0-9-]{16,64}"))) { "Task ID is invalid." }
        require(sequence > 0) { "Event sequence must be positive." }
        require(message.isNotBlank() && message.length <= 1_000) { "Event message must contain 1–1,000 characters." }
        require(changedFiles.size <= 100) { "Too many changed files." }
        require(changedFiles.all { path ->
            path.isNotBlank() && path.length <= 512 && !path.startsWith("/") &&
                !path.split('/').any { it == ".." || it == "." } && '\\' !in path
        }) { "Changed-file paths must be safe relative paths." }
        require(createdAtEpochMillis > 0) { "Event timestamp must be positive." }
    }
}

data class WorkspaceTaskSnapshot(
    val taskId: String,
    val accountId: String,
    val title: String,
    val state: WorkspaceTaskState,
    val steps: List<WorkspaceTaskStep>,
    val updatedAtEpochMillis: Long,
    val lastEventSequence: Long,
    val requestedCapabilities: Set<DeveloperTaskCapability>,
    val approvalRequired: Boolean
) {
    init {
        require(taskId.matches(Regex("[a-fA-F0-9-]{16,64}"))) { "Task ID is invalid." }
        require(accountId.isNotBlank() && accountId.length <= 128) { "Account ID is invalid." }
        require(title.isNotBlank() && title.length <= 120) { "Task title must contain 1–120 characters." }
        require(steps.size in 1..100) { "A task must contain 1–100 steps." }
        require(steps.map { it.stepId }.distinct().size == steps.size) { "Step IDs must be unique." }
        require(updatedAtEpochMillis > 0 && lastEventSequence >= 0) { "Task progress metadata is invalid." }
        require(requestedCapabilities.isNotEmpty()) { "At least one capability must be declared." }
        require(state != WorkspaceTaskState.COMPLETED || steps.all {
            it.state == WorkspaceStepState.COMPLETED || it.state == WorkspaceStepState.SKIPPED
        }) { "A task cannot complete while steps remain unfinished." }
        require(state != WorkspaceTaskState.COMPLETED || steps.any { it.state == WorkspaceStepState.COMPLETED }) {
            "A task cannot be marked complete without completed work."
        }
    }

    val progressPercent: Int
        get() = steps.sumOf { if (it.state == WorkspaceStepState.COMPLETED || it.state == WorkspaceStepState.SKIPPED) 100 else it.progressPercent } / steps.size
}

object WorkspaceTaskPolicy {
    fun canExecuteStep(
        step: WorkspaceTaskStep,
        taskApprovalGranted: Boolean,
        nowEpochMillis: Long
    ): Boolean {
        if (!step.requiresApproval) return true
        return taskApprovalGranted && step.approvedAtEpochMillis != null &&
            nowEpochMillis >= step.approvedAtEpochMillis
    }

    fun canMarkCompleted(snapshot: WorkspaceTaskSnapshot): Boolean =
        snapshot.steps.isNotEmpty() &&
            snapshot.steps.all { it.state == WorkspaceStepState.COMPLETED || it.state == WorkspaceStepState.SKIPPED } &&
            snapshot.steps.any { it.state == WorkspaceStepState.COMPLETED }
}

interface WorkspaceTaskRepository {
    fun get(accountId: String, taskId: String): WorkspaceTaskSnapshot?
    fun list(accountId: String, limit: Int = 50): List<WorkspaceTaskSnapshot>
    fun save(snapshot: WorkspaceTaskSnapshot)
    fun appendEvent(accountId: String, event: WorkspaceExecutionEvent)
    fun events(accountId: String, taskId: String, afterSequence: Long = 0, limit: Int = 100): List<WorkspaceExecutionEvent>
}
