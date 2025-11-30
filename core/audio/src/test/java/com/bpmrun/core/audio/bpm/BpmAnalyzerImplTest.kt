package com.bpmrun.core.audio.bpm

import android.net.Uri
import com.bpmrun.core.common.result.Result
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [BpmAnalyzerImpl].
 *
 * Tests the BPM analysis orchestration logic with mocked dependencies.
 * Verifies the priority of metadata over audio analysis and proper
 * error handling.
 */
class BpmAnalyzerImplTest {

    private lateinit var metadataReader: MetadataReader
    private lateinit var beatDetector: BeatDetector
    private lateinit var bpmAnalyzer: BpmAnalyzerImpl
    private lateinit var testUri: Uri

    @Before
    fun setup() {
        metadataReader = mockk()
        beatDetector = mockk()
        bpmAnalyzer = BpmAnalyzerImpl(metadataReader, beatDetector)
        testUri = mockk()
    }

    @Test
    fun `analyze returns metadata BPM when available`() = runTest {
        // Given metadata with BPM
        coEvery { metadataReader.readMetadata(testUri) } returns TrackMetadata(
            title = "Test Track",
            artist = "Test Artist",
            album = "Test Album",
            bpm = 128,
            durationMs = 180_000
        )

        // When
        val result = bpmAnalyzer.analyze(testUri)

        // Then
        assertTrue(result is Result.Success)
        val bpmData = (result as Result.Success).data
        assertEquals(128, bpmData.dominantBpm)
        assertEquals(BpmSource.METADATA, bpmData.source)
        assertEquals(1.0f, bpmData.confidence)
        assertEquals(1, bpmData.segments.size)
        assertFalse(bpmData.isVariable)
    }

    @Test
    fun `analyze falls back to audio analysis when metadata missing`() = runTest {
        // No BPM in metadata
        coEvery { metadataReader.readMetadata(testUri) } returns TrackMetadata(
            title = "Test Track",
            artist = "Test Artist",
            album = null,
            bpm = null,
            durationMs = 60_000
        )

        // Beatdetection success
        val beats = (0L until 60_000 step 500).toList() // 120 BPM
        coEvery { beatDetector.detectBeats(testUri, 60_000) } returns beats
        coEvery { beatDetector.calculateSegments(beats, 60_000) } returns listOf(
            BpmSegment(0, 60_000, 120)
        )
        coEvery { beatDetector.calculateConfidence(beats) } returns 0.9f

        // When
        val result = bpmAnalyzer.analyze(testUri)

        // Then
        assertTrue(result is Result.Success)
        val bpmData = (result as Result.Success).data
        assertEquals(120, bpmData.dominantBpm)
        assertEquals(BpmSource.ANALYZED, bpmData.source)
        assertEquals(0.9f, bpmData.confidence)
    }

    @Test
    fun `analyze returns error when duration cannot be determined`() = runTest {
        // No BPM and no duration in metadata
        coEvery { metadataReader.readMetadata(testUri) } returns TrackMetadata(
            title = "Test",
            artist = "Test",
            album = null,
            bpm = null,
            durationMs = 0
        )

        // When
        val result = bpmAnalyzer.analyze(testUri)

        // Then
        assertTrue(result is Result.Error)
    }

    @Test
    fun `analyze returns error when not enough beats detected`() = runTest {
        // No BPM in metadata
        coEvery { metadataReader.readMetadata(testUri) } returns TrackMetadata(
            title = "Test",
            artist = "Test",
            album = null,
            bpm = null,
            durationMs = 60_000
        )

        // Too few beats detected
        coEvery { beatDetector.detectBeats(testUri, 60_000) } returns listOf(0L, 500L)

        // When
        val result = bpmAnalyzer.analyze(testUri)

        // Then
        assertTrue(result is Result.Error)
    }

    @Test
    fun `analyze handles multiple segments for variable tempo`() = runTest {
        // No BPM in metadata
        coEvery { metadataReader.readMetadata(testUri) } returns TrackMetadata(
            title = "Variable Tempo Track",
            artist = "Test",
            album = null,
            bpm = null,
            durationMs = 120_000
        )

        // Beatdetection with variable tempo
        val beats = (0L until 120_000 step 500).toList()
        coEvery { beatDetector.detectBeats(testUri, 120_000) } returns beats
        coEvery { beatDetector.calculateSegments(beats, 120_000) } returns listOf(
            BpmSegment(0, 60_000, 100),
            BpmSegment(60_000, 120_000, 140)
        )
        coEvery { beatDetector.calculateConfidence(beats) } returns 0.85f

        // When
        val result = bpmAnalyzer.analyze(testUri)

        // Then
        assertTrue(result is Result.Success)
        val bpmData = (result as Result.Success).data
        assertEquals(2, bpmData.segments.size)
        assertTrue(bpmData.isVariable)
        assertEquals(BpmSource.ANALYZED, bpmData.source)
    }

    @Test
    fun `readBpmFromMetadata delegates to metadata reader`() = runTest {
        // Given
        coEvery { metadataReader.readBpm(testUri) } returns 145

        // When
        val result = bpmAnalyzer.readBpmFromMetadata(testUri)

        // Then
        assertEquals(145, result)
    }

    @Test
    fun `readBpmFromMetadata returns null when not in metadata`() = runTest {
        // Given
        coEvery { metadataReader.readBpm(testUri) } returns null

        // When
        val result = bpmAnalyzer.readBpmFromMetadata(testUri)

        // Then
        assertNull(result)
    }
}
