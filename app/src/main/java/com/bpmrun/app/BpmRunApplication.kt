package com.bpmrun.app

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.bpmrun.core.audio.AudioEngine
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber
import javax.inject.Inject

/**
 * Application class for BeatRunner.
 *
 * Annotated with [@HiltAndroidApp] to enable Hilt dependency injection.
 * Initializes Timber logging in debug builds and sets up lifecycle observers
 * for proper audio resource cleanup.
 *
 * @see AudioEngine
 */
@HiltAndroidApp
class BpmRunApplication : Application() {
    
    @Inject
    lateinit var audioEngine: AudioEngine
    
    override fun onCreate() {
        super.onCreate()
        
        // Initialize Timber for logging
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
        
        Timber.d("BeatRunner Application started")
        
        // Register lifecycle observer for proper cleanup
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                // App is going to background - music continues playing
                Timber.d("App moved to background")
            }
            
            override fun onDestroy(owner: LifecycleOwner) {
                // App process is being destroyed - clean up audio resources
                Timber.d("App process destroyed - cleaning up audio")
                audioEngine.stop()
            }
        })
    }
}

