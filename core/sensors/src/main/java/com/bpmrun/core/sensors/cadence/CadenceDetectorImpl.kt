package com.bpmrun.core.sensors.cadence

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.bpmrun.core.common.constants.Constants
import com.bpmrun.core.common.exception.SensorNotAvailableException
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min

@Singleton
class CadenceDetectorImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : CadenceDetector {
    
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val stepDetectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
    private val stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    
    private val _cadenceFlow = MutableStateFlow(CadenceData(0, 0, 0f))
    
    private val stepTimestamps = ArrayDeque<Long>(Constants.CADENCE_WINDOW_SIZE)
    private var isDetecting = false
    private var totalSteps = 0
    private var previousStepCount: Int = -1
    
    // Accelerometer step detection variables
    private var lastAccelMagnitude = 0f
    private var lastStepTime = 0L
    private val accelHistory = ArrayDeque<Float>(10)
    private val stepThreshold = 12.0f        // Magnitude threshold for step detection TODO: calibrate
    private val minStepInterval = 200L       // Minimum 200ms between steps (max 300 SPM)
    
    override fun startDetection() {
        if (isDetecting) return
        isDetecting = true
        
        when {
            stepDetectorSensor != null -> {
                Log.d("CadenceDetector", "Using TYPE_STEP_DETECTOR sensor")
                useStepDetector()
            }
            stepCounterSensor != null -> {
                Log.d("CadenceDetector", "Using TYPE_STEP_COUNTER sensor (fallback)")
                useStepCounter()
            }
            accelSensor != null -> {
                Log.d("CadenceDetector", "Using TYPE_ACCELEROMETER sensor (fallback)")
                useAccelerometer()
            }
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
    
    private fun addStep(timestamp: Long) {
        totalSteps++
        stepTimestamps.addLast(timestamp)
        
        if (stepTimestamps.size > Constants.CADENCE_WINDOW_SIZE) {
            stepTimestamps.removeFirst()
        }
        
        Log.d("CadenceDetector", "Step detected! Total: $totalSteps, Window size: ${stepTimestamps.size}")
    }
    
    private fun calculateCadence() {
        if (stepTimestamps.size < 2) {
            _cadenceFlow.value = CadenceData(
                timestamp = System.currentTimeMillis(),
                cadence = 0,
                confidence = 0f,
                stepCount = totalSteps
            )
            return
        }
        
        val timeWindow = stepTimestamps.last() - stepTimestamps.first()
        //Avoid division by zero and ensure reasonable time window
        if (timeWindow < 100) {
            return
        }
        
        val stepsInWindow = stepTimestamps.size
        
        // Convert to steps per minute
        val cadence = ((stepsInWindow - 1) * 60000.0 / timeWindow).toInt()
        
        // Calculate confidence based on window fullness
        val confidence = min(1f, stepTimestamps.size / Constants.CADENCE_WINDOW_SIZE.toFloat())
        
        _cadenceFlow.value = CadenceData(
            timestamp = System.currentTimeMillis(),
            cadence = cadence.coerceIn(0, Constants.MAX_CADENCE),
            confidence = confidence,
            stepCount = totalSteps
        )
    }
}
