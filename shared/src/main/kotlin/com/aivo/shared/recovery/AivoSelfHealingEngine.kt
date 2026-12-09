package com.aivo.shared.recovery

enum class AivoFailureCategory {
    NETWORK_UNAVAILABLE,
    BACKEND_NOT_CONFIGURED,
    PERMISSION_DENIED,
    HEALTH_CONNECT_UNAVAILABLE,
    ENCRYPTED_STORAGE_READ_FAILED,
    ENCRYPTED_STORAGE_WRITE_FAILED,
    ENCRYPTED_DATA_CORRUPT,
    VIDEO_SOURCE_ACCESS_LOST,
    BACKGROUND_SERVICE_STOPPED,
    BACKUP_AUTHENTICATION_FAILED,
    UNKNOWN
}

enum class AivoRecoveryAction {
    RETRY_WITH_BACKOFF,
    CONFIGURE_PROVIDER,
    OPEN_APP_SETTINGS,
    OPEN_HEALTH_CONNECT_SETTINGS,
    RESELECT_MEDIA_SOURCE,
    RESTART_USER_TASK,
    REENTER_BACKUP_PASSPHRASE,
    STOP_AND_PRESERVE_DATA,
    REPORT_ONLY
}

data class AivoRecoveryPlan(
    val category: AivoFailureCategory,
    val action: AivoRecoveryAction,
    val retryAfterMillis: Long?,
    val requiresUserAction: Boolean,
    val preservesUserData: Boolean,
    val explanationCode: String
) {
    init {
        require(retryAfterMillis == null || retryAfterMillis in 0L..60_000L)
        require(explanationCode.matches(Regex("[a-z0-9_]{3,64}")))
        require(preservesUserData) { "Automatic recovery must never delete or overwrite user data." }
    }
}

object AivoSelfHealingEngine {
    const val MAX_AUTOMATIC_RETRIES = 3

    fun plan(category: AivoFailureCategory, retryCount: Int): AivoRecoveryPlan {
        require(retryCount >= 0)
        return when (category) {
            AivoFailureCategory.NETWORK_UNAVAILABLE -> {
                if (retryCount < MAX_AUTOMATIC_RETRIES) {
                    AivoRecoveryPlan(category, AivoRecoveryAction.RETRY_WITH_BACKOFF, 1_000L * (1 shl retryCount), false, true, "network_retry_available")
                } else {
                    AivoRecoveryPlan(category, AivoRecoveryAction.REPORT_ONLY, null, true, true, "network_retry_limit_reached")
                }
            }
            AivoFailureCategory.BACKEND_NOT_CONFIGURED ->
                AivoRecoveryPlan(category, AivoRecoveryAction.CONFIGURE_PROVIDER, null, true, true, "backend_provider_not_configured")
            AivoFailureCategory.PERMISSION_DENIED ->
                AivoRecoveryPlan(category, AivoRecoveryAction.OPEN_APP_SETTINGS, null, true, true, "permission_requires_user_action")
            AivoFailureCategory.HEALTH_CONNECT_UNAVAILABLE ->
                AivoRecoveryPlan(category, AivoRecoveryAction.OPEN_HEALTH_CONNECT_SETTINGS, null, true, true, "health_connect_unavailable")
            AivoFailureCategory.ENCRYPTED_STORAGE_READ_FAILED,
            AivoFailureCategory.ENCRYPTED_STORAGE_WRITE_FAILED,
            AivoFailureCategory.ENCRYPTED_DATA_CORRUPT ->
                AivoRecoveryPlan(category, AivoRecoveryAction.STOP_AND_PRESERVE_DATA, null, true, true, "encrypted_storage_requires_manual_recovery")
            AivoFailureCategory.VIDEO_SOURCE_ACCESS_LOST ->
                AivoRecoveryPlan(category, AivoRecoveryAction.RESELECT_MEDIA_SOURCE, null, true, true, "video_source_permission_lost")
            AivoFailureCategory.BACKGROUND_SERVICE_STOPPED ->
                AivoRecoveryPlan(category, AivoRecoveryAction.RESTART_USER_TASK, null, true, true, "background_task_requires_user_restart")
            AivoFailureCategory.BACKUP_AUTHENTICATION_FAILED ->
                AivoRecoveryPlan(category, AivoRecoveryAction.REENTER_BACKUP_PASSPHRASE, null, true, true, "backup_passphrase_or_integrity_failed")
            AivoFailureCategory.UNKNOWN ->
                AivoRecoveryPlan(category, AivoRecoveryAction.REPORT_ONLY, null, true, true, "unknown_failure_report_only")
        }
    }
}
