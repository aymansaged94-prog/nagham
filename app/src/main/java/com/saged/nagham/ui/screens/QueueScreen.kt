package com.saged.nagham.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saged.nagham.data.Song
import com.saged.nagham.ui.components.AlbumArt
import com.saged.nagham.ui.components.AtmosphereGlow
import com.saged.nagham.ui.components.EmptyState
import com.saged.nagham.ui.components.GlassIconButton
import com.saged.nagham.ui.theme.Accent
import com.saged.nagham.ui.theme.Ink
import com.saged.nagham.ui.theme.TextPrimary
import com.saged.nagham.ui.theme.TextSecondary

/**
 * The queue: exactly what the player will play next, in order, with the item
 * that is on right now marked. Tapping a row jumps straight to it.
 */
@Composable
fun QueueScreen(
    queue: List<Song>,
    currentIndex: Int,
    shuffle: Boolean,
    onBack: () -> Unit,
    onJump: (Int) -> Unit,
    onToggleShuffle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        AtmosphereGlow(Modifier.fillMaxSize())

        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(
                    icon = Icons.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                )
                Text(
                    text = "Queue",
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                )
                GlassIconButton(
                    icon = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle the queue",
                    onClick = onToggleShuffle,
                    selected = shuffle,
                )
            }

            Text(
                text = when {
                    queue.isEmpty() -> "Nothing queued"
                    shuffle -> "${queue.size} songs, shuffling"
                    queue.size == 1 -> "1 song"
                    else -> "${queue.size} songs, in order"
                },
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 2.dp),
            )

            if (queue.isEmpty()) {
                EmptyState(
                    title = "The queue is empty",
                    body = "Play a song or an album and the running order shows up here.",
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    itemsIndexed(items = queue, key = { _, song -> "queue-${song.id}" }) { index, song ->
                        QueueRow(
                            song = song,
                            position = index + 1,
                            isCurrent = index == currentIndex,
                            onClick = { onJump(index) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueRow(song: Song, position: Int, isCurrent: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (isCurrent) Accent.copy(alpha = 0.14f) else Ink.copy(alpha = 0f))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = position.toString(),
            color = if (isCurrent) Accent else TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.width(24.dp),
        )
        AlbumArt(
            song = song,
            modifier = Modifier.size(48.dp),
            shape = RoundedCornerShape(14.dp),
            sizePx = 160,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = if (isCurrent) Accent else TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = song.artistOrUnknown,
                color = TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isCurrent) {
            Text(
                text = "Playing",
                color = Accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
