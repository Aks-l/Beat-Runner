package com.bpmrun.app.bpm

import android.util.Log
import com.bpmrun.core.audio.bpm.BpmCache
import com.bpmrun.core.audio.bpm.BpmData
import com.bpmrun.core.audio.bpm.BpmSegment
import com.bpmrun.core.audio.bpm.BpmSource
import com.bpmrun.core.database.dao.BpmSegmentDao
import com.bpmrun.core.database.dao.TrackDao
import com.bpmrun.core.database.entity.BpmSegmentEntity
import com.bpmrun.core.database.entity.TrackEntity
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "RoomBpmCache"

/**
 * Room database implementation of [BpmCache]
 *
 * Stores BPM analysis results in the tracks table and segments in bpm_segments table
 *
 * @property trackDao For reading/writing track BPM info
 * @property bpmSegmentDao For reading/writing BPM segments
 */
@Singleton
class RoomBpmCache @Inject constructor(
    private val trackDao: TrackDao,
    private val bpmSegmentDao: BpmSegmentDao
) : BpmCache {

    override suspend fun get(trackId: String): BpmData? {
        val track = trackDao.getTrackById(trackId) ?: return null
        val dominantBpm = track.dominantBpm ?: return null
        val bpmSource = track.bpmSource ?: return null
        
        // Load segments
        val segmentEntities = bpmSegmentDao.getSegmentsForTrackOnce(trackId)
        val segments = if (segmentEntities.isNotEmpty()) {
            segmentEntities.map { entity ->
                BpmSegment(
                    startMs = entity.startMs,
                    endMs = entity.endMs,
                    bpm = entity.bpm
                )
            }
        } else {
            // Fallback: single segment
            listOf(BpmSegment(0, track.durationMillis, dominantBpm))
        }
        
        return BpmData(
            segments = segments,
            dominantBpm = dominantBpm,
            source = BpmSource.valueOf(bpmSource),
            confidence = track.bpmConfidence ?: 1.0f
        )
    }

    /**
     * Stores BPM data for a track
     *
     * @param trackId Unique identifier for the track (URI)
     * @param data The BPM analysis result to cache
     */
    override suspend fun put(trackId: String, data: BpmData) {
        try {
            // Check if track exists, create if not
            val existingTrack = trackDao.getTrackById(trackId)
            if (existingTrack == null) {
                // Create a minimal track entry for caching BPM
                val newTrack = TrackEntity(
                    id = trackId,
                    uri = trackId,
                    title = "Unknown",
                    artist = "Unknown",
                    albumArt = null,
                    durationMillis = data.segments.lastOrNull()?.endMs ?: 0L,
                    dominantBpm = data.dominantBpm,
                    bpmSource = data.source.name,
                    hasVariableBpm = data.isVariable,
                    bpmConfidence = data.confidence
                )
                trackDao.insert(newTrack)
                Log.d(TAG, "Created new track entry for BPM cache: $trackId")
            } else {
                // Update existing track's BPM info
                trackDao.updateBpmInfo(
                    trackId = trackId,
                    dominantBpm = data.dominantBpm,
                    bpmSource = data.source.name,
                    hasVariableBpm = data.isVariable,
                    bpmConfidence = data.confidence
                )
                Log.d(TAG, "Updated BPM info for existing track: $trackId")
            }
            
            // Save segments, replacing existing
            bpmSegmentDao.deleteByTrackId(trackId)
            
            val segmentEntities = data.segments.map { segment ->
                BpmSegmentEntity(
                    trackId = trackId,
                    startMs = segment.startMs,
                    endMs = segment.endMs,
                    bpm = segment.bpm
                )
            }
            bpmSegmentDao.insertAll(segmentEntities)
            Log.d(TAG, "Saved ${segmentEntities.size} BPM segments for track")
            
        } catch (e: Exception) {
            // Log but don't throw - caching failure shouldn't break BPM detection
            Log.e(TAG, "Failed to cache BPM data for $trackId", e)
        }
    }
}
