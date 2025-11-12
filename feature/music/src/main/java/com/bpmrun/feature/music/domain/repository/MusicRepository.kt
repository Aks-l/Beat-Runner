package com.bpmrun.feature.music.domain.repository

import com.bpmrun.core.common.result.Result
import com.bpmrun.feature.music.domain.model.MusicTrack
import kotlinx.coroutines.flow.Flow

/**
 * Repository for accessing music library
 */
interface MusicRepository {
    /**
     * Get all music tracks from device storage
     */
    suspend fun getAllTracks(): Result<List<MusicTrack>>
    
    /**
     * Search tracks by query
     */
    suspend fun searchTracks(query: String): Result<List<MusicTrack>>
    
    /**
     * Get recently played tracks
     */
    fun getRecentTracks(): Flow<List<MusicTrack>>
    
    /**
     * Get favorite tracks
     */
    fun getFavoriteTracks(): Flow<List<MusicTrack>>
    
    /**
     * Add track to favorites
     */
    suspend fun addToFavorites(trackId: Long): Result<Unit>
    
    /**
     * Remove track from favorites
     */
    suspend fun removeFromFavorites(trackId: Long): Result<Unit>
}
