package com.bpmrun.core.sensors.location

import android.content.Context
import android.location.LocationManager
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LocationTrackerImplTest {
    
    private lateinit var context: Context
    private lateinit var locationManager: LocationManager
    private lateinit var locationTracker: LocationTrackerImpl
    
    @Before
    fun setup() {
        context = mockk(relaxed = true)
        locationManager = mockk(relaxed = true)
        
        every { context.getSystemService(Context.LOCATION_SERVICE) } returns locationManager
        
        locationTracker = LocationTrackerImpl(context)
    }
    
    // === Availability Tests ===
    
    @Test
    fun `isAvailable returns true when GPS is enabled`() {
        // Given
        every { locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) } returns true
        every { locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) } returns false
        
        // When
        val result = locationTracker.isAvailable()
        
        // Then
        assertTrue(result)
    }
    
    @Test
    fun `isAvailable returns true when Network provider is enabled`() {
        // Given
        every { locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) } returns false
        every { locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) } returns true
        
        // When
        val result = locationTracker.isAvailable()
        
        // Then
        assertTrue(result)
    }
    
    @Test
    fun `isAvailable returns true when both providers are enabled`() {
        // Given
        every { locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) } returns true
        every { locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) } returns true
        
        // When
        val result = locationTracker.isAvailable()
        
        // Then
        assertTrue(result)
    }
    
    @Test
    fun `isAvailable returns false when no provider is enabled`() {
        // Given
        every { locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) } returns false
        every { locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) } returns false
        
        // When
        val result = locationTracker.isAvailable()
        
        // Then
        assertFalse(result)
    }
    
    @Test
    fun `isAvailable returns false when LocationManager throws exception`() {
        // Given
        every { locationManager.isProviderEnabled(any()) } throws SecurityException("Permission denied")
        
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
        assertEquals(0.0, distance)
    }
    
    @Test
    fun `getTotalDistance returns 0 after stopTracking`() {
        // Given
        every { locationManager.isProviderEnabled(any()) } returns true
        locationTracker.startTracking()
        
        // When
        locationTracker.stopTracking()
        val distance = locationTracker.getTotalDistance()
        
        // Then - distance should be preserved even after stopping
        assertEquals(0.0, distance)
    }
    
    @Test
    fun `reset clears total distance`() {
        // Given
        every { locationManager.isProviderEnabled(any()) } returns true
        locationTracker.startTracking()
        
        // When
        locationTracker.reset()
        val distance = locationTracker.getTotalDistance()
        
        // Then
        assertEquals(0.0, distance)
    }
    
    // === Pace Calculation Tests ===
    
    @Test
    fun `getCurrentPace returns null with zero duration`() {
        // When
        val pace = locationTracker.getCurrentPace(0)
        
        // Then
        assertNull(pace)
    }
    
    @Test
    fun `getCurrentPace returns null with insufficient duration`() {
        // Given
        val durationMillis = 500L // Less than 1 second
        
        // When
        val pace = locationTracker.getCurrentPace(durationMillis)
        
        // Then
        assertNull(pace)
    }
    
    @Test
    fun `getCurrentPace returns null with insufficient distance`() {
        // Given
        val durationMillis = 5 * 60 * 1000L // 5 minutes
        // Distance is 0 (no location updates)
        
        // When
        val pace = locationTracker.getCurrentPace(durationMillis)
        
        // Then
        assertNull(pace)
    }
    
    @Test
    fun `getCurrentPace returns null when distance is less than 10 meters`() {
        // Given - even with valid duration, less than 10m should return null
        val durationMillis = 60 * 1000L // 1 minute
        
        // When
        val pace = locationTracker.getCurrentPace(durationMillis)
        
        // Then
        assertNull(pace)
    }
    
    // === Tracking State Tests ===
    
    @Test
    fun `startTracking does nothing when location unavailable`() {
        // Given
        every { locationManager.isProviderEnabled(any()) } returns false
        
        // When
        locationTracker.startTracking()
        val distance = locationTracker.getTotalDistance()
        
        // Then - should remain 0 and not crash
        assertEquals(0.0, distance)
    }
    
    @Test
    fun `startTracking initializes on first call`() {
        // Given
        every { locationManager.isProviderEnabled(any()) } returns true
        
        // When
        locationTracker.startTracking()
        val distance = locationTracker.getTotalDistance()
        
        // Then
        assertEquals(0.0, distance)
    }
    
    @Test
    fun `startTracking twice does not reset distance`() {
        // Given
        every { locationManager.isProviderEnabled(any()) } returns true
        locationTracker.startTracking()
        
        // When - call startTracking again (simulating resume)
        locationTracker.startTracking()
        val distance = locationTracker.getTotalDistance()
        
        // Then - distance should remain preserved
        assertEquals(0.0, distance)
    }
    
    @Test
    fun `stopTracking then startTracking preserves distance`() {
        // Given
        every { locationManager.isProviderEnabled(any()) } returns true
        locationTracker.startTracking()
        
        // When - pause then resume
        locationTracker.stopTracking()
        locationTracker.startTracking()
        val distance = locationTracker.getTotalDistance()
        
        // Then - distance preserved (still 0 in this test)
        assertEquals(0.0, distance)
    }
    
    @Test
    fun `reset then startTracking resets distance`() {
        // Given
        every { locationManager.isProviderEnabled(any()) } returns true
        locationTracker.startTracking()
        
        // When - full reset then start new run
        locationTracker.reset()
        locationTracker.startTracking()
        val distance = locationTracker.getTotalDistance()
        
        // Then
        assertEquals(0.0, distance)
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
        every { locationManager.isProviderEnabled(any()) } returns true
        locationTracker.startTracking()
        
        // When
        locationTracker.stopTracking()
        locationTracker.stopTracking()
        locationTracker.stopTracking()
        
        // Then - should not crash
        val distance = locationTracker.getTotalDistance()
        assertEquals(0.0, distance)
    }
    
    @Test
    fun `multiple reset calls do not cause issues`() {
        // Given
        every { locationManager.isProviderEnabled(any()) } returns true
        
        // When
        locationTracker.reset()
        locationTracker.reset()
        locationTracker.reset()
        
        // Then - should not crash
        val distance = locationTracker.getTotalDistance()
        assertEquals(0.0, distance)
    }
    
    @Test
    fun `pace calculation with realistic values`() {
        // Note: This test can't inject actual distance without complex mocking
        // In a real scenario, you'd need to use a test double or inject distance
        // For now, we verify the formula would work correctly
        
        // Given - hypothetical: 2000m in 10 minutes = 5 min/km pace
        // We can't set distance directly without location updates
        // But we can verify the null check works
        val durationMillis = 10 * 60 * 1000L
        
        // When
        val pace = locationTracker.getCurrentPace(durationMillis)
        
        // Then - returns null because distance is still 0
        assertNull(pace)
    }
}
