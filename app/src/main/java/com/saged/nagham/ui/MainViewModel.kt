package com.saged.nagham.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.saged.nagham.NaghamApplication
import com.saged.nagham.data.LibraryStore
import com.saged.nagham.data.MusicRepository
import com.saged.nagham.data.Song
import com.saged.nagham.playback.PlayerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Holds the library and the saved lists for the screens, and forwards player
 * commands to the PlayerManager.
 *
 * A ViewModel survives screen rotation, so scanning the library does not restart
 * every time the phone turns.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MusicRepository(application)
    private val store = LibraryStore(application)
    private val playerManager = (application as NaghamApplication).playerManager

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    val favourites: StateFlow<Set<Long>> =
        store.favourites.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val playlistIds: StateFlow<List<Long>> =
        store.playlist.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val playlist: StateFlow<List<Song>> = combine(playlistIds, _songs) { ids, all ->
        ids.mapNotNull { id -> all.firstOrNull { it.id == id } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val playerState: StateFlow<PlayerState> = playerManager.state

    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            _songs.value = repository.loadSongs()
            _isLoading.value = false
        }
    }

    fun toggleFavourite(songId: Long) {
        viewModelScope.launch { store.toggleFavourite(songId) }
    }

    fun addToPlaylist(songId: Long) {
        viewModelScope.launch { store.addToPlaylist(songId) }
    }

    fun removeFromPlaylist(songId: Long) {
        viewModelScope.launch { store.removeFromPlaylist(songId) }
    }

    fun play(song: Song, from: List<Song>) = playerManager.playSong(song, from)

    fun playAll(from: List<Song>) {
        from.firstOrNull()?.let { playerManager.playSong(it, from) }
    }

    fun togglePlayPause() = playerManager.togglePlayPause()

    fun next() = playerManager.next()

    fun previous() = playerManager.previous()

    fun seekTo(positionMs: Long) = playerManager.seekTo(positionMs)

    fun toggleShuffle() = playerManager.toggleShuffle()

    fun cycleRepeat() = playerManager.cycleRepeat()
}
