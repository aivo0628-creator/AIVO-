package com.aivo.shared.navigation

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AivoNavigationContractsTest {
    @Test
    fun coordinatesRejectOutOfRangeAndNonFiniteValues() {
        assertTrue(runCatching { AivoCoordinates(90.0, 180.0) }.isSuccess)
        assertFalse(runCatching { AivoCoordinates(90.1, 0.0) }.isSuccess)
        assertFalse(runCatching { AivoCoordinates(0.0, -180.1) }.isSuccess)
        assertFalse(runCatching { AivoCoordinates(Double.NaN, 0.0) }.isSuccess)
        assertFalse(runCatching { AivoCoordinates(0.0, Double.POSITIVE_INFINITY) }.isSuccess)
    }

    @Test
    fun deviceLocationRequiresEnabledForegroundGrantAndForegroundApp() {
        val enabled = AivoLocationGrant(true, AivoLocationSource.FOREGROUND_DEVICE, 1L)
        val disabled = enabled.copy(enabled = false)
        assertTrue(AivoLocationAccessPolicy.canReadDeviceLocation(enabled, appIsForeground = true))
        assertFalse(AivoLocationAccessPolicy.canReadDeviceLocation(enabled, appIsForeground = false))
        assertFalse(AivoLocationAccessPolicy.canReadDeviceLocation(disabled, appIsForeground = true))
    }

    @Test
    fun manualLocationDoesNotRequireDevicePermission() {
        val manual = AivoLocationGrant(true, AivoLocationSource.MANUAL, 0L)
        assertTrue(AivoLocationAccessPolicy.canUseManualLocation(manual))
        assertFalse(AivoLocationAccessPolicy.canReadDeviceLocation(manual, appIsForeground = true))
        assertFalse(AivoLocationAccessPolicy.canUseManualLocation(manual.copy(enabled = false)))
    }

    @Test
    fun routeRequestValidatesIdentifiersLocaleAndDistinctEndpoints() {
        val origin = AivoCoordinates(24.86, 67.01)
        val destination = AivoCoordinates(31.52, 74.35)
        assertTrue(runCatching {
            AivoRouteRequest("route-1", origin, destination, "ur-PK", avoidTolls = true)
        }.isSuccess)
        assertFalse(runCatching {
            AivoRouteRequest(" ", origin, destination, "en")
        }.isSuccess)
        assertFalse(runCatching {
            AivoRouteRequest("route-2", origin, origin, "en")
        }.isSuccess)
    }
}
