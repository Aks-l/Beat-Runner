package com.bpmrun.core.audio.queue

import android.net.Uri
import android.util.Log
import com.bpmrun.core.audio.QueueState
import com.bpmrun.core.audio.RepeatMode
import com.bpmrun.core.audio.Track
import com.bpmrun.core.audio.bpm.BpmAnalyzer
import com.bpmrun.core.audio.metadata.MetadataExtractor
import com.bpmrun.core.common.result.Result
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages the playback queue for playlists.
 *
 * Handles queue operations including:
 * - Loading playlists and converting URIs to tracks
 * - Shuffle mode (randomizes track order)
 * - Repeat modes (none, one, all)
 * - Track navigation (next, previous, skip to position)
 * - Background BPM prefetching for upcoming tracks
 *
 * @property metadataExtractor Extracts metadata from audio files.
 * @property bpmAnalyzer Analyzes BPM for tracks.
 */
@Singleton
class QueueManager @Inject constructor(
    private val metadataExtractor: MetadataExtractor,
    private val bpmAnalyzer: BpmAnalyzer
) {
    private val _queueState = MutableStateFlow(QueueState())
    
    /** Current queue state including tracks, position, shuffle, and repeat mode. */
    val queueState: StateFlow<QueueState> = _queueState.asStateFlow()
    
    // Internal queue state
    private var queueTracks: MutableList<Track> = mutableListOf()
    private var originalOrder: List<Track> = emptyList()
    private var shuffledIndices: List<Int> = emptyList()
    
    // Coroutine scope for background BPM prefetching
    private val prefetchScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    // Cache of URIs that have been analyzed or are being analyzed
    private val analyzedUris = mutableSetOf<String>()
    
    /**
     * Loads a list of track URIs into the queue.
     *
     * Extracts metadata for all tracks and analyzes BPM for the first track.
     * Subsequent tracks have their BPM prefetched in the background.
     *
     * @param trackUris List of URIs to load.
     * @return Result containing the first track on success.
     */
    suspend fun loadPlaylist(trackUris: List<Uri>): Result<Track> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "loadPlaylist() called with ${trackUris.size} tracks")
            
            // Clear existing queue
            queueTracks.clear()
            originalOrder = emptyList()
            analyzedUris.clear()
            
            if (trackUris.isEmpty()) {
                return@withContext Result.Error(Exception("No tracks provided"))
            }
            
            // Load tracks with metadata and initial BPM analysis
            val loadedTracks = trackUris.mapIndexedNotNull { index, uri ->
                try {
                    val metadata = metadataExtractor.extract(uri)
                    
                    // Only analyze BPM for the first track now
                    val bpm = if (index == 0) {
                        analyzedUris.add(uri.toString())
                        val bpmResult = bpmAnalyzer.analyze(uri)
                        (bpmResult as? Result.Success)?.data?.dominantBpm
                    } else {
                        null // BPM will be prefetched later
                    }
                    
                    Track(
                        id = uri.toString(),
                        uri = uri,
                        title = metadata.title,
                        artist = metadata.artist,
                        albumArt = metadata.albumArt,
                        duration = metadata.duration,
                        bpm = bpm
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to load track: $uri - ${e.message}")
                    null
                }
            }
            
            if (loadedTracks.isEmpty()) {
                return@withContext Result.Error(Exception("No tracks could be loaded"))
            }
            
            queueTracks.addAll(loadedTracks)
            originalOrder = loadedTracks.toList()
            shuffledIndices = loadedTracks.indices.toList()
            
            // Update queue state
            updateQueueState(currentIndex = 0)
            
            // Prefetch BPM for the next track in the background
            prefetchNextTrackBpm()
            
            Log.d(TAG, "Playlist loaded successfully with ${loadedTracks.size} tracks")
            Result.Success(loadedTracks.first())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load playlist: ${e.message}", e)
            Result.Error(e)
        }
    }
    
    /**
     * Gets the track at the specified queue index.
     *
     * @param index Queue index.
     * @return Track at the index, or null if invalid.
     */
    fun getTrackAt(index: Int): Track? = queueTracks.getOrNull(index)
    
    /**
     * Gets the current track in the queue.
     *
     * @return Current track, or null if queue is empty.
     */
    fun getCurrentTrack(): Track? = queueTracks.getOrNull(_queueState.value.currentIndex)
    
    /**
     * Calculates the next track index based on repeat mode.
     *
     * @return Next index, or null if at end with no repeat.
     */
    fun getNextIndex(): Int? {
        val state = _queueState.value
        if (state.tracks.isEmpty()) return null
        
        return when (state.repeatMode) {
            RepeatMode.ONE -> state.currentIndex
            RepeatMode.ALL -> (state.currentIndex + 1) % state.tracks.size
            RepeatMode.NONE -> {
                if (state.currentIndex < state.tracks.lastIndex) {
                    state.currentIndex + 1
                } else {
                    null
                }
            }
        }
    }
    
    /**
     * Calculates the previous track index based on repeat mode.
     *
     * @return Previous index, or null if at start with no repeat.
     */
    fun getPreviousIndex(): Int? {
        val state = _queueState.value
        if (state.tracks.isEmpty()) return null
        
        return when (state.repeatMode) {
            RepeatMode.ONE -> state.currentIndex
            RepeatMode.ALL -> {
                if (state.currentIndex > 0) state.currentIndex - 1
                else state.tracks.lastIndex
            }
            RepeatMode.NONE -> {
                if (state.currentIndex > 0) state.currentIndex - 1
                else null
            }
        }
    }
    
    /**
     * Sets the current queue position.
     *
     * @param index New current index.
     */
    fun setCurrentIndex(index: Int) {
        if (index < 0 || index >= queueTracks.size) {
            Log.w(TAG, "Invalid queue position: $index (queue size: ${queueTracks.size})")
            return
        }
        
        updateQueueState(currentIndex = index)
        
        // Prefetch BPM for the next track
        prefetchNextTrackBpm()
    }
    
    /**
     * Enables or disables shuffle mode.
     *
     * When enabled, randomizes the remaining tracks while keeping the current
     * track in position. When disabled, restores original order.
     *
     * @param enabled Whether shuffle should be enabled.
     */
    fun setShuffleEnabled(enabled: Boolean) {
        val state = _queueState.value
        
        if (enabled && !state.shuffleEnabled) {
            // Enable shuffle - randomize remaining tracks
            val currentTrackIndex = state.currentIndex
            val remainingIndices = (0 until state.tracks.size)
                .filter { it != currentTrackIndex }
                .shuffled()
            
            // Create new shuffled indices list
            shuffledIndices = listOf(currentTrackIndex) + remainingIndices
            
            // Reorder
            val newQueue = shuffledIndices.map { originalOrder[it] }
            queueTracks.clear()
            queueTracks.addAll(newQueue)
            
            updateQueueState(currentIndex = 0, shuffleEnabled = true)
        } else if (!enabled && state.shuffleEnabled) {
            // Restore original order
            val currentTrack = queueTracks.getOrNull(state.currentIndex)
            val newIndex = originalOrder.indexOfFirst { it.id == currentTrack?.id }.takeIf { it >= 0 } ?: 0
            
            queueTracks.clear()
            queueTracks.addAll(originalOrder)
            shuffledIndices = originalOrder.indices.toList()
            
            updateQueueState(currentIndex = newIndex, shuffleEnabled = false)
        }
    }
    
    /**
     * Sets the repeat mode.
     *
     * @param mode New repeat mode.
     */
    fun setRepeatMode(mode: RepeatMode) {
        _queueState.value = _queueState.value.copy(repeatMode = mode)
        Log.d(TAG, "Repeat mode set to: $mode")
    }
    
    /**
     * Clears the queue.
     */
    fun clear() {
        queueTracks.clear()
        originalOrder = emptyList()
        shuffledIndices = emptyList()
        analyzedUris.clear()
        _queueState.value = QueueState()
    }
    
    /**
     * Checks if the queue is empty.
     */
    fun isEmpty(): Boolean = queueTracks.isEmpty()
    
    /**
     * Updates a track in the queue with new data (e.g., detected BPM).
     *
     * @param trackId ID of the track to update.
     * @param updater Function to create updated track.
     */
    fun updateTrack(trackId: String, updater: (Track) -> Track) {
        val queueIndex = queueTracks.indexOfFirst { it.id == trackId }
        if (queueIndex >= 0) {
            val updatedTrack = updater(queueTracks[queueIndex])
            queueTracks[queueIndex] = updatedTrack
            
            // Update in original order
            val originalIndex = originalOrder.indexOfFirst { it.id == trackId }
            if (originalIndex >= 0) {
                val mutableOriginal = originalOrder.toMutableList()
                mutableOriginal[originalIndex] = updatedTrack
                originalOrder = mutableOriginal.toList()
            }
            
            // Update queue state
            updateQueueState()
        }
    }
    
    /**
     * Prefetches BPM for the next track(s) in the queue.
     *
     * Runs in the background with a delay to avoid MediaCodec resource conflicts
     * with the active ExoPlayer playback. Updates the track's BPM in the queue
     * so it's ready when the track starts playing.
     */
    fun prefetchNextTrackBpm() {
        val state = _queueState.value
        if (state.tracks.isEmpty()) return
        
        // Determine next track
        val nextIndex = when (state.repeatMode) {
            RepeatMode.ONE -> return // If same, no prefetch
            RepeatMode.ALL -> (state.currentIndex + 1) % state.tracks.size
            RepeatMode.NONE -> {
                if (state.currentIndex < state.tracks.lastIndex) {
                    state.currentIndex + 1
                } else {
                    return // Last track
                }
            }
        }
        
        val nextTrack = queueTracks.getOrNull(nextIndex) ?: return
        val trackUri = nextTrack.uri.toString()
        
        // Skip if already analyzed or in progress
        if (trackUri in analyzedUris) {
            Log.d(TAG, "BPM already analyzed for next track: ${nextTrack.title}")
            return
        }
        
        // Mark as being analyzed
        analyzedUris.add(trackUri)
        
        prefetchScope.launch {
            try {
                // Delay to let playback stabilize and avoid MediaCodec resource conflicts
                // ExoPlayer needs time to acquire and configure its decoder
                delay(BPM_PREFETCH_DELAY_MS)
                
                // Verify the track is still relevant (user might have skipped)
                val currentState = _queueState.value
                val stillRelevant = when (currentState.repeatMode) {
                    RepeatMode.ONE -> false
                    RepeatMode.ALL -> true
                    RepeatMode.NONE -> nextIndex > currentState.currentIndex
                }
                
                if (!stillRelevant) {
                    Log.d(TAG, "Skipping BPM prefetch - track no longer next: ${nextTrack.title}")
                    return@launch
                }
                
                Log.d(TAG, "Prefetching BPM for next track: ${nextTrack.title}")
                val bpmResult = bpmAnalyzer.analyze(nextTrack.uri)
                
                if (bpmResult is Result.Success) {
                    val detectedBpm = bpmResult.data.dominantBpm
                    Log.d(TAG, "Prefetch complete for ${nextTrack.title}: $detectedBpm BPM")
                    
                    // Update the track in the queue with detected BPM
                    updateTrack(nextTrack.id) { it.copy(bpm = detectedBpm) }
                } else {
                    Log.w(TAG, "BPM prefetch failed for ${nextTrack.title}")
                    // Remove from analyzed set so it can be retried
                    analyzedUris.remove(trackUri)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error prefetching BPM for ${nextTrack.title}: ${e.message}")
                // Remove from analyzed set so it can be retried
                analyzedUris.remove(trackUri)
            }
        }
    }
    
    /**
     * Updates the queue state with current values.
     */
    private fun updateQueueState(
        currentIndex: Int = _queueState.value.currentIndex,
        shuffleEnabled: Boolean = _queueState.value.shuffleEnabled,
        repeatMode: RepeatMode = _queueState.value.repeatMode
    ) {
        _queueState.value = QueueState(
            tracks = queueTracks.toList(),
            currentIndex = currentIndex,
            shuffleEnabled = shuffleEnabled,
            repeatMode = repeatMode
        )
    }
    
    companion object {
        private const val TAG = "QueueManager"
        
        /** Delay before starting BPM prefetch to avoid MediaCodec resource conflicts. */
        private const val BPM_PREFETCH_DELAY_MS = 3000L
    }
}
