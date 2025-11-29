package com.bpmrun.core.audio.di

import android.content.Context
import com.bpmrun.core.audio.AudioEngine
import com.bpmrun.core.audio.AudioEngineImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module providing audio-related dependencies.
 *
 * Binds the audio engine implementation to its interface for dependency injection.
 * The audio engine is scoped as a singleton to maintain playback state across the app.
 *
 * @see AudioEngine
 */
@Module
@InstallIn(SingletonComponent::class)
object AudioModule {

    /**
     * Provides the [AudioEngine] implementation for music playback.
     *
     * Uses [AudioEngineImpl] which is backed by ExoPlayer (Media3) and supports
     * real-time tempo adjustment for cadence synchronization.
     *
     * @param context Application context for ExoPlayer initialization.
     * @return The audio engine instance.
     */
    @Provides
    @Singleton
    fun provideAudioEngine(
        @ApplicationContext context: Context
    ): AudioEngine {
        return AudioEngineImpl(context)
    }
}
