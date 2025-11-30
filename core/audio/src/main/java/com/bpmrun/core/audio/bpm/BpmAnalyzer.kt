package com.bpmrun.core.audio.bpm

import android.net.Uri
import com.bpmrun.core.common.result.Result

/**
 * Interface for analyzing audio files to detect BPM (beats per minute).
 *
 * Implementations should:
 * 1. First attempt to read BPM from metadata tags
 * 2. Fallback: perform audio analysis to detect beats
 * 3. Identify segments with different BPM if variable tempo
 *
 * @see BpmAnalyzerImpl for the production implementation using TarsosDSP.
 */
interface BpmAnalyzer {

    /**
     * Analyzes an audio file to detect BPM information.
     *
     * The analysis process:
     * 1. Attempts to read BPM from metadata tags
     * 2. Fallback: analyzes audio and detects beats
     * 3. Identifies segments with different BPM if variable tempo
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
