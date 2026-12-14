package com.saged.nagham.playback

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.util.Log
import androidx.media3.common.C
import com.saged.nagham.data.EqualizerSettings
import com.saged.nagham.data.EqualizerStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What the equaliser screen needs to draw itself, in one snapshot. */
data class EqualizerState(
    /** True once an effect is really attached to the audio session. */
    val attached: Boolean = false,
    val enabled: Boolean = false,
    val bandCount: Int = 5,
    val minLevelMb: Int = -1500,
    val maxLevelMb: Int = 1500,
    /** Band levels in millibels, lowest frequency first. */
    val levelsMb: List<Int> = emptyList(),
    val presets: List<String> = PRESET_NAMES,
    val preset: String = "Flat",
    val bassBoostAvailable: Boolean = false,
    val bassBoost: Boolean = false,
    /** A plain sentence for the screen when there is nothing to control. */
    val message: String? = null,
) {
    companion object {
        val PRESET_NAMES = listOf("Flat", "Bass", "Vocal", "Rock", "Jazz", "Classical")
        const val CUSTOM = "Custom"
    }
}

/**
 * The equaliser: five (or however many the phone offers) bands, a short preset
 * list and an optional bass boost, all attached to the audio session the player
 * is writing into.
 *
 * Android's audio effects are attached to a session id, so this only does
 * anything while playback is running; [attach] is called by the service when
 * ExoPlayer reports a session, and [detach] when playback stops or the service
 * goes away, which is also when the effects are released.
 *
 * Some phones do not implement the effect at all, and some return
 * [C.AUDIO_SESSION_ID_UNSET]. Both cases leave the screen with a plain message
 * instead of a crash.
 */
class EqualizerController(context: Context) {

    private val appContext = context.applicationContext
    private val store = EqualizerStore(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(EqualizerState(levelsMb = List(5) { 0 }))
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var settings = EqualizerSettings()
    private var sessionId = C.AUDIO_SESSION_ID_UNSET
    private var bandCount = 0
    private var minLevelMb = -1500
    private var maxLevelMb = 1500

    init {
        scope.launch {
            store.settings.collect { latest ->
                settings = latest
                if (equalizer != null) applySettings() else publish()
            }
        }
    }

    /** Called by the service once the player has an audio session to hang on to. */
    fun attach(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) {
            if (equalizer != null) return
            publish(message = "The audio session is not open yet. Start a song and the bands wake up.")
            return
        }
        if (equalizer != null && sessionId == audioSessionId) return

        releaseEffects()
        sessionId = audioSessionId

        val effect = runCatching { Equalizer(0, audioSessionId) }.getOrNull()
        if (effect == null) {
            publish(message = "This phone did not hand Nagham an equaliser for its audio output.")
            return
        }

        equalizer = effect
        bandCount = runCatching { effect.numberOfBands.toInt() }.getOrDefault(0)
        val range = runCatching { effect.bandLevelRange }.getOrNull()
        if (range != null && range.size >= 2) {
            minLevelMb = range[0].toInt()
            maxLevelMb = range[1].toInt()
        }
        if (bandCount <= 0) {
            releaseEffects()
            publish(message = "The equaliser on this phone reports no bands to control.")
            return
        }

        @Suppress("DEPRECATION")
        bassBoost = runCatching { BassBoost(0, audioSessionId) }.getOrNull()

        Log.d(TAG, "Equaliser on session $audioSessionId, $bandCount bands, $minLevelMb..$maxLevelMb mB")
        applySettings()
    }

    /** Releases the effects; called when playback stops and when the service ends. */
    fun detach() {
        if (equalizer == null && bassBoost == null) return
        releaseEffects()
        publish(message = "Start a song to hear the equaliser.")
    }

    fun setEnabled(enabled: Boolean) {
        scope.launch { store.setEnabled(enabled) }
    }

    fun setPreset(preset: String) {
        scope.launch {
            store.setPreset(preset)
            store.setLevels(emptyList())
        }
    }

    /** One band, in millibels. Saving a band makes the preset read "Custom". */
    fun setBandLevel(band: Int, levelMb: Int) {
        val current = _state.value.levelsMb.toMutableList()
        if (band !in current.indices) return
        current[band] = levelMb.coerceIn(minLevelMb, maxLevelMb)
        scope.launch {
            store.setPreset(EqualizerState.CUSTOM)
            store.setLevels(current)
        }
    }

    fun setBassBoost(on: Boolean) {
        scope.launch { store.setBassBoost(on) }
    }

