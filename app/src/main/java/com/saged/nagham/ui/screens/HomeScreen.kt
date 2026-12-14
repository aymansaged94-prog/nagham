package com.saged.nagham.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saged.nagham.data.Song
import com.saged.nagham.data.formatTimeAgo
import com.saged.nagham.playback.PlayerState
import com.saged.nagham.ui.PlayedSong
import com.saged.nagham.ui.components.AlbumArt
import com.saged.nagham.ui.components.AtmosphereGlow
import com.saged.nagham.ui.components.EmptyState
import com.saged.nagham.ui.components.GlassIconButton
import com.saged.nagham.ui.components.GlassLabel
import com.saged.nagham.ui.components.GlassSurface
import com.saged.nagham.ui.theme.Accent
import com.saged.nagham.ui.theme.Ink
import com.saged.nagham.ui.theme.TextPrimary
import com.saged.nagham.ui.theme.TextSecondary

/**
 * The new home screen: a profile page for your own listening.
 *
 * RECENT is the wall of covers, the ones you have actually played first and the
 * rest of the library after them. SPACE is the listening view: what is on now,
 * what played before, and what you have kept.
 */
@Composable
fun HomeScreen(
    displayName: String,
    handle: String,
    recentPlays: List<PlayedSong>,
    songs: List<Song>,
    favourites: Set<Long>,
    playerState: PlayerState,
    onOpenQueue: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenFavourites: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onPlay: (Song, List<Song>, Rect?) -> Unit,
    onShuffleAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSpace by rememberSaveable { mutableStateOf(false) }

    val recent = remember(recentPlays) { recentPlays.take(10) }
    val favouriteSongs = remember(songs, favourites) { songs.filter { favourites.contains(it.id) } }
    val cardSource = if (recent.isNotEmpty()) recent.map { it.song } else songs.take(8)
    val cardRows = remember(cardSource) { cardSource.take(10).chunked(2) }
    val recentQueue = remember(recent) { recent.map { it.song } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        AtmosphereGlow(Modifier.fillMaxSize())

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp),
        ) {
            item(key = "top") { TopRow(onOpenQueue, onOpenSearch, onOpenSettings) }
            item(key = "header") { ProfileHeader(displayName, handle) }
            item(key = "tabs") { Segmented(spaceSelected = showSpace, onSelect = { showSpace = it }) }

            if (songs.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        title = "No songs yet",
                        body = "Nagham reads the music the phone already knows about. Add a few files and rescan from Settings.",
                    )
                }
            } else if (!showSpace) {
                items(items = cardRows, key = { row -> "row-${row.first().id}" }) { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        row.forEach { song ->
                            RecentCard(
                                song = song,
                                isFavourite = favourites.contains(song.id),
                                onOpen = { bounds -> onPlay(song, cardSource, bounds) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                item(key = "now") {
                    NowPlayingPill(state = playerState, onClick = onOpenNowPlaying)
                }
                item(key = "recent-head") {
                    SectionHeader(title = "Recently played", action = "See more", onAction = onOpenHistory)
                }
                if (recent.isEmpty()) {
                    item(key = "recent-none") {
                        Text(
                            text = "Nothing played yet. Whatever you play lands here.",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        )
                    }
                } else {
                    items(items = recent, key = { "recent-${it.song.id}" }) { played ->
                        RecentRow(
                            song = played.song,
                            playedAtMs = played.playedAtMs,
                            isCurrent = played.song.id == playerState.song?.id,
                            onClick = { onPlay(played.song, recentQueue, null) },
                        )
                    }
                }
                item(key = "fav-head") {
                    SectionHeader(title = "Favourites", action = "See all", onAction = onOpenFavourites)
                }
                if (favouriteSongs.isEmpty()) {
                    item(key = "fav-none") {
                        Text(
                            text = "Tap the heart on a song and it shows up here.",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        )
                    }
                } else {
                    items(items = favouriteSongs.take(6), key = { "fav-${it.id}" }) { song ->
                        FavouriteRow(
                            song = song,
                            isCurrent = song.id == playerState.song?.id,
                            onClick = { onPlay(song, favouriteSongs, null) },
                        )
                    }
                }
            }
        }

        if (!showSpace && songs.isNotEmpty()) {
            GlassIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Shuffle everything",
                onClick = onShuffleAll,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp),
                size = 56.dp,
                iconSize = 26.dp,
            )
        }
    }
}

