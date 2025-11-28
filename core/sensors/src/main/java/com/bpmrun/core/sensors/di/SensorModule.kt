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

@Module
@InstallIn(SingletonComponent::class)
object SensorModule {
    
    @Provides
    @Singleton
    fun provideCadenceDetector(
        @ApplicationContext context: Context
    ): CadenceDetector {
        return CadenceDetectorImpl(context)
    }
    
    @Provides
    @Singleton
    fun provideLocationTracker(
        @ApplicationContext context: Context
    ): LocationTracker {
        return LocationTrackerImpl(context)
    }
}
