package com.saged.nagham.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saged.nagham.playback.EqualizerState
import com.saged.nagham.ui.components.BoardBackdrop
import com.saged.nagham.ui.components.ChoicePill
import com.saged.nagham.ui.components.DisplayTitle
import com.saged.nagham.ui.components.MicroLabel
import com.saged.nagham.ui.components.RoundIconAction
import com.saged.nagham.ui.components.SwitchRow
import com.saged.nagham.ui.theme.Accent
import com.saged.nagham.ui.theme.Ink
import com.saged.nagham.ui.theme.Surface2
import com.saged.nagham.ui.theme.TextPrimary
import com.saged.nagham.ui.theme.TextSecondary

/**
 * The equaliser screen: on/off, presets, one slider per band the phone reports, and
 * bass boost when the device has it.
 *
 * When there is nothing to control (no audio session yet, or a phone that does not
 * implement the effect) the screen says so in one sentence instead of showing dead
 * sliders.
 */
@Composable
fun EqualizerScreen(
    state: EqualizerState,
    onBack: () -> Unit,
    onEnabled: (Boolean) -> Unit,
    onPreset: (String) -> Unit,
    onBand: (Int, Int) -> Unit,
    onBassBoost: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(Ink)) {
        BoardBackdrop(Modifier.fillMaxSize(), strength = 1.05f, topBias = 0.16f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundIconAction(
                    icon = Icons.Rounded.ArrowBack,
                    description = "Back",
                    onClick = onBack,
                )
                Column(Modifier.padding(start = 12.dp)) {
                    DisplayTitle(text = "Equaliser", size = 22.sp, maxLines = 1)
                    MicroLabel(text = if (state.attached) "attached to playback" else "waiting for playback")
                }
            }

            Spacer(Modifier.height(18.dp))

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SwitchRow(
                    title = "Equaliser",
                    subtitle = state.message
                        ?: "Bands are set in millibels, the unit Android's audio effects use",
                    checked = state.enabled,
                    onCheckedChange = onEnabled,
                    enabled = state.attached,
                )
                if (state.bassBoostAvailable) {
                    SwitchRow(
                        title = "Bass boost",
                        subtitle = "An extra lift below the lowest band, when the phone implements it",
                        checked = state.bassBoost,
                        onCheckedChange = onBassBoost,
                        enabled = state.attached && state.enabled,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            MicroLabel(text = "preset", modifier = Modifier.padding(start = 22.dp, bottom = 8.dp))

            Column(Modifier.padding(horizontal = 16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.presets.take(3).forEach { preset ->
                        ChoicePill(
                            text = preset,
                            selected = state.preset.equals(preset, ignoreCase = true),
                            onClick = { onPreset(preset) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.presets.drop(3).forEach { preset ->
                        ChoicePill(
                            text = preset,
                            selected = state.preset.equals(preset, ignoreCase = true),
                            onClick = { onPreset(preset) },
                        )
                    }
                }
                if (state.preset.equals(EqualizerState.CUSTOM, ignoreCase = true)) {
                    Spacer(Modifier.height(8.dp))
                    Text(text = "Custom: your own band levels", color = TextSecondary, fontSize = 11.sp)
                }
            }

            Spacer(Modifier.height(22.dp))
            MicroLabel(text = "bands", modifier = Modifier.padding(start = 22.dp, bottom = 6.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                for (band in 0 until state.bandCount) {
                    BandSlider(
                        label = bandLabel(band, state.bandCount),
                        level = state.levelsMb.getOrNull(band) ?: 0,
                        minLevel = state.minLevelMb,
                        maxLevel = state.maxLevelMb,
                        enabled = state.attached && state.enabled,
                        onChange = { level -> onBand(band, level) },
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "Up to +${state.maxLevelMb / 100} dB and down to ${state.minLevelMb / 100} dB, " +
                    "as far as this phone's effect allows.",
                color = TextSecondary,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 22.dp),
            )
        }
    }
}

@Composable
private fun BandSlider(
    label: String,
    level: Int,
    minLevel: Int,
    maxLevel: Int,
    enabled: Boolean,
    onChange: (Int) -> Unit,
) {
    var local by remember(level) { mutableIntStateOf(level) }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier.height(180.dp).width(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            Slider(
                value = local.toFloat().coerceIn(minLevel.toFloat(), maxLevel.toFloat()),
                onValueChange = { local = it.toInt() },
                onValueChangeFinished = { onChange(local) },
                valueRange = minLevel.toFloat()..maxLevel.toFloat(),
                enabled = enabled,
                modifier = Modifier.rotate(-90f).width(168.dp),
                colors = SliderDefaults.colors(
                    thumbColor = Accent,
                    activeTrackColor = Accent,
                    inactiveTrackColor = Surface2,
                ),
            )
        }
        Text(
            text = label,
            color = if (enabled) TextPrimary else TextSecondary,
            fontSize = 10.sp,
        )
        Text(
            text = "${local / 100} dB",
            color = TextSecondary,
            fontSize = 9.sp,
        )
    }
}

/** The usual five centre frequencies, and plain numbers for anything else. */
private fun bandLabel(band: Int, count: Int): String {
    val standard = listOf("60", "230", "910", "3.6k", "14k")
    return if (count == standard.size) standard[band] else "${band + 1}"
}
