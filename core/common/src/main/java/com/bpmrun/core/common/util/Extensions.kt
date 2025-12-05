package com.bpmrun.core.common.util

import com.bpmrun.core.common.constants.Constants

/**
 * Extension functions for formatting running metrics and values.
 *
 * Provides consistent formatting across the app for distance, duration,
 * pace, and cadence values.
 */

/**
 * Formats a distance in meters to a human-readable string.
 *
 * Shows meters for distances under 1km, kilometers otherwise.
 *
 * @return Formatted string like "500 m" or "5.25 km".
 */
fun Double.toDistanceString(): String {
    return when {
        this < 1000 -> "%.0f m".format(this)
        else -> "%.2f km".format(this / 1000)
    }
}

/**
 * Formats a duration in milliseconds to a time string.
 *
 * Uses "H:MM:SS" format for durations over an hour, "M:SS" otherwise.
 *
 * @return Formatted string like "45:30" or "1:23:45".
 */
fun Long.toDurationString(): String {
    val seconds = (this / 1000) % 60
    val minutes = (this / (1000 * 60)) % 60
    val hours = this / (1000 * 60 * 60)

    return when {
        hours > 0 -> "%d:%02d:%02d".format(hours, minutes, seconds)
        else -> "%d:%02d".format(minutes, seconds)
    }
}

/**
 * Formats a pace value (minutes per kilometer) to a time string.
 *
 * @return Formatted string like "5:30" (5 minutes 30 seconds per km).
 */
fun Double.toPaceString(): String {
    val minutes = this.toInt()
    val seconds = ((this - minutes) * 60).toInt()
    return "%d:%02d".format(minutes, seconds)
}

/**
 * Checks if a cadence value is within a typical running range.
 *
 * Normal running cadence is typically 150-180 SPM, with the valid
 * range extended to accommodate walking and different running styles.
 * Uses [Constants.MIN_CADENCE] and [Constants.MAX_CADENCE].
 *
 * @return True if cadence is between MIN_CADENCE and MAX_CADENCE SPM.
 */
fun Int.isValidCadence(): Boolean {
    return this in Constants.MIN_CADENCE..Constants.MAX_CADENCE
}
