package com.saged.nagham.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saged.nagham.data.Song
import com.saged.nagham.ui.components.EmptyState
import com.saged.nagham.ui.components.ScreenHeader
import com.saged.nagham.ui.components.SongRow
import com.saged.nagham.ui.theme.TextPrimary
import com.saged.nagham.ui.theme.TextSecondary

/**
 * Two saved lists: the songs marked as favourites, and the playlist you build
 * yourself from the now playing screen.
 */
@Composable
fun FavouritesScreen(
    songs: List<Song>,
    favourites: Set<Long>,
    playlist: List<Song>,
    currentSongId: Long?,
    onPlay: (Song, List<Song>) -> Unit,
    onFavourite: (Long) -> Unit,
    onRemoveFromPlaylist: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val favouriteSongs = songs.filter { favourites.contains(it.id) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item {
            ScreenHeader(
                title = "Your music",
                subtitle = "${favouriteSongs.size} liked · ${playlist.size} in your playlist",
            )
        }

        item {
            SectionTitle("Liked songs")
        }

        if (favouriteSongs.isEmpty()) {
            item {
                EmptyState(
                    title = "No favourites yet",
                    body = "Tap the heart next to any song and it shows up here.",
                )
            }
        } else {
            items(items = favouriteSongs, key = { "fav-${it.id}" }) { song ->
                SongRow(
                    song = song,
                    isFavourite = true,
                    isCurrent = song.id == currentSongId,
                    onClick = { onPlay(song, favouriteSongs) },
                    onFavourite = { onFavourite(song.id) },
                )
            }
        }

        item {
            Spacer(Modifier.height(20.dp))
            SectionTitle("My playlist")
        }

        if (playlist.isEmpty()) {
            item {
                EmptyState(
                    title = "Your playlist is empty",
                    body = "Open a song, tap the plus button, and it lands here.",
                )
            }
        } else {
            items(items = playlist, key = { "list-${it.id}" }) { song ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SongRow(
                        song = song,
                        isFavourite = favourites.contains(song.id),
                        isCurrent = song.id == currentSongId,
                        onClick = { onPlay(song, playlist) },
                        onFavourite = { onFavourite(song.id) },
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onRemoveFromPlaylist(song.id) }) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Remove from playlist",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 6.dp),
    )
}
