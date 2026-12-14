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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saged.nagham.data.PlaybackPreferences
import com.saged.nagham.data.VolumeLevel
import com.saged.nagham.ui.components.BoardBackdrop
import com.saged.nagham.ui.components.ChoicePill
import com.saged.nagham.ui.components.DisplayTitle
import com.saged.nagham.ui.components.MicroLabel
import com.saged.nagham.ui.components.RoundIconAction
import com.saged.nagham.ui.components.SwitchRow
import com.saged.nagham.ui.theme.Ink
import com.saged.nagham.ui.theme.TextSecondary

/**
 * Playback settings. The switches the platform really supports are wired to the
 * player; the ones it does not support say what they would need rather than
 * flipping a switch that changes nothing.
 */
@Composable
fun PlaybackSettingsScreen(
    preferences: PlaybackPreferences,
    onBack: () -> Unit,
    onOfflineMode: (Boolean) -> Unit,
    onGapless: (Boolean) -> Unit,
    onAutoplay: (Boolean) -> Unit,
    onHideUnplayable: (Boolean) -> Unit,
    onNormalize: (Boolean) -> Unit,
    onVolumeLevel: (VolumeLevel) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(Ink)) {
        BoardBackdrop(Modifier.fillMaxSize(), strength = 1.0f, topBias = 0.16f)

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
                    DisplayTitle(text = "Playback", size = 22.sp, maxLines = 1)
                    MicroLabel(text = "how the player behaves")
                }
            }

            Spacer(Modifier.height(20.dp))

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SwitchRow(
                    title = "Offline mode",
                    subtitle = "Does nothing in this build, and says so honestly: Nova plays the " +
                        "audio files already on this phone and never streams, so there is nothing to cache.",
                    checked = preferences.offlineMode,
                    onCheckedChange = onOfflineMode,
                    enabled = false,
                )
                SwitchRow(
                    title = "Gapless playback",
                    subtitle = "Always on: ExoPlayer joins tracks that were mastered to run into " +
                        "each other, and there is no switch under the hood to offer you.",
                    checked = preferences.gapless,
                    onCheckedChange = onGapless,
                    enabled = false,
                )
                SwitchRow(
                    title = "Autoplay",
                    subtitle = "When the queue runs out, keep going with songs by the same artist, " +
                        "from the same album, or in the same genre",
                    checked = preferences.autoplay,
                    onCheckedChange = onAutoplay,
                )
                SwitchRow(
                    title = "Hide unplayable songs",
                    subtitle = "Leave out media index entries with no length and no size, which are " +
                        "rows pointing at files that are no longer there",
                    checked = preferences.hideUnplayable,
                    onCheckedChange = onHideUnplayable,
                )
                SwitchRow(
                    title = "Enable audio normalisation",
                    subtitle = "Not available yet: this build has no loudness stage in the player, " +
                        "so the switch would change nothing",
                    checked = preferences.normalizeVolume,
                    onCheckedChange = onNormalize,
                    enabled = false,
                )
            }

            Spacer(Modifier.height(22.dp))
            MicroLabel(text = "volume level", modifier = Modifier.padding(start = 22.dp, bottom = 8.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VolumeLevel.entries.forEach { level ->
                    ChoicePill(
                        text = level.label,
                        selected = preferences.volumeLevel == level,
                        onClick = { onVolumeLevel(level) },
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "This scales the player itself, so it applies to every track, including " +
                    "the quiet ones.",
                color = TextSecondary,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
    }
}
