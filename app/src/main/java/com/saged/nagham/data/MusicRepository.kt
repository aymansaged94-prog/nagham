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
        val songs = query(withMusicFilter = true)
        // Some phones and file sources never set the "music" flag on a file, which
        // would leave the app showing nothing at all. If the strict query comes back
        // empty, ask again for every audio file and filter the obvious non-music out.
        val result = if (songs.isEmpty()) {
            Log.d(TAG, "No rows with the music filter, retrying without it")
            query(withMusicFilter = false)
        } else {
            songs
        }
        Log.d(TAG, "Loaded ${result.size} songs")
        result
    }

    private fun query(withMusicFilter: Boolean): List<Song> {
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.YEAR)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
        }.toTypedArray()

        // IS_MUSIC filters out ringtones, alarms and notification sounds.
        val selection = if (withMusicFilter) "${MediaStore.Audio.Media.IS_MUSIC} != 0" else null
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        val songs = mutableListOf<Song>()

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
                val pathColumn = cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)

                while (cursor.moveToNext()) {
                    // Without the music flag, skip the folders that hold sounds, not songs.
                    if (!withMusicFilter && pathColumn >= 0) {
                        val folder = cursor.getString(pathColumn).orEmpty().lowercase()
                        if (isSoundEffectFolder(folder)) continue
                    }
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
