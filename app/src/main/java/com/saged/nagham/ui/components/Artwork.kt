package com.saged.nagham.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.saged.nagham.data.albumArtUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loading cover art takes a few different routes depending on the Android version,
 * so it lives in one place. Results are cached in memory: a list of 500 songs must
 * not decode the same album cover 500 times.
 */
private object ArtworkCache {
    private val cache = LruCache<String, Bitmap>(80)

    fun get(key: String): Bitmap? = cache.get(key)

    fun put(key: String, bitmap: Bitmap) {
        cache.put(key, bitmap)
    }
}

@Composable
fun rememberArtwork(songUri: Uri, albumId: Long, sizePx: Int): ImageBitmap? {
    val context = LocalContext.current
    val key = "$albumId-$sizePx"

    var artwork by remember(key, songUri) {
        mutableStateOf(ArtworkCache.get(key)?.asImageBitmap())
    }

    LaunchedEffect(key, songUri) {
        if (artwork != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            loadArtwork(context, songUri, albumId, sizePx)?.also { ArtworkCache.put(key, it) }
        }
        artwork = loaded?.asImageBitmap()
    }

    return artwork
}

private fun loadArtwork(context: Context, songUri: Uri, albumId: Long, sizePx: Int): Bitmap? {
    // Android 10 and newer: the media store can hand back a thumbnail of the file,
    // including any cover art embedded in it.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        runCatching {
            return context.contentResolver.loadThumbnail(songUri, Size(sizePx, sizePx), null)
        }
    }

    // Fall back to the picture embedded in the audio file itself.
    runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, songUri)
            val bytes = retriever.embeddedPicture
            if (bytes != null) return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } finally {
            retriever.release()
        }
    }

    // Last resort: the legacy album art provider, still present on many phones.
    runCatching {
        @Suppress("DEPRECATION")
        return MediaStore.Images.Media.getBitmap(context.contentResolver, albumArtUri(albumId))
    }

    return null
}
