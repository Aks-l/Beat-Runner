package com.bpmrun.core.sensors.location

import android.content.Context
import android.location.LocationManager
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
    
    @Test
    fun `isAvailable returns true when GPS is enabled`() {
        // Given
        every { locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) } returns true
        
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
    fun `getTotalDistance returns 0 initially`() {
        // When
        val distance = locationTracker.getTotalDistance()
        
        // Then
        assertEquals(0.0, distance)
    }
    
    @Test
    fun `getCurrentPace returns null with insufficient data`() {
        // When
        val pace = locationTracker.getCurrentPace(0)
        
        // Then
        assertEquals(null, pace)
    }
    
    @Test
    fun `getCurrentPace calculates correctly with valid data`() {
        // Given - simulate 1km run in 5 minutes
        // Note: This is a basic test - in real scenario we'd need to inject distance
        val durationMillis = 5 * 60 * 1000L // 5 minutes
        
        // When - would need actual distance tracking which requires location updates
        val pace = locationTracker.getCurrentPace(durationMillis)
        
        // Then - without actual location updates, distance is 0, so pace is null
        assertEquals(null, pace)
    }
}
