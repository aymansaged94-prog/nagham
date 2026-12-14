package com.saged.nagham.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

/** How loud the player is against the file's own level. */
enum class VolumeLevel(val label: String, val gain: Float) {
    LOUD("Loud", 1.0f),
    NORMAL("Normal", 0.82f),
    QUIET("Quiet", 0.6f),
    ;

    companion object {
        fun fromName(value: String?): VolumeLevel =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NORMAL
    }
}

/**
 * Everything on the Playback settings screen, plus the one identifier the
 * profile screen shows. Kept in DataStore so the player can read it at startup
 * before any screen exists and apply it.
 */
data class PlaybackPreferences(
    val offlineMode: Boolean = false,
    val gapless: Boolean = true,
    val autoplay: Boolean = true,
    val hideUnplayable: Boolean = false,
    val normalizeVolume: Boolean = false,
    val volumeLevel: VolumeLevel = VolumeLevel.NORMAL,
)

class PreferencesStore(context: Context) {

    private val dataStore = context.applicationContext.settingsDataStore

    private object Keys {
        val offlineMode = booleanPreferencesKey("offline_mode")
        val gapless = booleanPreferencesKey("gapless")
        val autoplay = booleanPreferencesKey("autoplay")
        val hideUnplayable = booleanPreferencesKey("hide_unplayable")
        val normalizeVolume = booleanPreferencesKey("normalize_volume")
        val volumeLevel = stringPreferencesKey("volume_level")
        val customerId = stringPreferencesKey("customer_id")
    }

    val playback: Flow<PlaybackPreferences> = dataStore.data.map { preferences ->
        PlaybackPreferences(
            offlineMode = preferences[Keys.offlineMode] ?: false,
            gapless = preferences[Keys.gapless] ?: true,
            autoplay = preferences[Keys.autoplay] ?: true,
            hideUnplayable = preferences[Keys.hideUnplayable] ?: false,
            normalizeVolume = preferences[Keys.normalizeVolume] ?: false,
            volumeLevel = VolumeLevel.fromName(preferences[Keys.volumeLevel]),
        )
    }

    val customerId: Flow<String> = dataStore.data.map { preferences ->
        preferences[Keys.customerId].orEmpty()
    }

    suspend fun setOfflineMode(value: Boolean) = edit { it[Keys.offlineMode] = value }

    suspend fun setGapless(value: Boolean) = edit { it[Keys.gapless] = value }

    suspend fun setAutoplay(value: Boolean) = edit { it[Keys.autoplay] = value }

    suspend fun setHideUnplayable(value: Boolean) = edit { it[Keys.hideUnplayable] = value }

    suspend fun setNormalizeVolume(value: Boolean) = edit { it[Keys.normalizeVolume] = value }

    suspend fun setVolumeLevel(value: VolumeLevel) = edit { it[Keys.volumeLevel] = value.name }

    /**
     * There are no accounts yet, so the customer id is made once on this phone and
     * kept, which is enough for the profile screen to show a stable number.
     */
    suspend fun ensureCustomerId(): String {
        var current = ""
        dataStore.edit { preferences ->
            val existing = preferences[Keys.customerId]
            if (existing.isNullOrBlank()) {
                val generated = UUID.randomUUID().toString().take(8).uppercase()
                preferences[Keys.customerId] = generated
                current = generated
            } else {
                current = existing
            }
        }
        return current
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        dataStore.edit { preferences -> block(preferences) }
    }
}
