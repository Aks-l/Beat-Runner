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
