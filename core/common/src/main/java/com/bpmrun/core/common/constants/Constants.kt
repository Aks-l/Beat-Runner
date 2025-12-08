package com.bpmrun.core.common.constants

/**
 * Application-wide constants for BeatRunner.
 *
 * Contains configuration values for cadence detection, tempo synchronization,
 * sensor settings, database configuration, and notifications.
 */
object Constants {
    /** Minimum cadence threshold (SPM) before tempo sync activates. */
    const val MIN_CADENCE = 60
    /** Maximum valid cadence (SPM) - values above this are clamped. */
    const val MAX_CADENCE = 220
    /** Lower bound of optimal running cadence range (SPM). */
    const val OPTIMAL_CADENCE_MIN = 170
    /** Upper bound of optimal running cadence range (SPM). */
    const val OPTIMAL_CADENCE_MAX = 180

    /** Minimum tempo multiplier (0.5 = 50% playback speed). */
    const val MIN_TEMPO_MULTIPLIER = 0.5f
    /** Maximum tempo multiplier (2.0 = 200% playback speed). */
    const val MAX_TEMPO_MULTIPLIER = 2.0f
    /** Safe minimum tempo for quality audio (below this may sound distorted). */
    const val SAFE_MIN_TEMPO = 0.8f
    /** Safe maximum tempo for quality audio (above this may sound distorted). */
    const val SAFE_MAX_TEMPO = 1.3f

    /** Number of steps to keep in sliding window for cadence calculation. */
    const val CADENCE_WINDOW_SIZE = 10
    /** Interval between sensor updates in milliseconds. */
    const val SENSOR_UPDATE_INTERVAL_MS = 500L
    /** Interval between GPS location updates in milliseconds. */
    const val GPS_UPDATE_INTERVAL_MS = 5000L

    /** Room database file name. */
    const val DATABASE_NAME = "bpmrun_database"
    /** Current database schema version. */
    const val DATABASE_VERSION = 1

    /** Notification channel ID for running service notifications. */
    const val NOTIFICATION_CHANNEL_ID = "running_channel"
    /** Notification ID for the foreground service notification. */
    const val NOTIFICATION_ID = 1001
}
