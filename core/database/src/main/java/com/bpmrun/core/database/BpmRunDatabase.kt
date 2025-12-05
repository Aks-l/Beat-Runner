package com.bpmrun.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.bpmrun.core.database.dao.CadenceDao
import com.bpmrun.core.database.dao.RunDao
import com.bpmrun.core.database.dao.TrackDao
import com.bpmrun.core.database.entity.CadencePointEntity
import com.bpmrun.core.database.entity.RunSessionEntity
import com.bpmrun.core.database.entity.TrackEntity
import com.bpmrun.core.database.converter.Converters

@Database(
    entities = [
        RunSessionEntity::class,
        CadencePointEntity::class,
        TrackEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class BpmRunDatabase : RoomDatabase() {
    abstract fun runDao(): RunDao
    abstract fun cadenceDao(): CadenceDao
    abstract fun trackDao(): TrackDao
}
