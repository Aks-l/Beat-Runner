package com.bpmrun.core.audio.bpm

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

/**
 * Reads BPM metadata from audio file tags.
 *
 * @see org.jaudiotagger for supported formats.
 *
 * @property context Application context for content resolver access.
 */
class MetadataReader @Inject constructor(
    @ApplicationContext private val context: Context
) {

    /**
     * Reads BPM value from audio file metadata.
     *
     * @param uri URI of the audio file.
     * @return BPM value if present in metadata, null otherwise.
     */
    suspend fun readBpm(uri: Uri): Int? = withContext(Dispatchers.IO) {
        try {
            val tempFile = copyToTempFile(uri) ?: return@withContext null
            try {
                val audioFile = AudioFileIO.read(tempFile)
                val tag = audioFile.tag ?: return@withContext null
                
                val bpmString = tag.getFirst(FieldKey.BPM)
                if (bpmString.isNullOrBlank()) return@withContext null
                
                // Convert to Int and validate
                bpmString.toDoubleOrNull()?.toInt()?.takeIf { it in VALID_BPM_RANGE }
            } finally {
                tempFile.delete()
            }
        } catch (e: Exception) {
            // Failed to read metadata
            Log.e("MetadataReader", "Error reading BPM from metadata", e)
            null
        }
    }

    /**
     * Reads all relevant metadata from an audio file.
     *
     * @param uri Content URI of the audio file.
     * @return [TrackMetadata] with all available fields, or null if reading fails.
     */
    suspend fun readMetadata(uri: Uri): TrackMetadata? = withContext(Dispatchers.IO) {
        try {
            val tempFile = copyToTempFile(uri) ?: return@withContext null
            try {
                val audioFile = AudioFileIO.read(tempFile)
                val tag = audioFile.tag
                val header = audioFile.audioHeader
                
                TrackMetadata(
                    title = tag?.getFirst(FieldKey.TITLE)?.takeIf { it.isNotBlank() },
                    artist = tag?.getFirst(FieldKey.ARTIST)?.takeIf { it.isNotBlank() },
                    album = tag?.getFirst(FieldKey.ALBUM)?.takeIf { it.isNotBlank() },
                    bpm = tag?.getFirst(FieldKey.BPM)?.toDoubleOrNull()?.toInt()?.takeIf { it in VALID_BPM_RANGE },
                    durationMs = (header.trackLength * 1000).toLong()
                )
            } finally {
                tempFile.delete()
            }
        } catch (e: Exception) {
            // Failed to read metadata
            Log.e("MetadataReader", "Error reading metadata", e)
            null
        }
    }

    /**
     * Copies content URI to a temporary file for JAudioTagger processing.
     *
     * Converts to temporary file because JAudioTagger requires a File input.
     * 
     * @param uri Content URI of the audio file.
     * @return Temporary [File] object, or null if copy fails.
     */
    private fun copyToTempFile(uri: Uri): File? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val extension = getFileExtension(uri)
            val tempFile = File.createTempFile("bpm_analysis_", ".$extension", context.cacheDir)
            
            FileOutputStream(tempFile).use { output ->
                inputStream.use { input ->
                    input.copyTo(output)
                }
            }
            tempFile
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Extracts file extension from content URI.
     * 
     * @param uri Content URI of the audio file.
     * @return File extension string (e.g. "mp3", "m4a").
     */
    private fun getFileExtension(uri: Uri): String {
        val mimeType = context.contentResolver.getType(uri)
        return when (mimeType) {
            "audio/mpeg", "audio/mp3" -> "mp3"
            "audio/mp4", "audio/m4a", "audio/x-m4a" -> "m4a"
            "audio/flac" -> "flac"
            "audio/ogg" -> "ogg"
            "audio/wav", "audio/x-wav" -> "wav"
            else -> "mp3"
        }
    }

    companion object {
        /** Valid BPM range - values outside this are likely errors */
        private val VALID_BPM_RANGE = 30..300
    }
}

/**
 * Metadata read from an audio file.
 *
 * All fields are nullable as any metadata field may be missing.
 */
data class TrackMetadata(
    val title: String?,
    val artist: String?,
    val album: String?,
    val bpm: Int?,
    val durationMs: Long
)
