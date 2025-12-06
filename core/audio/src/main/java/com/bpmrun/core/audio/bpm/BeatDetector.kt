package com.bpmrun.core.audio.bpm

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import com.bpmrun.core.common.constants.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Detects beats in audio files using energy-based onset detection.
 *
 * Uses Android's MediaCodec to decode audio to PCM samples, then performs
 * energy envelope analysis to detect beats. This approach works avoids
 * external dependencies.
 *
 * Algorithm overview:
 * 1. Decode audio to PCM samples using MediaCodec
 * 2. Calculate energy in sliding windows
 * 3. Detect peaks in energy (onsets/beats)
 * 4. Calculate BPM from inter-beat intervals
 * 5. Segment by detecting significant tempo changes
 *
 * @property context Application context for content resolver access.
 */
class BeatDetector @Inject constructor(
    @ApplicationContext private val context: Context
) {

    /**
     * Detects beats in an audio file and returns timestamps.
     *
     * @param uri Content URI of the audio file.
     * @param durationMs Duration of the track in milliseconds.
     * @return List of detected beat timestamps in milliseconds, or empty list on failure.
     */
    suspend fun detectBeats(uri: Uri, durationMs: Long): List<Long> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "detectBeats() starting for ${durationMs}ms track")
            val samples = decodeAudioToSamples(uri, durationMs)
            Log.d(TAG, "Decoded ${samples.size} samples (${samples.size / ANALYSIS_SAMPLE_RATE}s at ${ANALYSIS_SAMPLE_RATE}Hz)")
            if (samples.isEmpty()) {
                Log.w(TAG, "No samples decoded - returning empty")
                return@withContext emptyList()
            }
            
            val beats = detectBeatsFromSamples(samples, ANALYSIS_SAMPLE_RATE)
            Log.d(TAG, "Detected ${beats.size} beats")
            if (beats.size >= 2) {
                val avgInterval = beats.zipWithNext { a, b -> b - a }.average()
                val estimatedBpm = (60_000.0 / avgInterval).toInt()
                Log.d(TAG, "Average interval: ${avgInterval.toInt()}ms -> ~$estimatedBpm BPM")
            }
            beats
        } catch (e: Exception) {
            Log.e(TAG, "detectBeats() failed", e)
            emptyList()
        }
    }

    /**
     * Decodes audio file to PCM samples for analysis.
     *
     * Only decodes the first [MAX_ANALYSIS_DURATION_MS] for efficiency.
     * Returns mono samples normalized to [-1.0, 1.0] range.
     */
    private fun decodeAudioToSamples(uri: Uri, durationMs: Long): FloatArray {
        val extractor = MediaExtractor()
        Log.d(TAG, "decodeAudioToSamples() starting...")
        
        try {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                extractor.setDataSource(pfd.fileDescriptor)
            } ?: run {
                Log.e(TAG, "Failed to open file descriptor")
                return floatArrayOf()
            }
            
            // Find audio track
            val audioTrackIndex = (0 until extractor.trackCount).firstOrNull { i ->
                extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: run {
                Log.e(TAG, "No audio track found")
                return floatArrayOf()
            }
            
            extractor.selectTrack(audioTrackIndex)
            val format = extractor.getTrackFormat(audioTrackIndex)
            
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return floatArrayOf()
            val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            Log.d(TAG, "Audio format: $mime, ${sampleRate}Hz, $channels channels")
            
            // Limit analysis duration for performance
            val analysisMs = minOf(durationMs, MAX_ANALYSIS_DURATION_MS)
            val expectedSamples = (analysisMs * sampleRate / 1000).toInt()
            Log.d(TAG, "Will analyze ${analysisMs}ms, expecting ~$expectedSamples samples")
            
            val codec = MediaCodec.createDecoderByType(mime)
            
            try {
                codec.configure(format, null, null, 0)
                codec.start()
                Log.d(TAG, "MediaCodec started")
                
                val samples = mutableListOf<Float>()
                val bufferInfo = MediaCodec.BufferInfo()
                var inputDone = false
                var outputDone = false
                var lastProgressLog = 0
                var noOutputCount = 0
                val maxNoOutputIterations = 100  // Timeout after ~1 second of no output
                
                while (!outputDone && samples.size < expectedSamples) {
                    // Log progress every 25%
                    val progress = (samples.size * 100) / expectedSamples
                    if (progress >= lastProgressLog + 25) {
                        Log.d(TAG, "Decoding progress: $progress% (${samples.size}/$expectedSamples samples)")
                        lastProgressLog = progress
                    }
                    // Feed input
                    if (!inputDone) {
                        val inputIndex = codec.dequeueInputBuffer(CODEC_TIMEOUT_US)
                        if (inputIndex >= 0) {
                            val inputBuffer = codec.getInputBuffer(inputIndex)!!
                            val sampleSize = extractor.readSampleData(inputBuffer, 0)
                            
                            if (sampleSize < 0) {
                                // End of file reached
                                codec.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                                Log.d(TAG, "Input done: end of file")
                            } else {
                                val presentationTimeUs = extractor.sampleTime
                                
                                // If past analysis duration, signal end of stream
                                if (presentationTimeUs > analysisMs * 1000) {
                                    // Queue the buffer as EOS to properly signal codec
                                    codec.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    inputDone = true
                                    Log.d(TAG, "Input done: reached analysis limit (${presentationTimeUs / 1000}ms)")
                                } else {
                                    codec.queueInputBuffer(inputIndex, 0, sampleSize, presentationTimeUs, 0)
                                    extractor.advance()
                                }
                            }
                        }
                    }
                    
                    // Get output
                    val outputIndex = codec.dequeueOutputBuffer(bufferInfo, CODEC_TIMEOUT_US)
                    if (outputIndex >= 0) {
                        noOutputCount = 0  // Reset timeout counter
                        if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                            outputDone = true
                            Log.d(TAG, "Output done: received EOS flag")
                        }
                        
                        val outputBuffer = codec.getOutputBuffer(outputIndex)
                        if (outputBuffer != null && bufferInfo.size > 0) {
                            // Convert to float samples
                            outputBuffer.position(bufferInfo.offset)
                            outputBuffer.order(ByteOrder.nativeOrder())
                            
                            val shortBuffer = outputBuffer.asShortBuffer()
                            val numSamples = bufferInfo.size / 2  // 16-bit audio
                            
                            for (i in 0 until numSamples step channels) {
                                // Mix to mono
                                var sample = 0f
                                for (c in 0 until channels) {
                                    if (i + c < numSamples) {
                                        sample += shortBuffer.get(i + c) / 32768f
                                    }
                                }
                                samples.add(sample / channels)
                            }
                        }
                        codec.releaseOutputBuffer(outputIndex, false)
                    } else if (outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                        if (inputDone) {
                            // If input is done but no output, increment timeout counter
                            noOutputCount++
                            if (noOutputCount >= maxNoOutputIterations) {
                                Log.w(TAG, "Timeout waiting for output, breaking with ${samples.size} samples")
                                break
                            }
                        }
                    }
                }
                
                Log.d(TAG, "Decoding complete: ${samples.size} samples")
                
                // Resample if needed
                return if (sampleRate != ANALYSIS_SAMPLE_RATE) {
                    Log.d(TAG, "Resampling from ${sampleRate}Hz to ${ANALYSIS_SAMPLE_RATE}Hz")
                    resample(samples.toFloatArray(), sampleRate, ANALYSIS_SAMPLE_RATE)
                } else {
                    samples.toFloatArray()
                }
            } catch (e: IllegalStateException) {
                // MediaCodec in invalid state
                Log.w(TAG, "MediaCodec released or in invalid state: ${e.message}")
                return floatArrayOf()
            } finally {
                try {
                    codec.stop()
                } catch (e: Exception) {
                    Log.w(TAG, "Error stopping codec: ${e.message}")
                }
                try {
                    codec.release()
                } catch (e: Exception) {
                    Log.w(TAG, "Error releasing codec: ${e.message}")
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "decodeAudioToSamples() failed", e)
            return floatArrayOf()
        } finally {
            extractor.release()
        }
    }

    /**
     * Simple linear resampling.
     * 
     * @param samples Input PCM samples.
     * @param fromRate Original sample rate.
     * @param toRate Target sample rate.
     * @return Resampled PCM samples.
     */
    private fun resample(samples: FloatArray, fromRate: Int, toRate: Int): FloatArray {
        val ratio = fromRate.toFloat() / toRate
        val newLength = (samples.size / ratio).toInt()
        val resampled = FloatArray(newLength)
        
        for (i in 0 until newLength) {
            val srcPos = i * ratio
            val srcIndex = srcPos.toInt()
            val frac = srcPos - srcIndex
            
            resampled[i] = if (srcIndex + 1 < samples.size) {
                samples[srcIndex] * (1 - frac) + samples[srcIndex + 1] * frac
            } else {
                samples.getOrElse(srcIndex) { 0f }
            }
        }
        return resampled
    }

    /**
     * Detects beats from PCM samples using energy-based onset detection.
     *
     * Algorithm:
     * 1. Apply low-pass filter to emphasize bass (where beats are strongest)
     * 2. Calculate energy envelope in sliding windows
     * 3. Find peaks that exceed local threshold
     * 
     * @param samples PCM samples normalized to [-1.0, 1.0].
     * @param sampleRate Sample rate of the PCM data.
     * @return List of beat timestamps in milliseconds.
     */
    private fun detectBeatsFromSamples(samples: FloatArray, sampleRate: Int): List<Long> {
        if (samples.size < sampleRate) return emptyList() // Less than 1 second
        
        // Emphasize bass frequencies
        val filtered = lowPassFilter(samples, sampleRate, BASS_CUTOFF_HZ)
        
        // Calculate energy envelope
        val windowSamples = (ENERGY_WINDOW_MS * sampleRate / 1000)
        val hopSamples = (HOP_SIZE_MS * sampleRate / 1000)
        val energyEnvelope = mutableListOf<Float>()
        
        var pos = 0
        while (pos + windowSamples <= filtered.size) {
            var energy = 0f
            for (i in 0 until windowSamples) {
                energy += filtered[pos + i] * filtered[pos + i]
            }
            energyEnvelope.add(sqrt(energy / windowSamples))
            pos += hopSamples
        }
        
        if (energyEnvelope.size < 10) return emptyList()
        
        // Detect peaks (onsets)
        val beats = mutableListOf<Long>()
        val threshold = calculateAdaptiveThreshold(energyEnvelope)
        
        var lastBeatIndex = -MIN_BEAT_DISTANCE_FRAMES
        for (i in 1 until energyEnvelope.size - 1) {
            val current = energyEnvelope[i]
            val prev = energyEnvelope[i - 1]
            val next = energyEnvelope[i + 1]
            
            // Peak detection with adaptive threshold
            val localThreshold = threshold[i]
            if (current > prev && current > next && 
                current > localThreshold &&
                i - lastBeatIndex >= MIN_BEAT_DISTANCE_FRAMES) {
                
                val timeMs = (i * HOP_SIZE_MS).toLong()
                beats.add(timeMs)
                lastBeatIndex = i
            }
        }
        
        return beats
    }

    /**
     * Simple low-pass filter using moving average.
     * 
     * @param samples Input PCM samples.
     * @param sampleRate Sample rate of the PCM data.
     * @param cutoffHz Cutoff frequency for low-pass filter.
     * @return Filtered PCM samples.
     */
    private fun lowPassFilter(samples: FloatArray, sampleRate: Int, cutoffHz: Int): FloatArray {
        val windowSize = sampleRate / cutoffHz
        if (windowSize <= 1) return samples
        
        val filtered = FloatArray(samples.size)
        var sum = 0f
        
        // Initial window sum
        for (i in 0 until minOf(windowSize, samples.size)) {
            sum += abs(samples[i])
        }
        
        for (i in samples.indices) {
            filtered[i] = sum / windowSize
            
            // Slide window
            if (i + windowSize < samples.size) {
                sum += abs(samples[i + windowSize])
            }
            if (i >= windowSize) {
                sum -= abs(samples[i - windowSize])
            }
        }
        
        return filtered
    }

    /**
     * Calculates adaptive threshold based on local energy average.
     * 
     * @param energy List of energy envelope values.
     * @return List of threshold values for each frame.
     */
    private fun calculateAdaptiveThreshold(energy: List<Float>): List<Float> {
        val thresholdWindow = THRESHOLD_WINDOW_FRAMES
        val threshold = mutableListOf<Float>()
        
        for (i in energy.indices) {
            val start = maxOf(0, i - thresholdWindow / 2)
            val end = minOf(energy.size, i + thresholdWindow / 2)
            
            var sum = 0f
            for (j in start until end) {
                sum += energy[j]
            }
            val localMean = sum / (end - start)
            
            // Set threshold as multiple of local mean
            threshold.add(localMean * THRESHOLD_MULTIPLIER)
        }
        
        return threshold
    }

    /**
     * Calculates BPM segments from beat timestamps.
     *
     * Groups consecutive beats with similar intervals into segments.
     * Creates a new segment when BPM changes by more than [changeThreshold].
     *
     * @param beatTimestamps List of beat times in milliseconds.
     * @param trackDurationMs Total track duration in milliseconds.
     * @param changeThreshold Minimum BPM difference to trigger a new segment.
     * @return List of [BpmSegment]s covering the entire track.
     */
    fun calculateSegments(
        beatTimestamps: List<Long>,
        trackDurationMs: Long,
        changeThreshold: Int = DEFAULT_CHANGE_THRESHOLD
    ): List<BpmSegment> {
        if (beatTimestamps.size < MIN_BEATS_FOR_ANALYSIS) {
            return emptyList()
        }

        val segments = mutableListOf<BpmSegment>()
        var segmentStartMs = 0L
        var segmentBeats = mutableListOf<Long>()
        var currentBpm = calculateBpmFromBeats(beatTimestamps.take(WINDOW_SIZE))

        if (currentBpm == 0) {
            // Unable to calculate initial BPM
            return emptyList()
        }

        for (i in beatTimestamps.indices) {
            segmentBeats.add(beatTimestamps[i])
            
            // Check for BPM change
            if (segmentBeats.size >= WINDOW_SIZE) {
                val localBpm = calculateBpmFromBeats(segmentBeats.takeLast(WINDOW_SIZE))
                
                // If changed -> new segment
                if (localBpm > 0 && abs(localBpm - currentBpm) >= changeThreshold) {
                    val segmentEndMs = beatTimestamps[i]
                    if (segmentEndMs > segmentStartMs) {
                        segments.add(BpmSegment(segmentStartMs, segmentEndMs, currentBpm))
                    }
                    
                    segmentStartMs = segmentEndMs
                    segmentBeats = mutableListOf(beatTimestamps[i])
                    currentBpm = localBpm
                }
            }
        }

        // Add final segment
        if (trackDurationMs > segmentStartMs && currentBpm > 0) {
            segments.add(BpmSegment(segmentStartMs, trackDurationMs, currentBpm))
        }

        return mergeSmallSegments(segments)
    }

    /**
     * Calculates BPM from a list of beat timestamps.
     *
     * @param beats List of beat timestamps in milliseconds.
     * @return Calculated BPM, or 0 if not enough beats.
     */
    private fun calculateBpmFromBeats(beats: List<Long>): Int {
        if (beats.size < 2) return 0
        
        val intervals = beats.zipWithNext { a, b -> b - a }
            .filter { it in VALID_INTERVAL_RANGE.first..VALID_INTERVAL_RANGE.last }
        
        if (intervals.isEmpty()) return 0
        
        val averageIntervalMs = intervals.average()
        return (60_000.0 / averageIntervalMs).roundToInt().coerceIn(VALID_BPM_RANGE.first, VALID_BPM_RANGE.last)
    }

    /**
     * Merges segments that are too short to be meaningful.
     *
     * Very short segments (< 5 seconds) are likely detection errors.
     * They get merged into the preceding or following segment.
     * 
     * @param segments Initial list of BPM segments.
     * @return Cleaned list of BPM segments.
     */
    private fun mergeSmallSegments(segments: List<BpmSegment>): List<BpmSegment> {
        if (segments.size <= 1) return segments
        
        val merged = mutableListOf<BpmSegment>()
        var current = segments.first()
        
        for (i in 1 until segments.size) {
            val next = segments[i]
            
            // Merge if current segment too short
            if (current.durationMs < MIN_SEGMENT_DURATION_MS) {
                current = BpmSegment(current.startMs, next.endMs, next.bpm)
            } else if (next.durationMs < MIN_SEGMENT_DURATION_MS && i == segments.lastIndex) {
                current = BpmSegment(current.startMs, next.endMs, current.bpm)
            } else {
                merged.add(current)
                current = next
            }
        }
        merged.add(current)
        
        return merged
    }

    /**
     * Calculates detection confidence based on beat regularity.
     *
     * @param beatTimestamps Detected beat timestamps.
     * @return Confidence score from 0.0 to 1.0.
     */
    fun calculateConfidence(beatTimestamps: List<Long>): Float {
        if (beatTimestamps.size < MIN_BEATS_FOR_ANALYSIS) return 0f
        
        val intervals = beatTimestamps.zipWithNext { a, b -> b - a }
            .filter { it in VALID_INTERVAL_RANGE.first..VALID_INTERVAL_RANGE.last }
        
        if (intervals.isEmpty()) return 0f
        
        val mean = intervals.average()
        val variance = intervals.map { (it - mean) * (it - mean) }.average()
        val stdDev = sqrt(variance)
        
        // Normalize confidence: lower stdDev -> higher confidence
        val normalizedStdDev = (stdDev / mean).coerceIn(0.0, 1.0)
        return (1.0 - normalizedStdDev).toFloat().coerceIn(0.3f, 1.0f)
    }

    companion object {
        // Decoding parameters
        private const val CODEC_TIMEOUT_US = 10_000L
        private const val ANALYSIS_SAMPLE_RATE = 22050  // Hz for analysis
        private const val MAX_ANALYSIS_DURATION_MS = 30_000L  // Analyze first 30 seconds (was 90s)
        
        // Beat detection parameters
        private const val BASS_CUTOFF_HZ = 200  // Low-pass filter cutoff
        private const val ENERGY_WINDOW_MS = 20  // Window size for energy calculation
        private const val HOP_SIZE_MS = 10  // Distance between energy windows
        private const val THRESHOLD_MULTIPLIER = 1.5f  // Threshold scaling factor
        private const val THRESHOLD_WINDOW_FRAMES = 100  // Frames for local threshold
        private const val MIN_BEAT_DISTANCE_FRAMES = 20  // Minimum distance between beats (200ms)
        
        // Segment calculation
        private const val WINDOW_SIZE = 8  // Beats per BPM calculation window
        private const val DEFAULT_CHANGE_THRESHOLD = 8  // BPM change to trigger new segment
        private const val MIN_BEATS_FOR_ANALYSIS = 8 // Minimum beats to analyze
        private const val MIN_SEGMENT_DURATION_MS = 5000L  // Minimum segment length
        
        private val VALID_BPM_RANGE = Constants.MIN_CADENCE..Constants.MAX_CADENCE  // Running cadence range
        private val VALID_INTERVAL_RANGE = (60000L / Constants.MAX_CADENCE)..(60000L / Constants.MIN_CADENCE)  // BPM range in ms
        
        private const val TAG = "BeatDetector"
    }
}
