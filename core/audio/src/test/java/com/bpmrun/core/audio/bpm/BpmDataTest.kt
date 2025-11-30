package com.bpmrun.core.audio.bpm

import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests for [BpmData] and [BpmSegment] classes.
 *
 * Tests the data models used for BPM analysis results.
 */
class BpmDataTest {

    @Test
    fun `getBpmAtPosition returns correct bpm for single segment`() {
        val bpmData = BpmData(
            segments = listOf(BpmSegment(0, 180_000, 120)),
            dominantBpm = 120,
            source = BpmSource.ANALYZED,
            confidence = 0.9f
        )

        assertEquals(120, bpmData.getBpmAtPosition(0))
        assertEquals(120, bpmData.getBpmAtPosition(90_000))
        assertEquals(120, bpmData.getBpmAtPosition(179_999))
    }

    @Test
    fun `getBpmAtPosition returns correct bpm for multiple segments`() {
        val bpmData = BpmData(
            segments = listOf(
                BpmSegment(0, 60_000, 100),       // 0-60s: 100 BPM
                BpmSegment(60_000, 120_000, 140), // 60-120s: 140 BPM
                BpmSegment(120_000, 180_000, 120) // 120-180s: 120 BPM
            ),
            dominantBpm = 120,
            source = BpmSource.ANALYZED,
            confidence = 0.85f
        )

        assertEquals(100, bpmData.getBpmAtPosition(30_000))   // In first segment
        assertEquals(140, bpmData.getBpmAtPosition(90_000))   // In second segment
        assertEquals(120, bpmData.getBpmAtPosition(150_000))  // In third segment
    }

    @Test
    fun `getBpmAtPosition returns dominantBpm for position outside segments`() {
        val bpmData = BpmData(
            segments = listOf(BpmSegment(10_000, 50_000, 130)),
            dominantBpm = 130,
            source = BpmSource.ANALYZED,
            confidence = 0.8f
        )

        // Position before first segment
        assertEquals(130, bpmData.getBpmAtPosition(5_000))
        // Position after last segment
        assertEquals(130, bpmData.getBpmAtPosition(60_000))
    }

    @Test
    fun `isVariable returns false for single segment`() {
        val bpmData = BpmData(
            segments = listOf(BpmSegment(0, 180_000, 120)),
            dominantBpm = 120,
            source = BpmSource.METADATA,
            confidence = 1.0f
        )

        assertFalse(bpmData.isVariable)
    }

    @Test
    fun `isVariable returns true for multiple segments`() {
        val bpmData = BpmData(
            segments = listOf(
                BpmSegment(0, 60_000, 100),
                BpmSegment(60_000, 180_000, 140)
            ),
            dominantBpm = 140,
            source = BpmSource.ANALYZED,
            confidence = 0.85f
        )

        assertTrue(bpmData.isVariable)
    }

    @Test
    fun `BpmSegment durationMs calculates correctly`() {
        val segment = BpmSegment(30_000, 90_000, 120)
        assertEquals(60_000, segment.durationMs)
    }

    @Test
    fun `BpmSource enum values exist`() {
        assertEquals(2, BpmSource.values().size)
        assertNotNull(BpmSource.METADATA)
        assertNotNull(BpmSource.ANALYZED)
    }
}
