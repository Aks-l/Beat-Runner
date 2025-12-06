package com.bpmrun.core.database.di

import android.content.Context
import androidx.room.Room
import com.bpmrun.core.common.constants.Constants
import com.bpmrun.core.database.BpmRunDatabase
import com.bpmrun.core.database.dao.BpmSegmentDao
import com.bpmrun.core.database.dao.CadenceDao
import com.bpmrun.core.database.dao.PlaylistDao
import com.bpmrun.core.database.dao.RunDao
import com.bpmrun.core.database.dao.TrackDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module providing database-related dependencies.
 *
 * Provides the Room database instance and all DAO interfaces as singletons
 * scoped to the application lifecycle.
 *
 * @see BpmRunDatabase
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    /**
     * Provides the singleton [BpmRunDatabase] instance.
     *
     * Uses destructive migration for development simplicity. In production,
     * proper migration strategies should be implemented.
     *
     * @param context Application context for database creation.
     * @return The Room database instance.
     */
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BpmRunDatabase {
        return Room.databaseBuilder(
            context,
            BpmRunDatabase::class.java,
            Constants.DATABASE_NAME
        )
            .fallbackToDestructiveMigration()
            .build()
    }

    /**
     * Provides the [RunDao] for run session database operations.
     *
     * @param database The database instance.
     * @return The DAO for run session operations.
     */
    @Provides
    fun provideRunDao(database: BpmRunDatabase): RunDao {
        return database.runDao()
    }

    /**
     * Provides the [CadenceDao] for cadence point database operations.
     *
     * @param database The database instance.
     * @return The DAO for cadence point operations.
     */
    @Provides
    fun provideCadenceDao(database: BpmRunDatabase): CadenceDao {
        return database.cadenceDao()
    }

    /**
     * Provides the [TrackDao] for music track database operations.
     *
     * @param database The database instance.
     * @return The DAO for track operations.
     */
    @Provides
    fun provideTrackDao(database: BpmRunDatabase): TrackDao {
        return database.trackDao()
    }

    /**
     * Provides the [BpmSegmentDao] for BPM segment database operations
     *
     * @param database The database instance
     * @return The DAO for BPM segment operations
     */
    @Provides
    fun provideBpmSegmentDao(database: BpmRunDatabase): BpmSegmentDao {
        return database.bpmSegmentDao()
    }

    /**
     * Provides the [PlaylistDao] for playlist database operations.
     *
     * @param database The database instance.
     * @return The DAO for playlist operations.
     */
    @Provides
    fun providePlaylistDao(database: BpmRunDatabase): PlaylistDao {
        return database.playlistDao()
    }
}
