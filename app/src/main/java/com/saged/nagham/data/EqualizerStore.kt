package com.saged.nagham.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.equalizerDataStore by preferencesDataStore(name = "equalizer")

/** The equaliser as the user left it: switch, preset, band levels and bass boost. */
data class EqualizerSettings(
    val enabled: Boolean = false,
    val preset: String = "Flat",
    /** Band levels in millibels, lowest band first. Empty until the user moves a band. */
    val levelsMb: List<Int> = emptyList(),
    val bassBoost: Boolean = false,
)

class EqualizerStore(context: Context) {

    private val dataStore = context.applicationContext.equalizerDataStore

    private object Keys {
        val enabled = booleanPreferencesKey("enabled")
        val preset = stringPreferencesKey("preset")
        val levels = stringPreferencesKey("levels_mb")
        val bassBoost = booleanPreferencesKey("bass_boost")
    }

    val settings: Flow<EqualizerSettings> = dataStore.data.map { preferences ->
        EqualizerSettings(
            enabled = preferences[Keys.enabled] ?: false,
            preset = preferences[Keys.preset] ?: EqualizerSettings().preset,
            levelsMb = preferences[Keys.levels]
                .orEmpty()
                .split(',')
                .mapNotNull { it.trim().toIntOrNull() },
            bassBoost = preferences[Keys.bassBoost] ?: false,
        )
    }

    suspend fun setEnabled(value: Boolean) {
        dataStore.edit { it[Keys.enabled] = value }
    }

    suspend fun setPreset(value: String) {
        dataStore.edit { it[Keys.preset] = value }
    }

    suspend fun setLevels(values: List<Int>) {
        dataStore.edit { it[Keys.levels] = values.joinToString(",") }
    }

    suspend fun setBassBoost(value: Boolean) {
        dataStore.edit { it[Keys.bassBoost] = value }
    }
}
