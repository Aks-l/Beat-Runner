package com.bpmrun.core.sensors.location

import kotlinx.coroutines.flow.Flow

/**
 * Interface for tracking location during runs
 */
interface LocationTracker {
    /**
     * Start tracking location
     */
    fun startTracking()
    
    /**
     * Stop tracking location
     */
    fun stopTracking()
    
    /**
     * Get a flow of location updates
     */
    fun getLocationFlow(): Flow<LocationData>
    
    /**
     * Check if location services are available
     */
    fun isAvailable(): Boolean
}

data class LocationData(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double? = null,
    val accuracy: Float? = null,
    val timestamp: Long
)
