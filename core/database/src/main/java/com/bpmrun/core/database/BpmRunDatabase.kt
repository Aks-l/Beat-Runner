package com.bpmrun.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.bpmrun.core.database.converter.Converters
import com.bpmrun.core.database.dao.CadenceDao
import com.bpmrun.core.database.dao.RunDao
import com.bpmrun.core.database.dao.TrackDao
import com.bpmrun.core.database.entity.CadencePointEntity
import com.bpmrun.core.database.entity.RunSessionEntity
import com.bpmrun.core.database.entity.TrackEntity

/**
 * Room database for the BPM Run application.
 *
 * Contains all tables for persisting run sessions, cadence history, and music tracks.
 * Provided as a singleton via Hilt dependency injection.
 *
 * ## Tables
 * - `run_sessions` - Running session records ([RunSessionEntity])
 * - `cadence_points` - Per-session cadence history ([CadencePointEntity])
 * - `tracks` - Cached music track metadata ([TrackEntity])
 *
 * @see DatabaseModule for Hilt provider configuration.
 */
@Database(
    entities = [
        RunSessionEntity::class,
        CadencePointEntity::class,
        TrackEntity::class
    ],
    version = 1,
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
}
