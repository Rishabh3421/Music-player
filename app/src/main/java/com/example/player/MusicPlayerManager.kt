package com.example.player

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

object MusicPlayerManager {
    private var exoPlayer: ExoPlayer? = null
    
    private val _currentTrack = MutableStateFlow<Track?>(null)
    val currentTrack: StateFlow<Track?> = _currentTrack.asStateFlow()
    
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    val isLooping = MutableStateFlow(false)
    val isShuffle = MutableStateFlow(false)

    private val _currentPlaylist = MutableStateFlow<List<Track>>(emptyList())
    val currentPlaylist: StateFlow<List<Track>> = _currentPlaylist.asStateFlow()
    
    private var progressJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main)

    fun initialize(context: Context) {
        if (exoPlayer == null) {
            val audioAttributes = androidx.media3.common.AudioAttributes.Builder()
                .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()

            exoPlayer = ExoPlayer.Builder(context)
                .setAudioAttributes(audioAttributes, true)
                .build().apply {
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        _isLoading.value = playbackState == Player.STATE_BUFFERING
                        if (playbackState == Player.STATE_ENDED) {
                            _isPlaying.value = false
                            _progress.value = 1f
                            stopProgressUpdate()
                        }
                    }

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        super.onMediaItemTransition(mediaItem, reason)
                        val trackId = mediaItem?.mediaId
                        val track = _currentPlaylist.value.find { it.trackId == trackId }
                        if (track != null) {
                            _currentTrack.value = track
                        }
                    }

                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        super.onPlayerError(error)
                        _isLoading.value = false
                        _isPlaying.value = false
                        android.util.Log.e("MusicPlayerManager", "ExoPlayer error: ${error.message}", error)
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _isPlaying.value = isPlaying
                        if (isPlaying) {
                            startProgressUpdate()
                        } else {
                            stopProgressUpdate()
                        }
                    }
                })
            }
        }
    }

    fun playTrack(track: Track, playlist: List<Track> = emptyList()) {
        if (playlist.isNotEmpty()) {
            _currentPlaylist.value = playlist
        } else if (_currentPlaylist.value.isEmpty()) {
            _currentPlaylist.value = listOf(track)
        }

        val index = _currentPlaylist.value.indexOfFirst { it.trackId == track.trackId }.takeIf { it >= 0 } ?: 0

        exoPlayer?.let { player ->
            if (_currentTrack.value?.trackId == track.trackId && player.playbackState != Player.STATE_IDLE) {
                togglePlayPause()
                return
            }

            _currentTrack.value = _currentPlaylist.value[index]
            _isLoading.value = true
            _isPlaying.value = false
            _progress.value = 0f

            val mediaItems = _currentPlaylist.value.map { 
                MediaItem.Builder().setMediaId(it.trackId).setUri(it.streamUrl).build() 
            }
            player.setMediaItems(mediaItems)
            player.seekTo(index, 0L)
            player.prepare()
            player.play()
        }
    }

    fun togglePlayPause() {
        exoPlayer?.let { player ->
            if (player.isPlaying) {
                player.pause()
            } else {
                player.play()
            }
        }
    }

    fun nextTrack() {
        exoPlayer?.seekToNextMediaItem()
    }

    fun previousTrack() {
        exoPlayer?.seekToPreviousMediaItem()
    }

    fun toggleLoop() {
        isLooping.value = !isLooping.value
        exoPlayer?.repeatMode = if (isLooping.value) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
    }

    fun toggleShuffle() {
        isShuffle.value = !isShuffle.value
        exoPlayer?.shuffleModeEnabled = isShuffle.value
    }

    fun seekTo(fraction: Float) {
        exoPlayer?.let { player ->
            val duration = player.duration
            if (duration > 0) {
                player.seekTo((duration * fraction).toLong())
                _progress.value = fraction
            }
        }
    }

    private fun startProgressUpdate() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                exoPlayer?.let { player ->
                    if (player.isPlaying) {
                        val duration = player.duration
                        val currentPosition = player.currentPosition
                        if (duration > 0) {
                            _progress.value = currentPosition.toFloat() / duration.toFloat()
                        }
                    }
                }
                kotlinx.coroutines.delay(1000)
            }
        }
    }

    private fun stopProgressUpdate() {
        progressJob?.cancel()
    }

    fun release() {
        stopProgressUpdate()
        exoPlayer?.release()
        exoPlayer = null
        _isPlaying.value = false
        _isLoading.value = false
        _progress.value = 0f
        _currentTrack.value = null
    }
}
