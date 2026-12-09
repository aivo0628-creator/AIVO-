package com.aivo.shared.automation

enum class WorkflowTriggerType { MANUAL, SCHEDULED, EVENT }
enum class WorkflowActionRisk { READ_ONLY, REVERSIBLE, SENSITIVE }
enum class WorkflowRunStatus { PENDING_APPROVAL, RUNNING, SUCCEEDED, FAILED, CANCELLED }

data class WorkflowTrigger(
    val type: WorkflowTriggerType,
    val eventKey: String? = null,
    val scheduleExpression: String? = null
) {
    init {
        when (type) {
            WorkflowTriggerType.EVENT -> require(!eventKey.isNullOrBlank()) { "Event triggers require an event key." }
            WorkflowTriggerType.SCHEDULED -> require(!scheduleExpression.isNullOrBlank() && scheduleExpression.length <= 128) {
                "Scheduled triggers require a bounded schedule expression."
            }
            WorkflowTriggerType.MANUAL -> require(eventKey == null && scheduleExpression == null) {
                "Manual triggers cannot carry event or schedule data."
            }
        }
    }
}

data class WorkflowAction(
    val actionId: String,
    val parameters: Map<String, String> = emptyMap(),
    val risk: WorkflowActionRisk = WorkflowActionRisk.READ_ONLY
) {
    init {
        require(actionId.matches(Regex("[a-zA-Z][a-zA-Z0-9._-]{0,63}"))) { "Invalid workflow action ID." }
        require(parameters.size <= 32) { "Too many workflow parameters." }
        require(parameters.all { (key, value) ->
            key.matches(Regex("[a-zA-Z][a-zA-Z0-9._-]{0,63}")) && value.length <= 2_048
        }) { "Workflow parameters must have safe keys and bounded values." }
    }
}

data class AivoWorkflow(
    val id: String,
    val accountId: String,
    val name: String,
    val enabled: Boolean,
    val trigger: WorkflowTrigger,
    val actions: List<WorkflowAction>
) {
    init {
        require(id.isNotBlank() && id.length <= 128) { "Workflow ID must be nonblank and bounded." }
        require(accountId.isNotBlank() && accountId.length <= 256) { "Account ID must be nonblank and bounded." }
        require(name.isNotBlank() && name.length <= 120) { "Workflow name must be nonblank and bounded." }
        require(actions.isNotEmpty() && actions.size <= 20) { "A workflow must contain 1 to 20 actions." }
    }

    val requiresConfirmation: Boolean
        get() = actions.any { it.risk == WorkflowActionRisk.SENSITIVE }
}

data class WorkflowRun(
    val id: String,
    val workflowId: String,
    val accountId: String,
    val status: WorkflowRunStatus,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val completedActions: Int = 0,
    val failureCode: String? = null
) {
    init {
        require(id.isNotBlank() && workflowId.isNotBlank() && accountId.isNotBlank())
        require(createdAtEpochMillis >= 0 && updatedAtEpochMillis >= createdAtEpochMillis)
        require(completedActions >= 0)
        require(failureCode == null || failureCode.length <= 80)
    }
}

sealed class WorkflowStartDecision {
    data class Ready(val run: WorkflowRun) : WorkflowStartDecision()
    data class AwaitingConfirmation(val run: WorkflowRun) : WorkflowStartDecision()
    data class Rejected(val reason: String) : WorkflowStartDecision()
}

/** Evaluates workflow start policy without executing external actions. */
object WorkflowPolicy {
    fun prepare(
        workflow: AivoWorkflow,
        requestingAccountId: String,
        runId: String,
        nowEpochMillis: Long,
        sensitiveActionsConfirmed: Boolean
    ): WorkflowStartDecision {
        if (requestingAccountId != workflow.accountId) return WorkflowStartDecision.Rejected("ACCOUNT_MISMATCH")
        if (!workflow.enabled) return WorkflowStartDecision.Rejected("WORKFLOW_DISABLED")
        if (runId.isBlank() || nowEpochMillis < 0) return WorkflowStartDecision.Rejected("INVALID_RUN_METADATA")
        val needsApproval = workflow.requiresConfirmation && !sensitiveActionsConfirmed
        val run = WorkflowRun(
            id = runId,
            workflowId = workflow.id,
            accountId = workflow.accountId,
            status = if (needsApproval) WorkflowRunStatus.PENDING_APPROVAL else WorkflowRunStatus.RUNNING,
            createdAtEpochMillis = nowEpochMillis,
            updatedAtEpochMillis = nowEpochMillis
        )
        return if (needsApproval) WorkflowStartDecision.AwaitingConfirmation(run)
        else WorkflowStartDecision.Ready(run)
    }

    fun finish(
        run: WorkflowRun,
        status: WorkflowRunStatus,
        nowEpochMillis: Long,
        completedActions: Int,
        failureCode: String? = null
    ): WorkflowRun {
        require(status in setOf(WorkflowRunStatus.SUCCEEDED, WorkflowRunStatus.FAILED, WorkflowRunStatus.CANCELLED)) {
            "A run can only finish in a terminal state."
        }
        require(nowEpochMillis >= run.updatedAtEpochMillis) { "Run timestamps cannot move backwards." }
        require(completedActions >= run.completedActions) { "Completed action count cannot decrease." }
        require(status != WorkflowRunStatus.SUCCEEDED || failureCode == null) {
            "Successful runs cannot contain a failure code."
        }
        require(status != WorkflowRunStatus.FAILED || !failureCode.isNullOrBlank()) {
            "Failed runs require a failure code."
        }
        require(run.status == WorkflowRunStatus.RUNNING || run.status == WorkflowRunStatus.PENDING_APPROVAL) {
            "Only active runs can transition to a terminal state."
        }
        return run.copy(
            status = status,
            updatedAtEpochMillis = nowEpochMillis,
            completedActions = completedActions,
            failureCode = failureCode
        )
    }
}

/** Persistence implementations must encrypt private workflow data and enforce account scoping. */
interface WorkflowHistoryStore {
    fun saveWorkflow(workflow: AivoWorkflow)
    fun listWorkflows(accountId: String, limit: Int = 50): List<AivoWorkflow>
    fun saveRun(run: WorkflowRun)
    fun listRuns(accountId: String, workflowId: String? = null, limit: Int = 50): List<WorkflowRun>
}
