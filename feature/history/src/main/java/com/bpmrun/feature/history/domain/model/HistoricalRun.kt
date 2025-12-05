package com.bpmrun.feature.history.domain.model

import java.time.Instant

/**
 * Domain model for historical run session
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
    val durationMinutes: Double
        get() = duration / 60000.0
        
    val distanceKm: Double
        get() = distance / 1000.0
}

/**
 * Statistics summary for a period
 */
data class RunStatistics(
    val totalRuns: Int,
    val totalDistance: Double,    // kilometers
    val totalDuration: Long,      // milliseconds
    val averageCadence: Double,
    val totalCalories: Double,
    val averagePace: Double       // min/km
)
