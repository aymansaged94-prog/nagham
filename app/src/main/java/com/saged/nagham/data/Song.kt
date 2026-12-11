package com.saged.nagham.data

import android.content.ContentUris
import android.net.Uri

/**
 * One audio file found on the device.
 *
 * Everything here comes from the system media database (MediaStore), so we never
 * have to read the files themselves.
 */
data class Song(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val year: Int,
    /** Folder the file lives in, relative to the root of storage, like "Music/Rock". */
    val folder: String,
    /** When the file was added, in seconds since 1970. Used by the "recent" sort. */
    val dateAddedSeconds: Long,
    /** Size on disk, used to decide which copy of a duplicate to keep. */
    val sizeBytes: Long,
    /** The file name with its extension, used when a file has no tags at all. */
    val fileName: String,
) {
    val artistOrUnknown: String get() = artist.ifBlank { "Unknown artist" }
    val albumOrUnknown: String get() = album.ifBlank { "Unknown album" }

    /** The last part of the folder path, for display. */
    val folderName: String get() = folder.substringAfterLast('/').ifBlank { folder }
}

/** How the song list is ordered. */
enum class SortOrder {
    NAME,
    RECENT,
    DURATION,
    ;

    companion object {
        fun fromName(value: String?): SortOrder =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NAME
    }
}

/** The artwork the system caches for an album, keyed by its album id. */
fun albumArtUri(albumId: Long): Uri =
    ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)

/** 3:42 style duration, or --:-- when the length is not known yet. */
fun formatDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "--:--"
    val totalSeconds = durationMs / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}
