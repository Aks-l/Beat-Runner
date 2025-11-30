package com.bpmrun.core.audio.di

import android.content.Context
import com.bpmrun.core.audio.AudioEngine
import com.bpmrun.core.audio.AudioEngineImpl
import com.bpmrun.core.audio.bpm.BeatDetector
import com.bpmrun.core.audio.bpm.BpmAnalyzer
import com.bpmrun.core.audio.bpm.BpmAnalyzerImpl
import com.bpmrun.core.audio.bpm.MetadataReader
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module providing audio-related dependencies.
 *
 * Provides:
 * - [AudioEngine] for music playback with tempo control
 * - [BpmAnalyzer] for detecting track BPM from metadata or audio analysis
 *
 * @see AudioEngine
 * @see BpmAnalyzer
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

    /**
     * Provides the [MetadataReader] for reading audio file tags.
     *
     * @param context Application context for content resolver access.
     * @return The metadata reader instance.
     */
    @Provides
    @Singleton
    fun provideMetadataReader(
        @ApplicationContext context: Context
    ): MetadataReader {
        return MetadataReader(context)
    }

    /**
     * Provides the [BeatDetector] for audio beat detection.
     *
     * @param context Application context for file access.
     * @return The beat detector instance.
     */
    @Provides
    @Singleton
    fun provideBeatDetector(
        @ApplicationContext context: Context
    ): BeatDetector {
        return BeatDetector(context)
    }

    /**
     * Provides the [BpmAnalyzer] implementation for BPM detection.
     *
     * Uses metadata reading with audio analysis fallback.
     *
     * @param metadataReader For reading BPM from file tags.
     * @param beatDetector For detecting beats via audio analysis.
     * @return The BPM analyzer instance.
     */
    @Provides
    @Singleton
    fun provideBpmAnalyzer(
        metadataReader: MetadataReader,
        beatDetector: BeatDetector
    ): BpmAnalyzer {
        return BpmAnalyzerImpl(metadataReader, beatDetector)
    }
}
