package com.bpmrun.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity representing a single cadence measurement point during a run session.
 *
 * Cadence points are recorded periodically during a running session to track the user's
 * step cadence over time. Each point is associated with a run session via the sessionId.
 *
 * @property id Unique identifier for this cadence point.
 * @property sessionId Reference to the parent run session.
 * @property timestampMillis Unix timestamp in milliseconds when this measurement was taken.
 * @property cadence The measured cadence in steps per minute (SPM) at this point.
 * @property latitude Optional GPS latitude coordinate at the time of measurement.
 * @property longitude Optional GPS longitude coordinate at the time of measurement.
 *
 * @see com.bpmrun.core.database.dao.CadenceDao
 */
@Entity(tableName = "cadence_points")
data class CadencePointEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val timestampMillis: Long,
    val cadence: Int,
    val latitude: Double? = null,
    val longitude: Double? = null
)
