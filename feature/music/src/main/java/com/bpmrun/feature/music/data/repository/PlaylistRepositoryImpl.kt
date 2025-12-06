package com.bpmrun.feature.music.data.repository

import com.bpmrun.core.database.dao.PlaylistDao
import com.bpmrun.core.database.entity.PlaylistEntity
import com.bpmrun.core.database.entity.PlaylistTrackCrossRef
import com.bpmrun.feature.music.domain.model.Playlist
import com.bpmrun.feature.music.domain.repository.PlaylistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of [PlaylistRepository] using Room database.
 *
 * Handles all playlist persistence operations including CRUD and
 * track association management.
 *
 * @property playlistDao DAO for playlist database operations.
 */
@Singleton
class PlaylistRepositoryImpl @Inject constructor(
    private val playlistDao: PlaylistDao
) : PlaylistRepository {

    // ============================================================
    // Playlist CRUD Operations
    // ============================================================

    override fun getAllPlaylists(): Flow<List<Playlist>> {
        return playlistDao.getAllPlaylistsWithTracks().map { playlistsWithTracks ->
            playlistsWithTracks.map { it.toDomainModel() }
        }
    }

    override suspend fun getPlaylistById(playlistId: Long): Playlist? {
        return playlistDao.getPlaylistWithTracks(playlistId)?.toDomainModel()
    }

    override suspend fun createPlaylist(name: String, description: String?): Long {
        val entity = PlaylistEntity(
            name = name,
            description = description,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        return playlistDao.insertPlaylist(entity)
    }

    override suspend fun updatePlaylist(playlistId: Long, name: String, description: String?) {
        val existing = playlistDao.getPlaylistById(playlistId) ?: return
        val updated = existing.copy(
            name = name,
            description = description,
            updatedAt = System.currentTimeMillis()
        )
        playlistDao.updatePlaylist(updated)
    }

    override suspend fun deletePlaylist(playlistId: Long) {
        playlistDao.deletePlaylistById(playlistId)
    }

    // ============================================================
    // Track Management
    // ============================================================

    override suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        val maxPosition = playlistDao.getMaxTrackPosition(playlistId) ?: -1
        val crossRef = PlaylistTrackCrossRef(
            playlistId = playlistId,
            trackId = trackId,
            position = maxPosition + 1
        )
        playlistDao.insertTrackToPlaylist(crossRef)
        updatePlaylistTimestamp(playlistId)
    }

    override suspend fun addTracksToPlaylist(playlistId: Long, trackIds: List<Long>) {
        val maxPosition = playlistDao.getMaxTrackPosition(playlistId) ?: -1
        val crossRefs = trackIds.mapIndexed { index, trackId ->
            PlaylistTrackCrossRef(
                playlistId = playlistId,
                trackId = trackId,
                position = maxPosition + 1 + index
            )
        }
        playlistDao.insertTracksToPlaylist(crossRefs)
        updatePlaylistTimestamp(playlistId)
    }

    override suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        playlistDao.removeTrackFromPlaylist(playlistId, trackId)
        // Re-normalize positions after removal
        normalizeTrackPositions(playlistId)
        updatePlaylistTimestamp(playlistId)
    }

    override suspend fun reorderTracks(playlistId: Long, trackIds: List<Long>) {
        // Clear existing and re-insert with new positions
        playlistDao.clearPlaylistTracks(playlistId)
        val crossRefs = trackIds.mapIndexed { index, trackId ->
            PlaylistTrackCrossRef(
                playlistId = playlistId,
                trackId = trackId,
                position = index
            )
        }
        playlistDao.insertTracksToPlaylist(crossRefs)
        updatePlaylistTimestamp(playlistId)
    }

    override suspend fun getPlaylistTrackIds(playlistId: Long): List<Long> {
        return playlistDao.getPlaylistTrackIds(playlistId)
    }

    // ============================================================
    // Private Helpers
    // ============================================================

    /**
     * Updates the playlist's updatedAt timestamp.
     */
    private suspend fun updatePlaylistTimestamp(playlistId: Long) {
        val existing = playlistDao.getPlaylistById(playlistId) ?: return
        playlistDao.updatePlaylist(existing.copy(updatedAt = System.currentTimeMillis()))
    }

    /**
     * Normalizes track positions to be sequential (0, 1, 2...).
     * Called after track removal to ensure no gaps.
     */
    private suspend fun normalizeTrackPositions(playlistId: Long) {
        val trackIds = playlistDao.getPlaylistTrackIds(playlistId)
        reorderTracks(playlistId, trackIds)
    }
}

// ============================================================
// Entity to Domain Mapping
// ============================================================

/**
 * Converts a [PlaylistWithTracks] database entity to a [Playlist] domain model.
 */
private fun com.bpmrun.core.database.entity.PlaylistWithTracks.toDomainModel(): Playlist {
    return Playlist(
        id = playlist.id,
        name = playlist.name,
        description = playlist.description,
        trackIds = orderedTrackIds,
        trackCount = trackCount,
        totalDurationMs = 0, // Would need track durations to calculate
        createdAt = playlist.createdAt,
        updatedAt = playlist.updatedAt
    )
}
