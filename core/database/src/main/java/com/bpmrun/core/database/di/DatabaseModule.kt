package com.bpmrun.core.database.di

import android.content.Context
import androidx.room.Room
import com.bpmrun.core.common.constants.Constants
import com.bpmrun.core.database.BpmRunDatabase
import com.bpmrun.core.database.dao.CadenceDao
import com.bpmrun.core.database.dao.RunDao
import com.bpmrun.core.database.dao.TrackDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    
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
    
    @Provides
    fun provideRunDao(database: BpmRunDatabase): RunDao {
        return database.runDao()
    }
    
    @Provides
    fun provideCadenceDao(database: BpmRunDatabase): CadenceDao {
        return database.cadenceDao()
    }
    
    @Provides
    fun provideTrackDao(database: BpmRunDatabase): TrackDao {
        return database.trackDao()
    }
}
