package com.bpmrun.core.sensors.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import androidx.core.content.ContextCompat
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

/**
 * Implementation of [LocationTracker] using Google's FusedLocationProviderClient.
 *
 * Provides battery-efficient GPS tracking for running sessions with:
 * - Real-time location updates via Kotlin Flow
 * - Distance calculation with GPS drift filtering
 * - Average and instantaneous pace calculation
 * - Pause/resume support without losing data
 *
 * Filters out small GPS movements below minimum distance threshold
 * to avoid drift affecting distance calculations.
 *
 * @property context Application context for accessing location services.
 *
 * @see LocationTracker
 * @see LocationData
 */
@Singleton
class LocationTrackerImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : LocationTracker {
    
    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)
    
    /** Active location callback, null when not tracking. */
    private var locationCallback: LocationCallback? = null
    
    /** Most recent location fix received from GPS. */
    private var lastKnownLocation: Location? = null
    

    /** Total distance accumulated during this session in meters. */
    private var totalDistance = 0.0
    
    /** Previous location used for distance calculation. */
    private var lastLocation: Location? = null
    
    /** Flag indicating whether distance calculation is active (not paused). */
    private var isTracking = false
    
    /** Flag indicating if session has started (to prevent reset on resume). */
    private var hasStarted = false
    
    /** Timestamp of last GPS update for detecting stationary periods. */
    private var lastLocationUpdateTime = 0L
    
    
    /**
     * Represents a single movement segment for pace calculation.
     *
     * @property distance Distance covered in meters.
     * @property timestamp Unix timestamp when movement was recorded.
     */
    private data class RecentMovement(val distance: Double, val timestamp: Long)
    
    /** Recent movements within [CURRENT_PACE_WINDOW_MS] for instantaneous pace. */
    private val recentMovements = mutableListOf<RecentMovement>()
    
    companion object {
        /** Minimum distance in meters to register as movement (filters GPS drift). */
        private const val MIN_DISTANCE_THRESHOLD = 1.0
        
        /** Maximum acceptable accuracy in meters (rejects poor GPS fixes). */
        private const val MAX_ACCURACY_THRESHOLD = 30.0
        
        /** Time window in milliseconds for instantaneous pace calculation. */
        private const val CURRENT_PACE_WINDOW_MS = 30000L
    }
    
    /**
     * Checks if location permissions are granted.
     *
     * @return `true` if either fine or coarse location permission is granted.
     */
    private fun hasLocationPermission(): Boolean {
        val fineLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        
        val coarseLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        
        return fineLocation || coarseLocation
    }
    
    override fun isAvailable(): Boolean {
        // First check permissions
        if (!hasLocationPermission()) {
            Timber.w("Location permissions not granted")
            return false
        }
        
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
        if (!hasLocationPermission()) {
            Timber.e("Cannot start tracking: Location permissions not granted")
            return
        }
        
        if (!isAvailable()) {
            Timber.w("Location services not available")
            return
        }
        
        // Only reset if this is the first time starting (not a resume)
        if (!hasStarted) {
            totalDistance = 0.0
            lastLocation = null
            lastKnownLocation = null
            recentMovements.clear()
            lastLocationUpdateTime = 0L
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
    
    /**
     * Completely resets location tracking state.
     *
     * Call this when ending a run session (not just pausing). Clears all
     * accumulated distance and pace data. The Flow remains active for
     * ViewModel lifetime.
     *
     * @see stopTracking for pause functionality that preserves data.
     */
    fun reset() {
        isTracking = false
        hasStarted = false
        totalDistance = 0.0
        lastLocation = null
        lastKnownLocation = null
        lastLocationUpdateTime = 0L
        recentMovements.clear()
        Timber.d("Reset location tracking completely")
    }
    
    override fun getLocationFlow(): Flow<LocationData> = callbackFlow {
        Timber.d("getLocationFlow() - Flow collected, checking permissions and availability...")
        
        if (!hasLocationPermission()) {
            val error = SecurityException("Location permissions not granted")
            Timber.e(error, "Cannot get location flow: Missing permissions")
            close(error)
            return@callbackFlow
        }
        
        if (!isAvailable()) {
            Timber.w("Location services not available - GPS/Network disabled")
            close()
            return@callbackFlow
        }
        
        Timber.d("Location services available, creating location request...")
        Timber.d("Current isTracking state: $isTracking")
        
        // Get last known location first (for immediate feedback)
        try {
            // Permission already checked above - safe to suppress
            @Suppress("MissingPermission")
            val lastLocationTask = fusedLocationClient.lastLocation
            lastLocationTask.addOnSuccessListener { location ->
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
                    
                    // Track last update time for detecting when stopped
                    lastLocationUpdateTime = System.currentTimeMillis()
                    
                    // Only calculate distance if actively tracking
                    if (isTracking) {
                        // Check accuracy first - reject poor quality locations
                        val accuracy = if (location.hasAccuracy()) location.accuracy else Float.MAX_VALUE
                        
                        if (accuracy > MAX_ACCURACY_THRESHOLD) {
                            Timber.d("FusedLocationProvider - Rejected: poor accuracy (${accuracy}m)")
                            return@forEach // Skip this location
                        }
                        
                        lastLocation?.let { last ->
                            val distance = last.distanceTo(location).toDouble()
                            
                            // Only register movement if distance exceeds threshold
                            if (distance >= MIN_DISTANCE_THRESHOLD) {
                                Timber.d("FusedLocationProvider - Movement detected: ${distance}m (accuracy: ${accuracy}m)")
                                totalDistance += distance
                                lastLocation = location
                                
                                // Track recent movement for current pace calculation
                                recentMovements.add(RecentMovement(distance, System.currentTimeMillis()))
                                cleanOldMovements()
                            } else {
                                Timber.d("FusedLocationProvider - GPS drift ignored: ${distance}m < ${MIN_DISTANCE_THRESHOLD}m threshold")
                            }
                        } ?: run {
                            Timber.d("FusedLocationProvider - First tracking point (accuracy: ${accuracy}m)")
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
            // Permission already checked above - safe to suppress
            @Suppress("MissingPermission")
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
     * Removes movements older than [CURRENT_PACE_WINDOW_MS] from tracking.
     *
     * Called automatically during pace calculations to maintain accurate
     * instantaneous pace measurements.
     */
    private fun cleanOldMovements() {
        val cutoffTime = System.currentTimeMillis() - CURRENT_PACE_WINDOW_MS
        recentMovements.removeAll { it.timestamp < cutoffTime }
    }
    
    /**
     * Returns the total distance tracked in meters.
     *
     * @return Accumulated distance since session start (or last [reset]).
     */
    fun getTotalDistance(): Double = totalDistance
    
    /**
     * Calculates average pace in minutes per kilometer for the entire run.
     *
     * Includes all elapsed time (including breaks). For example, walking 200m
     * in 5 minutes then stopping for 5 minutes yields 50 min/km average pace.
     *
     * @param durationMillis Total elapsed time since session start in milliseconds.
     * @return Average pace in min/km, or 0.0 if insufficient data (< 10m or < 1s).
     *
     * @see getCurrentInstantaneousPace for real-time movement pace.
     */
    fun getCurrentPace(durationMillis: Long): Double {
        // Need minimum distance and time to calculate meaningful pace
        if (totalDistance < 10.0 || durationMillis < 1000) {
            return 0.0
        }
        
        // Calculate average pace: total time / total distance
        val distanceKm = totalDistance / 1000.0
        val durationMinutes = durationMillis / 60000.0
        
        return durationMinutes / distanceKm // min/km (average for entire run)
    }
    
    /**
     * Calculates instantaneous pace based on recent movement.
     *
     * Uses a sliding window of the last [CURRENT_PACE_WINDOW_MS] (30 seconds)
     * to calculate current movement intensity. Unlike [getCurrentPace], this
     * reflects actual running speed without being diluted by breaks.
     *
     * Used for accurate real-time calorie calculations.
     *
     * @return Current pace in min/km, or 0.0 if no recent movement
     *         (< 3 seconds or < 3 meters of data).
     *
     * @see getCurrentPace for average pace over entire run.
     */
    fun getCurrentInstantaneousPace(): Double {
        cleanOldMovements() // Remove stale data
        
        if (recentMovements.isEmpty()) {
            return 0.0 // No recent movement
        }
        
        // Sum distance covered in last 30 seconds
        val recentDistance = recentMovements.sumOf { it.distance }
        
        // Calculate time span (use full 30-second window, not just oldest-newest)
        val now = System.currentTimeMillis()
        val oldestTime = recentMovements.minOf { it.timestamp }
        val timeSpanMillis = now - oldestTime
        
        // Require at least 3 seconds of data and 3 meters to get reliable pace
        // This captures slow walking while filtering GPS noise
        if (timeSpanMillis < 3000 || recentDistance < 3.0) {
            return 0.0 // Not enough data for reliable pace
        }
        
        // Calculate pace: time / distance
        val distanceKm = recentDistance / 1000.0
        val timeMinutes = timeSpanMillis / 60000.0
        
        return timeMinutes / distanceKm // min/km (current pace)
    }
    
    /**
     * Returns the most recent location fix.
     *
     * @return Last known [Location] from GPS, or null if no location has been received.
     */
    fun getLastKnownLocation(): Location? = lastKnownLocation
}
