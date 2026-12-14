package com.saged.nagham.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.saged.nagham.data.PreferencesStore
import com.saged.nagham.data.Song
import com.saged.nagham.data.VolumeLevel
import com.saged.nagham.data.albumArtUri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Everything the screens need to know about playback, in one immutable snapshot. */
data class PlayerState(
    val song: Song? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    /** True when the last item of the queue finished playing. */
    val ended: Boolean = false,
)

/**
 * The app's handle on the playback service.
 *
 * Screens never talk to ExoPlayer directly. They talk to this class, which talks to
 * the MediaController, which talks to the service. That way the UI can be closed and
 * reopened without interrupting the music.
 */
class PlayerManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val preferencesStore = PreferencesStore(appContext)

    private var controller: MediaController? = null
    private var ticker: Job? = null
    private var sleepJob: Job? = null
    private var volumeGain = VolumeLevel.NORMAL.gain

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    /** The songs the player is working through, in play order. */
    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue: StateFlow<List<Song>> = _queue.asStateFlow()

    /** Which item of [queue] is playing, or -1 when nothing is. */
    private val _queueIndex = MutableStateFlow(-1)
    val queueIndex: StateFlow<Int> = _queueIndex.asStateFlow()

    /** Milliseconds left on the sleep timer, or null when it is off. */
    private val _sleepRemainingMs = MutableStateFlow<Long?>(null)
    val sleepRemainingMs: StateFlow<Long?> = _sleepRemainingMs.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            publish()
        }
    }

    init {
        // The volume level chosen in Playback settings, kept live so a change is
        // heard on the next sound rather than at the next launch.
        scope.launch {
            preferencesStore.playback.collect { preferences ->
                volumeGain = preferences.volumeLevel.gain
                controller?.volume = volumeGain
            }
        }
    }

    fun connect() {
        if (controller != null) return
        val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        future.addListener({
            val built = runCatching { future.get() }.getOrNull() ?: return@addListener
            controller = built
            built.addListener(listener)
            runCatching { built.volume = volumeGain }
            publish()
            startTicker()
        }, ContextCompat.getMainExecutor(appContext))
    }

    fun playSong(song: Song, from: List<Song>) {
        val index = from.indexOfFirst { it.id == song.id }
        playQueue(from, if (index >= 0) index else 0)
    }

    fun playQueue(songs: List<Song>, startIndex: Int) {
        if (songs.isEmpty()) return
        val player = controller ?: return
        val items = songs.map { it.toMediaItem() }
        val start = startIndex.coerceIn(0, items.lastIndex)
        _queue.value = songs
        _queueIndex.value = start
        player.setMediaItems(items, start, 0L)
        player.prepare()
        player.play()
        publish()
    }

    /** Jumps to one item of the queue, from the queue screen. */
    fun jumpTo(index: Int) {
        val player = controller ?: return
        if (index < 0 || index >= player.mediaItemCount) return
        player.seekTo(index, 0L)
        player.play()
        publish()
    }

    fun togglePlayPause() {
        val player = controller ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_IDLE) player.prepare()
            player.play()
        }
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        controller?.seekToPreviousMediaItem()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
    }

    /**
     * Pauses playback when the time is up. The countdown lives here, not in a
     * screen, so it keeps running while the app is in the background.
     */
    fun startSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        val endsAt = System.currentTimeMillis() + minutes * 60_000L
        sleepJob = scope.launch {
            while (isActive) {
                val remaining = endsAt - System.currentTimeMillis()
                if (remaining <= 0L) {
                    controller?.pause()
                    _sleepRemainingMs.value = null
                    return@launch
                }
                _sleepRemainingMs.value = remaining
                delay(1_000)
            }
        }
    }

    fun cancelSleepTimer() {
        sleepJob?.cancel()
        sleepJob = null
        _sleepRemainingMs.value = null
    }

    fun toggleShuffle() {
        val player = controller ?: return
        player.shuffleModeEnabled = !player.shuffleModeEnabled
    }

    fun cycleRepeat() {
        val player = controller ?: return
        player.repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    private fun publish() {
        val player = controller ?: return
        val currentMediaId = player.currentMediaItem?.mediaId
        val song = _queue.value.firstOrNull { it.id.toString() == currentMediaId }
        val index = player.currentMediaItemIndex
        if (index != _queueIndex.value) _queueIndex.value = index
        val playerDuration = player.duration
        _state.value = PlayerState(
            song = song,
            isPlaying = player.isPlaying,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = if (playerDuration > 0L) playerDuration else (song?.durationMs ?: 0L),
            shuffle = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
            ended = player.playbackState == Player.STATE_ENDED,
        )
    }

    /** The seek bar needs a fresh position about twice a second while music plays. */
    private fun startTicker() {
        if (ticker?.isActive == true) return
        ticker = scope.launch {
            while (isActive) {
                val player = controller
                if (player != null && player.isPlaying) {
                    val playerDuration = player.duration
                    _state.value = _state.value.copy(
                        positionMs = player.currentPosition.coerceAtLeast(0L),
                        durationMs = if (playerDuration > 0L) playerDuration else _state.value.durationMs,
                    )
                }
                delay(500)
            }
        }
    }

    private fun Song.toMediaItem(): MediaItem =
        MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artistOrUnknown)
                    .setAlbumTitle(albumOrUnknown)
                    .setArtworkUri(albumArtUri(albumId))
                    .build(),
            )
            .build()
}
