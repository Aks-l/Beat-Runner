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

/**
 * Calculate MET (Metabolic Equivalent of Task) value based on running/walking pace
 * MET values from Compendium of Physical Activities (Ainsworth et al., 2011)
 * 
 * Walking:
 * - ≥18:45 min/km (≤3.2 km/h): 2.5 MET - very slow walk
 * - 15:00 min/km (4.0 km/h): 3.0 MET - slow walk
 * - 12:30 min/km (4.8 km/h): 3.5 MET - moderate walk
 * - 10:43 min/km (5.6 km/h): 4.3 MET - brisk walk
 * - 9:23 min/km (6.4 km/h): 5.0 MET - very brisk walk
 * 
 * Running (jogging starts around 6.4 km/h / 9:23 min/km):
 * - 9:23 min/km (6.4 km/h): 6.0 MET - very slow jog
 * - 7:30 min/km (8.0 km/h): 8.3 MET - slow jog
 * - 6:12 min/km (9.7 km/h): 9.8 MET - moderate run
 * - 5:19 min/km (11.3 km/h): 11.0 MET - fast run
 * - 4:40 min/km (12.9 km/h): 11.8 MET - very fast run
 * - ≤4:08 min/km (≥14.5 km/h): 12.8 MET - sprint
 * 
 * @param pace Pace in minutes per kilometer
 * @return MET value (2.5 to 12.8) based on official research
 */
fun calculateMetFromPace(pace: Double): Double {
    return when {
        pace <= 0 -> 0.0        // Invalid pace
        pace > 18.75 -> 2.5     // ≥18:45 min/km - very slow walk
        pace > 15.0 -> 3.0      // 15:00-18:45 min/km - slow walk
        pace > 12.5 -> 3.5      // 12:30-15:00 min/km - moderate walk
        pace > 10.7 -> 4.3      // 10:43-12:30 min/km - brisk walk
        pace > 9.4 -> 5.0       // 9:23-10:43 min/km - very brisk walk
        pace > 7.5 -> 6.0       // 7:30-9:23 min/km - very slow jog
        pace > 6.2 -> 8.3       // 6:12-7:30 min/km - slow jog
        pace > 5.3 -> 9.8       // 5:19-6:12 min/km - moderate run
        pace > 4.7 -> 11.0      // 4:40-5:19 min/km - fast run
        pace > 4.1 -> 11.8      // 4:08-4:40 min/km - very fast run
        else -> 12.8            // ≤4:08 min/km - sprint pace
    }
}

/**
 * Calculate calories burned using MET formula
 * Formula: calories = MET × weight(kg) × duration(hours)
 * 
 * @param pace Pace in minutes per kilometer
 * @param durationMillis Duration in milliseconds
 * @param weightKg User weight in kilograms (default: 70kg)
 * @return Calories burned (rounded to nearest integer)
 */
fun calculateCalories(pace: Double, durationMillis: Long, weightKg: Double = 70.0): Double {
    if (pace <= 0 || durationMillis <= 0) return 0.0
    
    val met = calculateMetFromPace(pace)
    val durationHours = durationMillis / (1000.0 * 60.0 * 60.0)
    val calories = met * weightKg * durationHours
    
    return calories
}
