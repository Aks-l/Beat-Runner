package com.bpmrun.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity representing a running session stored in the database.
 *
 * Maps to the `run_sessions` table. Each row represents one completed or
 * in-progress run with all associated metrics.
 *
 * @property id Unique identifier (UUID) serving as the primary key.
 * @property startTimeMillis Unix timestamp (ms) when the run started.
 * @property endTimeMillis Unix timestamp (ms) when the run ended, or null if still active.
 * @property distanceMeters Total distance covered in meters.
 * @property durationMillis Total active running time in milliseconds.
 * @property averageCadence Average steps per minute across the session.
 * @property maxCadence Highest cadence recorded during the session.
 * @property minCadence Lowest cadence recorded during the session.
 * @property caloriesBurned Estimated calories burned.
 * @property trackIds List of music track IDs played during this session.
 *
 * @see RunSession for the domain model equivalent.
 * @see RunDao for database operations.
 */
@Entity(tableName = "run_sessions")
data class RunSessionEntity(
    @PrimaryKey val id: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long? = null,
    val distanceMeters: Double = 0.0,
    val durationMillis: Long = 0,
    val averageCadence: Int = 0,
    val maxCadence: Int = 0,
    val minCadence: Int = 0,
    val caloriesBurned: Double = 0.0,
    val trackIds: List<String> = emptyList()
)
