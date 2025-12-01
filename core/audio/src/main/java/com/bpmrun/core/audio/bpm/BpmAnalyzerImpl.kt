package com.bpmrun.core.audio.bpm

import android.net.Uri
import android.util.Log
import com.bpmrun.core.common.result.Result
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Production implementation of [BpmAnalyzer].
 *
 * Analysis strategy:
 * 1. Check cache
 * 2. Try to read BPM from audio file metadata
 * 3. Fallback: Perform audio analysis using energy-based beat detection
 * 4. Cache the result for future use
 * 
 * @property metadataReader For reading BPM from audio file tags (JAudioTagger)
 * @property beatDetector For detecting beats via audio analysis (MediaCodec)
 * @property cache Cache for storing/retrieving BPM data
 */
class BpmAnalyzerImpl @Inject constructor(
    private val metadataReader: MetadataReader,
    private val beatDetector: BeatDetector,
    private val cache: BpmCache? = null
) : BpmAnalyzer {

    override suspend fun analyze(uri: Uri): Result<BpmData> = withContext(Dispatchers.IO) {
        val trackId = uri.toString()
        Log.d(TAG, "Analyzing BPM for: $trackId")
        
        cache?.get(trackId)?.let { cached ->
            Log.d(TAG, "Cache HIT - returning cached BPM: ${cached.dominantBpm} (source: ${cached.source})")
            return@withContext Result.Success(cached)
        }
        Log.d(TAG, "Cache MISS - proceeding with analysis")
        
        try {
            val metadata = metadataReader.readMetadata(uri)
            val metadataBpm = metadata?.bpm
            val durationMs = metadata?.durationMs ?: 0L
            
            // Check metadata
            if (metadataBpm != null && durationMs > 0) {
                Log.i(TAG, "═══════════════════════════════════════════")
                Log.i(TAG, "BPM FOUND IN METADATA")
                Log.i(TAG, "  BPM: $metadataBpm")
                Log.i(TAG, "  Duration: ${durationMs}ms")
                Log.i(TAG, "  Source: METADATA (ID3/MP4 tag)")
                Log.i(TAG, "═══════════════════════════════════════════")
                val bpmData = BpmData(
                    segments = listOf(BpmSegment(0, durationMs, metadataBpm)),
                    dominantBpm = metadataBpm,
                    source = BpmSource.METADATA,
                    confidence = 1.0f
                )
                cache?.put(trackId, bpmData)
                return@withContext Result.Success(bpmData)
            }

            // Not found -> Analyze audio
            Log.d(TAG, "No metadata BPM found, falling back to audio analysis")
            if (durationMs <= 0) {
                Log.e(TAG, "Cannot analyze: track duration is $durationMs")
                return@withContext Result.Error(
                    IllegalStateException("Could not determine track duration")
                )
            }

            Log.d(TAG, "Starting beat detection for ${durationMs}ms track...")
            val beatTimestamps = beatDetector.detectBeats(uri, durationMs)
            Log.d(TAG, "Beat detection complete - found ${beatTimestamps.size} beats")
            
            if (beatTimestamps.size < MIN_BEATS_FOR_ANALYSIS) {
                Log.w(TAG, "Not enough beats: ${beatTimestamps.size} < $MIN_BEATS_FOR_ANALYSIS")
                return@withContext Result.Error(
                    IllegalStateException("Not enough beats detected for BPM analysis")
                )
            }

            val segments = beatDetector.calculateSegments(beatTimestamps, durationMs)
            Log.d(TAG, "Segments calculated: ${segments.size} segment(s)")
            segments.forEachIndexed { i, seg ->
                Log.d(TAG, "  Segment $i: ${seg.startMs}-${seg.endMs}ms (${seg.durationMs}ms) = ${seg.bpm} BPM")
            }
            
            if (segments.isEmpty()) {
                Log.e(TAG, "No segments could be calculated from beats")
                return@withContext Result.Error(
                    IllegalStateException("Could not determine BPM from audio")
                )
            }

            val dominantBpm = findDominantBpm(segments)
            val confidence = beatDetector.calculateConfidence(beatTimestamps)
            val hasVariableBpm = segments.size > 1 && segments.any { kotlin.math.abs(it.bpm - dominantBpm) > 5 }
            
            Log.i(TAG, "═══════════════════════════════════════════")
            Log.i(TAG, "BPM ANALYSIS COMPLETE")
            Log.i(TAG, "  Dominant BPM: $dominantBpm")
            Log.i(TAG, "  Confidence: ${(confidence * 100).toInt()}%")
            Log.i(TAG, "  Variable BPM: $hasVariableBpm")
            Log.i(TAG, "  Segments: ${segments.size}")
            Log.i(TAG, "  Source: ANALYZED (audio analysis)")
            Log.i(TAG, "═══════════════════════════════════════════")

            val bpmData = BpmData(
                segments = segments,
                dominantBpm = dominantBpm,
                source = BpmSource.ANALYZED,
                confidence = confidence
            )
            
            // Cache result (non-fatal if fails)
            try {
                cache?.put(trackId, bpmData)
                Log.d(TAG, "BPM cached for future use")
            } catch (e: Exception) {
                Log.w(TAG, "Failed to cache BPM (non-fatal): ${e.message}")
            }
            
            Result.Success(bpmData)
        } catch (e: Exception) {
            Log.e(TAG, "BPM analysis failed", e)
            Result.Error(e)
        }
    }

    override suspend fun readBpmFromMetadata(uri: Uri): Int? {
        return metadataReader.readBpm(uri)
    }

    /**
     * Finds the dominant BPM from a list of segments.
     *
     * The dominant BPM is the one that covers the most duration.
     * This is more meaningful than just averaging, especially for
     * tracks with a slow intro or outro.
     *
     * @param segments List of BPM segments.
     * @return The BPM value that covers the most total time.
     */
    private fun findDominantBpm(segments: List<BpmSegment>): Int {
        if (segments.isEmpty()) return 0
        if (segments.size == 1) return segments.first().bpm
        
        // Aggregate durations by BPM
        val bpmDurations = mutableMapOf<Int, Long>()
        
        for (segment in segments) {
            // Normalize BPM to nearest 5 BPM for grouping
            val normalizedBpm = (segment.bpm / 5) * 5
            bpmDurations[normalizedBpm] = bpmDurations.getOrDefault(normalizedBpm, 0L) + segment.durationMs
        }
        
        // Find longest total duration BPM
        return bpmDurations.maxByOrNull { it.value }?.key ?: segments.first().bpm
    }

    companion object {
        private const val TAG = "BpmAnalyzer"
        private const val MIN_BEATS_FOR_ANALYSIS = 4
    }
}
