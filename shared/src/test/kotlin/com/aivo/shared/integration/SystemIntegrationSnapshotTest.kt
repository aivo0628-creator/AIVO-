package com.aivo.shared.integration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SystemIntegrationSnapshotTest {
    private fun module(
        id: String,
        availability: ModuleAvailability = ModuleAvailability.READY,
        offline: Boolean = true,
        pending: Int = 0
    ) = ModuleIntegrationStatus(id, availability, offline, pending)

    @Test
    fun reportsReadyWhenEveryModuleIsReadyForCurrentConnectivity() {
        val snapshot = SystemIntegrationSnapshot(
            1_700_000_000_000,
            ConnectivityState.ONLINE,
            listOf(module("chat"), module("documents"))
        )
        assertEquals(IntegrationReadiness.READY, snapshot.readiness())
    }

    @Test
    fun offlineOperationIsLimitedWhenAnyModuleNeedsNetwork() {
        val snapshot = SystemIntegrationSnapshot(
            1_700_000_000_000,
            ConnectivityState.OFFLINE,
            listOf(module("notes"), module("research", offline = false, pending = 2))
        )
        assertEquals(IntegrationReadiness.LIMITED, snapshot.readiness())
        assertEquals(2, snapshot.queuedOperations())
    }

    @Test
    fun unavailableModuleBlocksSystemAndDegradedModuleLimitsIt() {
        val degraded = SystemIntegrationSnapshot(
            1_700_000_000_000,
            ConnectivityState.ONLINE,
            listOf(module("weather", ModuleAvailability.DEGRADED))
        )
        assertEquals(IntegrationReadiness.LIMITED, degraded.readiness())

        val unavailable = SystemIntegrationSnapshot(
            1_700_000_000_000,
            ConnectivityState.ONLINE,
            listOf(module("camera", ModuleAvailability.UNAVAILABLE))
        )
        assertEquals(IntegrationReadiness.BLOCKED, unavailable.readiness())
    }

    @Test
    fun rejectsDuplicateModulesInvalidIdsAndUnboundedQueueCounts() {
        assertThrows(IllegalArgumentException::class.java) {
            SystemIntegrationSnapshot(1, ConnectivityState.ONLINE, listOf(module("chat"), module("chat")))
        }
        assertThrows(IllegalArgumentException::class.java) {
            module("Invalid Module")
        }
        assertThrows(IllegalArgumentException::class.java) {
            module("sync", pending = 10_001)
        }
        assertThrows(IllegalArgumentException::class.java) {
            module("sync", ModuleAvailability.UNAVAILABLE, pending = 1)
        }
    }

    @Test
    fun unknownConnectivityNeverClaimsFullReadiness() {
        val snapshot = SystemIntegrationSnapshot(
            1_700_000_000_000,
            ConnectivityState.UNKNOWN,
            listOf(module("chat"))
        )
        assertEquals(IntegrationReadiness.LIMITED, snapshot.readiness())
    }
}
