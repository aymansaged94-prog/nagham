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
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.saged.nagham.data.albumArtUri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * One place that loads cover art, for the whole app.
 *
 * Two problems this solves. First, a list of a few thousand songs must not decode
 * the same cover a few thousand times: the same request is shared while it runs and
 * the result is kept in a cache measured in bytes. Second, a small row does not need
 * a 900 pixel bitmap, so the decoder is told the size it actually needs.
 */
object ArtworkCache {

    private val maxBytes = (Runtime.getRuntime().maxMemory() / 6).toInt()
    private val inFlight = ConcurrentHashMap<String, Deferred<Bitmap?>>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()

    private val cache = object : LruCache<String, Bitmap>(maxBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun cached(key: String): Bitmap? = cache.get(key)

    /**
     * Loads artwork for one song at the given pixel size. Concurrent callers asking
     * for the same key wait on a single load instead of starting their own.
     */
    suspend fun load(context: Context, songUri: Uri, albumId: Long, sizePx: Int): Bitmap? {
        val key = "$albumId-$sizePx"
        cache.get(key)?.let { return it }

        val fresh = lock.withLock {
            inFlight[key] ?: scope.async {
                val bitmap = loadArtwork(context, songUri, albumId, sizePx)
                if (bitmap != null) cache.put(key, bitmap)
                bitmap
            }.also { inFlight[key] = it }
        }

        return try {
            fresh.await()
        } finally {
            lock.withLock { inFlight.remove(key) }
        }
    }

    private fun loadArtwork(context: Context, songUri: Uri, albumId: Long, sizePx: Int): Bitmap? {
        // Android 10 and newer: the media store can hand back a thumbnail of the file,
        // including any cover art embedded in it, already scaled to the size we ask for.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                return context.contentResolver.loadThumbnail(songUri, Size(sizePx, sizePx), null)
            }
        }

        // Fall back to the picture embedded in the audio file itself, decoded at a
        // sample size close to what the row needs rather than at full resolution.
        runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, songUri)
                val bytes = retriever.embeddedPicture
                if (bytes != null) return decodeScaled(bytes, sizePx)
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

    private fun decodeScaled(bytes: ByteArray, sizePx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

        var sample = 1
        while (bounds.outWidth / (sample * 2) >= sizePx && bounds.outHeight / (sample * 2) >= sizePx) {
            sample *= 2
        }

        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }
}

/**
 * Set to false while a list is being flung, so the phone spends its time scrolling
 * rather than decoding covers that are about to leave the screen. Rows keep their
 * coloured placeholder and fill in the artwork as soon as the list settles.
 */
val LocalArtworkEnabled = compositionLocalOf { true }

@Composable
fun rememberArtwork(songUri: Uri, albumId: Long, sizePx: Int): ImageBitmap? {
    val context = LocalContext.current
    val enabled = LocalArtworkEnabled.current
    val key = "$albumId-$sizePx"

    var artwork by remember(key, songUri) {
        mutableStateOf(ArtworkCache.cached(key)?.asImageBitmap())
    }

    LaunchedEffect(key, songUri, enabled) {
        if (!enabled || artwork != null) return@LaunchedEffect
        val loaded = ArtworkCache.load(context, songUri, albumId, sizePx)
        artwork = loaded?.asImageBitmap()
    }

    return artwork
}
