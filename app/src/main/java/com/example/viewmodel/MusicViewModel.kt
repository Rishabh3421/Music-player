package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.NetworkManager
import com.example.model.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MusicViewModel : ViewModel() {
    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks: StateFlow<List<Track>> = _tracks.asStateFlow()

    private val _likedTracks = MutableStateFlow<List<Track>>(emptyList())
    val likedTracks: StateFlow<List<Track>> = _likedTracks.asStateFlow()

    private val _recentlyPlayed = MutableStateFlow<List<Track>>(emptyList())
    val recentlyPlayed: StateFlow<List<Track>> = _recentlyPlayed.asStateFlow()

    private val _popular = MutableStateFlow<List<Track>>(emptyList())
    val popular: StateFlow<List<Track>> = _popular.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    init {
        loadTrending()
    }

    fun toggleLike(track: Track) {
        _likedTracks.update { currentList ->
            if (currentList.any { it.trackId == track.trackId }) {
                currentList.filter { it.trackId != track.trackId }
            } else {
                currentList + track
            }
        }
    }

    fun loadTrending() {
        _searchQuery.value = ""
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val response = NetworkManager.musicApi.getTrendingTracks()
                val mapped = response.data.map { audius ->
                    Track(
                        trackId = audius.id,
                        artistName = audius.user.name,
                        trackName = audius.title,
                        streamUrl = NetworkManager.getStreamUrl(audius.id),
                        artworkUrlSmall = audius.artwork?.medium ?: audius.artwork?.small,
                        artworkUrlLarge = audius.artwork?.large ?: audius.artwork?.medium
                    )
                }
                _tracks.value = mapped
                _recentlyPlayed.value = mapped.shuffled().take(6)
                _popular.value = mapped.shuffled().take(15)
            } catch (e: Exception) {
                _error.value = "Failed to load music: ${e.message}"
                _tracks.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun search(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            loadTrending()
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val response = NetworkManager.musicApi.searchTracks(query = query)
                val mapped = response.data.map { audius ->
                    Track(
                        trackId = audius.id,
                        artistName = audius.user.name,
                        trackName = audius.title,
                        streamUrl = NetworkManager.getStreamUrl(audius.id),
                        artworkUrlSmall = audius.artwork?.medium ?: audius.artwork?.small,
                        artworkUrlLarge = audius.artwork?.large ?: audius.artwork?.medium
                    )
                }
                _tracks.value = mapped
            } catch (e: Exception) {
                _error.value = "Failed to load music: ${e.message}"
                _tracks.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }
}
