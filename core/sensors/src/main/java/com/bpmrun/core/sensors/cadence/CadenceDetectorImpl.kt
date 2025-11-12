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
        // TODO: Implement accelerometer-based step detection
        sensorManager.registerListener(
            stepListener,
            accelSensor,
            SensorManager.SENSOR_DELAY_NORMAL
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
                    // Accelerometer-based step detection
                    // Each detected peak is one step
                    val timestamp = System.currentTimeMillis()
                    addStep(timestamp)
                    calculateCadence()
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
    }
    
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
