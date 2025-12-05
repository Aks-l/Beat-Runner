package com.bpmrun.feature.running.domain.model

import java.time.Instant

/**
 * Domain model for a running session
 */
data class RunSession(
    val id: String,
    val startTime: Instant,
    val endTime: Instant? = null,
    val distance: Double = 0.0,           // meters
    val duration: Long = 0,               // milliseconds
    val averageCadence: Int = 0,          // SPM
    val averagePace: Double = 0.0,        // min/km
    val maxCadence: Int = 0,
    val minCadence: Int = 0,
    val caloriesBurned: Double = 0.0,
    val trackIds: List<String> = emptyList(),
    val isActive: Boolean = false
)

data class SessionSummary(
    val finalDistance: Double,
    val finalDuration: Long,
    val averageCadence: Int,
    val maxCadence: Int,
    val caloriesBurned: Double
)
