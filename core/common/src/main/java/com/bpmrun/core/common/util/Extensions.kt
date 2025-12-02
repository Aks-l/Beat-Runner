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
 * Calculate MET (Metabolic Equivalent of Task) value based on running pace
 * MET values for running based on research:
 * - Very slow (>10 min/km): 6 MET
 * - Slow (8-10 min/km): 8 MET
 * - Moderate (6-8 min/km): 9.8 MET
 * - Fast (5-6 min/km): 11 MET
 * - Very fast (<5 min/km): 12+ MET
 * 
 * @param pace Pace in minutes per kilometer
 * @return MET value (6.0 to 12.0)
 */
fun calculateMetFromPace(pace: Double): Double {
    return when {
        pace <= 0 -> 0.0 // Invalid pace
        pace > 10.0 -> 6.0  // Very slow
        pace > 8.0 -> 8.0   // Slow
        pace > 6.0 -> 9.8   // Moderate
        pace > 5.0 -> 11.0  // Fast
        else -> 12.0        // Very fast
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
fun calculateCalories(pace: Double, durationMillis: Long, weightKg: Double = 70.0): Int {
    if (pace <= 0 || durationMillis <= 0) return 0
    
    val met = calculateMetFromPace(pace)
    val durationHours = durationMillis / (1000.0 * 60.0 * 60.0)
    val calories = met * weightKg * durationHours
    
    return calories.toInt()
}
