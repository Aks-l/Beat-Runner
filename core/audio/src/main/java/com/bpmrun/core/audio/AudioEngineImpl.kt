package com.bpmrun.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.bpmrun.core.common.result.Result
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AudioEngineImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : AudioEngine {
    
    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    
    private var player: ExoPlayer? = null
    private var currentTempo = 1.0f
    private var currentTrack: Track? = null
    
    // BPM detection
    private val bpmDetector = BpmDetector(context)
    
    // Audio focus management
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null
    private var wasPlayingBeforeFocusLoss = false
    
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
                    currentTrack?.let { track ->
                        _playbackState.value = PlaybackState.Paused(
                            track = track,
                            position = 0L
                        )
                    }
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
        
        override fun onPlayerError(error: PlaybackException) {
            _playbackState.value = PlaybackState.Error(
                error.message ?: "Unknown playback error"
            )
        }
    }
    
    // Audio focus listener
    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                // Regained audio focus - resume if was playing
                Timber.d("Audio focus gained")
                if (wasPlayingBeforeFocusLoss) {
                    player?.play()
                    player?.volume = 1.0f
                    wasPlayingBeforeFocusLoss = false
                }
            }
            AudioManager.AUDIOFOCUS_LOSS -> {
                // Permanent loss of audio focus (e.g., another app starts playing)
                Timber.d("Audio focus lost permanently")
                wasPlayingBeforeFocusLoss = player?.isPlaying == true
                pause()
                abandonAudioFocus()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                // Temporary loss (e.g., phone call)
                Timber.d("Audio focus lost temporarily")
                wasPlayingBeforeFocusLoss = player?.isPlaying == true
                pause()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                // Temporary loss but can play at lower volume (e.g., notification)
                Timber.d("Audio focus loss - ducking")
                player?.volume = 0.3f
            }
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
                // Set audio attributes but don't handle audio focus automatically
                // We handle it manually for better control
                setAudioAttributes(
                    androidx.media3.common.AudioAttributes.Builder()
                        .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MUSIC)
                        .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                        .build(),
                    false // Don't handle audio focus automatically - we do it manually
                )
            }
    }
    
    private fun requestAudioFocus(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            
            audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(audioAttributes)
                .setOnAudioFocusChangeListener(audioFocusChangeListener)
                .setAcceptsDelayedFocusGain(true)
                .build()
            
            val result = audioManager.requestAudioFocus(audioFocusRequest!!)
            result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            val result = audioManager.requestAudioFocus(
                audioFocusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
            result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }
    
    private fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { request ->
                audioManager.abandonAudioFocusRequest(request)
            }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(audioFocusChangeListener)
        }
        audioFocusRequest = null
    }
    
    override suspend fun loadTrack(uri: Uri): Result<Track> = withContext(Dispatchers.IO) {
        try {
            _playbackState.value = PlaybackState.Loading
            
            // Extract metadata
            val metadata = extractMetadata(uri)
            
            val track = Track(
                id = uri.toString(),
                uri = uri,
                title = metadata.title,
                artist = metadata.artist,
                albumArt = metadata.albumArt,
                duration = metadata.duration,
                bpm = metadata.bpm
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
    
    override fun setTempo(multiplier: Float) {
        currentTempo = multiplier.coerceIn(0.5f, 2.0f)
        // TODO: Handle pitch correction, smooth transitions and find current tempo
        player?.playbackParameters = PlaybackParameters(currentTempo)
        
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
        // Request audio focus before playing
        if (requestAudioFocus()) {
            player?.play()
            Timber.d("Playback started with audio focus")
        } else {
            Timber.w("Failed to gain audio focus")
        }
    }
    
    override fun pause() {
        player?.pause()
    }
    
    override fun stop() {
        player?.apply {
            stop()
            clearMediaItems()
        }
        abandonAudioFocus()
        currentTrack = null
        _playbackState.value = PlaybackState.Idle
    }
    
    override fun seekTo(positionMs: Long) {
        player?.seekTo(positionMs)
    }
    
    override fun getPlaybackState(): Flow<PlaybackState> = _playbackState.asStateFlow()
    
    override fun getCurrentPosition(): Long {
        return player?.currentPosition ?: 0L
    }
    
    private suspend fun extractMetadata(uri: Uri): TrackMetadata {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?: uri.lastPathSegment ?: "Unknown Track"
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?: "Unknown Artist"
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            
            Timber.i("📀 TRACK LOADED: $title by $artist")
            
            // Try to get album art URI (if available in media store)
            val albumArt: Uri? = null // TODO: Implement album art retrieval from MediaStore
            
            // Detect BPM using custom algorithm
            Timber.i("🎵 STARTING BPM DETECTION for: $title")
            val bpm = try {
                bpmDetector.detectBpm(uri)
            } catch (e: Exception) {
                Timber.e(e, "BPM detection failed")
                null
            }
            
            if (bpm != null) {
                Timber.i("BPM detected: $bpm for track: $title")
            } else {
                Timber.w("Could not detect BPM for track: $title")
            }
            
            TrackMetadata(title, artist, albumArt, duration, bpm)
        } finally {
            retriever.release()
        }
    }
    
    fun release() {
        abandonAudioFocus()
        player?.removeListener(playerListener)
        player?.release()
        player = null
    }
    
    private data class TrackMetadata(
        val title: String,
        val artist: String,
        val albumArt: Uri?,
        val duration: Long,
        val bpm: Int?
    )
}
