package com.bpmrun.core.audio

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Detects BPM (beats per minute) from audio files using energy-based beat detection.
 * Uses Android's MediaExtractor and MediaCodec for audio decoding.
 */
class BpmDetector(private val context: Context) {
    
    companion object {
        private const val ANALYSIS_DURATION_MS = 30_000L // Analyze first 30 seconds
        private const val MIN_BPM = 60
        private const val MAX_BPM = 200
        private const val ENERGY_WINDOW_SIZE = 1024 // Samples per energy calculation
        private const val BEAT_THRESHOLD_MULTIPLIER = 1.3f // Energy spike threshold
    }
    
    /**
     * Detects BPM from an audio file URI.
     * Returns null if BPM cannot be reliably detected.
     */
    suspend fun detectBpm(uri: Uri): Int? = withContext(Dispatchers.IO) {
        var extractor: MediaExtractor? = null
        var codec: MediaCodec? = null
        
        try {
            Timber.d("Starting BPM detection for: $uri")
            
            // Set up media extractor
            extractor = MediaExtractor()
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                extractor.setDataSource(pfd.fileDescriptor)
            }
            
            // Find audio track
            val trackIndex = (0 until extractor.trackCount).firstOrNull { index ->
                val format = extractor.getTrackFormat(index)
                format.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: run {
                Timber.w("No audio track found")
                return@withContext null
            }
            
            extractor.selectTrack(trackIndex)
            val format = extractor.getTrackFormat(trackIndex)
            val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            
            Timber.d("Audio format: sample rate=$sampleRate Hz")
            
            // Set up codec for decoding
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return@withContext null
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()
            
            // Decode and analyze audio
            val beatTimes = detectBeats(extractor, codec, sampleRate)
            
            // Calculate BPM from beat times
            val bpm = calculateBpmFromBeats(beatTimes)
            
            Timber.d("BPM detection complete: ${bpm ?: "unable to detect"}")
            bpm
            
        } catch (e: Exception) {
            Timber.e(e, "Error detecting BPM")
            null
        } finally {
            codec?.stop()
            codec?.release()
            extractor?.release()
        }
    }
    
