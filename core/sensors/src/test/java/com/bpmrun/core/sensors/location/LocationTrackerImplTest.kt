package com.bpmrun.core.sensors.location

import android.Manifest
import android.content.Context
import android.location.LocationManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLocationManager

/**
 * Unit tests for [LocationTrackerImpl].
 *
 * Uses Robolectric to simulate Android framework, allowing tests
 * to run on JVM while still having access to Android APIs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [33])
class LocationTrackerImplTest {

    private lateinit var context: Context
    private lateinit var locationManager: LocationManager
    private lateinit var shadowLocationManager: ShadowLocationManager
    private lateinit var locationTracker: LocationTrackerImpl

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        shadowLocationManager = Shadows.shadowOf(locationManager)
        
        // Grant location permissions by default
        val shadowApp = Shadows.shadowOf(context.applicationContext as android.app.Application)
        shadowApp.grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        shadowApp.grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
        
        locationTracker = LocationTrackerImpl(context)
    }

    // === Availability Tests ===

    @Test
    fun `isAvailable returns true when GPS is enabled`() {
        // Given
        shadowLocationManager.setProviderEnabled(LocationManager.GPS_PROVIDER, true)
        shadowLocationManager.setProviderEnabled(LocationManager.NETWORK_PROVIDER, false)

        // When
        val result = locationTracker.isAvailable()

        // Then
        assertTrue(result)
    }

    @Test
    fun `isAvailable returns true when Network provider is enabled`() {
        // Given
        shadowLocationManager.setProviderEnabled(LocationManager.GPS_PROVIDER, false)
        shadowLocationManager.setProviderEnabled(LocationManager.NETWORK_PROVIDER, true)

        // When
        val result = locationTracker.isAvailable()

        // Then
        assertTrue(result)
    }

    @Test
    fun `isAvailable returns true when both providers are enabled`() {
        // Given
        shadowLocationManager.setProviderEnabled(LocationManager.GPS_PROVIDER, true)
        shadowLocationManager.setProviderEnabled(LocationManager.NETWORK_PROVIDER, true)

        // When
        val result = locationTracker.isAvailable()

        // Then
        assertTrue(result)
    }

    @Test
    fun `isAvailable returns false when no provider is enabled`() {
        // Given
        shadowLocationManager.setProviderEnabled(LocationManager.GPS_PROVIDER, false)
        shadowLocationManager.setProviderEnabled(LocationManager.NETWORK_PROVIDER, false)

        // When
        val result = locationTracker.isAvailable()

        // Then
        assertFalse(result)
    }

    // === Distance Tracking Tests ===

    @Test
    fun `getTotalDistance returns 0 initially`() {
        // When
        val distance = locationTracker.getTotalDistance()

        // Then
        assertEquals(0.0, distance, 0.001)
    }

    @Test
    fun `getTotalDistance returns 0 after stopTracking`() {
        // Given
        shadowLocationManager.setProviderEnabled(LocationManager.GPS_PROVIDER, true)
        locationTracker.startTracking()

        // When
        locationTracker.stopTracking()
        val distance = locationTracker.getTotalDistance()

        // Then - distance should be preserved even after stopping
        assertEquals(0.0, distance, 0.001)
    }

    @Test
    fun `reset clears total distance`() {
        // Given
        shadowLocationManager.setProviderEnabled(LocationManager.GPS_PROVIDER, true)
        locationTracker.startTracking()

        // When
        locationTracker.reset()
        val distance = locationTracker.getTotalDistance()

        // Then
        assertEquals(0.0, distance, 0.001)
    }

    // === Pace Calculation Tests ===

    @Test
    fun `getCurrentPace returns 0 with zero duration`() {
        // When
        val pace = locationTracker.getCurrentPace(0)

        // Then - returns 0.0 for insufficient data
        assertEquals(0.0, pace, 0.001)
    }

    @Test
    fun `getCurrentPace returns 0 with insufficient duration`() {
        // Given
        val durationMillis = 500L // Less than 1 second

        // When
        val pace = locationTracker.getCurrentPace(durationMillis)

        // Then - returns 0.0 for insufficient data
        assertEquals(0.0, pace, 0.001)
    }

    @Test
    fun `getCurrentPace returns 0 with insufficient distance`() {
        // Given
        val durationMillis = 5 * 60 * 1000L // 5 minutes

        // When
        val pace = locationTracker.getCurrentPace(durationMillis)

        // Then - returns 0.0 when distance < 10m
        assertEquals(0.0, pace, 0.001)
    }

    // === Tracking State Tests ===

    @Test
    fun `startTracking does nothing when location unavailable`() {
        // Given
        shadowLocationManager.setProviderEnabled(LocationManager.GPS_PROVIDER, false)
        shadowLocationManager.setProviderEnabled(LocationManager.NETWORK_PROVIDER, false)

        // When
        locationTracker.startTracking()
        val distance = locationTracker.getTotalDistance()

        // Then - should remain 0 and not crash
        assertEquals(0.0, distance, 0.001)
    }

    @Test
    fun `startTracking initializes on first call`() {
        // Given
        shadowLocationManager.setProviderEnabled(LocationManager.GPS_PROVIDER, true)

        // When
        locationTracker.startTracking()
        val distance = locationTracker.getTotalDistance()

        // Then
        assertEquals(0.0, distance, 0.001)
    }

    @Test
    fun `getLastKnownLocation returns null initially`() {
        // When
        val location = locationTracker.getLastKnownLocation()

        // Then
        assertNull(location)
    }

    // === Edge Case Tests ===

    @Test
    fun `multiple stopTracking calls do not cause issues`() {
        // Given
        shadowLocationManager.setProviderEnabled(LocationManager.GPS_PROVIDER, true)
        locationTracker.startTracking()

        // When
        locationTracker.stopTracking()
        locationTracker.stopTracking()

        // Then - should not crash
        val distance = locationTracker.getTotalDistance()
        assertEquals(0.0, distance, 0.001)
    }

    @Test
    fun `multiple reset calls do not cause issues`() {
        // When
        locationTracker.reset()
        locationTracker.reset()

        // Then - should not crash
        val distance = locationTracker.getTotalDistance()
        assertEquals(0.0, distance, 0.001)
    }
}
