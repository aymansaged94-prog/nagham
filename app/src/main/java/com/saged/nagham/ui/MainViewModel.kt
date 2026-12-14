package com.saged.nagham.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.saged.nagham.NaghamApplication
import com.saged.nagham.data.DedupeResult
import com.saged.nagham.data.Duplicates
import com.saged.nagham.data.FolderNode
import com.saged.nagham.data.FolderTree
import com.saged.nagham.data.LibraryStore
import com.saged.nagham.data.MusicRepository
import com.saged.nagham.data.RecentPlay
import com.saged.nagham.data.Song
import com.saged.nagham.data.SortOrder
import com.saged.nagham.playback.PlayerState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A song that was played, with when it happened, resolved against the library. */
data class PlayedSong(
    val song: Song,
    val playedAtMs: Long,
)

/**
 * Holds the library and the saved lists for the screens, and forwards player
 * commands to the PlayerManager.
 *
 * Anything that walks the whole library (sorting, grouping into albums, artists and
 * folders, filtering a search) runs off the main thread, because a phone with a few
 * thousand songs should not stutter while it is being browsed.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MusicRepository(application)
    private val store = LibraryStore(application)
    private val playerManager = (application as NaghamApplication).playerManager

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    val sortOrder: StateFlow<SortOrder> =
        store.sortOrder.stateIn(viewModelScope, SharingStarted.Eagerly, SortOrder.NAME)

    val hideDuplicates: StateFlow<Boolean> =
        store.hideDuplicates.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /** The library with duplicate copies merged, computed off the main thread. */
    private val deduped: Flow<DedupeResult> = combine(_songs, hideDuplicates) { songs, hide ->
        withContext(Dispatchers.Default) {
            Duplicates.resolve(songs, hide).also { result ->
                Log.d(TAG, "Duplicates: ${result.visible.size} visible, ${result.hiddenCount} hidden (hide=$hide)")
            }
        }
    }

    val visibleSongs: StateFlow<List<Song>> = deduped
        .map { it.visible }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val hiddenDuplicateCount: StateFlow<Int> = deduped
        .map { it.hiddenCount }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val hiddenPerFolder: StateFlow<Map<String, Int>> = deduped
        .map { result -> withContext(Dispatchers.Default) { Duplicates.hiddenPerFolder(result.hidden) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val sortedSongs: StateFlow<List<Song>> = combine(visibleSongs, sortOrder) { songs, order ->
        songs to order
    }.map { (songs, order) ->
        withContext(Dispatchers.Default) { sortSongs(songs, order) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val albums: StateFlow<List<AlbumGroup>> = visibleSongs.map { songs ->
        withContext(Dispatchers.Default) {
            songs.groupBy { it.albumId }
                .map { (albumId, list) ->
                    AlbumGroup(
                        id = albumId,
                        title = list.first().albumOrUnknown,
                        artist = list.first().artistOrUnknown,
                        songs = list.sortedBy { it.title.lowercase() },
                    )
                }
                .sortedBy { it.title.lowercase() }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val artists: StateFlow<List<ArtistGroup>> = visibleSongs.map { songs ->
        withContext(Dispatchers.Default) {
            songs.groupBy { it.artistOrUnknown }
                .map { (name, list) -> ArtistGroup(name, list.sortedBy { it.title.lowercase() }) }
                .sortedBy { it.name.lowercase() }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val folderTree: StateFlow<FolderNode> = visibleSongs.map { songs ->
        withContext(Dispatchers.Default) { FolderTree.build(songs) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, EMPTY_FOLDER)

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    @OptIn(FlowPreview::class)
    val searchResults: StateFlow<List<Song>> = combine(
        _query.debounce(200),
        sortedSongs,
    ) { text, songs -> text to songs }
        .map { (text, songs) -> withContext(Dispatchers.Default) { filterSongs(songs, text) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favourites: StateFlow<Set<Long>> =
        store.favourites.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val playlistIds: StateFlow<List<Long>> =
        store.playlist.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val playlist: StateFlow<List<Song>> = combine(playlistIds, _songs) { ids, all ->
        val byId = all.associateBy { it.id }
        ids.mapNotNull { byId[it] }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * Recently played, stamped and resolved against the current library: a song
     * that has since been deleted simply drops out of the list.
     */
    val recentPlays: StateFlow<List<PlayedSong>> =
        combine(store.recentlyPlayed, visibleSongs) { plays, library ->
            if (plays.isEmpty() || library.isEmpty()) {
                emptyList()
            } else {
                val byId = library.associateBy { it.id }
                plays.mapNotNull { play: RecentPlay ->
                    byId[play.songId]?.let { song -> PlayedSong(song, play.playedAtMs) }
                }
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val playerState: StateFlow<PlayerState> = playerManager.state
    val sleepRemainingMs: StateFlow<Long?> = playerManager.sleepRemainingMs
    val queue: StateFlow<List<Song>> = playerManager.queue
    val queueIndex: StateFlow<Int> = playerManager.queueIndex

    /** Short confirmations for actions that would otherwise change nothing visible. */
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var lastRefreshAt = 0L

    init {
        // Any track that starts playing, whether it was picked here or advanced
        // by the player in the background, is written into the recent list.
        viewModelScope.launch {
            playerManager.state
                .map { it.song?.id }
                .distinctUntilChanged()
                .collect { songId ->
                    if (songId != null) store.recordPlay(songId)
                }
        }
    }

    fun refresh(force: Boolean = false) {
        val now = System.currentTimeMillis()
        // Launching the app and then resuming it would otherwise read the whole
        // library twice within a second.
        if (!force && now - lastRefreshAt < 3_000L) return
        lastRefreshAt = now
        viewModelScope.launch {
            _isLoading.value = true
            _songs.value = repository.loadSongs()
            _isLoading.value = false
        }
    }

    fun setHideDuplicates(hide: Boolean) {
        viewModelScope.launch {
            store.setHideDuplicates(hide)
            _messages.tryEmit(if (hide) "Duplicates hidden" else "Showing every copy")
        }
    }

    fun setSortOrder(order: SortOrder) {
        viewModelScope.launch { store.setSortOrder(order) }
    }

    fun setQuery(text: String) {
        _query.value = text
    }

    fun toggleFavourite(songId: Long) {
        viewModelScope.launch { store.toggleFavourite(songId) }
    }

    fun addToPlaylist(songId: Long) {
        viewModelScope.launch {
            store.addToPlaylist(songId)
            _messages.tryEmit("Added to your playlist")
        }
    }

    fun removeFromPlaylist(songId: Long) {
        viewModelScope.launch {
            store.removeFromPlaylist(songId)
            _messages.tryEmit("Removed from your playlist")
        }
    }

    fun startSleepTimer(minutes: Int) {
        playerManager.startSleepTimer(minutes)
        _messages.tryEmit("Sleep timer set for $minutes minutes")
    }

    fun cancelSleepTimer() {
        playerManager.cancelSleepTimer()
        _messages.tryEmit("Sleep timer off")
    }

    fun play(song: Song, from: List<Song>) = playerManager.playSong(song, from)

    fun playAll(from: List<Song>) {
        from.firstOrNull()?.let { playerManager.playSong(it, from) }
    }

    /**
     * The floating + on the home screen: the whole library, shuffled before it
     * reaches the player so the first track is already a surprise.
     */
    fun playShuffled(from: List<Song>) {
        if (from.isEmpty()) return
        playerManager.playQueue(from.shuffled(), 0)
    }

    fun jumpToQueueIndex(index: Int) = playerManager.jumpTo(index)

    fun togglePlayPause() = playerManager.togglePlayPause()

    fun next() = playerManager.next()

    fun previous() = playerManager.previous()

    fun seekTo(positionMs: Long) = playerManager.seekTo(positionMs)

    fun toggleShuffle() = playerManager.toggleShuffle()

    fun cycleRepeat() = playerManager.cycleRepeat()

    private companion object {
        const val TAG = "Nagham"
        val EMPTY_FOLDER = FolderNode(name = "", path = "", totalSongs = 0, folders = emptyList(), songs = emptyList())

        fun sortSongs(songs: List<Song>, order: SortOrder): List<Song> = when (order) {
            SortOrder.NAME -> songs.sortedBy { it.title.lowercase() }
            SortOrder.RECENT -> songs.sortedByDescending { it.dateAddedSeconds }
            SortOrder.DURATION -> songs.sortedByDescending { it.durationMs }
        }

        fun filterSongs(songs: List<Song>, text: String): List<Song> {
            val needle = text.trim()
            if (needle.isEmpty()) return emptyList()
            return songs.filter { song ->
                song.title.contains(needle, ignoreCase = true) ||
                    song.artist.contains(needle, ignoreCase = true) ||
                    song.album.contains(needle, ignoreCase = true) ||
                    song.folder.contains(needle, ignoreCase = true)
            }
        }
    }
}
