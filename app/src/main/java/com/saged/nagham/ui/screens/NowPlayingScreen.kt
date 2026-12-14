package com.saged.nagham.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saged.nagham.data.Song
import com.saged.nagham.data.Similar
import com.saged.nagham.data.formatDuration
import com.saged.nagham.playback.PlayerState
import com.saged.nagham.ui.LyricsUiState
import com.saged.nagham.ui.components.BoardBackdrop
import com.saged.nagham.ui.components.CarouselCard
import com.saged.nagham.ui.components.DisplayTitle
import com.saged.nagham.ui.components.GlowArtwork
import com.saged.nagham.ui.components.MicroLabel
import com.saged.nagham.ui.components.NovaGlyph
import com.saged.nagham.ui.components.NovaIcon
import com.saged.nagham.ui.components.RoundIconAction
import com.saged.nagham.ui.components.SectionHeader
import com.saged.nagham.ui.components.SeekRow
import com.saged.nagham.ui.components.TrackRow
import com.saged.nagham.ui.components.TransportRow
import com.saged.nagham.ui.theme.Accent
import com.saged.nagham.ui.theme.Ink
import com.saged.nagham.ui.theme.Surface2
import com.saged.nagham.ui.theme.TextPrimary
import com.saged.nagham.ui.theme.TextSecondary

/**
 * The full player: artwork at the top under a gradient, the title in the display
 * serif, a real seek bar, the transport row, and then the extra material the boards
 * ask for underneath: the artist's top songs, similar tracks, and the playlist.
 */
