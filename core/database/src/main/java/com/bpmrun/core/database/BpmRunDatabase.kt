package com.bpmrun.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.bpmrun.core.database.converter.Converters
import com.bpmrun.core.database.dao.BpmSegmentDao
import com.bpmrun.core.database.dao.CadenceDao
import com.bpmrun.core.database.dao.PlaylistDao
import com.bpmrun.core.database.dao.RunDao
import com.bpmrun.core.database.dao.TrackDao
import com.bpmrun.core.database.entity.BpmSegmentEntity
import com.bpmrun.core.database.entity.CadencePointEntity
import com.bpmrun.core.database.entity.PlaylistEntity
import com.bpmrun.core.database.entity.PlaylistTrackCrossRef
import com.bpmrun.core.database.entity.RunSessionEntity
import com.bpmrun.core.database.entity.TrackEntity

/**
 * Room database for the BeatRunner application.
 *
 * Contains all tables for persisting run sessions, cadence history, music tracks,
 * playlists, and BPM segment data.
 * Provided as a singleton via Hilt dependency injection.
 *
 * ## Tables
 * - `run_sessions` - Running session records ([RunSessionEntity])
 * - `cadence_points` - Per-session cadence history ([CadencePointEntity])
 * - `tracks` - Cached music track metadata ([TrackEntity])
 * - `bpm_segments` - BPM segments for variable-tempo tracks ([BpmSegmentEntity])
 * - `playlists` - User-created playlists ([PlaylistEntity])
 * - `playlist_tracks` - Playlist-track associations ([PlaylistTrackCrossRef])
 *
 * @see DatabaseModule for Hilt provider configuration.
 */
@Database(
    entities = [
        RunSessionEntity::class,
        CadencePointEntity::class,
        TrackEntity::class,
        BpmSegmentEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class BpmRunDatabase : RoomDatabase() {
    /** DAO for run session operations. */
    abstract fun runDao(): RunDao

    /** DAO for cadence point operations. */
    abstract fun cadenceDao(): CadenceDao

    /** DAO for music track operations. */
    abstract fun trackDao(): TrackDao

    /** DAO for BPM segment operations. */
    abstract fun bpmSegmentDao(): BpmSegmentDao

    /** DAO for playlist operations. */
    abstract fun playlistDao(): PlaylistDao
}
