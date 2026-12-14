package com.saged.nagham.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saged.nagham.BuildConfig
import com.saged.nagham.ui.components.BoardBackdrop
import com.saged.nagham.ui.components.DisplayTitle
import com.saged.nagham.ui.components.MicroLabel
import com.saged.nagham.ui.components.SettingRow
import com.saged.nagham.ui.components.SwitchRow
import com.saged.nagham.ui.theme.Ink
import com.saged.nagham.ui.theme.TextSecondary

/**
 * Settings: the library facts, the switches that change how the app opens, and a
 * plain list of what this build still does not do.
 */
@Composable
fun SettingsScreen(
    songCount: Int,
    albumCount: Int,
    artistCount: Int,
    favouriteCount: Int,
    hiddenDuplicateCount: Int,
    hideDuplicates: Boolean,
    isLoading: Boolean,
    equalizerEnabled: Boolean,
    equalizerAttached: Boolean,
    onRescan: () -> Unit,
    onToggleDuplicates: (Boolean) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenPlayback: () -> Unit,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(Ink)) {
        BoardBackdrop(Modifier.fillMaxSize(), strength = 1.0f, topBias = 0.18f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
        ) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp)) {
                DisplayTitle(text = "Settings", size = 30.sp, maxLines = 1)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$songCount songs · $albumCount albums · $artistCount artists" +
                        if (favouriteCount > 0) " · $favouriteCount favourites" else "",
                    color = TextSecondary,
                    fontSize = 12.sp,
                )
            }

            Spacer(Modifier.height(20.dp))
            MicroLabel(text = "sound", modifier = Modifier.padding(start = 22.dp, bottom = 8.dp))

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SettingRow(
                    title = "Equaliser",
                    subtitle = when {
                        !equalizerAttached -> "Five bands, presets and bass boost; start a song to hear it"
                        equalizerEnabled -> "On, with a preset and bands you can drag"
                        else -> "Off",
                    },
                    value = if (equalizerEnabled) "On" else "Off",
                    onClick = onOpenEqualizer,
                )
                SettingRow(
                    title = "Playback",
                    subtitle = "Gapless, autoplay, broken files and volume level",
                    onClick = onOpenPlayback,
                )
            }

            Spacer(Modifier.height(22.dp))
            MicroLabel(text = "library", modifier = Modifier.padding(start = 22.dp, bottom = 8.dp))

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SettingRow(
                    title = if (isLoading) "Scanning…" else "Rescan my library",
                    subtitle = "Read the phone's media index again after adding music",
                    onClick = onRescan,
                )
                SwitchRow(
                    title = "Hide duplicates",
                    subtitle = if (hideDuplicates) {
                        "$hiddenDuplicateCount copies hidden; one copy of a song is shown"
                    } else {
                        "Every copy of a song is shown"
                    },
                    checked = hideDuplicates,
                    onCheckedChange = onToggleDuplicates,
                )
                SettingRow(
                    title = "Genres",
                    subtitle = "Browse the library by the genre tags in your files",
                    onClick = onOpenLibrary,
                )
            }

            Spacer(Modifier.height(22.dp))
            MicroLabel(text = "not in this build", modifier = Modifier.padding(start = 22.dp, bottom = 8.dp))
            Column(Modifier.padding(horizontal = 22.dp)) {
                listOf(
                    "Android Auto",
                    "Cloud backup of your lists",
                    "An account, with a password and an email on file",
                ).forEach { item ->
                    Text(
                        text = "·  $item",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 3.dp),
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = "Nova ${BuildConfig.VERSION_NAME}",
                color = TextSecondary,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 22.dp),
            )
        }
    }
}
