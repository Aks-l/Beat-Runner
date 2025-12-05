package com.bpmrun.feature.music.data.repository

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.bpmrun.core.common.result.Result
import com.bpmrun.feature.music.domain.model.MusicTrack
import com.bpmrun.feature.music.domain.repository.MusicRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of [MusicRepository] using Android MediaStore.
 *
 * Queries the device's music library via ContentResolver and MediaStore APIs.
 * Favorites and recent tracks are not yet implemented (return empty lists).
 *
 * @property context Application context for ContentResolver access.
 *
 * @see MusicRepository
 * @see MusicTrack
 */
@Singleton
class MusicRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : MusicRepository {
    
    private val contentResolver: ContentResolver = context.contentResolver
    
    override suspend fun getAllTracks(): Result<List<MusicTrack>> = withContext(Dispatchers.IO) {
        try {
            val tracks = mutableListOf<MusicTrack>()
            
            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.ALBUM_ID
            )
            
            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
            val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"
            
            contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val title = cursor.getString(titleColumn) ?: "Unknown"
                    val artist = cursor.getString(artistColumn) ?: "Unknown Artist"
                    val album = cursor.getString(albumColumn) ?: "Unknown Album"
                    val duration = cursor.getLong(durationColumn)
                    val albumId = cursor.getLong(albumIdColumn)
                    
                    val contentUri = Uri.withAppendedPath(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id.toString()
                    )
                    
                    val albumArtUri = Uri.parse("content://media/external/audio/albumart/$albumId")
                    
                    tracks.add(
                        MusicTrack(
                            id = id,
                            uri = contentUri,
                            title = title,
                            artist = artist,
                            album = album,
                            duration = duration,
                            albumArtUri = albumArtUri,
                            bpm = null // BPM detection would require audio analysis
                        )
                    )
                }
            }
            
            Result.Success(tracks)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun searchTracks(query: String): Result<List<MusicTrack>> = withContext(Dispatchers.IO) {
        try {
            val allTracksResult = getAllTracks()
            when (allTracksResult) {
                is Result.Success -> {
                    val filtered = allTracksResult.data.filter {
                        it.title.contains(query, ignoreCase = true) ||
                        it.artist.contains(query, ignoreCase = true) ||
                        it.album.contains(query, ignoreCase = true)
                    }
                    Result.Success(filtered)
                }
                is Result.Error -> allTracksResult
                else -> Result.Error(Exception("Unknown error"))
            }
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override fun getRecentTracks(): Flow<List<MusicTrack>> {
        // TODO: Implement with local database tracking
        return flowOf(emptyList())
    }
    
    override fun getFavoriteTracks(): Flow<List<MusicTrack>> {
        // TODO: Implement with local database
        return flowOf(emptyList())
    }
    
    override suspend fun addToFavorites(trackId: Long): Result<Unit> {
        // TODO: Implement with local database
        return Result.Success(Unit)
    }
    
    override suspend fun removeFromFavorites(trackId: Long): Result<Unit> {
        // TODO: Implement with local database
        return Result.Success(Unit)
    }
}
