package com.bpmrun.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cadence_points")
data class CadencePointEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val timestampMillis: Long,
    val cadence: Int,
    val latitude: Double? = null,
    val longitude: Double? = null
)
