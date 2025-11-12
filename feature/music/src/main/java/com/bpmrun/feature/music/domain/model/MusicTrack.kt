package com.bpmrun.feature.music.domain.model

import android.net.Uri

/**
 * Domain model for a music track
 */
data class MusicTrack(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,          // milliseconds
    val albumArtUri: Uri? = null,
    val bpm: Int? = null
)
