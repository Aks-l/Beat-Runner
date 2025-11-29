package com.bpmrun.core.sensors.cadence

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.bpmrun.core.common.constants.Constants
import com.bpmrun.core.common.exception.SensorNotAvailableException
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min

/**
 * Implementation of [CadenceDetector] using Android hardware sensors.
 *
 * Automatically selects the best available sensor in priority order:
 * 1. Step Detector sensor - most accurate, fires once per step
 * 2. Step Counter sensor - cumulative count since boot
 * 3. Accelerometer - fallback using peak detection algorithm
 *
 * Calculates cadence using a sliding window of recent step timestamps.
 * The window size is configurable via [Constants.CADENCE_WINDOW_SIZE].
 *
 * @property context Application context for sensor manager access.
 *
 * @see CadenceDetector
 * @see CadenceData
 */
@Singleton
class CadenceDetectorImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : CadenceDetector {
    
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val stepDetectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
    private val stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    
    private val _cadenceFlow = MutableStateFlow(CadenceData(0, 0, 0f))
    
    /** Sliding window of recent step timestamps for cadence calculation. */
    private val stepTimestamps = ArrayDeque<Long>(Constants.CADENCE_WINDOW_SIZE)
    
    /** Flag indicating whether detection is currently active. */
    private var isDetecting = false
    
    /** Total step count accumulated during this detection session. */
    private var totalSteps = 0
    
    /** Previous step count reading from step counter sensor (for delta calculation). */
    private var previousStepCount: Int = -1

    /** Last recorded acceleration magnitude for peak detection. */
    private var lastAccelMagnitude = 0f
    
    /** Timestamp of last detected step from accelerometer. */
    private var lastStepTime = 0L
    
    /** Recent acceleration readings for smoothing/noise reduction. */
    private val accelHistory = ArrayDeque<Float>(10)
    
    /** Acceleration magnitude threshold for step detection. */
    private val stepThreshold = 12.0f        // Magnitude threshold for step detection TODO: calibrate
    
    /** Minimum time between steps (200ms = max 300 SPM). */
    private val minStepInterval = 200L       // Minimum 200ms between steps (max 300 SPM)

    override fun startDetection() {
        if (isDetecting) return
        isDetecting = true
        
        when {
            stepDetectorSensor != null -> useStepDetector()
            stepCounterSensor != null -> useStepCounter()
            accelSensor != null -> useAccelerometer()
            else -> throw SensorNotAvailableException()
        }
    }
    
    override fun stopDetection() {
        if (!isDetecting) return
        isDetecting = false
        
        sensorManager.unregisterListener(stepListener)
        stepTimestamps.clear()
        totalSteps = 0
        previousStepCount = -1
        
        // Reset accelerometer state
        lastAccelMagnitude = 0f
        lastStepTime = 0L
        accelHistory.clear()
    }
    
    override fun getCadenceFlow(): Flow<CadenceData> = _cadenceFlow.asStateFlow()
    
    override fun isAvailable(): Boolean {
        return stepDetectorSensor != null || stepCounterSensor != null || accelSensor != null
    }
    
    private fun useStepDetector() {
        sensorManager.registerListener(
            stepListener,
            stepDetectorSensor,
            SensorManager.SENSOR_DELAY_NORMAL
        )
    }
    
    private fun useStepCounter() {
        sensorManager.registerListener(
            stepListener,
            stepCounterSensor,
            SensorManager.SENSOR_DELAY_NORMAL
        )
    }
    
    private fun useAccelerometer() {
        // Use accelerometer for step detection with peak detection algorithm
        sensorManager.registerListener(
            stepListener,
            accelSensor,
            SensorManager.SENSOR_DELAY_GAME  // Higher frequency for better detection
        )
    }
    
    private val stepListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_STEP_DETECTOR -> {
                    // Step detector fires one event per detected step
                    val timestamp = System.currentTimeMillis()
                    addStep(timestamp)
                    calculateCadence()
                }
                
                Sensor.TYPE_STEP_COUNTER -> {
                    // Step counter returns cumulative steps since last reboot
                    val currentStepCount = event.values[0].toInt()
                    
                    if (previousStepCount == -1) {
                        // First reading, initialize baseline
                        previousStepCount = currentStepCount
                        return
                    }
                    
                    val stepsSinceLastEvent = currentStepCount - previousStepCount
                    previousStepCount = currentStepCount
                    
                    // Only process if we have new steps
                    if (stepsSinceLastEvent > 0) {
                        val timestamp = System.currentTimeMillis()
                        // Add each step individually to maintain timing accuracy
                        repeat(stepsSinceLastEvent) {
                            addStep(timestamp)
                        }
                        calculateCadence()
                    }
                }
                
                Sensor.TYPE_ACCELEROMETER -> {
                    // TODO: Test and refine 
                    // Accelerometer-based step detection using peak detection
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]
                    
                    // Calculate magnitude of acceleration vector
                    val magnitude = kotlin.math.sqrt(x * x + y * y + z * z)
                    
                    // Add to history for smoothing
                    accelHistory.addLast(magnitude)
                    if (accelHistory.size > 10) {
                        accelHistory.removeFirst()
                    }
                    
                    // Need at least 5 samples for peak detection
                    if (accelHistory.size < 5) return
                    
                    val timestamp = System.currentTimeMillis()
                    
                    // Check if enough time has passed since last step
                    if (timestamp - lastStepTime < minStepInterval) return
                    
                    // Calculate average for noise reduction
                    val avgMagnitude = accelHistory.average().toFloat()
                    
                    // Detect peak: current magnitude is higher than threshold
                    // and higher than previous magnitude (rising edge)
                    if (avgMagnitude > stepThreshold && 
                        avgMagnitude > lastAccelMagnitude &&
                        lastAccelMagnitude < stepThreshold) {
                        
                        // Peak detected - register step
                        addStep(timestamp)
                        calculateCadence()
                        lastStepTime = timestamp
                    }
                    
                    lastAccelMagnitude = avgMagnitude
                }
            }
        }
        
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }
    
    /**
     * Records a step at the given timestamp.
     *
     * Adds the timestamp to the sliding window and maintains window size.
     *
     * @param timestamp The timestamp when the step was detected.
     */
    private fun addStep(timestamp: Long) {
        totalSteps++
        stepTimestamps.addLast(timestamp)
        
        if (stepTimestamps.size > Constants.CADENCE_WINDOW_SIZE) {
            stepTimestamps.removeFirst()
        }
    }
    
    /**
     * Calculates current cadence from the step timestamp window.
     *
     * Computes steps per minute based on the time span covered by the window.
     * Emits a [CadenceData] with the calculated cadence and confidence level.
     * Confidence is based on how full the sliding window is.
     */
    private fun calculateCadence() {
        if (stepTimestamps.size < 2) return
        
        val timeWindow = stepTimestamps.last() - stepTimestamps.first()
        val stepsInWindow = stepTimestamps.size
        
        // Convert to steps per minute
        val cadence = ((stepsInWindow - 1) * 60000.0 / timeWindow).toInt()
        
        // Calculate confidence based on window fullness
        val confidence = min(1f, stepTimestamps.size / Constants.CADENCE_WINDOW_SIZE.toFloat())
        
        _cadenceFlow.value = CadenceData(
            timestamp = System.currentTimeMillis(),
            cadence = cadence.coerceIn(Constants.MIN_CADENCE, Constants.MAX_CADENCE),
            confidence = confidence,
            stepCount = totalSteps
        )
    }
}
