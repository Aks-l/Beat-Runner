package com.bpmrun.feature.history.domain.model

import java.time.Instant

/**
 * Domain model representing a completed run session in history.
 *
 * Contains all metrics captured during a run, used for display in
 * the history list and detail views.
 *
 * @property id Unique session identifier.
 * @property startTime When the run started.
 * @property endTime When the run ended, or null if incomplete.
 * @property distance Total distance covered in meters.
 * @property duration Total duration in milliseconds.
 * @property averageCadence Average cadence in steps per minute.
 * @property maxCadence Maximum cadence reached.
 * @property caloriesBurned Estimated calories burned.
 * @property averagePace Average pace in minutes per kilometer.
 */
data class HistoricalRun(
    val id: String,
    val startTime: Instant,
    val endTime: Instant?,
    val distance: Double,          // meters
    val duration: Long,            // milliseconds
    val averageCadence: Int,       // steps per minute
    val maxCadence: Int,
    val caloriesBurned: Double,
    val averagePace: Double        // min/km
) {
    /** Duration converted to minutes for display. */
    val durationMinutes: Double
        get() = duration / 60000.0

    /** Distance converted to kilometers for display. */
    val distanceKm: Double
        get() = distance / 1000.0
}

/**
 * Aggregated statistics summary for a period of runs.
 *
 * Can represent all-time statistics or a specific date range.
 *
 * @property totalRuns Number of completed runs in the period.
 * @property totalDistance Cumulative distance in kilometers.
 * @property totalDuration Cumulative duration in milliseconds.
 * @property averageCadence Average cadence across all runs in SPM.
 * @property totalCalories Cumulative calories burned.
 * @property averagePace Average pace across all runs in min/km.
 */
data class RunStatistics(
    val totalRuns: Int,
    val totalDistance: Double,    // kilometers
    val totalDuration: Long,      // milliseconds
    val averageCadence: Double,
    val totalCalories: Double,
    val averagePace: Double       // min/km
)
