package com.saged.nagham.widget

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.saged.nagham.playback.PlaybackService
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** The three things the widget can ask the player to do. */
enum class PlaybackCommand(val key: String) {
    PLAY_PAUSE("play_pause"),
    NEXT("next"),
    PREVIOUS("previous"),
    ;

    companion object {
        fun fromKey(key: String?): PlaybackCommand? = entries.firstOrNull { it.key == key }
    }
}

/**
 * Sends one command to the playback service from outside the app.
 *
 * The widget's buttons run in a background worker with no activity around them, so
 * this binds the media session directly. If playback is running the service is
 * already there; if it is not, the controller brings the session up so the command
 * still lands. Nothing here needs the app's screens to be open.
 */
suspend fun sendPlaybackCommand(context: Context, command: PlaybackCommand) {
    val appContext = context.applicationContext
    val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
    val future = MediaController.Builder(appContext, token).buildAsync()

    val controller = suspendCancellableCoroutine<MediaController?> { continuation ->
        future.addListener({
            val built = runCatching { future.get() }.getOrNull()
            if (continuation.isActive) continuation.resume(built)
        }, ContextCompat.getMainExecutor(appContext))
    } ?: return

    try {
        when (command) {
            PlaybackCommand.PLAY_PAUSE -> {
                if (controller.isPlaying) {
                    controller.pause()
                } else {
                    if (controller.playbackState == Player.STATE_IDLE) controller.prepare()
                    controller.play()
                }
            }
            PlaybackCommand.NEXT -> controller.seekToNextMediaItem()
            PlaybackCommand.PREVIOUS -> controller.seekToPreviousMediaItem()
        }
    } finally {
        runCatching { controller.release() }
    }
}
