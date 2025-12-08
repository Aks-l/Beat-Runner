//Source: core/audio/src/main/java/com/bpmrun/core/audio/bpm/BeatDetector.kt

class BeatDetector @Inject constructor(
    @ApplicationContext private val context: Context
) {
    //... (Extract PCM samples from file) (wholly generated code omitted for brevity)
    //Energy-based beat detection algorithm
    private fun detectBeatsFromSamples(samples: FloatArray, sampleRate: Int): List<Long> {
        if (samples.size < sampleRate) return emptyList()

        //Isolating drum or bassy beat for simplicity
        val filtered = lowPassFilter(samples, sampleRate, BASS_CUTOFF_HZ)  //~200Hz
        
        //Calculate energy in sliding windows
        val windowSamples = (ENERGY_WINDOW_MS * sampleRate / 1000)
        val hopSamples = (HOP_SIZE_MS * sampleRate / 1000)
        val energyEnvelope = mutableListOf<Float>()
        
        var pos = 0
        while (pos + windowSamples <= filtered.size) {
            var energy = 0f
            for (i in 0 until windowSamples) {
                energy += filtered[pos + i] * filtered[pos + i]  //Square for energy
            }
            energyEnvelope.add(sqrt(energy / windowSamples))
            pos += hopSamples
        }
        
        //Detect peaks in energy envelope
        val beats = mutableListOf<Long>()
        val threshold = calculateAdaptiveThreshold(energyEnvelope)
        
        var lastBeatIndex = -MIN_BEAT_DISTANCE_FRAMES
        for (i in 1 until energyEnvelope.size - 1) {
            val current = energyEnvelope[i]
            val prev = energyEnvelope[i - 1]
            val next = energyEnvelope[i + 1]
            
            // Peak detection with adaptive threshold
            if (current > prev && current > next &&       //Local maximum
                current > threshold[i] &&                 //Above threshold
                i - lastBeatIndex >= MIN_BEAT_DISTANCE_FRAMES) {  //Not too close
                
                val timeMs = (i * HOP_SIZE_MS).toLong()
                beats.add(timeMs)
                lastBeatIndex = i
            }
        }
        
        return beats
    }

    
    //Find dominant tempo from beat intervals
    private fun calculateBpmFromBeats(beats: List<Long>): Int {
        if (beats.size < MIN_BEATS_FOR_ANALYSIS) return 0
        
        //Calculate intervals
        val intervals = beats.zipWithNext { a, b -> b - a }
        
        //Determine most frequent interval
        val histogram = intervals.groupingBy { it / 10 * 10 }  //10ms buckets
            .eachCount()
        val dominantInterval = histogram.maxByOrNull { it.value }?.key ?: return 0
        
        return (60_000.0 / dominantInterval).roundToInt()
    }

    //Moving average filter
    private fun lowPassFilter(samples: FloatArray, sampleRate: Int, cutoffHz: Int): FloatArray {
        val windowSize = sampleRate / cutoffHz
        val filtered = FloatArray(samples.size)
        var sum = 0f
        
        // ... (sliding window sum)
        
        for (i in samples.indices) {
            filtered[i] = sum / windowSize
            //Add next, remove oldest
            if (i + windowSize < samples.size) sum += abs(samples[i + windowSize])
            if (i >= windowSize) sum -= abs(samples[i - windowSize])
        }
        
        return filtered
    }

    //Local mean-based threshold
    private fun calculateAdaptiveThreshold(energy: List<Float>): List<Float> {
        val threshold = mutableListOf<Float>()
        
        for (i in energy.indices) {
            val start = maxOf(0, i - THRESHOLD_WINDOW_FRAMES / 2)
            val end = minOf(energy.size, i + THRESHOLD_WINDOW_FRAMES / 2)
            
            val localMean = energy.subList(start, end).average().toFloat()
            threshold.add(localMean * THRESHOLD_MULTIPLIER)
        }
        
        return threshold
    }

    companion object {
        //Decoding parameters
        private const val CODEC_TIMEOUT_US = 10_000L
        private const val ANALYSIS_SAMPLE_RATE = 22050  //Hz for analysis
        private const val MAX_ANALYSIS_DURATION_MS = 30_000L  //Analyze first 30 seconds (was 90s)
        
        //Beat detection parameters
        private const val BASS_CUTOFF_HZ = 200  //Low-pass filter cutoff
        private const val ENERGY_WINDOW_MS = 20  //Window size for energy calculation
        private const val HOP_SIZE_MS = 10  //Distance between energy windows
        private const val THRESHOLD_MULTIPLIER = 1.5f  //Threshold scaling factor
        private const val THRESHOLD_WINDOW_FRAMES = 100  //Frames for local threshold
        private const val MIN_BEAT_DISTANCE_FRAMES = 20  //Minimum distance between beats (200ms)
        
        //Segment calculation
        private const val WINDOW_SIZE = 8  //Beats per BPM calculation window
        private const val DEFAULT_CHANGE_THRESHOLD = 8  //BPM change to trigger new segment
        private const val MIN_BEATS_FOR_ANALYSIS = 8 //Minimum beats to analyze
        private const val MIN_SEGMENT_DURATION_MS = 5000L  //Minimum segment length
        
        private val VALID_BPM_RANGE = Constants.MIN_CADENCE..Constants.MAX_CADENCE  //Running cadence range
        private val VALID_INTERVAL_RANGE = (60000L / Constants.MAX_CADENCE)..(60000L / Constants.MIN_CADENCE)  //BPM range in ms
        
        private const val TAG = "BeatDetector"
    }
}
