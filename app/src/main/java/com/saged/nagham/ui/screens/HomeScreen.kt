package com.saged.nagham.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saged.nagham.data.Song
import com.saged.nagham.playback.PlayerState
import com.saged.nagham.ui.AlbumGroup
import com.saged.nagham.ui.ArtistGroup
import com.saged.nagham.ui.PlayedSong
import com.saged.nagham.ui.components.AlbumArt
import com.saged.nagham.ui.components.ArtistAvatar
import com.saged.nagham.ui.components.BoardBackdrop
import com.saged.nagham.ui.components.CarouselCard
import com.saged.nagham.ui.components.DisplayTitle
import com.saged.nagham.ui.components.FeatureCard
import com.saged.nagham.ui.components.RoundFab
import com.saged.nagham.ui.components.RoundIconAction
import com.saged.nagham.ui.components.SectionHeader
import com.saged.nagham.ui.components.TrackRow
import com.saged.nagham.ui.theme.Ink
import com.saged.nagham.ui.theme.TextSecondary
import java.util.Calendar

/**
 * Home, as the boards lay it out: the greeting in the display serif, a row of
 * circular artist portraits, a carousel of album cards with a play button on the
 * one that is playing, then a two-column grid of cards holding real content.
 */
@Composable
fun HomeScreen(
    displayName: String,
    handle: String,
    songs: List<Song>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    recentPlays: List<PlayedSong>,
    favourites: Set<Long>,
    playerState: PlayerState,
    onOpenSettings: () -> Unit,
    onPlay: (Song, List<Song>) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenFavourites: () -> Unit,
    onOpenRecent: () -> Unit,
    onPlayPauseCurrent: () -> Unit,
    onShuffleAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 0..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    // The portraits are the artists this phone actually plays most: counted from
    // the recent list, and topped up from the library when there is not enough of it.
    val portraitArtists = remember(recentPlays, artists) {
        val counts = LinkedHashMap<String, Int>()
        recentPlays.forEach { played ->
            val name = played.song.artistOrUnknown
            counts[name] = (counts[name] ?: 0) + 1
        }
        val mostPlayed = counts.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .filter { name -> artists.any { it.name == name } }
        (mostPlayed + artists.map { it.name }).distinct().take(8)
    }

    val nowPlayingAlbumId = playerState.song?.albumId
    val topAlbum = remember(songs) { songs.groupBy { it.albumId }.maxByOrNull { it.value.size } }
    val folderSong = remember(songs) { songs.firstOrNull { it.folder.isNotBlank() } }

    Box(modifier = modifier.fillMaxSize().background(Ink)) {
        BoardBackdrop(Modifier.fillMaxSize(), strength = 1.15f, topBias = 0.26f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 16.dp, top = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    DisplayTitle(text = greeting, size = 30.sp, maxLines = 1)
                    Spacer(Modifier.height(4.dp))
                    DisplayTitle(
                        text = displayName,
                        size = 15.sp,
                        weight = androidx.compose.ui.text.font.FontWeight.Normal,
                        color = TextSecondary,
                        maxLines = 1,
                    )
                }
                RoundIconAction(
                    icon = Icons.Rounded.Settings,
                    description = "Settings",
                    onClick = onOpenSettings,
                )
            }

            Spacer(Modifier.height(22.dp))

            if (portraitArtists.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(items = portraitArtists, key = { it }) { name ->
                        val cover = remember(name, songs) {
                            songs.firstOrNull { it.artistOrUnknown == name }
                        }
                        ArtistAvatar(
                            name = name,
                            song = cover,
                            onClick = { onOpenArtist(name) },
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))
            }

            SectionHeader(
                title = "Albums",
                modifier = Modifier.padding(horizontal = 20.dp),
                action = "Library",
                onAction = onOpenLibrary,
            )
            Spacer(Modifier.height(12.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(items = albums.take(12), key = { it.id }) { album ->
                    val isCurrent = album.id == nowPlayingAlbumId
                    CarouselCard(
                        song = album.songs.first(),
                        title = album.title,
                        subtitle = album.artist,
                        size = 156.dp,
                        onClick = {
                            if (isCurrent) onPlayPauseCurrent() else onPlay(album.songs.first(), album.songs)
                        },
                        overlay = {
                            if (isCurrent) {
                                RoundFab(
                                    icon = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    description = if (playerState.isPlaying) "Pause" else "Play",
                                    onClick = onPlayPauseCurrent,
                                    size = 40.dp,
                                    iconSize = 20.dp,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(10.dp),
                                )
                            }
                        },
                    )
                }
            }

            Spacer(Modifier.height(26.dp))
            SectionHeader(
                title = "Your shelves",
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(Modifier.height(12.dp))

            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FeatureCard(
                        title = "Recently played",
                        subtitle = if (recentPlays.isEmpty()) {
                            "Nothing played yet on this phone"
                        } else {
                            "${recentPlays.size} tracks, newest first"
                        },
                        song = recentPlays.firstOrNull()?.song,
                        onClick = onOpenRecent,
                        modifier = Modifier.weight(1f),
                    )
                    FeatureCard(
                        title = "Favourites",
                        subtitle = if (favourites.isEmpty()) {
                            "Tap the heart on any song"
                        } else {
                            "${favourites.size} songs you kept"
                        },
                        song = songs.firstOrNull { favourites.contains(it.id) },
                        onClick = onOpenFavourites,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val album = topAlbum
                    FeatureCard(
                        title = album?.value?.first()?.albumOrUnknown ?: "Your albums",
                        subtitle = if (album == null) {
                            "Albums appear once the phone has music"
                        } else {
                            "${album.value.size} songs · ${album.value.first().artistOrUnknown}"
                        },
                        song = album?.value?.first(),
                        onClick = onOpenLibrary,
                        modifier = Modifier.weight(1f),
                    )
                    FeatureCard(
                        title = folderSong?.folderName?.ifBlank { "Folders" } ?: "Folders",
                        subtitle = folderSong?.folder?.ifBlank { "Browse by folder" } ?: "Browse by folder",
                        song = folderSong,
                        onClick = onOpenLibrary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (recentPlays.isNotEmpty()) {
                Spacer(Modifier.height(26.dp))
                SectionHeader(
                    title = "Jump back in",
                    modifier = Modifier.padding(horizontal = 20.dp),
                    action = "See all",
                    onAction = onOpenRecent,
                )
                Spacer(Modifier.height(8.dp))
                Column(Modifier.padding(horizontal = 12.dp)) {
                    recentPlays.take(4).forEach { played ->
                        TrackRow(
                            song = played.song,
                            isCurrent = played.song.id == playerState.song?.id,
                            onClick = { onPlay(played.song, recentPlays.map { it.song }) },
                        )
                    }
                }
            }

            if (songs.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                listOf(
                                    com.saged.nagham.ui.theme.Accent,
                                    com.saged.nagham.ui.theme.Magenta.copy(alpha = 0.9f),
                                ),
                            ),
                            androidx.compose.foundation.shape.RoundedCornerShape(50),
                        )
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    androidx.compose.material3.Text(
                        text = "Shuffle ${songs.size} songs",
                        color = androidx.compose.ui.graphics.Color.White,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .padding(horizontal = 18.dp)
                            .clickableShim(onShuffleAll),
                    )
                }
                Spacer(Modifier.height(6.dp))
                androidx.compose.material3.Text(
                    text = handle,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            if (playerState.song != null) {
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AlbumArt(
                        song = playerState.song,
                        modifier = Modifier.height(40.dp).fillMaxWidth(0.12f),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                        sizePx = 160,
                    )
                    Spacer(Modifier.height(0.dp))
                    androidx.compose.material3.Text(
                        text = "Playing now: ${playerState.song.title}",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(start = 10.dp),
                    )
                }
            }
        }
    }
}

/** Small helper: only the text inside the pill starts playback. */
private fun Modifier.clickableShim(onClick: () -> Unit): Modifier =
    this.then(androidx.compose.foundation.clickable(onClick = onClick))
