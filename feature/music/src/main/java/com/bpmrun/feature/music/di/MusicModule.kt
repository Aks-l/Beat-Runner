package com.bpmrun.feature.music.di

import com.bpmrun.feature.music.data.repository.MusicRepositoryImpl
import com.bpmrun.feature.music.data.repository.PlaylistRepositoryImpl
import com.bpmrun.feature.music.domain.repository.MusicRepository
import com.bpmrun.feature.music.domain.repository.PlaylistRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module providing dependencies for the music feature.
 *
 * Uses @Binds to bind repository implementations to their interfaces.
 *
 * @see MusicRepository
 * @see MusicRepositoryImpl
 * @see PlaylistRepository
 * @see PlaylistRepositoryImpl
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

    /**
     * Binds [PlaylistRepositoryImpl] to [PlaylistRepository] interface.
     *
     * @param impl The repository implementation to bind.
     * @return The repository interface.
     */
    @Binds
    @Singleton
    abstract fun bindPlaylistRepository(
        impl: PlaylistRepositoryImpl
    ): PlaylistRepository
}