@Composable
fun NowPlayingScreen(
    state: PlayerState,
    isFavourite: Boolean,
    library: List<Song>,
    playlistSongs: List<Song>,
    lyricsState: LyricsUiState,
    sleepRemainingMs: Long?,
    onClose: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavourite: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyrics: () -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onOpenArtist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val song = state.song
    var menuOpen by remember { mutableStateOf(false) }
    var timerDialog by remember { mutableStateOf(false) }

    if (timerDialog) {
        SleepTimerDialog(
            running = sleepRemainingMs != null,
            onDismiss = { timerDialog = false },
            onPick = { minutes ->
                timerDialog = false
                onStartSleepTimer(minutes)
            },
            onStop = {
                timerDialog = false
                onCancelSleepTimer()
            },
        )
    }

    Box(modifier = modifier.fillMaxSize().background(Ink)) {
        BoardBackdrop(Modifier.fillMaxSize(), strength = 1.35f, topBias = 0.18f)

        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundIconAction(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    description = "Close the player",
                    onClick = onClose,
                )
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    MicroLabel(text = "now playing")
                }

                if (sleepRemainingMs != null) {
                    Row(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Accent.copy(alpha = 0.18f))
                            .clickable { timerDialog = true }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = formatCountdown(sleepRemainingMs), color = Accent, fontSize = 11.sp)
                    }
                }

                Box {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { menuOpen = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        NovaIcon(glyph = NovaGlyph.MORE, modifier = Modifier.size(20.dp), tint = TextPrimary)
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        modifier = Modifier.background(Surface2),
                    ) {
                        MenuItem("Equaliser") { menuOpen = false; onOpenEqualizer() }
                        MenuItem("Sleep timer") { menuOpen = false; timerDialog = true }
                        MenuItem("Queue") { menuOpen = false; onOpenQueue() }
                        MenuItem("Share") {
                            menuOpen = false
                            song?.let { current ->
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "${current.title} · ${current.artistOrUnknown}")
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(intent, "Share this track"))
                                }
                            }
                        }
                    }
                }
            }

            if (song == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Nothing playing yet.\nPick a song from your library.",
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp,
                    )
                }
                return@Column
            }

            val topSongs = remember(song.id, library) {
                Similar.topSongs(song.artistOrUnknown, library, limit = 5)
            }
            val similar = remember(song.id, library) {
                Similar.similarSongs(song, library, limit = 6)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 26.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 8.dp),
                ) {
                    Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                        GlowArtwork(
                            song = song,
                            modifier = Modifier.fillMaxSize(),
                            corner = 24.dp,
                            sizePx = 900,
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                        ) {
                            RoundIconAction(
                                icon = androidx.compose.material.icons.Icons.Rounded.Favorite,
                                description = "Favourite",
                                onClick = onToggleFavourite,
                                selected = isFavourite,
                                tint = if (isFavourite) Accent else TextPrimary,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .height(96.dp)
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        listOf(Color.Transparent, Ink.copy(alpha = 0.82f)),
                                    ),
                                ),
                        )
                    }
                }

                Column(Modifier.padding(horizontal = 24.dp)) {
                    Spacer(Modifier.height(10.dp))
                    DisplayTitle(text = song.title, size = 26.sp, maxLines = 2)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${song.artistOrUnknown} · Album · ${song.albumOrUnknown}",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(12.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
                                .clickable(onClick = onOpenLyrics)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = "Lyrics", color = TextPrimary, fontSize = 12.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = when (lyricsState) {
                                is LyricsUiState.Ready -> "timed"
                                is LyricsUiState.Missing -> "none found"
                                else -> "looking…"
                            },
                            color = TextSecondary,
                            fontSize = 11.sp,
                        )
                    }

                    Spacer(Modifier.height(18.dp))
                    SeekRow(
                        positionMs = state.positionMs,
                        durationMs = state.durationMs,
                        onSeek = onSeek,
                    )
                    Spacer(Modifier.height(14.dp))
                    TransportRow(
                        state = state,
                        onTogglePlay = onTogglePlay,
                        onNext = onNext,
                        onPrevious = onPrevious,
                        onToggleShuffle = onToggleShuffle,
                        onCycleRepeat = onCycleRepeat,
                    )
                    Spacer(Modifier.height(28.dp))
                }

                if (topSongs.isNotEmpty()) {
                    SectionHeader(
                        title = "Top songs",
                        modifier = Modifier.padding(horizontal = 24.dp),
                        action = "See all",
                        onAction = { onOpenArtist(song.artistOrUnknown) },
                    )
                    Spacer(Modifier.height(6.dp))
                    Column(Modifier.padding(horizontal = 14.dp)) {
                        topSongs.forEach { track ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.weight(1f)) {
                                    TrackRow(
                                        song = track,
                                        isCurrent = track.id == song.id,
                                        onClick = { onPlaySong(track, topSongs) },
                                    )
                                }
                                Text(
                                    text = formatDuration(track.durationMs),
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(end = 12.dp),
                                )
                            }
                        }
                    }
                }

                if (similar.isNotEmpty()) {
                    Spacer(Modifier.height(22.dp))
                    SectionHeader(
                        title = "Similar songs",
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Column(Modifier.padding(horizontal = 14.dp)) {
                        similar.forEachIndexed { index, track ->
                            val last = index == similar.lastIndex
                            TrackRow(
                                song = track,
                                isCurrent = track.id == song.id,
                                showPlay = last,
                                onClick = { onPlaySong(track, similar) },
                            )
                        }
                    }
                }

                if (playlistSongs.isNotEmpty()) {
                    Spacer(Modifier.height(22.dp))
                    SectionHeader(
                        title = "More featuring playlist",
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(items = playlistSongs.take(10), key = { it.id }) { track ->
                            CarouselCard(
                                song = track,
                                title = track.title,
                                subtitle = track.artistOrUnknown,
                                size = 104.dp,
                                onClick = { onPlaySong(track, playlistSongs) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuItem(label: String, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text = label, color = TextPrimary, fontSize = 14.sp) },
        onClick = onClick,
    )
}

private fun formatCountdown(millis: Long): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%d:%02d".format(minutes, seconds)
}

@Composable
private fun SleepTimerDialog(
    running: Boolean,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit,
    onStop: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface2,
        title = { Text("Sleep timer", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
        text = {
            Column {
                Text(
                    text = "Music stops on its own after the time you pick.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(12.dp))
                listOf(5, 15, 30, 45, 60).forEach { minutes ->
                    Text(
                        text = "$minutes minutes",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onPick(minutes) }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = if (running) onStop else onDismiss) {
                Text(if (running) "Turn it off" else "Cancel", color = Accent)
            }
        },
    )
}
