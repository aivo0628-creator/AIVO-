package com.aivo.shared.navigation

/**
 * Coordinates are intentionally value objects: callers should keep them in memory
 * for the active route only and must not persist them without a separate consent flow.
 */
data class AivoCoordinates(
    val latitude: Double,
    val longitude: Double
) {
    init {
        require(latitude.isFinite() && latitude in -90.0..90.0) { "Latitude is out of range." }
        require(longitude.isFinite() && longitude in -180.0..180.0) { "Longitude is out of range." }
    }
}

enum class AivoLocationSource {
    MANUAL,
    FOREGROUND_DEVICE
}

data class AivoLocationGrant(
    val enabled: Boolean,
    val source: AivoLocationSource,
    val grantedAtEpochMillis: Long
) {
    init {
        require(grantedAtEpochMillis >= 0L) { "Grant timestamp cannot be negative." }
    }

    val permitsLocationUse: Boolean
        get() = enabled && (source == AivoLocationSource.MANUAL || grantedAtEpochMillis > 0L)
}

data class AivoRouteRequest(
    val requestId: String,
    val origin: AivoCoordinates,
    val destination: AivoCoordinates,
    val localeTag: String,
    val avoidTolls: Boolean = false
) {
    init {
        require(requestId.isNotBlank() && requestId.length <= 80) { "Request ID must contain 1–80 characters." }
        require(localeTag.isNotBlank() && localeTag.length <= 35) { "Locale tag must contain 1–35 characters." }
        require(origin != destination) { "Origin and destination must be different." }
    }
}

/** A disabled grant always blocks device-coordinate access; background access is never supported. */
object AivoLocationAccessPolicy {
    fun canReadDeviceLocation(grant: AivoLocationGrant, appIsForeground: Boolean): Boolean =
        grant.enabled &&
            grant.source == AivoLocationSource.FOREGROUND_DEVICE &&
            grant.grantedAtEpochMillis > 0L &&
            appIsForeground

    fun canUseManualLocation(grant: AivoLocationGrant): Boolean =
        grant.enabled && grant.source == AivoLocationSource.MANUAL
}
