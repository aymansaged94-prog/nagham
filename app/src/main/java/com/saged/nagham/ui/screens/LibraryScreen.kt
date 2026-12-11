package com.saged.nagham.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saged.nagham.data.Song
import com.saged.nagham.ui.components.AlbumArt
import com.saged.nagham.ui.components.EmptyState
import com.saged.nagham.ui.components.PillTabs
import com.saged.nagham.ui.components.ScreenHeader
import com.saged.nagham.ui.components.SongRow
import com.saged.nagham.ui.theme.Accent
import com.saged.nagham.ui.theme.Surface1
import com.saged.nagham.ui.theme.TextPrimary
import com.saged.nagham.ui.theme.TextSecondary

private data class AlbumGroup(
    val id: Long,
    val title: String,
    val artist: String,
    val songs: List<Song>,
)

private data class ArtistGroup(
    val name: String,
    val songs: List<Song>,
)

/**
 * The home screen: every song on the phone, grouped by album and by artist.
 * Tapping anything starts playback from that list.
 */
@Composable
fun LibraryScreen(
    songs: List<Song>,
    favourites: Set<Long>,
    currentSongId: Long?,
    isLoading: Boolean,
    onPlay: (Song, List<Song>) -> Unit,
    onFavourite: (Long) -> Unit,
    onRescan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }

    val albums = remember(songs) {
        songs.groupBy { it.albumId }
            .map { (albumId, list) ->
                AlbumGroup(
                    id = albumId,
                    title = list.first().albumOrUnknown,
                    artist = list.first().artistOrUnknown,
                    songs = list,
                )
            }
            .sortedBy { it.title.lowercase() }
    }

    val artists = remember(songs) {
        songs.groupBy { it.artistOrUnknown }
            .map { (name, list) -> ArtistGroup(name, list) }
            .sortedBy { it.name.lowercase() }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Library",
            subtitle = when (songs.size) {
                0 -> "Nothing here yet"
                1 -> "1 song on this phone"
                else -> "${songs.size} songs on this phone"
            },
        )
        PillTabs(
            labels = listOf("Songs", "Albums", "Artists"),
            selectedIndex = tab,
            onSelect = { tab = it },
        )
        Spacer(Modifier.height(8.dp))

        if (songs.isEmpty()) {
            EmptyState(
                title = "No songs found",
                body = "Nagham reads the music the phone already knows about. If you just added files, scan again in a moment.",
            )
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (isLoading) "Scanning…" else "Scan again",
                    color = Accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Surface1)
                        .clickable(onClick = onRescan)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                )
            }
            return@Column
        }

        when (tab) {
            0 -> SongsTab(songs, favourites, currentSongId, onPlay, onFavourite)
            1 -> AlbumsTab(albums, currentSongId, onPlay)
            else -> ArtistsTab(artists, currentSongId, onPlay)
        }
    }
}

@Composable
private fun SongsTab(
    songs: List<Song>,
    favourites: Set<Long>,
    currentSongId: Long?,
    onPlay: (Song, List<Song>) -> Unit,
    onFavourite: (Long) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items(items = songs, key = { it.id }) { song ->
            SongRow(
                song = song,
                isFavourite = favourites.contains(song.id),
                isCurrent = song.id == currentSongId,
                onClick = { onPlay(song, songs) },
                onFavourite = { onFavourite(song.id) },
            )
        }
    }
}

@Composable
private fun AlbumsTab(
    albums: List<AlbumGroup>,
    currentSongId: Long?,
    onPlay: (Song, List<Song>) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        items(items = albums, key = { it.id }) { album ->
            val isCurrent = album.songs.any { it.id == currentSongId }
            Column(
                modifier = Modifier.clickable { onPlay(album.songs.first(), album.songs) },
            ) {
                AlbumArt(
                    song = album.songs.first(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                    shape = RoundedCornerShape(22.dp),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = album.title,
                    color = if (isCurrent) Accent else TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = album.artist,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ArtistsTab(
    artists: List<ArtistGroup>,
    currentSongId: Long?,
    onPlay: (Song, List<Song>) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(items = artists, key = { it.name }) { artist ->
            val isCurrent = artist.songs.any { it.id == currentSongId }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onPlay(artist.songs.first(), artist.songs) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AlbumArt(
                    song = artist.songs.first(),
                    modifier = Modifier.size(56.dp),
                    shape = CircleShape,
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = artist.name,
                        color = if (isCurrent) Accent else TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (artist.songs.size == 1) "1 song" else "${artist.songs.size} songs",
                        color = TextSecondary,
                        fontSize = 12.sp,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Surface1)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(text = "Play", color = TextSecondary, fontSize = 11.sp)
                }
            }
        }
    }
}
