package com.bpmrun.core.sensors.cadence

import kotlinx.coroutines.flow.Flow

/**
 * Interface for detecting running cadence (steps per minute)
 */
interface CadenceDetector {
    /**
     * Start detecting steps and calculating cadence
     */
    fun startDetection()
    
    /**
     * Stop cadence detection and release sensor resources
     */
    fun stopDetection()
    
    /**
     * Get a flow of cadence updates
     */
    fun getCadenceFlow(): Flow<CadenceData>
    
    /**
     * Check if required sensors are available on this device
     */
    fun isAvailable(): Boolean
}

/**
 * Data class representing cadence information
 */
data class CadenceData(
    val timestamp: Long,        // Unix timestamp in milliseconds
    val cadence: Int,           // Steps per minute (SPM)
    val confidence: Float,      // 0.0 to 1.0
    val stepCount: Int = 0      // Total steps since start
)
