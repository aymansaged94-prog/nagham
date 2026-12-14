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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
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
import com.saged.nagham.data.formatTimeAgo
import com.saged.nagham.ui.PlayedSong
import com.saged.nagham.ui.components.AlbumArt
import com.saged.nagham.ui.components.AtmosphereGlow
import com.saged.nagham.ui.components.EmptyState
import com.saged.nagham.ui.components.GlassIconButton
import com.saged.nagham.ui.theme.Accent
import com.saged.nagham.ui.theme.Ink
import com.saged.nagham.ui.theme.TextPrimary
import com.saged.nagham.ui.theme.TextSecondary

/** Everything that was played, newest first, with when it happened. */
@Composable
fun HistoryScreen(
    recentPlays: List<PlayedSong>,
    favourites: Set<Long>,
    currentSongId: Long?,
    onBack: () -> Unit,
    onPlay: (Song, List<Song>) -> Unit,
    onFavourite: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val queue = recentPlays.map { it.song }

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
                    text = "History",
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                )
            }

            if (recentPlays.isEmpty()) {
                EmptyState(
                    title = "Nothing played yet",
                    body = "Every song you start is remembered here, newest first.",
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    items(items = recentPlays, key = { "history-${it.song.id}" }) { played ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onPlay(played.song, queue) }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AlbumArt(
                                song = played.song,
                                modifier = Modifier.size(52.dp),
                                shape = RoundedCornerShape(14.dp),
                                sizePx = 160,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = played.song.title,
                                    color = if (played.song.id == currentSongId) Accent else TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = played.song.artistOrUnknown + " · " + formatTimeAgo(played.playedAtMs),
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onFavourite(played.song.id) },
                                contentAlignment = Alignment.Center,
                            ) {
                                androidx.compose.material3.Icon(
                                    imageVector = if (favourites.contains(played.song.id)) {
                                        Icons.Rounded.Favorite
                                    } else {
                                        Icons.Rounded.FavoriteBorder
                                    },
                                    contentDescription = "Favourite",
                                    tint = if (favourites.contains(played.song.id)) Accent else TextSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
