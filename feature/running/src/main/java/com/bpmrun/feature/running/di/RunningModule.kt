package com.bpmrun.feature.running.di

import com.bpmrun.core.database.dao.RunDao
import com.bpmrun.feature.running.data.repository.RunRepositoryImpl
import com.bpmrun.feature.running.domain.repository.RunRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RunningModule {
    
    @Provides
    @Singleton
    fun provideRunRepository(
        runDao: RunDao
    ): RunRepository {
        return RunRepositoryImpl(runDao)
    }
}
