package com.bpmrun.core.sensors.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.Looper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationTrackerImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : LocationTracker {
    
    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)
    
    private var locationCallback: LocationCallback? = null
    private var lastKnownLocation: Location? = null
    
    // Statistics tracking
    private var totalDistance = 0.0 // meters
    private var lastLocation: Location? = null
    private var isTracking = false // Track if we're actively tracking
    private var hasStarted = false // Track if we've ever started (to prevent reset on resume)
    
    override fun isAvailable(): Boolean {
        return try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) 
                as android.location.LocationManager
            locationManager.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER) ||
            locationManager.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER)
        } catch (e: Exception) {
            Timber.e(e, "Error checking location availability")
            false
        }
    }
    
    override fun startTracking() {
        if (!isAvailable()) {
            Timber.w("Location services not available")
            return
        }
        
        // Only reset if this is the first time starting (not a resume)
        if (!hasStarted) {
            totalDistance = 0.0
            lastLocation = null
            lastKnownLocation = null
            hasStarted = true
            Timber.d("Starting location tracking - resetting counters")
        } else {
            Timber.d("Resuming location tracking - keeping existing counters")
        }
        
        isTracking = true
    }
    
    override fun stopTracking() {
        // Don't remove callback - just stop calculating distance
        // The Flow continues to receive updates for the ViewModel
        isTracking = false
        // Clear lastLocation so we don't calculate distance from pause point when resuming
        lastLocation = null
        Timber.d("Stopped location tracking (paused) - cleared lastLocation, isTracking=false")
    }
    
    fun reset() {
        // Call this when completely stopping a run (not just pausing)
        // Don't remove the callback - the Flow stays active for ViewModel lifetime
        // Just reset all tracking state
        isTracking = false
        hasStarted = false
        totalDistance = 0.0
        lastLocation = null
        lastKnownLocation = null
        Timber.d("Reset location tracking completely - ready for next run")
    }
    
    @SuppressLint("MissingPermission")
    override fun getLocationFlow(): Flow<LocationData> = callbackFlow {
        Timber.d("getLocationFlow() - Flow collected, checking availability...")
        
        if (!isAvailable()) {
            Timber.w("Location services not available - GPS/Network disabled")
            close()
            return@callbackFlow
        }
        
        Timber.d("Location services available, creating location request...")
        Timber.d("Current isTracking state: $isTracking")
        
        // Get last known location first (for immediate feedback)
        try {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                location?.let {
                    Timber.d("Got last known location: lat=${it.latitude}, lng=${it.longitude}")
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Error getting last known location")
        }
        
        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            1000L // Update every 1 second (more frequent for testing)
        ).apply {
            setMinUpdateIntervalMillis(500L) // At most twice per second
            setMaxUpdateDelayMillis(2000L) // Max delay 2 seconds
            setWaitForAccurateLocation(false)
            setMinUpdateDistanceMeters(0f) // Get updates even if not moving
        }.build()
        
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                Timber.d("onLocationResult() - Received ${result.locations.size} location(s)")
                
                // Process ALL locations from batch
                result.locations.forEach { location ->
                    Timber.d("FusedLocationProvider - lat=${location.latitude}, lng=${location.longitude}, isTracking=$isTracking")
                    lastKnownLocation = location
                    
                    // Only calculate distance if actively tracking
                    if (isTracking) {
                        lastLocation?.let { last ->
                            val distance = last.distanceTo(location)
                            
                            // Simple filtering: accept movements >= 1 meter
                            // This works well for walking/running while filtering GPS drift
                            if (distance >= 1.0) {
                                Timber.d("FusedLocationProvider - Distance: +${String.format("%.1f", distance)}m, accuracy: ${location.accuracy}m, Total: ${String.format("%.1f", totalDistance + distance)}m")
                                totalDistance += distance
                                lastLocation = location
                            } else {
                                Timber.d("FusedLocationProvider - Ignored ${String.format("%.1f", distance)}m (< 1m threshold)")
                            }
                        } ?: run {
                            Timber.d("FusedLocationProvider - First tracking point")
                            lastLocation = location
                        }
                    } else {
                        Timber.d("FusedLocationProvider - Not tracking, skipping distance")
                    }
                    
                    val locationData = LocationData(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        altitude = if (location.hasAltitude()) location.altitude else null,
                        accuracy = if (location.hasAccuracy()) location.accuracy else null,
                        timestamp = location.time
                    )
                    
                    trySend(locationData)
                }
            }
        }
        
        locationCallback = callback
        
        try {
            Timber.d("Registering location callback with FusedLocationProviderClient...")
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                callback,
                Looper.getMainLooper()
            )
            Timber.d("✓ Location updates successfully requested via FusedLocationProviderClient")
            Timber.d("Flow is now active and waiting for location updates...")
        } catch (e: SecurityException) {
            Timber.e(e, "✗ Location permission not granted")
            close(e)
        } catch (e: Exception) {
            Timber.e(e, "✗ Error requesting location updates")
            close(e)
        }
        
        awaitClose {
            fusedLocationClient.removeLocationUpdates(callback)
            locationCallback = null
            Timber.d("Location flow closed")
        }
    }
    
    /**
     * Get total distance tracked in meters
     */
    fun getTotalDistance(): Double = totalDistance
    
    /**
     * Get current pace in minutes per kilometer
     * Returns null if no valid pace can be calculated
     */
    fun getCurrentPace(durationMillis: Long): Double? {
        if (totalDistance < 10.0 || durationMillis < 1000) {
            return null // Not enough data
        }
        
        val distanceKm = totalDistance / 1000.0
        val durationMinutes = durationMillis / 60000.0
        
        return durationMinutes / distanceKm // min/km
    }
    
    /**
     * Get last known location
     */
    fun getLastKnownLocation(): Location? = lastKnownLocation
}
