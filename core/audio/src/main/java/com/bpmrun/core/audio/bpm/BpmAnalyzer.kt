package com.bpmrun.core.audio.bpm

import android.net.Uri
import com.bpmrun.core.common.result.Result

/**
 * Interface for analyzing audio files to detect BPM (beats per minute).
 *
 * Implementations should:
 * 1. Check cache
 * 2. If not cached, read BPM from metadata tags
 * 3. If no metadata, perform audio analysis to detect beats
 * 4. Cache results for future use
 *
 * @see BpmAnalyzerImpl for the production implementation.
 */
interface BpmAnalyzer {

    /**
     * Analyzes an audio file to detect BPM information.
     *
     * The analysis process:
     * 1. Checks cache
     * 2. Attempts to read BPM from metadata tags
     * 3. Falls back to audio analysis if needed
     * 4. Caches result if [BpmCache] is configured
     *
     * @param uri Content URI of the audio file to analyze.
     * @return [Result.Success] with [BpmData] containing detected BPM info,
     *         or [Result.Error] if analysis fails.
     */
    suspend fun analyze(uri: Uri): Result<BpmData>

    /**
     * Reads BPM from audio file metadata only, without audio analysis.
     *
     * @param uri Content URI of the audio file.
     * @return The BPM value from metadata, or null if not present.
     */
    suspend fun readBpmFromMetadata(uri: Uri): Int?
}

/**
 * Cache interface for storing BPM analysis results.
 */
interface BpmCache {
    /**
     * Retrieves cached BPM data for a track.
     *
     * @param trackId Unique identifier
     * @return Cached [BpmData] if available, null otherwise
     */
    suspend fun get(trackId: String): BpmData?

    /**
     * Stores BPM data for a track.
     *
     * @param trackId Unique identifier for the track.
     * @param data The BPM analysis result to cache.
     */
    suspend fun put(trackId: String, data: BpmData)
}

/**
 * Result of BPM analysis for an audio track.
 *
 * @property segments List of BPM segments in the track.
 * @property dominantBpm The most representative BPM for the track, used for sorting/filtering in UI.
 * @property source How the BPM was determined.
 * @property confidence Confidence level of the detection (0.0 to 1.0).
 */
data class BpmData(
    val segments: List<BpmSegment>,
    val dominantBpm: Int,
    val source: BpmSource,
    val confidence: Float
) {
    /**
     * True if the track has multiple segments
     */
    val isVariable: Boolean
        get() = segments.size > 1

    /**
     * Returns the BPM at a specific position in the track.
     *
     * @param positionMs Position in milliseconds from track start.
     * @return The BPM at that position, or [dominantBpm] if no segment matches.
     */
    fun getBpmAtPosition(positionMs: Long): Int {
        return segments.find { positionMs in it.startMs until it.endMs }?.bpm ?: dominantBpm
    }
}

/**
 * A segment of a track with consistent BPM.
 *
 * @property startMs Start time of this segment in milliseconds.
 * @property endMs End time of this segment in milliseconds (exclusive).
 * @property bpm The tempo in beats per minute for this segment.
 */
data class BpmSegment(
    val startMs: Long,
    val endMs: Long,
    val bpm: Int
) {
    /**
     * Duration of this segment in milliseconds.
     */
    val durationMs: Long
        get() = endMs - startMs
}

/**
 * Source of BPM information.
 */
enum class BpmSource {
    /** BPM was read from audio file metadata (ID3 TBPM tag, etc.) */
    METADATA,

    /** BPM was detected by analyzing the audio waveform. */
    ANALYZED
}
