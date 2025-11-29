package com.bpmrun.core.sensors.cadence

import kotlinx.coroutines.flow.Flow

/**
 * Interface for detecting running cadence (steps per minute).
 *
 * Implementations should support multiple sensor types with automatic fallback:
 * 1. Step Detector (TYPE_STEP_DETECTOR) - Most accurate, event-based
 * 2. Step Counter (TYPE_STEP_COUNTER) - Cumulative count fallback
 * 3. Accelerometer (TYPE_ACCELEROMETER) - Peak detection fallback
 *
 * @see CadenceDetectorImpl for the default implementation.
 * @see CadenceData for the data model emitted by [getCadenceFlow].
 */
interface CadenceDetector {
    /**
     * Starts detecting steps and calculating cadence.
     *
     * Registers the appropriate sensor listener based on device capabilities.
     * Call [stopDetection] when done to release sensor resources.
     *
     * @throws com.bpmrun.core.common.exception.SensorNotAvailableException
     *         if no suitable sensor is available on the device.
     */
    fun startDetection()

    /**
     * Stops cadence detection and releases sensor resources.
     *
     * Unregisters sensor listeners and clears the step history buffer.
     * Safe to call even if detection is not currently active.
     */
    fun stopDetection()

    /**
     * Returns a [Flow] that emits [CadenceData] whenever cadence is recalculated.
     *
     * The flow emits after each detected step with the current cadence based on
     * a sliding window of recent steps. Collect this flow to observe real-time
     * cadence updates.
     *
     * @return A cold flow of cadence data updates.
     */
    fun getCadenceFlow(): Flow<CadenceData>

    /**
     * Checks if required sensors are available on this device.
     *
     * @return `true` if at least one supported sensor (step detector, step counter,
     *         or accelerometer) is available; `false` otherwise.
     */
    fun isAvailable(): Boolean
}

/**
 * Data class representing a cadence measurement at a point in time.
 *
 * @property timestamp Unix timestamp in milliseconds when this measurement was taken.
 * @property cadence Current cadence in steps per minute (SPM). Range: 0 to [Constants.MAX_CADENCE].
 * @property confidence Confidence level of the measurement from 0.0 (low) to 1.0 (high).
 *                      Based on how full the sliding window buffer is.
 * @property stepCount Total steps detected since [CadenceDetector.startDetection] was called.
 */
data class CadenceData(
    val timestamp: Long,
    val cadence: Int,
    val confidence: Float,
    val stepCount: Int = 0
)
