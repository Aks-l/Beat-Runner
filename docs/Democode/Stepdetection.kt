//Source: core/sensors/src/main/java/com/bpmrun/core/sensors/cadence/CadenceDetectorImpl.kt
class CadenceDetectorImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : CadenceDetector {
    
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val stepDetectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
    private val stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)    

    //Register and start best availiable sensor
    override fun startDetection() {
        if (isDetecting) return
        isDetecting = true
        when {
            stepDetectorSensor != null -> useStepDetector()      //hardware step-detection
            stepCounterSensor != null -> useStepCounter()        //cumulative count  
            accelSensor != null -> useAccelerometerWithGyro()    //manual detection
            else -> throw SensorNotAvailableException()
        }
    }

    //Registers both sensors at high frequency (SENSOR_DELAY_GAME)
    private fun useAccelerometerWithGyro() {
        sensorManager.registerListener(
            stepListener,
            accelSensor,
            SensorManager.SENSOR_DELAY_GAME
        )
        if (gyroSensor != null) {
            sensorManager.registerListener(
                stepListener,
                gyroSensor,
                SensorManager.SENSOR_DELAY_GAME
            )
        }
    }

    //Handles events from all sensor types
    private val stepListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_STEP_DETECTOR -> {
                    val timestamp = System.currentTimeMillis()
                    addStep(timestamp)
                    calculateCadence()
                }
                
                Sensor.TYPE_STEP_COUNTER -> {
                    val currentStepCount = event.values[0].toInt()
                    
                    if (previousStepCount == -1) {
                        previousStepCount = currentStepCount  //If first event, just initialize
                        return
                    }

                    val stepsSinceLastEvent = currentStepCount - previousStepCount
                    previousStepCount = currentStepCount

                    if (stepsSinceLastEvent > 0) {
                        val timestamp = System.currentTimeMillis()
                        repeat(stepsSinceLastEvent) { addStep(timestamp) }
                        calculateCadence()
                    }
                }
                
                Sensor.TYPE_ACCELEROMETER -> {
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]
                    
                    //Calculate magnitude
                    val magnitude = sqrt(x * x + y * y + z * z)
                    
                    //Add to history buffer
                    accelHistory.addLast(magnitude)
                    if (accelHistory.size > 10) accelHistory.removeFirst()
                    
                    if (accelHistory.size < 5) return
                    
                    //Assuming that steps cannot occur too close together
                    val timestamp = System.currentTimeMillis()
                    if (timestamp - lastStepTime < minStepInterval) return
                    
                    val avgMagnitude = accelHistory.average().toFloat()
                    
                    val gyroConfirms = gyroHistory.isEmpty() || 
                        gyroHistory.average() > gyroThreshold * 0.5
                    
                    //If above threshold and last was below, count as step
                    if (avgMagnitude > stepThreshold && 
                        avgMagnitude > lastAccelMagnitude &&
                        lastAccelMagnitude < stepThreshold &&
                        gyroConfirms) {
                        
                        addStep(timestamp)
                        calculateCadence()
                        lastStepTime = timestamp
                    }
                    lastAccelMagnitude = avgMagnitude
                }
                
                Sensor.TYPE_GYROSCOPE -> {
                    //Similar processing for gyro to confirm motion
                }
            }
        }
    }

    //Sliding window cadence calculation
    private fun calculateCadence() {
        if (stepTimestamps.size < 2) return
        
        val timeWindow = stepTimestamps.last() - stepTimestamps.first()
        val stepsInWindow = stepTimestamps.size
        
        //Convert to steps per minute
        val cadence = ((stepsInWindow - 1) * 60000.0 / timeWindow).toInt()
        
        //Calculate confidence based on buffer data
        val confidence = min(1f, stepTimestamps.size / Constants.CADENCE_WINDOW_SIZE.toFloat())
        
        _cadenceFlow.value = CadenceData(
            timestamp = System.currentTimeMillis(),
            cadence = cadence.coerceAtMost(Constants.MAX_CADENCE),
            confidence = confidence,
            stepCount = totalSteps
        )
    }
}
