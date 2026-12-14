package com.saged.nagham.playback

import android.app.PendingIntent
import android.content.Intent
import android.util.Log
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.saged.nagham.MainActivity
import com.saged.nagham.NaghamApplication
import com.saged.nagham.R
import com.saged.nagham.data.NowPlayingSnapshot
import com.saged.nagham.data.NowPlayingStore
import com.saged.nagham.data.PreferencesStore
import com.saged.nagham.data.VolumeLevel
import com.saged.nagham.widget.NowPlayingWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * The part of the player that keeps running when the screen is off.
 *
 * Media3 turns this service into a media session: the system gets a notification
 * with play/pause/next controls, the lock screen and Bluetooth devices can control
 * playback, and Android will not kill the app while music is playing.
 *
 * It also owns the two things that must keep working while the app is closed: the
 * equaliser, which hangs off the player's audio session, and the snapshot the home
 * screen widget draws from.
 */
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var nowPlayingStore: NowPlayingStore
    private lateinit var preferencesStore: PreferencesStore

    private val equalizer: EqualizerController
        get() = (application as NaghamApplication).equalizerController

    private var volumeGain = VolumeLevel.NORMAL.gain
    private var lastWidgetKey = ""

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncEqualizer()
            applyVolume()
            publishNowPlaying()
        }
    }

    override fun onCreate() {
        super.onCreate()

        nowPlayingStore = NowPlayingStore(this)
        preferencesStore = PreferencesStore(this)

        // The shade needs a small, flat icon: the launcher artwork turns to mush at
        // 24 dp, so the notification uses the note silhouette instead.
        runCatching {
            setMediaNotificationProvider(
                DefaultMediaNotificationProvider(this).apply {
                    setSmallIcon(R.drawable.ic_notification)
                    setChannelName(R.string.default_notification_channel_name)
                },
            )
        }.onFailure { Log.d(TAG, "Could not set the notification provider: ${it.message}") }

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                // Second argument = handle audio focus for us. ExoPlayer then pauses
                // when a call comes in and resumes when it ends.
                true,
            )
            // Pause when headphones are unplugged or a Bluetooth device disconnects.
            .setHandleAudioBecomingNoisy(true)
            .build()

        exoPlayer = player
        player.addListener(playerListener)

        // The volume level from Playback settings, applied before the first track
        // rather than after it starts.
        scope.launch {
            preferencesStore.playback.collect { preferences ->
                volumeGain = preferences.volumeLevel.gain
                applyVolume()
            }
        }

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(openAppIntent)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    /** Called when the user swipes the app away from recents. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    /**
     * The equaliser only exists while the player has an audio session, so it is
     * attached on every player event and released again when playback stops.
     */
    private fun syncEqualizer() {
        val player = exoPlayer ?: return
        if (player.playbackState == Player.STATE_IDLE && !player.playWhenReady) {
            equalizer.detach()
            return
        }
        val sessionId = runCatching { player.audioSessionId }.getOrDefault(C.AUDIO_SESSION_ID_UNSET)
        equalizer.attach(sessionId)
    }

    private fun applyVolume() {
        val player = exoPlayer ?: return
        runCatching { player.volume = volumeGain }
    }

    /**
     * Writes what the widget shows. Only when something a listener could see has
     * changed, so scrubbing does not rewrite the file twice a second.
     */
    private fun publishNowPlaying() {
        val player = mediaSession?.player ?: return
        val item = player.currentMediaItem
        val metadata = item?.mediaMetadata
        val songId = item?.mediaId?.toLongOrNull() ?: 0L
        val key = "$songId|${player.isPlaying}|${player.mediaItemCount}"
        if (key == lastWidgetKey) return
        lastWidgetKey = key

        val snapshot = NowPlayingSnapshot(
            songId = songId,
            title = metadata?.title?.toString().orEmpty(),
            artist = metadata?.artist?.toString().orEmpty(),
            albumId = metadata?.artworkUri?.lastPathSegment?.toLongOrNull() ?: -1L,
            isPlaying = player.isPlaying,
            hasQueue = player.mediaItemCount > 0,
        )

        scope.launch {
            runCatching { nowPlayingStore.save(snapshot) }
                .onFailure { Log.e(TAG, "Could not save what is playing", it) }
            runCatching { NowPlayingWidget.refresh(this@PlaybackService) }
                .onFailure { Log.d(TAG, "No widget to refresh: ${it.message}") }
        }
    }

    override fun onDestroy() {
        equalizer.detach()
        exoPlayer?.removeListener(playerListener)
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        exoPlayer = null
        scope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val TAG = "Nova"
    }
}
