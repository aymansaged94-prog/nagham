package com.saged.nagham.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saged.nagham.BuildConfig
import com.saged.nagham.ui.components.ScreenHeader
import com.saged.nagham.ui.theme.Accent
import com.saged.nagham.ui.theme.Surface1
import com.saged.nagham.ui.theme.Surface2
import com.saged.nagham.ui.theme.TextPrimary
import com.saged.nagham.ui.theme.TextSecondary

/**
 * Small settings screen: library facts, a rescan button, and an honest list of
 * what this first version does not do yet.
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
    onRescan: () -> Unit,
    onToggleDuplicates: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp),
    ) {
        ScreenHeader(title = "Settings")

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatCard("Songs", songCount.toString(), Modifier.weight(1f))
            StatCard("Albums", albumCount.toString(), Modifier.weight(1f))
            StatCard("Artists", artistCount.toString(), Modifier.weight(1f))
        }

        Spacer(Modifier.height(20.dp))

        SettingRow(
            title = if (isLoading) "Scanning…" else "Rescan my library",
            subtitle = "Read the phone's media index again after adding music",
            onClick = onRescan,
        )

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Surface1)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Hide duplicates",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (hideDuplicates) {
                        "إخفاء المكرر · on, $hiddenDuplicateCount hidden"
                    } else {
                        "إخفاء المكرر · off, every copy is shown"
                    },
                    color = TextSecondary,
                    fontSize = 12.sp,
                )
            }
            Switch(
                checked = hideDuplicates,
                onCheckedChange = onToggleDuplicates,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = TextPrimary,
                    checkedTrackColor = Accent,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = Surface2,
                ),
            )
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = "FAVOURITES",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.padding(start = 20.dp, bottom = 8.dp),
        )
        Text(
            text = "$favouriteCount songs marked as favourites, saved on this phone.",
            color = TextPrimary,
            fontSize = 14.sp,
            modifier = Modifier.padding(horizontal = 20.dp),
        )

        Spacer(Modifier.height(24.dp))
        Text(
            text = "NOT IN THIS VERSION YET",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.padding(start = 20.dp, bottom = 8.dp),
        )
        listOf(
            "Lyrics",
            "Genre browsing",
            "Equaliser",
            "A queue screen",
            "Widgets and Android Auto",
        ).forEach { item ->
            Text(
                text = "·  $item",
                color = TextSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 3.dp),
            )
        }

        Spacer(Modifier.height(28.dp))
        Text(
            text = "Nagham ${BuildConfig.VERSION_NAME}",
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Surface1)
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = value, color = Accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(text = label, color = TextSecondary, fontSize = 11.sp)
    }
}

@Composable
private fun SettingRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Surface1)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(text = subtitle, color = TextSecondary, fontSize = 12.sp)
        }
    }
}
