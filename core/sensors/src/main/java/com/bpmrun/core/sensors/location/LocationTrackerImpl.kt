package com.bpmrun.core.sensors.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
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
    private var lastLocationUpdateTime = 0L // Track last GPS update for detecting when stopped
    
    // Current pace tracking (for calorie calculation)
    private data class RecentMovement(val distance: Double, val timestamp: Long)
    private val recentMovements = mutableListOf<RecentMovement>() // Track movements in last 30 seconds
    
    // GPS drift filtering
    companion object {
        private const val MIN_DISTANCE_THRESHOLD = 1.0 // Minimum 1 meter to register movement (filters GPS drift, captures slow walking)
        private const val MAX_ACCURACY_THRESHOLD = 30.0 // Only accept locations with accuracy < 30m
        private const val CURRENT_PACE_WINDOW_MS = 30000L // Use last 30 seconds for current pace
    }
    
    /**
     * Check if location permissions are granted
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
        locationCallback?.let { callback ->
            fusedLocationClient.removeLocationUpdates(callback)
            locationCallback = null
        }
        isTracking = false
        // Clear lastLocation so we don't calculate distance from pause point when resuming
        lastLocation = null
        Timber.d("Stopped location tracking (paused) - cleared lastLocation")
    }
    
    fun reset() {
        // Call this when completely stopping a run (not just pausing)
        stopTracking()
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
            Timber.w("Location services not available")
            close()
            return@callbackFlow
        }
        
        Timber.d("Location services available, creating location request...")
        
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
            // Try FusedLocationProviderClient first (works on real devices)
            // Permission already checked above - safe to suppress
            @Suppress("MissingPermission")
            val updateTask = fusedLocationClient.requestLocationUpdates(
                locationRequest,
                callback,
                Looper.getMainLooper()
            )
            updateTask
            Timber.d("Location updates requested via FusedLocationProviderClient")
            
            // EMULATOR WORKAROUND: Also use LocationManager for emulator compatibility
            // On real devices, the callback above will handle everything
            // On emulator, LocationManager works more reliably
            setupLocationManagerFallback()
        } catch (e: SecurityException) {
            Timber.e(e, "Location permission not granted")
            close(e)
        } catch (e: Exception) {
            Timber.e(e, "Error requesting location updates")
            close(e)
        }
        
        awaitClose {
            fusedLocationClient.removeLocationUpdates(callback)
            locationCallback = null
            Timber.d("Location flow closed")
        }
    }
    
    private suspend fun kotlinx.coroutines.channels.ProducerScope<LocationData>.setupLocationManagerFallback() {
        // Fallback using LocationManager (primarily for emulator)
        // Real devices will get updates from FusedLocationProviderClient callback
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        
        val locationListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                Timber.d("LocationManager - got location: lat=${location.latitude}, lng=${location.longitude}, isTracking=$isTracking")
                
                // Check if this is a new location
                val isNewLocation = lastKnownLocation?.let { last ->
                    last.latitude != location.latitude || last.longitude != location.longitude
                } ?: true
                
                if (isNewLocation) {
                    Timber.d("LocationManager - New location detected!")
                    lastKnownLocation = location
                    
                    // Only calculate distance if actively tracking
                    if (isTracking) {
                        // Check accuracy first - reject poor quality locations
                        val accuracy = if (location.hasAccuracy()) location.accuracy else Float.MAX_VALUE
                        
                        if (accuracy > MAX_ACCURACY_THRESHOLD) {
                            Timber.d("LocationManager - Rejected: poor accuracy (${accuracy}m)")
                            return // Skip this location
                        }
                        
                        lastLocation?.let { last ->
                            val distance = last.distanceTo(location).toDouble()
                            
                            // Only register movement if distance exceeds threshold
                            if (distance >= MIN_DISTANCE_THRESHOLD) {
                                Timber.d("LocationManager - Movement detected: ${distance}m (accuracy: ${accuracy}m)")
                                totalDistance += distance
                                lastLocation = location
                                
                                // Track recent movement for current pace calculation
                                recentMovements.add(RecentMovement(distance, System.currentTimeMillis()))
                                cleanOldMovements()
                            } else {
                                Timber.d("LocationManager - GPS drift ignored: ${distance}m < ${MIN_DISTANCE_THRESHOLD}m threshold")
                            }
                        } ?: run {
                            Timber.d("LocationManager - First tracking point (accuracy: ${accuracy}m)")
                            lastLocation = location
                        }
                    } else {
                        Timber.d("LocationManager - Not tracking, skipping distance calculation")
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
        
        try {
            // Permission already checked before calling this function - safe to suppress
            @Suppress("MissingPermission")
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                1000L, // Min time between updates: 1 second
                0f,    // Min distance between updates: 0 meters
                locationListener,
                Looper.getMainLooper()
            )
            Timber.d("LocationManager fallback registered")
            
            // Keep the coroutine alive (flow stays open)
            kotlinx.coroutines.delay(Long.MAX_VALUE)
        } catch (e: Exception) {
            Timber.e(e, "LocationManager - Error setting up fallback")
        } finally {
            locationManager.removeUpdates(locationListener)
            Timber.d("LocationManager fallback removed")
        }
    }
    
    /**
     * Remove movements older than 30 seconds from tracking
     */
    private fun cleanOldMovements() {
        val cutoffTime = System.currentTimeMillis() - CURRENT_PACE_WINDOW_MS
        recentMovements.removeAll { it.timestamp < cutoffTime }
    }
    
    /**
     * Get total distance tracked in meters
     */
    fun getTotalDistance(): Double = totalDistance
    
    /**
     * Get average pace in minutes per kilometer for entire run
     * Includes break time - if you walk 200m in 5 min then stop for 5 min,
     * pace will be 10 min per 200m = 50 min/km average
     * Returns 0.0 if not enough data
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
     * Get current instantaneous pace based on recent movement (last 30 seconds)
     * This reflects actual movement intensity, not diluted by breaks
     * Used for accurate calorie calculations
     * Returns 0.0 if no recent movement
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
     * Get last known location
     */
    fun getLastKnownLocation(): Location? = lastKnownLocation
}