    private fun applySettings() {
        val effect = equalizer ?: return
        runCatching {
            effect.enabled = false
            if (!settings.preset.equals(EqualizerState.CUSTOM, ignoreCase = true)) {
                applyPreset(effect, settings.preset)
            }
            if (settings.levelsMb.size == bandCount) {
                settings.levelsMb.forEachIndexed { band, level ->
                    effect.setBandLevel(
                        band.toShort(),
                        level.coerceIn(minLevelMb, maxLevelMb).toShort(),
                    )
                }
            }
            effect.enabled = settings.enabled
            bassBoost?.let { boost ->
                runCatching {
                    if (boost.strengthSupported) boost.setStrength(BASS_STRENGTH)
                    boost.enabled = settings.enabled && settings.bassBoost
                }
            }
        }.onFailure { Log.e(TAG, "Could not apply the equaliser", it) }
        publish()
    }

    /** Uses the phone's own preset when it has one by that name, and our curve when it does not. */
    private fun applyPreset(effect: Equalizer, name: String) {
        val deviceIndex = runCatching {
            val count = effect.numberOfPresets.toInt()
            (0 until count).firstOrNull { index ->
                effect.getPresetName(index.toShort())?.equals(name, ignoreCase = true) == true
            }
        }.getOrNull()

        if (deviceIndex != null) {
            runCatching { effect.usePreset(deviceIndex.toShort()) }
            return
        }
        applyCurve(effect, PRESET_CURVES[name] ?: PRESET_CURVES.getValue("Flat"))
    }

    private fun applyCurve(effect: Equalizer, curve: List<Float>) {
        for (band in 0 until bandCount) {
            val fraction = sampleCurve(curve, band, bandCount)
            val level = if (fraction >= 0f) fraction * maxLevelMb else fraction * -minLevelMb
            runCatching {
                effect.setBandLevel(
                    band.toShort(),
                    level.toInt().coerceIn(minLevelMb, maxLevelMb).toShort(),
                )
            }
        }
    }

    /** Six preset points stretched over however many bands the phone has. */
    private fun sampleCurve(curve: List<Float>, index: Int, count: Int): Float {
        if (curve.isEmpty()) return 0f
        if (count <= 1) return curve.first()
        val position = index.toFloat() / (count - 1).toFloat() * (curve.size - 1).toFloat()
        val lower = position.toInt().coerceIn(0, curve.lastIndex)
        val upper = (lower + 1).coerceAtMost(curve.lastIndex)
        val mix = position - lower
        return curve[lower] + (curve[upper] - curve[lower]) * mix
    }

    private fun publish(message: String? = null) {
        val effect = equalizer
        val count = if (bandCount > 0) bandCount else 5
        val levels = when {
            effect != null && bandCount > 0 -> (0 until bandCount).map { band ->
                runCatching { effect.getBandLevel(band.toShort()).toInt() }.getOrDefault(0)
            }
            settings.levelsMb.size == count -> settings.levelsMb
            else -> List(count) { 0 }
        }

        _state.value = EqualizerState(
            attached = effect != null,
            enabled = effect?.let { runCatching { it.enabled }.getOrDefault(settings.enabled) }
                ?: settings.enabled,
            bandCount = count,
            minLevelMb = minLevelMb,
            maxLevelMb = maxLevelMb,
            levelsMb = levels,
            preset = settings.preset,
            bassBoostAvailable = bassBoost?.let { runCatching { it.strengthSupported }.getOrDefault(false) }
                ?: false,
            bassBoost = settings.bassBoost,
            message = message,
        )
    }

    private fun releaseEffects() {
        runCatching { bassBoost?.enabled = false }
        runCatching { bassBoost?.release() }
        runCatching { equalizer?.enabled = false }
        runCatching { equalizer?.release() }
        bassBoost = null
        equalizer = null
        bandCount = 0
        sessionId = C.AUDIO_SESSION_ID_UNSET
    }

    private companion object {
        const val TAG = "Nova"

        /** Bass boost is 0..1000; this is a noticeable lift without mud. */
        const val BASS_STRENGTH: Short = 600

        /** A gentle rock-and-vocal shape, used when the phone has no preset of its own. */
        val PRESET_CURVES: Map<String, List<Float>> = mapOf(
            "Flat" to listOf(0f, 0f, 0f, 0f, 0f, 0f),
            "Bass" to listOf(1f, 0.75f, 0.35f, 0f, -0.1f, -0.2f),
            "Vocal" to listOf(-0.4f, -0.2f, 0.1f, 0.5f, 0.3f, 0f),
            "Rock" to listOf(0.45f, 0.25f, -0.05f, 0.15f, 0.3f, 0.4f),
            "Jazz" to listOf(0.3f, 0.15f, 0f, 0.1f, 0.2f, 0.3f),
            "Classical" to listOf(0.3f, 0.2f, 0f, 0.1f, 0.25f, 0.35f),
        )
    }
}
