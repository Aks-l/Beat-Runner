package com.bpmrun.core.sensors.di

import android.content.Context
import com.bpmrun.core.sensors.cadence.CadenceDetector
import com.bpmrun.core.sensors.cadence.CadenceDetectorImpl
import com.bpmrun.core.sensors.location.LocationTracker
import com.bpmrun.core.sensors.location.LocationTrackerImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module providing sensor-related dependencies.
 *
 * Binds sensor implementations to their interfaces for dependency injection.
 * All sensor instances are scoped as singletons to share state across the app.
 *
 * @see CadenceDetector
 */
@Module
@InstallIn(SingletonComponent::class)
object SensorModule {

    /**
     * Provides the [CadenceDetector] implementation for step cadence detection.
     *
     * Uses [CadenceDetectorImpl] which automatically selects the best available
     * sensor (step detector, step counter, or accelerometer fallback).
     *
     * @param context Application context for sensor access.
     * @return The cadence detector instance.
     */
    @Provides
    @Singleton
    fun provideCadenceDetector(
        @ApplicationContext context: Context
    ): CadenceDetector {
        return CadenceDetectorImpl(context)
    }
    
    /**
     * Provides the [LocationTracker] implementation for GPS location tracking.
     *
     * Uses [LocationTrackerImpl]
     * for battery-efficient location updates with GPS drift filtering.
     *
     * @param context Application context for location services access.
     * @return The location tracker instance.
     */
    @Provides
    @Singleton
    fun provideLocationTracker(
        @ApplicationContext context: Context
    ): LocationTracker {
        return LocationTrackerImpl(context)
    }
}
