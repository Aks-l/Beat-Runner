package com.bpmrun.core.common.constants

object Constants {
    // Cadence
    const val MIN_CADENCE_FOR_TEMPO_SYNC = 120  // TODO: Make user-configurable - minimum cadence before tempo sync activates
    const val MAX_CADENCE = 220
    const val OPTIMAL_CADENCE_MIN = 170
    const val OPTIMAL_CADENCE_MAX = 180
    
    // Tempo
    const val MIN_TEMPO_MULTIPLIER = 0.5f
    const val MAX_TEMPO_MULTIPLIER = 2.0f
    const val SAFE_MIN_TEMPO = 0.8f
    const val SAFE_MAX_TEMPO = 1.3f
    
    // Sensors
    const val CADENCE_WINDOW_SIZE = 10
    const val SENSOR_UPDATE_INTERVAL_MS = 500L
    const val GPS_UPDATE_INTERVAL_MS = 5000L
    
    // Database
    const val DATABASE_NAME = "bpmrun_database"
    const val DATABASE_VERSION = 1
    
    // Notifications
    const val NOTIFICATION_CHANNEL_ID = "running_channel"
    const val NOTIFICATION_ID = 1001
}
