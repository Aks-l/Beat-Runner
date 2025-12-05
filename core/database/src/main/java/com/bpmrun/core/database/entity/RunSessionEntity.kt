package com.bpmrun.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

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
