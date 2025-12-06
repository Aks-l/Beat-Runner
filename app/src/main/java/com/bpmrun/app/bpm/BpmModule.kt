package com.bpmrun.app.bpm

import com.bpmrun.core.audio.bpm.BeatDetector
import com.bpmrun.core.audio.bpm.BpmAnalyzer
import com.bpmrun.core.audio.bpm.BpmAnalyzerImpl
import com.bpmrun.core.audio.bpm.BpmCache
import com.bpmrun.core.audio.bpm.MetadataReader
import com.bpmrun.core.database.dao.BpmSegmentDao
import com.bpmrun.core.database.dao.TrackDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module providing BPM analysis dependencies with database caching
 *
 * NOTE: This module is in the app layer because it bridges core:audio and core:database,
 * which shouldn't depend on each other directly
 */
@Module
@InstallIn(SingletonComponent::class)
object BpmModule {

    /**
     * Provides the [BpmCache] implementation backed by Room database
     *
     * @param trackDao Stores BPM info
     * @param bpmSegmentDao Stores BPM segments
     * @return The Room-backed cache
     */
    @Provides
    @Singleton
    fun provideBpmCache(
        trackDao: TrackDao,
        bpmSegmentDao: BpmSegmentDao
    ): BpmCache {
        return RoomBpmCache(trackDao, bpmSegmentDao)
    }

    /**
     * Provides the [BpmAnalyzer] implementation with database caching
     *
     * @param metadataReader Reads BPM from audio file metadata
     * @param beatDetector Performs audio analysis to detect beats
     * @param cache Cache for storing/retrieving BPM data
     * @return The BPM analyzer instance
     */
    @Provides
    @Singleton
    fun provideBpmAnalyzer(
        metadataReader: MetadataReader,
        beatDetector: BeatDetector,
        cache: BpmCache
    ): BpmAnalyzer {
        return BpmAnalyzerImpl(metadataReader, beatDetector, cache)
    }
}
