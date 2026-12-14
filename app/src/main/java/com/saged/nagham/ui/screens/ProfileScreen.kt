package com.saged.nagham.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saged.nagham.BuildConfig
import com.saged.nagham.ui.components.BoardBackdrop
import com.saged.nagham.ui.components.DisplayTitle
import com.saged.nagham.ui.components.MicroLabel
import com.saged.nagham.ui.components.SettingRow
import com.saged.nagham.ui.theme.Accent
import com.saged.nagham.ui.theme.Ink
import com.saged.nagham.ui.theme.Magenta
import com.saged.nagham.ui.theme.TextPrimary
import com.saged.nagham.ui.theme.TextSecondary

/**
 * Profile, as the boards draw it: the badge and handle at the top, a row of counts
 * taken from the library, then the account rows. There is no account system behind
 * this build, so the rows that would need one say so instead of pretending.
 */
@Composable
fun ProfileScreen(
    displayName: String,
    handle: String,
    customerId: String,
    songCount: Int,
    albumCount: Int,
    artistCount: Int,
    onOpenPlayback: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(Ink)) {
        BoardBackdrop(Modifier.fillMaxSize(), strength = 1.1f, topBias = 0.2f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Accent, Magenta)))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = displayName.take(1).uppercase(),
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    DisplayTitle(text = displayName, size = 22.sp, maxLines = 1)
                    Text(text = handle, color = TextSecondary, fontSize = 12.sp)
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Accent.copy(alpha = 0.18f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = "Listener", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CountPill("Songs", songCount, Modifier.weight(1f))
                CountPill("Albums", albumCount, Modifier.weight(1f))
                CountPill("Artists", artistCount, Modifier.weight(1f))
            }

            Spacer(Modifier.height(26.dp))
            MicroLabel(text = "account", modifier = Modifier.padding(start = 22.dp, bottom = 8.dp))

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SettingRow(
                    title = "Customer ID",
                    subtitle = "Made on this phone and kept; it is not tied to an account yet",
                    value = customerId.ifBlank { "…" },
                )
                SettingRow(
                    title = "Change password",
                    subtitle = "Not available yet: Nova has no accounts, so there is no password to change",
                )
                SettingRow(
                    title = "Change email",
                    subtitle = "Not available yet: there is no account to attach an email to",
                )
                SettingRow(
                    title = "Email preferences",
                    subtitle = "Not available yet: Nova sends no email",
                )
                SettingRow(
                    title = "Connect with Facebook",
                    subtitle = "Not available yet: this build does not connect to any outside account",
                )
            }

            Spacer(Modifier.height(26.dp))
            MicroLabel(text = "playback", modifier = Modifier.padding(start = 22.dp, bottom = 8.dp))

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SettingRow(
                    title = "Playback",
                    subtitle = "Gapless, autoplay, broken files, volume level",
                    onClick = onOpenPlayback,
                )
                SettingRow(
                    title = "Audio quality",
                    subtitle = "Not adjustable: your own files play exactly as they were encoded",
                    value = "Lossless",
                )
                SettingRow(
                    title = "Video quality",
                    subtitle = "Not applicable: Nova plays audio only",
                )
                SettingRow(
                    title = "Settings",
                    subtitle = "Library, equaliser and rescan",
                    onClick = onOpenSettings,
                )
            }

            Spacer(Modifier.height(26.dp))
            Text(
                text = "Nova ${BuildConfig.VERSION_NAME}",
                color = TextSecondary,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 22.dp),
            )
        }
    }
}

@Composable
private fun CountPill(label: String, value: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(18.dp))
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = value.toString(), color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(text = label, color = TextSecondary, fontSize = 11.sp)
    }
}
