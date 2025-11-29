package com.bpmrun.core.database.dao

import androidx.room.*
import com.bpmrun.core.database.entity.CadencePointEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for [CadencePointEntity] operations.
 *
 * Provides methods for storing and retrieving cadence measurement points
 * recorded during running sessions.
 *
 * @see CadencePointEntity
 */
@Dao
interface CadenceDao {

    /**
     * Retrieves all cadence points for a specific run session.
     *
     * Points are ordered chronologically by timestamp (ascending).
     *
     * @param sessionId The ID of the [com.bpmrun.core.database.entity.RunSessionEntity] to query.
     * @return A [Flow] emitting the list of cadence points, updating when data changes.
     */
    @Query("SELECT * FROM cadence_points WHERE sessionId = :sessionId ORDER BY timestampMillis ASC")
    fun getPointsForSession(sessionId: Long): Flow<List<CadencePointEntity>>

    /**
     * Inserts a single cadence point into the database.
     *
     * If a point with the same ID already exists, it will be replaced.
     *
     * @param point The [CadencePointEntity] to insert.
     * @return The row ID of the inserted point.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
suspend fun insert(point: CadencePointEntity): Long

    /**
     * Inserts multiple cadence points into the database in a single transaction.
     *
     * Use this for batch inserts to improve performance. If any points have
     * conflicting IDs, they will be replaced.
     *
     * @param points The list of [CadencePointEntity] objects to insert.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(points: List<CadencePointEntity>)

    /**
     * Deletes all cadence points associated with a specific run session.
     *
     * This should be called when deleting a run session to maintain referential integrity,
     * though cascade delete is also configured on the foreign key.
     *
     * @param sessionId The ID of the session whose cadence points should be deleted.
     */
    @Query("DELETE FROM cadence_points WHERE sessionId = :sessionId")
    suspend fun deleteBySessionId(sessionId: Long)
}
