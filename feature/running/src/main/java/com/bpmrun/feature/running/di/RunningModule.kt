package com.bpmrun.feature.running.di

import com.bpmrun.core.database.dao.RunDao
import com.bpmrun.feature.running.data.repository.RunRepositoryImpl
import com.bpmrun.feature.running.domain.repository.RunRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module providing dependencies for the running feature.
 *
 * Binds repository implementations to their interfaces for the running feature module.
 *
 * @see RunRepository
 * @see RunRepositoryImpl
 */
@Module
@InstallIn(SingletonComponent::class)
object RunningModule {

    /**
     * Provides the [RunRepository] implementation.
     *
     * @param runDao The DAO for database access.
     * @return The repository implementation.
     */
    @Provides
    @Singleton
    fun provideRunRepository(
        runDao: RunDao
    ): RunRepository {
        return RunRepositoryImpl(runDao)
    }
}
