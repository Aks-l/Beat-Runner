package com.bpmrun.feature.history.di

import com.bpmrun.feature.history.data.repository.HistoryRepositoryImpl
import com.bpmrun.feature.history.domain.repository.HistoryRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module providing dependencies for the history feature.
 *
 * @see HistoryRepository
 * @see HistoryRepositoryImpl
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class HistoryModule {

    /**
     * Binds [HistoryRepositoryImpl] to [HistoryRepository] interface.
     */
    @Binds
    @Singleton
    abstract fun bindHistoryRepository(
        impl: HistoryRepositoryImpl
    ): HistoryRepository
}
