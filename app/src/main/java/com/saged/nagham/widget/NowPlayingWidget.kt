package com.saged.nagham.widget

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.saged.nagham.MainActivity
import com.saged.nagham.R
import com.saged.nagham.data.NowPlayingSnapshot
import com.saged.nagham.data.NowPlayingStore
import kotlinx.coroutines.flow.first

/**
 * The 4x2 home screen widget: cover, title, artist and the three buttons, drawn
 * from what the playback service last wrote to disk.
 *
 * Because the state comes from DataStore and the buttons go through pending
 * intents into the service, the widget keeps working after the app has been swiped
 * away; it never needs a live activity.
 */
class NowPlayingWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = runCatching { NowPlayingStore(context).snapshot.first() }
            .getOrNull()
            ?: NowPlayingSnapshot()
        val artwork = if (snapshot.hasSong) loadArtwork(context, snapshot) else null

        provideContent {
            WidgetContent(snapshot = snapshot, artwork = artwork)
        }
    }

    private fun loadArtwork(context: Context, snapshot: NowPlayingSnapshot): ImageBitmap? {
        val songUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, snapshot.songId)

        val thumbnail = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.contentResolver.loadThumbnail(songUri, Size(ARTWORK_PX, ARTWORK_PX), null)
            } else {
                null
            }
        }.getOrNull()
        if (thumbnail != null) return thumbnail.asImageBitmap()

        val embedded = runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, songUri)
                val bytes = retriever.embeddedPicture
                if (bytes == null) null else decode(bytes)
            } finally {
                retriever.release()
            }
        }.getOrNull()
        if (embedded != null) return embedded.asImageBitmap()

        val albumArt = runCatching {
            if (snapshot.albumId > 0L) {
                val uri = ContentUris.withAppendedId(
                    android.net.Uri.parse("content://media/external/audio/albumart"),
                    snapshot.albumId,
                )
                context.contentResolver.openInputStream(uri)?.use { decode(it.readBytes()) }
            } else {
                null
            }
        }.getOrNull()
        return albumArt?.asImageBitmap()
    }

    private fun decode(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= ARTWORK_PX && bounds.outHeight / (sample * 2) >= ARTWORK_PX) {
            sample *= 2
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply {
            inSampleSize = sample
        })
    }

    companion object {
        private const val ARTWORK_PX = 240

        /** Redraws every copy of the widget on the home screen. */
        suspend fun refresh(context: Context) {
            val manager = GlanceAppWidgetManager(context)
            val ids = runCatching { manager.getGlanceIds(NowPlayingWidget::class.java) }
                .getOrDefault(emptyList())
            ids.forEach { id ->
                runCatching { NowPlayingWidget().update(context, id) }
            }
        }
    }
}

@Composable
private fun WidgetContent(snapshot: NowPlayingSnapshot, artwork: ImageBitmap?) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(22.dp)
            .background(ColorProvider(Color(0xFF120C22)))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            Box(
                modifier = GlanceModifier
                    .size(62.dp)
                    .cornerRadius(14.dp)
                    .background(ColorProvider(Color(0xFF2A1B4D)))
                    .clickable(actionStartActivity<MainActivity>()),
                contentAlignment = Alignment.Center,
            ) {
                if (artwork != null) {
                    Image(
                        provider = ImageProvider(artwork),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = GlanceModifier.fillMaxSize().cornerRadius(14.dp),
                    )
                } else {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_note),
                        contentDescription = null,
                        modifier = GlanceModifier.size(26.dp),
                    )
                }
            }

            Spacer(GlanceModifier.width(10.dp))

            Column(
                modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity<MainActivity>()),
            ) {
                Text(
                    text = if (snapshot.hasSong) snapshot.title else "Nova",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFF6F6F8)),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
                Spacer(GlanceModifier.height(2.dp))
                Text(
                    text = if (snapshot.hasSong) {
                        snapshot.artist.ifBlank { "Unknown artist" }
                    } else {
                        "Nothing playing"
                    },
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF9A9AA8)),
                        fontSize = 11.sp,
                    ),
                    maxLines = 1,
                )
            }

            WidgetButton(
                icon = R.drawable.ic_widget_previous,
                description = "Previous",
                command = PlaybackCommand.PREVIOUS,
            )
            WidgetButton(
                icon = if (snapshot.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
                description = if (snapshot.isPlaying) "Pause" else "Play",
                command = PlaybackCommand.PLAY_PAUSE,
                highlighted = true,
            )
            WidgetButton(
                icon = R.drawable.ic_widget_next,
                description = "Next",
                command = PlaybackCommand.NEXT,
            )
        }
    }
}

@Composable
private fun WidgetButton(
    icon: Int,
    description: String,
    command: PlaybackCommand,
    highlighted: Boolean = false,
) {
    Box(
        modifier = GlanceModifier
            .size(if (highlighted) 40.dp else 34.dp)
            .padding(4.dp)
            .cornerRadius(20.dp)
            .background(
                ColorProvider(
                    if (highlighted) Color(0xFF8B5CF6) else Color(0x22FFFFFF),
                ),
            )
            .clickable(
                actionRunCallback<WidgetCommandAction>(
                    androidx.glance.action.actionParametersOf(WidgetCommandAction.COMMAND_KEY to command.key),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = description,
            modifier = GlanceModifier.size(if (highlighted) 18.dp else 16.dp),
        )
    }
}
