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
    private val stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    
    private val _cadenceFlow = MutableStateFlow(CadenceData(0, 0, 0f))
    
    private val stepTimestamps = ArrayDeque<Long>(Constants.CADENCE_WINDOW_SIZE)
    private var isDetecting = false
    private var totalSteps = 0
    
    override fun startDetection() {
        if (isDetecting) return
        isDetecting = true
        
        when {
            stepSensor != null -> useStepCounter()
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
    }
    
    override fun getCadenceFlow(): Flow<CadenceData> = _cadenceFlow.asStateFlow()
    
    override fun isAvailable(): Boolean {
        return stepSensor != null || accelSensor != null
    }
    
    private fun useStepCounter() {
        sensorManager.registerListener(
            stepListener,
            stepSensor,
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
            val timestamp = System.currentTimeMillis()
            addStep(timestamp)
            calculateCadence()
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
