package com.bpmrun.core.audio.bpm

import android.net.Uri
import com.bpmrun.core.common.result.Result
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Production implementation of [BpmAnalyzer].
 *
 * Analysis strategy:
 * 1. Try to read BPM from audio file metadata
 * 2. Fallback: Perform audio analysis using energy-based beat detection
 * 
 * @property metadataReader For reading BPM from audio file tags (JAudioTagger).
 * @property beatDetector For detecting beats via audio analysis (MediaCodec).
 */
class BpmAnalyzerImpl @Inject constructor(
    private val metadataReader: MetadataReader,
    private val beatDetector: BeatDetector
) : BpmAnalyzer {

    override suspend fun analyze(uri: Uri): Result<BpmData> = withContext(Dispatchers.IO) {
        try {
            val metadata = metadataReader.readMetadata(uri)
            val metadataBpm = metadata?.bpm
            val durationMs = metadata?.durationMs ?: 0L
            
            // Check metadata
            if (metadataBpm != null && durationMs > 0) {
                return@withContext Result.Success(
                    BpmData(
                        segments = listOf(BpmSegment(0, durationMs, metadataBpm)),
                        dominantBpm = metadataBpm,
                        source = BpmSource.METADATA,
                        confidence = 1.0f
                    )
                )
            }

            // Not found -> Analyze audio
            if (durationMs <= 0) {
                return@withContext Result.Error(
                    IllegalStateException("Could not determine track duration")
                )
            }

            val beatTimestamps = beatDetector.detectBeats(uri, durationMs)
            
            if (beatTimestamps.size < MIN_BEATS_FOR_ANALYSIS) {
                return@withContext Result.Error(
                    IllegalStateException("Not enough beats detected for BPM analysis")
                )
            }

            val segments = beatDetector.calculateSegments(beatTimestamps, durationMs)
            
            if (segments.isEmpty()) {
                return@withContext Result.Error(
                    IllegalStateException("Could not determine BPM from audio")
                )
            }

            val dominantBpm = findDominantBpm(segments)
            val confidence = beatDetector.calculateConfidence(beatTimestamps)

            Result.Success(
                BpmData(
                    segments = segments,
                    dominantBpm = dominantBpm,
                    source = BpmSource.ANALYZED,
                    confidence = confidence
                )
            )
        } catch (e: Exception) {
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
        private const val MIN_BEATS_FOR_ANALYSIS = 4
    }
}