@Composable
private fun TopRow(onQueue: () -> Unit, onSearch: () -> Unit, onSettings: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        GlassIconButton(
            icon = Icons.Rounded.QueueMusic,
            contentDescription = "Queue",
            onClick = onQueue,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        GlassLabel(text = "NAGHAM", modifier = Modifier.align(Alignment.Center))
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GlassIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = "Search",
                onClick = onSearch,
            )
            GlassIconButton(
                icon = Icons.Rounded.Settings,
                contentDescription = "Settings",
                onClick = onSettings,
            )
        }
    }
}

@Composable
private fun ProfileHeader(displayName: String, handle: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Accent.copy(alpha = 0.95f), Color(0xFFF0416A).copy(alpha = 0.75f)),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(38.dp),
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 4.dp, y = 4.dp),
            ) {
                Badge(emoji = "🎧", background = Color(0xFF23222B))
                Badge(
                    emoji = "✨",
                    background = Color(0xFF2B2035),
                    modifier = Modifier.offset(x = (-9).dp),
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Column {
            Text(
                text = displayName,
                color = TextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = handle,
                color = TextSecondary,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun Badge(emoji: String, background: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = emoji, fontSize = 12.sp)
    }
}

@Composable
private fun Segmented(spaceSelected: Boolean, onSelect: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
    ) {
        GlassSurface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(50),
            blurRadius = 18.dp,
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Segment(label = "RECENT", selected = !spaceSelected) { onSelect(false) }
                Segment(label = "SPACE", selected = spaceSelected) { onSelect(true) }
            }
        }
    }
}

@Composable
private fun RowScope.Segment(label: String, selected: Boolean, onClick: () -> Unit) {
    val glow by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(240),
        label = "segmentGlow",
    )
    Box(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.16f * glow))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) TextPrimary else TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp,
        )
    }
}

@Composable
private fun RecentCard(
    song: Song,
    isFavourite: Boolean,
    onOpen: (Rect?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var bounds by remember { mutableStateOf<Rect?>(null) }

    GlassSurface(
        modifier = modifier
            .aspectRatio(0.84f)
            .onGloballyPositioned { coordinates -> bounds = coordinates.boundsInRoot() }
            .clickable { onOpen(bounds) },
        shape = RoundedCornerShape(26.dp),
    ) {
        AlbumArt(
            song = song,
            modifier = Modifier.matchParentSize(),
            shape = RoundedCornerShape(26.dp),
            sizePx = 520,
        )
        // The scrim that keeps white text readable over a bright cover.
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.35f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.82f),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
        ) {
            Text(
                text = song.title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = song.artistOrUnknown,
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isFavourite) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = "Favourite",
                    tint = Accent,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun NowPlayingPill(state: PlayerState, onClick: () -> Unit) {
    val song = state.song
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        shape = RoundedCornerShape(50),
        blurRadius = 20.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (song == null) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Nothing playing yet",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Pick something from your library",
                        color = TextSecondary,
                        fontSize = 11.sp,
                    )
                }
            } else {
                AlbumArt(
                    song = song,
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape,
                    sizePx = 160,
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (state.isPlaying) "Now playing" else "Paused",
                        color = TextSecondary,
                        fontSize = 11.sp,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Open the player",
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, action: String?, onAction: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        if (action != null) {
            Text(
                text = action,
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun RecentRow(
    song: Song,
    playedAtMs: Long,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
        Spacer(Modifier.width(8.dp))
        Text(
            text = formatTimeAgo(playedAtMs),
            color = TextSecondary,
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun FavouriteRow(song: Song, isCurrent: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
        Icon(
            imageVector = Icons.Rounded.Favorite,
            contentDescription = "Favourite",
            tint = Accent,
            modifier = Modifier.size(16.dp),
        )
    }
}
