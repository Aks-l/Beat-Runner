package com.bpmrun.core.audio.metadata

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Extracts audio metadata from media files.
 *
 * Uses [MediaMetadataRetriever] to read track information such as
 * title, artist, and duration from audio files.
 *
 * @property context Application context for accessing media files.
 */
@Singleton
class MetadataExtractor @Inject constructor(
    @ApplicationContext private val context: Context
) {
    /**
     * Extracts metadata from an audio file.
     *
     * @param uri The URI of the audio file to analyze.
     * @return [TrackMetadata] containing extracted information.
     */
    fun extract(uri: Uri): TrackMetadata {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?: uri.lastPathSegment ?: "Unknown Track"
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?: "Unknown Artist"
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            
            // Album art would require MediaStore queries for local files
            val albumArt: Uri? = null
            
            TrackMetadata(
                title = title,
                artist = artist,
                albumArt = albumArt,
                duration = duration
            )
        } finally {
            retriever.release()
        }
    }
}

/**
 * Data class holding extracted track metadata.
 *
 * @property title Track title or filename if unavailable.
 * @property artist Artist name or "Unknown Artist".
 * @property albumArt URI to album artwork, if available.
 * @property duration Track duration in milliseconds.
 */
data class TrackMetadata(
    val title: String,
    val artist: String,
    val albumArt: Uri?,
    val duration: Long
)
