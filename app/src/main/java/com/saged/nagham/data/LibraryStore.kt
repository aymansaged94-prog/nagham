package com.saged.nagham.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.libraryDataStore by preferencesDataStore(name = "library")

/**
 * Favourites, the one saved playlist, the sort order and what was played
 * recently, kept on disk with DataStore.
 *
 * DataStore is the modern replacement for SharedPreferences: it writes the whole
 * file safely from a background thread and exposes the values as a Flow, so the
 * UI updates by itself when something changes.
 */
class LibraryStore(private val context: Context) {

    private object Keys {
        val favourites = stringSetPreferencesKey("favourite_song_ids")
        val playlist = stringPreferencesKey("playlist_song_ids")
        val sortOrder = stringPreferencesKey("sort_order")
        val hideDuplicates = booleanPreferencesKey("hide_duplicates")
        val recentPlays = stringPreferencesKey("recent_plays")
    }

    val favourites: Flow<Set<Long>> = context.libraryDataStore.data.map { preferences ->
        preferences[Keys.favourites].orEmpty().mapNotNull { it.toLongOrNull() }.toSet()
    }

    val playlist: Flow<List<Long>> = context.libraryDataStore.data.map { preferences ->
        preferences[Keys.playlist].orEmpty()
            .split(',')
            .mapNotNull { it.trim().toLongOrNull() }
    }

    /** The order the song list is shown in, remembered between launches. */
    val sortOrder: Flow<SortOrder> = context.libraryDataStore.data.map { preferences ->
        SortOrder.fromName(preferences[Keys.sortOrder])
    }

    /** On by default: one copy of a song is what most people want to see. */
    val hideDuplicates: Flow<Boolean> = context.libraryDataStore.data.map { preferences ->
        preferences[Keys.hideDuplicates] ?: true
    }

    /** Newest first, at most [MAX_RECENT] entries, one per song. */
    val recentlyPlayed: Flow<List<RecentPlay>> = context.libraryDataStore.data.map { preferences ->
        decode(preferences[Keys.recentPlays])
    }

    suspend fun setHideDuplicates(hide: Boolean) {
        context.libraryDataStore.edit { preferences ->
            preferences[Keys.hideDuplicates] = hide
        }
    }

    suspend fun setSortOrder(order: SortOrder) {
        context.libraryDataStore.edit { preferences ->
            preferences[Keys.sortOrder] = order.name
        }
    }

    suspend fun toggleFavourite(songId: Long) {
        context.libraryDataStore.edit { preferences ->
            val current = preferences[Keys.favourites].orEmpty()
            val key = songId.toString()
            preferences[Keys.favourites] =
                if (current.contains(key)) current - key else current + key
        }
    }

    suspend fun addToPlaylist(songId: Long) {
        context.libraryDataStore.edit { preferences ->
            val current = preferences[Keys.playlist].orEmpty()
                .split(',')
                .mapNotNull { it.trim().toLongOrNull() }
            if (current.contains(songId)) return@edit
            preferences[Keys.playlist] = (current + songId).joinToString(",")
        }
    }

    suspend fun removeFromPlaylist(songId: Long) {
        context.libraryDataStore.edit { preferences ->
            val current = preferences[Keys.playlist].orEmpty()
                .split(',')
                .mapNotNull { it.trim().toLongOrNull() }
            preferences[Keys.playlist] = current.filterNot { it == songId }.joinToString(",")
        }
    }

    /**
     * Remembers that a song started playing. The same song moves to the front
     * instead of appearing twice, and the list stops growing at [MAX_RECENT]
     * so an evening of skipping does not become an unbounded file.
     */
    suspend fun recordPlay(songId: Long, playedAtMs: Long = System.currentTimeMillis()) {
        context.libraryDataStore.edit { preferences ->
            val updated = (listOf(RecentPlay(songId, playedAtMs)) +
                decode(preferences[Keys.recentPlays]).filterNot { it.songId == songId })
                .take(MAX_RECENT)
            preferences[Keys.recentPlays] = updated.joinToString(";") { play ->
                play.songId.toString() + ":" + play.playedAtMs.toString()
            }
        }
    }

    private fun decode(value: String?): List<RecentPlay> {
        if (value.isNullOrBlank()) return emptyList()
        return value.split(';').mapNotNull { entry ->
            val id = entry.substringBefore(':', "").toLongOrNull() ?: return@mapNotNull null
            val at = entry.substringAfter(':', "").toLongOrNull() ?: return@mapNotNull null
            RecentPlay(id, at)
        }
    }

    companion object {
        const val MAX_RECENT = 50
    }
}