    /**
     * Detects beat times by analyzing energy spikes in the audio signal.
     */
    private fun detectBeats(
        extractor: MediaExtractor,
        codec: MediaCodec,
        sampleRate: Int
    ): List<Double> {
        val beatTimes = mutableListOf<Double>()
        val bufferInfo = MediaCodec.BufferInfo()
        val audioSamples = mutableListOf<Short>()
        var isDecoding = true
        var totalSamplesProcessed = 0L
        
        while (isDecoding) {
            // Feed input to codec
            val inputBufferId = codec.dequeueInputBuffer(10_000)
            if (inputBufferId >= 0) {
                val inputBuffer = codec.getInputBuffer(inputBufferId)
                inputBuffer?.clear()
                
                val sampleSize = inputBuffer?.let { extractor.readSampleData(it, 0) } ?: -1
                if (sampleSize < 0) {
                    codec.queueInputBuffer(inputBufferId, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                } else {
                    val presentationTimeUs = extractor.sampleTime
                    codec.queueInputBuffer(inputBufferId, 0, sampleSize, presentationTimeUs, 0)
                    extractor.advance()
                }
            }
            
            // Get decoded output
            val outputBufferId = codec.dequeueOutputBuffer(bufferInfo, 10_000)
            if (outputBufferId >= 0) {
                val outputBuffer = codec.getOutputBuffer(outputBufferId)
                
                // Convert to 16-bit samples
                val samplesBeforeAdd = audioSamples.size
                outputBuffer?.let { buffer ->
                    buffer.position(bufferInfo.offset)
                    buffer.limit(bufferInfo.offset + bufferInfo.size)
                    
                    while (buffer.remaining() >= 2) {
                        audioSamples.add(buffer.short)
                    }
                }
                
                val newSamplesAdded = audioSamples.size - samplesBeforeAdd
                totalSamplesProcessed += newSamplesAdded
                
                codec.releaseOutputBuffer(outputBufferId, false)
                
                // Stop after analysis duration
                val currentTimeMs = (totalSamplesProcessed * 1000L) / sampleRate
                if (currentTimeMs >= ANALYSIS_DURATION_MS || (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                    isDecoding = false
                }
            }
        }
        
        // Analyze energy to find beats
        Timber.d("Total samples collected: ${audioSamples.size}")
        
        if (audioSamples.size < ENERGY_WINDOW_SIZE * 2) {
            Timber.w("Not enough audio samples (${audioSamples.size})")
            return emptyList()
        }
        
        val energyValues = calculateEnergyValues(audioSamples)
        Timber.d("Energy windows: ${energyValues.size}")
        
        val avgEnergy = energyValues.average()
        val threshold = avgEnergy * BEAT_THRESHOLD_MULTIPLIER
        Timber.d("Average energy: $avgEnergy, Threshold: $threshold")
        
        // Find peaks in energy that exceed threshold
        // Minimum gap: ~0.25 seconds (240 BPM max = 4 beats/sec = 0.25s between beats)
        val minGapWindows = (sampleRate * 0.25 / (ENERGY_WINDOW_SIZE / 2)).toInt()
        var lastBeatIndex = -minGapWindows
        var peaksFound = 0
        
        for (i in 1 until energyValues.size - 1) {
            val energy = energyValues[i]
            val prevEnergy = energyValues[i - 1]
            val nextEnergy = energyValues[i + 1]
            
            // Check if this is a peak and exceeds threshold
            if (energy > threshold && energy > prevEnergy && energy > nextEnergy) {
                peaksFound++
                // Check minimum gap since last beat
                if (i - lastBeatIndex >= minGapWindows) {
                    val timeSeconds = (i * ENERGY_WINDOW_SIZE / 2).toDouble() / sampleRate
                    beatTimes.add(timeSeconds)
                    lastBeatIndex = i
                }
            }
        }
        
        Timber.d("Peaks found: $peaksFound, Valid beats: ${beatTimes.size}")
        return beatTimes
    }
    
    /**
     * Calculates energy values for windows of audio samples.
     */
    private fun calculateEnergyValues(samples: List<Short>): List<Double> {
        val energyValues = mutableListOf<Double>()
        
        for (i in 0 until samples.size - ENERGY_WINDOW_SIZE step ENERGY_WINDOW_SIZE / 2) {
            var energy = 0.0
            for (j in 0 until ENERGY_WINDOW_SIZE) {
                if (i + j < samples.size) {
                    val sample = samples[i + j].toDouble() / Short.MAX_VALUE
                    energy += sample * sample
                }
            }
            energyValues.add(sqrt(energy / ENERGY_WINDOW_SIZE))
        }
        
        return energyValues
    }
    
    /**
     * Calculates BPM from beat times using inter-beat intervals.
     */
    private fun calculateBpmFromBeats(beatTimes: List<Double>): Int? {
        if (beatTimes.size < 4) {
            Timber.w("Not enough beats detected (${beatTimes.size})")
            return null
        }
        
        // Calculate inter-beat intervals
        val intervals = mutableListOf<Double>()
        for (i in 1 until beatTimes.size) {
            intervals.add(beatTimes[i] - beatTimes[i - 1])
        }
        
        // Create histogram of BPM values
        val histogram = mutableMapOf<Int, Int>()
        intervals.forEach { interval ->
            if (interval > 0) {
                val bpm = (60.0 / interval).roundToInt()
                
                // Consider tempo hypotheses (original, half, double)
                listOf(bpm, bpm / 2, bpm * 2).forEach { tempo ->
                    if (tempo in MIN_BPM..MAX_BPM) {
                        histogram[tempo] = histogram.getOrDefault(tempo, 0) + 1
                    }
                }
            }
        }
        
        if (histogram.isEmpty()) {
            Timber.w("No valid BPM found in range $MIN_BPM-$MAX_BPM")
            return null
        }
        
        // Return most common BPM
        return histogram.maxByOrNull { it.value }?.key
    }
}
