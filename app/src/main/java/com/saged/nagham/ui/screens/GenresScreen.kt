package com.saged.nagham.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.Icon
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
import com.saged.nagham.ui.GenreGroup
import com.saged.nagham.ui.components.AlbumArt
import com.saged.nagham.ui.components.BoardBackdrop
import com.saged.nagham.ui.components.DisplayTitle
import com.saged.nagham.ui.components.EmptyState
import com.saged.nagham.ui.components.MicroLabel
import com.saged.nagham.ui.components.RoundIconAction
import com.saged.nagham.ui.components.TrackRow
import com.saged.nagham.ui.theme.Accent
import com.saged.nagham.ui.theme.Ink
import com.saged.nagham.ui.theme.Surface1
import com.saged.nagham.ui.theme.TextPrimary
import com.saged.nagham.ui.theme.TextSecondary

/** Every genre the phone's media index knows, with how many songs are filed under it. */
@Composable
fun GenresScreen(
    genres: List<GenreGroup>,
    onBack: () -> Unit,
    onOpenGenre: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(Ink)) {
        BoardBackdrop(Modifier.fillMaxSize(), strength = 1.0f, topBias = 0.16f)

        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 10.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundIconAction(
                    icon = Icons.Rounded.ArrowBack,
                    description = "Back",
                    onClick = onBack,
                )
                Column(Modifier.padding(start = 12.dp)) {
                    DisplayTitle(text = "Genres", size = 22.sp, maxLines = 1)
                    MicroLabel(text = if (genres.size == 1) "1 genre" else "${genres.size} genres")
                }
            }

            if (genres.isEmpty()) {
                EmptyState(
                    title = "No genres on this phone",
                    body = "Nova reads genre tags from the media index. Files without one go under " +
                        "Unknown genre once there is music to file.",
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(items = genres, key = { it.name }) { genre ->
                        GenreRow(genre = genre, onClick = { onOpenGenre(genre.name) })
                    }
                }
            }
        }
    }
}

@Composable
private fun GenreRow(genre: GenreGroup, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val cover = genre.songs.firstOrNull()
        if (cover != null) {
            AlbumArt(
                song = cover,
                modifier = Modifier.size(54.dp),
                shape = RoundedCornerShape(14.dp),
                sizePx = 160,
            )
        } else {
            Box(
                Modifier.size(54.dp).clip(RoundedCornerShape(14.dp)).background(Surface1),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.LibraryMusic,
                    contentDescription = null,
                    tint = Accent,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = genre.name,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (genre.songs.size == 1) "1 song" else "${genre.songs.size} songs",
                color = TextSecondary,
                fontSize = 11.sp,
            )
        }
    }
}

/** The songs filed under one genre. */
@Composable
fun GenreDetailScreen(
    genre: String,
    songs: List<Song>,
    currentSongId: Long?,
    onBack: () -> Unit,
    onPlay: (Song, List<Song>) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(Ink)) {
        BoardBackdrop(Modifier.fillMaxSize(), strength = 1.0f, topBias = 0.16f)

        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 10.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundIconAction(
                    icon = Icons.Rounded.ArrowBack,
                    description = "Back",
                    onClick = onBack,
                )
                Column(Modifier.padding(start = 12.dp)) {
                    DisplayTitle(text = genre, size = 22.sp, maxLines = 1)
                    MicroLabel(text = if (songs.size == 1) "1 song" else "${songs.size} songs")
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(items = songs, key = { it.id }) { song ->
                    TrackRow(
                        song = song,
                        isCurrent = song.id == currentSongId,
                        onClick = { onPlay(song, songs) },
                    )
                }
            }
        }
    }
}
