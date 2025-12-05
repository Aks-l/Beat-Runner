package com.bpmrun.feature.music.domain.repository

import com.bpmrun.core.common.result.Result
import com.bpmrun.feature.music.domain.model.MusicTrack
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for accessing the device's music library.
 *
 * Provides methods for querying tracks from MediaStore and managing
 * user preferences like favorites and recently played.
 *
 * @see MusicRepositoryImpl
 * @see MusicTrack
 */
interface MusicRepository {

    /**
     * Retrieves all music tracks from device storage.
     *
     * Queries MediaStore for audio files marked as music.
     *
     * @return [Result.Success] with list of tracks, or [Result.Error] if access fails.
     */
    suspend fun getAllTracks(): Result<List<MusicTrack>>

    /**
     * Searches tracks by query string.
     *
     * Matches against title, artist, and album fields.
     *
     * @param query Search string to match.
     * @return [Result.Success] with matching tracks, or [Result.Error] on failure.
     */
    suspend fun searchTracks(query: String): Result<List<MusicTrack>>

    /**
     * Gets recently played tracks.
     *
     * @return Flow emitting the list of recent tracks, updating on changes.
     */
    fun getRecentTracks(): Flow<List<MusicTrack>>

    /**
     * Gets user's favorite tracks.
     *
     * @return Flow emitting the list of favorites, updating on changes.
     */
    fun getFavoriteTracks(): Flow<List<MusicTrack>>

    /**
     * Adds a track to the user's favorites.
     *
     * @param trackId The ID of the track to favorite.
     * @return [Result.Success] on success, [Result.Error] on failure.
     */
    suspend fun addToFavorites(trackId: Long): Result<Unit>

    /**
     * Removes a track from the user's favorites.
     *
     * @param trackId The ID of the track to unfavorite.
     * @return [Result.Success] on success, [Result.Error] on failure.
     */
    suspend fun removeFromFavorites(trackId: Long): Result<Unit>
}
