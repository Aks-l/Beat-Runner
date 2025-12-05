package com.bpmrun.app.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt dependency injection module for app-level dependencies.
 *
 * Installed in [SingletonComponent] to provide application-scoped dependencies
 * that live for the entire lifetime of the app.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    /**
     * Provides the application [Context] for dependency injection.
     *
     * @param context The application context injected by Hilt.
     * @return The application context as a singleton dependency.
     */
    @Provides
    @Singleton
    fun provideApplicationContext(@ApplicationContext context: Context): Context {
        return context
    }
}
