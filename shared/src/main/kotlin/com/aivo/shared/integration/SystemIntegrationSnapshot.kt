package com.aivo.shared.integration

enum class ConnectivityState { ONLINE, OFFLINE, UNKNOWN }
enum class ModuleAvailability { READY, DEGRADED, UNAVAILABLE }
enum class IntegrationReadiness { READY, LIMITED, BLOCKED }

data class ModuleIntegrationStatus(
    val moduleId: String,
    val availability: ModuleAvailability,
    val supportsOfflineUse: Boolean,
    val pendingOperationCount: Int
) {
    init {
        require(moduleId.matches(Regex("[a-z][a-z0-9_.-]{1,63}"))) { "Module ID is invalid." }
        require(pendingOperationCount in 0..10_000) { "Pending operation count is out of bounds." }
        require(availability != ModuleAvailability.UNAVAILABLE || pendingOperationCount == 0) {
            "Unavailable modules cannot claim queued operations."
        }
    }
}

data class SystemIntegrationSnapshot(
    val observedAtEpochMillis: Long,
    val connectivity: ConnectivityState,
    val modules: List<ModuleIntegrationStatus>
) {
    init {
        require(observedAtEpochMillis > 0) { "Observation timestamp must be positive." }
        require(modules.isNotEmpty() && modules.size <= MAX_MODULES) { "Module count is out of bounds." }
        require(modules.map { it.moduleId }.distinct().size == modules.size) { "Module IDs must be unique." }
    }

    fun readiness(): IntegrationReadiness {
        if (modules.any { it.availability == ModuleAvailability.UNAVAILABLE }) {
            return IntegrationReadiness.BLOCKED
        }
        if (connectivity == ConnectivityState.UNKNOWN) return IntegrationReadiness.LIMITED
        if (connectivity == ConnectivityState.OFFLINE && modules.any { !it.supportsOfflineUse }) {
            return IntegrationReadiness.LIMITED
        }
        if (modules.any { it.availability == ModuleAvailability.DEGRADED }) {
            return IntegrationReadiness.LIMITED
        }
        return IntegrationReadiness.READY
    }

    fun queuedOperations(): Int = modules.sumOf { it.pendingOperationCount }

    companion object {
        const val MAX_MODULES = 64
    }
}
