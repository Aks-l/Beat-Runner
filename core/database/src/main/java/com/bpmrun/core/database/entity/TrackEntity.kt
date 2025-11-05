package com.bpmrun.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val uri: String,
    val title: String,
    val artist: String,
    val albumArt: String? = null,
    val durationMillis: Long,
    val bpm: Int? = null
)
