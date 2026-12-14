package com.saged.nagham.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nowPlayingDataStore by preferencesDataStore(name = "now_playing")

/**
 * What the player is doing right now, written by the playback service and read by
 * the home screen widget.
 *
 * The widget has to work when the app has been swiped away, so this lives on disk
 * rather than in a live activity: the service keeps it current and the widget's
 * own receiver redraws from it.
 */
data class NowPlayingSnapshot(
    val songId: Long = 0L,
    val title: String = "",
    val artist: String = "",
    val albumId: Long = -1L,
    val isPlaying: Boolean = false,
    val hasQueue: Boolean = false,
) {
    val hasSong: Boolean get() = songId != 0L && title.isNotBlank()
}

class NowPlayingStore(context: Context) {

    private val dataStore = context.applicationContext.nowPlayingDataStore

    private object Keys {
        val songId = longPreferencesKey("song_id")
        val title = stringPreferencesKey("title")
        val artist = stringPreferencesKey("artist")
        val albumId = longPreferencesKey("album_id")
        val isPlaying = booleanPreferencesKey("is_playing")
        val hasQueue = booleanPreferencesKey("has_queue")
    }

    val snapshot: Flow<NowPlayingSnapshot> = dataStore.data.map { preferences ->
        NowPlayingSnapshot(
            songId = preferences[Keys.songId] ?: 0L,
            title = preferences[Keys.title].orEmpty(),
            artist = preferences[Keys.artist].orEmpty(),
            albumId = preferences[Keys.albumId] ?: -1L,
            isPlaying = preferences[Keys.isPlaying] ?: false,
            hasQueue = preferences[Keys.hasQueue] ?: false,
        )
    }

    suspend fun save(snapshot: NowPlayingSnapshot) {
        dataStore.edit { preferences ->
            preferences[Keys.songId] = snapshot.songId
            preferences[Keys.title] = snapshot.title
            preferences[Keys.artist] = snapshot.artist
            preferences[Keys.albumId] = snapshot.albumId
            preferences[Keys.isPlaying] = snapshot.isPlaying
            preferences[Keys.hasQueue] = snapshot.hasQueue
        }
    }
}
