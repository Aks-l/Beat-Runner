package com.bpmrun.core.common.util

/**
 * Extension functions for formatting values
 */

// Distance formatting
fun Double.toDistanceString(): String {
    return when {
        this < 1000 -> "%.0f m".format(this)
        else -> "%.2f km".format(this / 1000)
    }
}

// Duration formatting (milliseconds to HH:MM:SS or MM:SS)
fun Long.toDurationString(): String {
    val seconds = (this / 1000) % 60
    val minutes = (this / (1000 * 60)) % 60
    val hours = this / (1000 * 60 * 60)
    
    return when {
        hours > 0 -> "%d:%02d:%02d".format(hours, minutes, seconds)
        else -> "%d:%02d".format(minutes, seconds)
    }
}

// Pace formatting (min/km)
fun Double.toPaceString(): String {
    val minutes = this.toInt()
    val seconds = ((this - minutes) * 60).toInt()
    return "%d:%02d".format(minutes, seconds)
}

// Cadence validation
fun Int.isValidCadence(): Boolean {
    return this in 120..220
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
