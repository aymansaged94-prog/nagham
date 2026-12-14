package com.saged.nagham.data

import android.content.ContentUris
import android.net.Uri

/**
 * One audio file found on the device.
 *
 * Everything here comes from the system media database (MediaStore) or from the
 * genre tables it keeps beside it, so we never have to read the files themselves.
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
    /** Every genre this file is filed under, joined with "; ". Empty when none. */
    val genre: String = "",
    /** Album artist, where the phone exposes it (Android 11 and newer). */
    val albumArtist: String = "",
) {
    val artistOrUnknown: String get() = artist.ifBlank { "Unknown artist" }
    val albumOrUnknown: String get() = album.ifBlank { "Unknown album" }

    /** The last part of the folder path, for display. */
    val folderName: String get() = folder.substringAfterLast('/').ifBlank { folder }

    /** Album artist when the tag exists, otherwise whoever is credited on the track. */
    val albumArtistOrUnknown: String get() = albumArtist.ifBlank { artistOrUnknown }

    /** The genres as separate names, dropping the empty ones. */
    val genres: List<String>
        get() = genre.split(';')
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals("<unknown>", ignoreCase = true) }

    /** The first genre, or a bucket for files that carry no genre tag at all. */
    val genreOrUnknown: String get() = genres.firstOrNull() ?: UNKNOWN_GENRE

    companion object {
        const val UNKNOWN_GENRE = "Unknown genre"
    }
}

/**
 * One song that was played, and when. Only the id is stored; the song itself is
 * looked up in the current library so a deleted file never lingers on screen.
 */
data class RecentPlay(
    val songId: Long,
    val playedAtMs: Long,
)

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

/** "just now", "8 min ago", "3 h ago", "4 days ago": recent history in words. */
fun formatTimeAgo(playedAtMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    val minutes = ((nowMs - playedAtMs).coerceAtLeast(0L)) / 60_000L
    val hours = minutes / 60L
    val days = hours / 24L
    return when {
        minutes < 1L -> "just now"
        minutes < 60L -> "$minutes min ago"
        hours < 24L -> if (hours == 1L) "1 h ago" else "$hours h ago"
        days == 1L -> "yesterday"
        days < 7L -> "$days days ago"
        weeks(days) == 1L -> "1 week ago"
        days < 30L -> "${weeks(days)} weeks ago"
        else -> "${days / 30L} months ago"
    }
}

private fun weeks(days: Long): Long = days / 7L
