package com.saged.nagham.data

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads the device audio library out of MediaStore.
 *
 * MediaStore is the system's own index of media files, so this needs no folder
 * picker and no custom file scanning: the phone keeps the index up to date.
 */
class MusicRepository(private val context: Context) {

    suspend fun loadSongs(): List<Song> = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        val songs = query(withMusicFilter = true)
        // Some phones and file sources never set the "music" flag on a file, which
        // would leave the app showing nothing at all. If the strict query comes back
        // empty, ask again for every audio file and skip the obvious non-music.
        val result = if (songs.isEmpty()) {
            Log.d(TAG, "No rows with the music filter, retrying without it")
            query(withMusicFilter = false)
        } else {
            songs
        }
        Log.d(TAG, "Loaded ${result.size} songs in ${System.currentTimeMillis() - started} ms")
        result
    }

    private fun query(withMusicFilter: Boolean): List<Song> {
        val hasRelativePath = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.YEAR)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            if (hasRelativePath) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Audio.Media.DATA)
            }
        }.toTypedArray()

        // IS_MUSIC filters out ringtones, alarms and notification sounds.
        val selection = if (withMusicFilter) "${MediaStore.Audio.Media.IS_MUSIC} != 0" else null
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        val songs = ArrayList<Song>(512)

        // A revoked permission or a broken media index should not crash the app.
        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder,
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val yearColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
                val dateAddedColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val pathColumn = cursor.getColumnIndex(
                    if (hasRelativePath) MediaStore.Audio.Media.RELATIVE_PATH else MediaStore.Audio.Media.DATA,
                )

                while (cursor.moveToNext()) {
                    val rawPath = if (pathColumn >= 0) cursor.getString(pathColumn).orEmpty() else ""
                    val folder = if (hasRelativePath) {
                        rawPath.trimEnd('/')
                    } else {
                        rawPath.substringBeforeLast('/', "").removePrefix("/storage/emulated/0/").removePrefix("/sdcard/")
                    }

                    // Without the music flag, skip the folders that hold sounds, not songs.
                    if (!withMusicFilter && isSoundEffectFolder(folder.lowercase())) continue

                    val id = cursor.getLong(idColumn)
                    songs += Song(
                        id = id,
                        uri = ContentUris.withAppendedId(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                            id,
                        ),
                        title = cursor.getString(titleColumn).cleanTag().ifBlank { "Untitled" },
                        artist = cursor.getString(artistColumn).cleanTag(),
                        album = cursor.getString(albumColumn).cleanTag(),
                        albumId = cursor.getLong(albumIdColumn),
                        durationMs = cursor.getLong(durationColumn),
                        year = cursor.getInt(yearColumn),
                        folder = folder,
                        dateAddedSeconds = cursor.getLong(dateAddedColumn),
                        sizeBytes = cursor.getLong(sizeColumn),
                        fileName = cursor.getString(nameColumn).orEmpty(),
                    )
                }
            }
        }.onFailure {
            Log.e(TAG, "Could not read the audio library", it)
        }

        return songs
    }

    /**
     * MediaStore fills in "<unknown>" when a file has no artist or album tag,
     * which would show up in the UI as literal text. Treat it as missing.
     */
    private fun String?.cleanTag(): String {
        val value = this.orEmpty().trim()
        return if (value.equals("<unknown>", ignoreCase = true)) "" else value
    }

    /** Ringtones, alarms and notification sounds are not songs. */
    private fun isSoundEffectFolder(folder: String): Boolean =
        listOf("ringtone", "alarm", "notification", "ui/").any { folder.contains(it) }

    private companion object {
        const val TAG = "Nagham"
    }
}
