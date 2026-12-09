package com.aivo.shared.developer

enum class DeveloperTaskStatus {
    QUEUED,
    WAITING_FOR_APPROVAL,
    RUNNING,
    SUCCEEDED,
    FAILED,
    CANCELLED
}

enum class DeveloperTaskCapability {
    INSPECT_WORKSPACE,
    CREATE_FILES,
    MODIFY_FILES,
    RUN_TESTS,
    RUN_BUILD,
    RUN_SHELL_COMMAND,
    PRIVILEGED_COMMAND
}

data class DeveloperTaskRequest(
    val taskId: String,
    val workspaceId: String,
    val title: String,
    val instructions: String,
    val createdAtEpochMillis: Long,
    val expiresAtEpochMillis: Long,
    val requestedCapabilities: Set<DeveloperTaskCapability>
) {
    init {
        require(taskId.matches(Regex("[a-fA-F0-9-]{16,64}"))) { "Task ID is invalid." }
        require(workspaceId.matches(Regex("[a-fA-F0-9-]{16,64}"))) { "Workspace ID is invalid." }
        require(title.isNotBlank() && title.length <= MAX_TITLE_LENGTH) { "Task title must contain 1–120 characters." }
        require(instructions.isNotBlank() && instructions.length <= MAX_INSTRUCTIONS_LENGTH) {
            "Task instructions must contain 1–8,000 characters."
        }
        require(createdAtEpochMillis > 0 && expiresAtEpochMillis > createdAtEpochMillis) {
            "Task expiry must be later than its creation time."
        }
        require(requestedCapabilities.isNotEmpty()) { "At least one task capability must be requested." }
    }

    companion object {
        const val MAX_TITLE_LENGTH = 120
        const val MAX_INSTRUCTIONS_LENGTH = 8_000
    }
}

data class SignedDeveloperTask(
    val request: DeveloperTaskRequest,
    val signatureAlgorithm: String,
    val signatureBase64: String
) {
    init {
        require(signatureAlgorithm == SUPPORTED_SIGNATURE_ALGORITHM) { "Unsupported task signature algorithm." }
        require(signatureBase64.isNotBlank() && signatureBase64.length <= 512) { "Task signature is invalid." }
    }

    companion object {
        const val SUPPORTED_SIGNATURE_ALGORITHM = "HMAC-SHA256"
    }
}

data class DeveloperTaskApproval(
    val taskId: String,
    val approvedCapabilities: Set<DeveloperTaskCapability>,
    val approvedAtEpochMillis: Long,
    val expiresAtEpochMillis: Long
) {
    init {
        require(taskId.matches(Regex("[a-fA-F0-9-]{16,64}"))) { "Task ID is invalid." }
        require(approvedCapabilities.isNotEmpty()) { "At least one capability must be approved." }
        require(approvedAtEpochMillis > 0 && expiresAtEpochMillis > approvedAtEpochMillis) {
            "Approval expiry must be later than approval time."
        }
    }

    fun covers(request: DeveloperTaskRequest, nowEpochMillis: Long): Boolean =
        taskId == request.taskId &&
            nowEpochMillis in approvedAtEpochMillis until expiresAtEpochMillis &&
            request.requestedCapabilities.all { it in approvedCapabilities }
}

data class DeveloperTaskProgress(
    val taskId: String,
    val status: DeveloperTaskStatus,
    val percent: Int,
    val activeStep: String,
    val message: String,
    val changedFiles: List<String>,
    val updatedAtEpochMillis: Long
) {
    init {
        require(taskId.matches(Regex("[a-fA-F0-9-]{16,64}"))) { "Task ID is invalid." }
        require(percent in 0..100) { "Task progress must be between 0 and 100." }
        require(activeStep.length <= 160 && message.length <= 1_000) { "Task progress text is too long." }
        require(changedFiles.size <= MAX_CHANGED_FILES) { "Too many changed-file entries." }
        require(changedFiles.all { it.isNotBlank() && it.length <= 512 && !it.startsWith("/") && !it.contains("..") }) {
            "Changed-file paths must be safe relative paths."
        }
        require(updatedAtEpochMillis > 0) { "Progress timestamp is invalid." }
        require(status != DeveloperTaskStatus.SUCCEEDED || percent == 100) {
            "A successful task must report 100 percent progress."
        }
    }

    companion object {
        const val MAX_CHANGED_FILES = 100
    }
}

object DeveloperTaskPolicy {
    private val approvalRequired = setOf(
        DeveloperTaskCapability.MODIFY_FILES,
        DeveloperTaskCapability.RUN_SHELL_COMMAND,
        DeveloperTaskCapability.PRIVILEGED_COMMAND
    )

    fun requiresUserApproval(capabilities: Set<DeveloperTaskCapability>): Boolean =
        capabilities.any { it in approvalRequired }

    fun canStart(
        signedTaskVerified: Boolean,
        request: DeveloperTaskRequest,
        approval: DeveloperTaskApproval?,
        nowEpochMillis: Long
    ): Boolean {
        if (!signedTaskVerified || nowEpochMillis !in request.createdAtEpochMillis until request.expiresAtEpochMillis) {
            return false
        }
        if (!requiresUserApproval(request.requestedCapabilities)) return true
        return approval?.covers(request, nowEpochMillis) == true
    }
}

fun interface DeveloperTaskSignatureVerifier {
    fun verify(task: SignedDeveloperTask): Boolean
}
