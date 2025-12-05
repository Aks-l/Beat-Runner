package com.bpmrun.feature.running.domain.model

import java.time.Instant

/**
 * Domain model representing a running session.
 *
 * Contains all data for a single run including timing, distance, cadence metrics,
 * and associated music tracks. Used throughout the running feature and persisted
 * to the database via [RunSessionEntity].
 *
 * @property id Unique identifier (UUID) for this session.
 * @property startTime When the run was started.
 * @property endTime When the run was stopped, or null if still active.
 * @property distance Total distance covered in meters.
 * @property duration Total active running time in milliseconds (excluding pauses).
 * @property averageCadence Average steps per minute across the session.
 * @property averagePace Average pace in minutes per kilometer.
 * @property maxCadence Highest cadence recorded during the session.
 * @property minCadence Lowest cadence recorded during the session.
 * @property caloriesBurned Estimated calories burned during the session.
 * @property trackIds List of music track IDs played during this session.
 * @property isActive Whether the session is currently in progress.
 */
data class RunSession(
    val id: String,
    val startTime: Instant,
    val endTime: Instant? = null,
    val distance: Double = 0.0,
    val duration: Long = 0,
    val averageCadence: Int = 0,
    val averagePace: Double = 0.0,
    val maxCadence: Int = 0,
    val minCadence: Int = 0,
    val caloriesBurned: Double = 0.0,
    val trackIds: List<String> = emptyList(),
    val isActive: Boolean = false
)

/**
 * Summary data captured when a running session ends.
 *
 * Used to pass final statistics to [RunRepository.endSession] for persistence.
 *
 * @property finalDistance Total distance covered in meters.
 * @property finalDuration Total duration in milliseconds.
 * @property averageCadence Average cadence in steps per minute.
 * @property maxCadence Maximum cadence reached during the session.
 * @property caloriesBurned Total estimated calories burned.
 */
data class SessionSummary(
    val finalDistance: Double,
    val finalDuration: Long,
    val averageCadence: Int,
    val maxCadence: Int,
    val caloriesBurned: Double
)
