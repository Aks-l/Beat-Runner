package com.bpmrun.core.audio

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.bpmrun.core.audio.bpm.BpmAnalyzer
import com.bpmrun.core.audio.metadata.MetadataExtractor
import com.bpmrun.core.audio.queue.QueueManager
import com.bpmrun.core.common.constants.Constants
import com.bpmrun.core.common.result.Result
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of [AudioEngine] using Media3 ExoPlayer.
 *
 * Provides music playback with real-time tempo adjustment for cadence synchronization.
 * Tempo can be adjusted from 0.5x to 2.0x without changing pitch significantly.
 *
 * Features:
 * - Media loading with metadata extraction
 * - Real-time tempo/speed adjustment
 * - Playback state observation via Flow
 * - Standard playback controls (play, pause, stop, seek)
 * - Queue management with shuffle and repeat modes
 *
 * @property context Application context for ExoPlayer initialization.
 * @property bpmAnalyzer Analyzer for detecting track BPM.
 * @property metadataExtractor Extractor for track metadata.
 * @property queueManager Manager for playlist queue operations.
 *
 * @see AudioEngine
 * @see PlaybackState
 * @see QueueManager
 */
@Singleton
class AudioEngineImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val bpmAnalyzer: BpmAnalyzer,
    private val metadataExtractor: MetadataExtractor,
    private val queueManager: QueueManager
) : AudioEngine {
    
    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    
    override val queueState: StateFlow<QueueState> = queueManager.queueState
    
    private var player: ExoPlayer? = null
    private var currentTempo = 1.0f
    private var currentTrack: Track? = null
    private var lastTempoChangeTime = 0L
    
    companion object {
        private const val TAG = "AudioEngine"
        /** Minimum time between tempo changes to avoid Sonic processor crashes */
        private const val MIN_TEMPO_CHANGE_INTERVAL_MS = 300L
        /** Minimum tempo change threshold to avoid unnecessary updates */
        private const val MIN_TEMPO_CHANGE_THRESHOLD = 0.02f
    }
    
    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_READY -> {
                    if (player?.isPlaying == true) {
                        currentTrack?.let { track ->
                            _playbackState.value = PlaybackState.Playing(
                                track = track,
                                position = player?.currentPosition ?: 0L,
                                tempo = currentTempo
                            )
                        }
                    }
                }
                Player.STATE_BUFFERING -> {
                    _playbackState.value = PlaybackState.Loading
                }
                Player.STATE_ENDED -> {
                    // Auto-advance based on repeat mode
                    handleTrackEnded()
                }
            }
        }
        
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            currentTrack?.let { track ->
                _playbackState.value = if (isPlaying) {
                    PlaybackState.Playing(
                        track = track,
                        position = player?.currentPosition ?: 0L,
                        tempo = currentTempo
                    )
                } else {
                    PlaybackState.Paused(
                        track = track,
                        position = player?.currentPosition ?: 0L
                    )
                }
            }
        }
        
        /**
         * Handles player errors, including recovery from known SonicAudioProcessor issues.
         *
         * @param error The [PlaybackException] encountered.
         */
        override fun onPlayerError(error: PlaybackException) {
            Log.e(TAG, "Player error: ${error.errorCodeName} - ${error.message}", error)
            
            // Attempt recovery for known SonicAudioProcessor bug
            val cause = error.cause
            if (cause is ArrayIndexOutOfBoundsException || 
                error.errorCode == PlaybackException.ERROR_CODE_UNSPECIFIED) {
                // Known issue with tempo changes -> try to reset playback parameters
                Log.w(TAG, "Attempting to recover from audio processor error...")
                try {
                    val position = player?.currentPosition ?: 0L
                    val wasPlaying = player?.isPlaying ?: false
                    
                    // Reset tempo to normal
                    currentTempo = 1.0f
                    player?.playbackParameters = PlaybackParameters(1.0f)
                    
                    // Seek to current position
                    player?.seekTo(position)
                    
                    // Resume playback
                    if (wasPlaying) {
                        player?.play()
                    }
                    
                    Log.d(TAG, "Recovery attempted - reset tempo to 1.0x")
                    return
                } catch (e: Exception) {
                    Log.e(TAG, "Recovery failed: ${e.message}", e)
                }
            }
            
            _playbackState.value = PlaybackState.Error(
                error.message ?: "Unknown playback error"
            )
        }
    }
    
    init {
        initializePlayer()
    }
    
    private fun initializePlayer() {
        player = ExoPlayer.Builder(context)
            .build()
            .apply {
                addListener(playerListener)
                playbackParameters = PlaybackParameters(currentTempo)
            }
    }
    
    override suspend fun loadTrack(uri: Uri): Result<Track> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "loadTrack() called for: $uri")
            _playbackState.value = PlaybackState.Loading
            
            // Extract metadata
            val metadata = metadataExtractor.extract(uri)
            Log.d(TAG, "Metadata: title='${metadata.title}', artist='${metadata.artist}', duration=${metadata.duration}ms")
            
            // Analyze BPM
            Log.d(TAG, "Starting BPM analysis...")
            val bpmResult = bpmAnalyzer.analyze(uri)
            val detectedBpm = when (bpmResult) {
                is Result.Success -> {
                    Log.d(TAG, "BPM analysis SUCCESS: ${bpmResult.data.dominantBpm} BPM (source: ${bpmResult.data.source})")
                    bpmResult.data.dominantBpm
                }
                is Result.Error -> {
                    Log.w(TAG, "BPM analysis FAILED: ${bpmResult.exception.message}")
                    null
                }
                else -> {
                    Log.w(TAG, "BPM analysis returned unexpected result")
                    null
                }
            }
            
            Log.d(TAG, "Creating Track with BPM: $detectedBpm")
            val track = Track(
                id = uri.toString(),
                uri = uri,
                title = metadata.title,
                artist = metadata.artist,
                albumArt = metadata.albumArt,
                duration = metadata.duration,
                bpm = detectedBpm
            )
            
            // Load into ExoPlayer
            withContext(Dispatchers.Main) {
                val mediaItem = MediaItem.fromUri(uri)
                player?.apply {
                    setMediaItem(mediaItem)
                    prepare()
                }
            }
            
            currentTrack = track
            _playbackState.value = PlaybackState.Paused(track, 0L)
            
            Result.Success(track)
        } catch (e: Exception) {
            _playbackState.value = PlaybackState.Error(e.message ?: "Failed to load track")
            Result.Error(e)
        }
    }
    
    /**
     * Sets the playback tempo multiplier.
     * 
     * @param multiplier Tempo multiplier (0.5x to 2.0x).
     * @see Constants.MIN_TEMPO_MULTIPLIER
     * @see Constants.MAX_TEMPO_MULTIPLIER
     */
    override fun setTempo(multiplier: Float) {
        val newTempo = multiplier.coerceIn(Constants.MIN_TEMPO_MULTIPLIER, Constants.MAX_TEMPO_MULTIPLIER)
        
        // Rate limiting: avoid changing tempo too frequently
        val now = System.currentTimeMillis()
        if (now - lastTempoChangeTime < MIN_TEMPO_CHANGE_INTERVAL_MS) {
            return // Too soon since last change
        }
        
        // Avoid small updates to prevent ExoPlayer Sonic processor issues
        val tempoDiff = kotlin.math.abs(newTempo - currentTempo)
        if (tempoDiff < MIN_TEMPO_CHANGE_THRESHOLD) {
            return // No significant change
        }
        
        Log.d(TAG, "setTempo: ${currentTempo}x -> ${newTempo}x")
        lastTempoChangeTime = now
        currentTempo = newTempo
        
        // Apply tempo change
        // ExoPlayer's SonicAudioProcessor can crash with ArrayIndexOutOfBoundsException
        // when changing tempo rapidly -> catch and log errors without crashing
        try {
            player?.playbackParameters = PlaybackParameters(currentTempo)
        } catch (e: Exception) {
            Log.e(TAG, "Error setting tempo: ${e.message}", e)
            // Continue without crashing
        }
        
        // Update state if currently playing
        if (player?.isPlaying == true) {
            currentTrack?.let { track ->
                _playbackState.value = PlaybackState.Playing(
                    track = track,
                    position = player?.currentPosition ?: 0L,
                    tempo = currentTempo
                )
            }
        }
    }
    
    override fun play() {
        player?.play()
    }
    
    override fun pause() {
        player?.pause()
    }
    
    override fun stop() {
        player?.apply {
            stop()
            clearMediaItems()
        }
        currentTrack = null
        queueManager.clear()
        _playbackState.value = PlaybackState.Idle
    }
    
    override fun seekTo(positionMs: Long) {
        player?.seekTo(positionMs)
    }
    
    override fun getPlaybackState(): Flow<PlaybackState> = _playbackState.asStateFlow()
    
    override fun getCurrentPosition(): Long {
        return player?.currentPosition ?: 0L
    }
    
    // ============================================================
    // Queue Management (delegates to QueueManager)
    // ============================================================
    
    override suspend fun loadPlaylist(trackUris: List<Uri>): Result<Unit> {
        _playbackState.value = PlaybackState.Loading
        
        val result = queueManager.loadPlaylist(trackUris)
        
        return when (result) {
            is Result.Success -> {
                val firstTrack = result.data
                
                // Load first track into player
                withContext(Dispatchers.Main) {
                    val mediaItem = MediaItem.fromUri(firstTrack.uri)
                    player?.apply {
                        setMediaItem(mediaItem)
                        prepare()
                    }
                }
                
                currentTrack = firstTrack
                _playbackState.value = PlaybackState.Paused(firstTrack, 0L)
                
                Log.d(TAG, "Playlist loaded successfully")
                Result.Success(Unit)
            }
            is Result.Error -> {
                _playbackState.value = PlaybackState.Error(result.exception.message ?: "Failed to load playlist")
                Result.Error(result.exception)
            }
            else -> {
                _playbackState.value = PlaybackState.Idle
                Result.Error(Exception("Unexpected result"))
            }
        }
    }
    
    override fun skipToNext() {
        val nextIndex = queueManager.getNextIndex()
        if (nextIndex != null) {
            playTrackAtIndex(nextIndex)
        } else {
            // At end of queue without repeat -> pause at end
            seekTo(0)
        }
    }
    
    override fun skipToPrevious() {
        // If more than 3 seconds into current track, restart it
        if ((player?.currentPosition ?: 0L) > 3000L) {
            seekTo(0)
            return
        }
        
        val prevIndex = queueManager.getPreviousIndex()
        if (prevIndex != null) {
            playTrackAtIndex(prevIndex)
        } else {
            // Only one track or start -> restart track
            seekTo(0)
        }
    }
    
    override fun skipToQueuePosition(index: Int) {
        val state = queueManager.queueState.value
        if (index < 0 || index >= state.tracks.size) {
            Log.w(TAG, "Invalid queue position: $index")
            return
        }
        playTrackAtIndex(index)
    }
    
    override fun setShuffleEnabled(enabled: Boolean) {
        queueManager.setShuffleEnabled(enabled)
    }
    
    override fun setRepeatMode(mode: RepeatMode) {
        queueManager.setRepeatMode(mode)
    }
    
    // ============================================================
    // Private Helpers
    // ============================================================
    
    /**
     * Handles track end - auto-advance based on repeat mode.
     */
    private fun handleTrackEnded() {
        val state = queueManager.queueState.value
        
        when (state.repeatMode) {
            RepeatMode.ONE -> {
                seekTo(0)
                play()
            }
            RepeatMode.ALL -> {
                val nextIndex = (state.currentIndex + 1) % state.tracks.size
                playTrackAtIndex(nextIndex)
            }
            RepeatMode.NONE -> {
                if (state.currentIndex < state.tracks.lastIndex) {
                    playTrackAtIndex(state.currentIndex + 1)
                } else {
                    currentTrack?.let { track ->
                        _playbackState.value = PlaybackState.Paused(track, 0L)
                    }
                }
            }
        }
    }
    
    /**
     * Plays the track at the given queue index.
     */
    private fun playTrackAtIndex(index: Int) {
        val track = queueManager.getTrackAt(index) ?: return
        
        Log.d(TAG, "Playing track at index $index: ${track.title} (BPM: ${track.bpm ?: "unknown"})")
        
        val mediaItem = MediaItem.fromUri(track.uri)
        player?.apply {
            setMediaItem(mediaItem)
            prepare()
            play()
        }
        
        currentTrack = track
        queueManager.setCurrentIndex(index)
        
        // Update playback state
        _playbackState.value = PlaybackState.Paused(track, 0L)
    }
    
    /**
     * Releases ExoPlayer resources.
     *
     * Should be called when the audio engine is no longer needed to free system resources.
     * After calling this method, the engine cannot be used without re-initialization.
     */
    fun release() {
        player?.removeListener(playerListener)
        player?.release()
        player = null
    }
    
    /**
     * Internal data class holding extracted track metadata.
     *
     * @property title Track title or filename if unavailable.
     * @property artist Artist name or "Unknown Artist".
     * @property albumArt URI to album artwork, if available.
     * @property duration Track duration in milliseconds.
     */
    private data class TrackMetadata(
        val title: String,
        val artist: String,
        val albumArt: Uri?,
        val duration: Long
    )
}
