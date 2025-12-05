package com.bpmrun.feature.music.di

import com.bpmrun.feature.music.data.repository.MusicRepositoryImpl
import com.bpmrun.feature.music.domain.repository.MusicRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module providing dependencies for the music feature.
 *
 * Uses @Binds to bind the repository implementation to its interface.
 *
 * @see MusicRepository
 * @see MusicRepositoryImpl
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class MusicModule {

    /**
     * Binds [MusicRepositoryImpl] to [MusicRepository] interface.
     *
     * @param impl The repository implementation to bind.
     * @return The repository interface.
     */
    @Binds
    @Singleton
    abstract fun bindMusicRepository(
        impl: MusicRepositoryImpl
    ): MusicRepository
}
