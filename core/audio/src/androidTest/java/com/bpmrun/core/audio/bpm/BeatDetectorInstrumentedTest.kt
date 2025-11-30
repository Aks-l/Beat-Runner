package com.bpmrun.core.audio.bpm

import android.content.Context
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlinx.coroutines.test.runTest
import java.io.File

/**
 * Instrumentation tests for [BeatDetector] that test actual audio file processing.
 *
 * These tests run on an Android device/emulator and bypass metadata check.
 *
 * ## How to add test audio files:
 *
 * 1. Create the assets directory if it doesn't exist:
 *    `core/audio/src/androidTest/assets/`
 *
 * 2. Add audio files with BPM in the filename:
 *    - `anything_120bpm.mp3` - Will expect ~120 BPM
 *    - `song_140bpm.wav` - Will expect ~140 BPM
 *    - `test_90bpm_variable.mp3` - Will expect ~90 BPM (variable flag optional)
 *
 * 3. The test automatically parses expected BPM from filename pattern `_XXXbpm`
 *
 * Run with: ./gradlew :core:audio:connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class BeatDetectorInstrumentedTest {

    private lateinit var context: Context
    private lateinit var beatDetector: BeatDetector

    @Before
    fun setup() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        beatDetector = BeatDetector(context)
    }

    /**
     * Tests BPM detection on all audio files in assets folder.
     * 
     * Parses expected BPM from filename (e.g., `song_120bpm.mp3` expects 120 BPM).
     * Tests audio analysis directly - does NOT use metadata.
     */
    @Test
    fun detectBeats_withAllTestFiles_detectsCorrectBpm() = runTest {
        val testFiles = getTestAudioFiles()
        
        if (testFiles.isEmpty()) {
            println("No test audio files found in assets/")
            println("Add files with BPM in filename, e.g., 'test_120bpm.mp3'")
            return@runTest
        }

        val results = mutableListOf<TestResult>()

        for ((file, expectedBpm) in testFiles) {
            val uri = Uri.fromFile(file)
            
            // Detect duration, default to 60s
            val durationMs = TEST_DURATION_MS
            
            val beats = beatDetector.detectBeats(uri, durationMs)
            
            val result = if (beats.size < MIN_BEATS_REQUIRED) {
                TestResult(
                    filename = file.name,
                    expectedBpm = expectedBpm,
                    detectedBpm = null,
                    confidence = 0f,
                    passed = false,
                    reason = "Only ${beats.size} beats detected (need $MIN_BEATS_REQUIRED+)"
                )
            } else {
                val segments = beatDetector.calculateSegments(beats, durationMs)
                val detectedBpm = segments.firstOrNull()?.bpm
                val confidence = beatDetector.calculateConfidence(beats)
                
                val passed = detectedBpm != null && 
                    detectedBpm in (expectedBpm - BPM_TOLERANCE)..(expectedBpm + BPM_TOLERANCE)
                
                TestResult(
                    filename = file.name,
                    expectedBpm = expectedBpm,
                    detectedBpm = detectedBpm,
                    confidence = confidence,
                    passed = passed,
                    reason = if (passed) "OK" else "BPM outside tolerance (±$BPM_TOLERANCE)"
                )
            }
            
            results.add(result)
        }

        // Print results
        println("\n${"=".repeat(70)}")
        println("BPM DETECTION TEST RESULTS (Audio Analysis Only)")
        println("=".repeat(70))
        println("%-30s %8s %8s %10s %s".format("File", "Expected", "Detected", "Confidence", "Status"))
        println("-".repeat(70))
        
        for (result in results) {
            val status = if (result.passed) "✓ PASS" else "✗ FAIL"
            val detected = result.detectedBpm?.toString() ?: "N/A"
            val conf = "${(result.confidence * 100).toInt()}%"
            println("%-30s %8d %8s %10s %s".format(
                result.filename.take(30),
                result.expectedBpm,
                detected,
                conf,
                status
            ))
            if (!result.passed) {
                println("   └─ ${result.reason}")
            }
        }
        
        println("=".repeat(70))
        val passCount = results.count { it.passed }
        println("Total: $passCount/${results.size} passed")
        println()

        // Assert all passed
        val failures = results.filter { !it.passed }
        assertTrue(
            "Failed files: ${failures.map { "${it.filename} (expected ${it.expectedBpm}, got ${it.detectedBpm})" }}",
            failures.isEmpty()
        )
    }

    /**
     * Tests that beat detection returns consistent results across multiple runs.
     */
    @Test
    fun detectBeats_multipleRuns_returnsConsistentResults() = runTest {
        val testFile = getTestAudioFiles().firstOrNull()?.first
        if (testFile == null) {
            println("Skipping: No test audio files available")
            return@runTest
        }

        val uri = Uri.fromFile(testFile)
        
        // Check multiple runs
        val results = (1..3).map {
            val beats = beatDetector.detectBeats(uri, TEST_DURATION_MS)
            if (beats.size >= MIN_BEATS_REQUIRED) {
                beatDetector.calculateSegments(beats, TEST_DURATION_MS).firstOrNull()?.bpm
            } else null
        }

        val validResults = results.filterNotNull()
        if (validResults.size < 2) {
            println("Skipping consistency check: Not enough valid results")
            return@runTest
        }

        // Check variance
        val minBpm = validResults.minOrNull()!!
        val maxBpm = validResults.maxOrNull()!!
        val variance = maxBpm - minBpm

        println("Consistency test: results = $validResults, variance = $variance BPM")
        assertTrue(
            "Results vary too much: $validResults (variance: $variance BPM)",
            variance <= 5
        )
    }

    /**
     * Tests confidence calculation returns reasonable values.
     */
    @Test
    fun calculateConfidence_withRealAudio_returnsValidRange() = runTest {
        val testFile = getTestAudioFiles().firstOrNull()?.first
        if (testFile == null) {
            println("Skipping: No test audio files available")
            return@runTest
        }

        val uri = Uri.fromFile(testFile)
        val beats = beatDetector.detectBeats(uri, TEST_DURATION_MS)

        if (beats.size < MIN_BEATS_REQUIRED) {
            println("Skipping: Not enough beats detected")
            return@runTest
        }

        val confidence = beatDetector.calculateConfidence(beats)
        
        println("Confidence: ${(confidence * 100).toInt()}%")
        assertTrue("Confidence should be between 0 and 1", confidence in 0f..1f)
        assertTrue("Confidence should be reasonable for music (>30%)", confidence > 0.3f)
    }

    /**
     * Gets all audio files from assets with their expected BPM parsed from filename.
     * 
     * Filename format: `anything_XXXbpm.ext` where XXX is the expected BPM.
     * Examples: `test_120bpm.mp3`, `song_140bpm.wav`, `rock_90bpm_variable.m4a`
     */
    private fun getTestAudioFiles(): List<Pair<File, Int>> {
        val testContext = InstrumentationRegistry.getInstrumentation().context
        val assets = try {
            testContext.assets.list("")?.toList() ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }

        val audioExtensions = listOf(".mp3", ".wav", ".m4a", ".ogg", ".flac", ".aac")
        val bpmPattern = Regex("""_(\d{2,3})bpm""", RegexOption.IGNORE_CASE)

        return assets
            .filter { name -> audioExtensions.any { name.lowercase().endsWith(it) } }
            .mapNotNull { assetName ->
                val expectedBpm = bpmPattern.find(assetName)?.groupValues?.get(1)?.toIntOrNull()
                if (expectedBpm == null) {
                    println("Skipping '$assetName': No BPM in filename (expected format: name_XXXbpm.ext)")
                    return@mapNotNull null
                }
                
                val file = copyAssetToCache(assetName) ?: return@mapNotNull null
                file to expectedBpm
            }
    }

    /**
     * Copies an asset file to cache directory for Uri access.
     * 
     * @param assetName Name of the asset file.
     * @return File in cache directory, or null on failure.
     */
    private fun copyAssetToCache(assetName: String): File? {
        return try {
            val testContext = InstrumentationRegistry.getInstrumentation().context
            val inputStream = testContext.assets.open(assetName)
            
            val tempFile = File(context.cacheDir, assetName)
            tempFile.outputStream().use { output ->
                inputStream.copyTo(output)
            }
            tempFile
        } catch (e: Exception) {
            println("Failed to copy asset '$assetName': ${e.message}")
            null
        }
    }

    /**  
     * Data class to hold test result information
     */
    private data class TestResult(
        val filename: String,
        val expectedBpm: Int,
        val detectedBpm: Int?,
        val confidence: Float,
        val passed: Boolean,
        val reason: String
    )

    /**  
     * Constants for the tests
     */
    companion object {
        private const val TEST_DURATION_MS = 60_000L
        private const val BPM_TOLERANCE = 10
        private const val MIN_BEATS_REQUIRED = 8
    }
}
