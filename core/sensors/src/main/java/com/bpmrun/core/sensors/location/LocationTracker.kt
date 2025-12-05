package com.bpmrun.core.sensors.location

import kotlinx.coroutines.flow.Flow

/**
 * Interface for tracking GPS location during running sessions.
 *
 * Provides real-time location updates for calculating distance and pace.
 * Implementations should use FusedLocationProviderClient for battery-efficient
 * location tracking.
 *
 * **Note:** This interface is defined but not yet implemented.
 * See `LocationTrackerImpl` (TODO) for the planned implementation.
 *
 * @see LocationData for the data model emitted by [getLocationFlow].
 */
interface LocationTracker {
    /**
     * Starts tracking location updates.
     *
     * Begins requesting GPS location at intervals defined in [Constants.GPS_UPDATE_INTERVAL_MS].
     * Requires ACCESS_FINE_LOCATION permission to be granted.
     *
     * @throws com.bpmrun.core.common.exception.PermissionDeniedException
     *         if location permission is not granted.
     */
    fun startTracking()

    /**
     * Stops tracking location and releases GPS resources.
     *
     * Safe to call even if tracking is not currently active.
     */
    fun stopTracking()

    /**
     * Returns a [Flow] that emits [LocationData] on each location update.
     *
     * @return A flow of location updates with coordinates, accuracy, and timestamp.
     */
    fun getLocationFlow(): Flow<LocationData>

    /**
     * Checks if location services are available and enabled.
     *
     * @return `true` if GPS is available and location permission is granted;
     *         `false` otherwise.
     */
    fun isAvailable(): Boolean
}

/**
 * Data class representing a single GPS location fix.
 *
 * @property latitude Latitude in degrees (-90 to 90).
 * @property longitude Longitude in degrees (-180 to 180).
 * @property altitude Altitude in meters above sea level, if available.
 * @property accuracy Estimated horizontal accuracy radius in meters, if available.
 * @property timestamp Unix timestamp in milliseconds when this fix was obtained.
 */
data class LocationData(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double? = null,
    val accuracy: Float? = null,
    val timestamp: Long
)
