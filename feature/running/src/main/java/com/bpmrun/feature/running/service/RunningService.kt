package com.bpmrun.feature.running.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.content.pm.ServiceInfo
import androidx.core.app.NotificationCompat
import com.bpmrun.core.audio.AudioEngine
import com.bpmrun.core.sensors.cadence.CadenceDetector
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import android.util.Log
import javax.inject.Inject

/**
 * Foreground service that keeps the running session active in the background.
 *
 * Maintains sensor detection and audio playback even when the app is not visible.
 * Uses [ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH] on Android Q+ for proper
 * foreground service classification.
 *
 * Features:
 * - Persistent notification showing current cadence
 * - Notification actions for stopping the run
 * - Automatic sensor lifecycle management
 * - Survives app process death (but won't auto-restart)
 *
 * Usage:
 * ```kotlin
 * RunningService.startService(context)  // Start run
 * RunningService.pauseService(context)  // Pause (stops music)
 * RunningService.resumeService(context) // Resume (starts music)
 * RunningService.stopService(context)   // Stop run completely
 * ```
 *
 * @see CadenceDetector
 * @see AudioEngine
 */
@AndroidEntryPoint
class RunningService : Service() {
    
    @Inject
    lateinit var cadenceDetector: CadenceDetector
    
    @Inject
    lateinit var audioEngine: AudioEngine
    
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    
    private var currentCadence = 0
    private var currentDistance = 0.0
    
    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "RunningService created")
        createNotificationChannel()
        
        // Start observing cadence for notification updates
        cadenceDetector.getCadenceFlow()
            .onEach { cadenceData ->
                currentCadence = cadenceData.cadence
                updateNotification()
            }
            .launchIn(serviceScope)
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_RUN -> {
                startForegroundService()
                cadenceDetector.startDetection()
                Log.d(TAG, "Run started - sensors active")
            }
            ACTION_PAUSE_RUN -> {
                audioEngine.pause()
                Log.d(TAG, "Run paused")
            }
            ACTION_RESUME_RUN -> {
                audioEngine.play()
                Log.d(TAG, "Run resumed")
            }
            ACTION_STOP_RUN -> {
                stopRun()
            }
        }
        
        // If service is killed, don't restart it (user can manually restart run)
        return START_NOT_STICKY
    }
    
    override fun onBind(intent: Intent?): IBinder? = null
    
    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "RunningService destroyed")
        
        // Clean up resources
        cadenceDetector.stopDetection()

        serviceScope.cancel()
    }
    
    private fun startForegroundService() {
        val notification = createNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID, 
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }
    
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Running Session",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows ongoing running session status"
                setShowBadge(false)
            }
            
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    private fun createNotification(): Notification {
        // Intent to open app when notification is tapped
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            packageManager.getLaunchIntentForPackage(packageName),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        
        // Action to stop run from notification
        val stopIntent = Intent(this, RunningService::class.java).apply {
            action = ACTION_STOP_RUN
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("BPM Run - Active")
            .setContentText("Cadence: $currentCadence SPM")
            .setSmallIcon(android.R.drawable.ic_media_play) // TODO: Replace with app icon
            .setContentIntent(pendingIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Stop",
                stopPendingIntent
            )
            .setOngoing(true)
            .setSilent(true)
            .build()
    }
    
    private fun updateNotification() {
        val notification = createNotification()
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(NOTIFICATION_ID, notification)
    }
    
    private fun stopRun() {
        Log.d(TAG, "Stopping run service")
        audioEngine.stop()
        cadenceDetector.stopDetection()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }
    
    companion object {
        private const val TAG = "RunningService"
        private const val CHANNEL_ID = "running_channel"
        private const val NOTIFICATION_ID = 1
        
        const val ACTION_START_RUN = "com.bpmrun.ACTION_START_RUN"
        const val ACTION_PAUSE_RUN = "com.bpmrun.ACTION_PAUSE_RUN"
        const val ACTION_RESUME_RUN = "com.bpmrun.ACTION_RESUME_RUN"
        const val ACTION_STOP_RUN = "com.bpmrun.ACTION_STOP_RUN"
        
        /**
         * Starts the running service and begins a new run session.
         *
         * Starts the service as a foreground service with a persistent notification.
         * Also begins cadence detection.
         *
         * @param context Context to start the service from.
         */
        fun startService(context: Context) {
            val intent = Intent(context, RunningService::class.java).apply {
                action = ACTION_START_RUN
            }
            context.startForegroundService(intent)
        }
        
        /**
         * Pauses the running session.
         *
         * Pauses music playback but keeps sensors and service running.
         *
         * @param context Context to send the intent from.
         */
        fun pauseService(context: Context) {
            val intent = Intent(context, RunningService::class.java).apply {
                action = ACTION_PAUSE_RUN
            }
            context.startService(intent)
        }
        
        /**
         * Resumes a paused running session.
         *
         * Resumes music playback.
         *
         * @param context Context to send the intent from.
         */
        fun resumeService(context: Context) {
            val intent = Intent(context, RunningService::class.java).apply {
                action = ACTION_RESUME_RUN
            }
            context.startService(intent)
        }
        
        /**
         * Stops the running service and ends the session.
         *
         * Removes the foreground notification and stops the service.
         *
         * @param context Context to send the intent from.
         */
        fun stopService(context: Context) {
            val intent = Intent(context, RunningService::class.java).apply {
                action = ACTION_STOP_RUN
            }
            context.startService(intent)
        }
    }
}
