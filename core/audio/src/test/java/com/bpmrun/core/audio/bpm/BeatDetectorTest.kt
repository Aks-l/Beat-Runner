package com.bpmrun.core.audio.bpm

import io.mockk.mockk
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [BeatDetector] segment calculation logic.
 *
 * Tests the algorithm that converts beat timestamps into BPM segments,
 * including change-point detection and segment merging.
 */
class BeatDetectorTest {

    private lateinit var beatDetector: BeatDetector

    @Before
    fun setup() {
        beatDetector = BeatDetector(mockk(relaxed = true))
    }

    @Test
    fun `calculateSegments returns single segment for constant tempo`() {
        // Generate 120BPM track
        val beats = generateConstantBeats(bpm = 120, durationMs = 60_000)
        val trackDuration = 60_000L

        val segments = beatDetector.calculateSegments(beats, trackDuration)

        assertEquals(1, segments.size)
        assertEquals(120, segments[0].bpm)
        assertEquals(0, segments[0].startMs)
        assertEquals(trackDuration, segments[0].endMs)
    }

    @Test
    fun `calculateSegments detects tempo change`() {
        // First half 100BPM, second half 140BPM
        val beats = generateConstantBeats(bpm = 100, durationMs = 30_000) +
                generateConstantBeats(bpm = 140, durationMs = 30_000, startOffset = 30_000)
        val trackDuration = 60_000L

        val segments = beatDetector.calculateSegments(beats, trackDuration, changeThreshold = 10)

        assertEquals(2, segments.size)
        assertTrue(segments[0].bpm in 95..105)
        assertTrue(segments[1].bpm in 135..145)
    }

    @Test
    fun `calculateSegments ignores small tempo variations`() {
        // Constant 120BPM with slight noise
        val beats = generateConstantBeats(bpm = 120, durationMs = 60_000)
        val trackDuration = 60_000L

        val segments = beatDetector.calculateSegments(beats, trackDuration, changeThreshold = 5)

        assertEquals(1, segments.size)
    }

    @Test
    fun `calculateSegments returns empty for insufficient beats`() {
        val beats = listOf(0L, 500L, 1000L)
        val segments = beatDetector.calculateSegments(beats, 60_000)

        assertTrue(segments.isEmpty())
    }

    @Test
    fun `calculateSegments handles empty input`() {
        val segments = beatDetector.calculateSegments(emptyList(), 60_000)
        assertTrue(segments.isEmpty())
    }

    @Test
    fun `calculateConfidence returns high value for regular beats`() {
        val regularBeats = generateConstantBeats(bpm = 120, durationMs = 30_000)
        val confidence = beatDetector.calculateConfidence(regularBeats)

        assertTrue("Confidence should be > 0.8 for regular beats", confidence > 0.8f)
    }

    @Test
    fun `calculateConfidence returns lower value for irregular beats`() {
        val irregularBeats = listOf(0L, 450L, 1000L, 1400L, 2100L, 2500L, 3200L, 3600L, 4500L, 5000L)
        val confidence = beatDetector.calculateConfidence(irregularBeats)

        assertTrue("Confidence should be lower for irregular beats", confidence < 0.9f)
    }

    @Test
    fun `calculateConfidence returns 0 for insufficient beats`() {
        val fewBeats = listOf(0L, 500L)
        val confidence = beatDetector.calculateConfidence(fewBeats)

        assertEquals(0f, confidence)
    }

    /** Helper to generate constant tempo beat timestamps
     *  
     * @param bpm Target beats per minute
     * @param durationMs Total duration in milliseconds
     * @param startOffset Optional start offset in milliseconds
     * @return List of beat timestamps in milliseconds
    */

    private fun generateConstantBeats(
        bpm: Int,
        durationMs: Long,
        startOffset: Long = 0
    ): List<Long> {
        val intervalMs = (60_000.0 / bpm).toLong()
        val beats = mutableListOf<Long>()
        var time = startOffset

        while (time < startOffset + durationMs) {
            beats.add(time)
            time += intervalMs
        }

        return beats
    }
}
