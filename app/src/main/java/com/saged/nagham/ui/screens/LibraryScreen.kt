package com.saged.nagham.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saged.nagham.data.FolderNode
import com.saged.nagham.data.Song
import com.saged.nagham.data.SortOrder
import com.saged.nagham.data.findPath
import com.saged.nagham.ui.AlbumGroup
import com.saged.nagham.ui.ArtistGroup
import com.saged.nagham.ui.GenreGroup
import com.saged.nagham.ui.components.AlbumArt
import com.saged.nagham.ui.components.EmptyState
import com.saged.nagham.ui.components.LocalArtworkEnabled
import com.saged.nagham.ui.components.PillTabs
import com.saged.nagham.ui.components.ScreenHeader
import com.saged.nagham.ui.components.SongRow
import com.saged.nagham.ui.theme.Accent
import com.saged.nagham.ui.theme.Surface1
import com.saged.nagham.ui.theme.TextPrimary
import com.saged.nagham.ui.theme.TextSecondary
import kotlinx.coroutines.launch

private const val SONGS_TAB = 0
private const val ALBUMS_TAB = 1
private const val ARTISTS_TAB = 2
private const val GENRES_TAB = 3
private const val FOLDERS_TAB = 4

/**
 * The library: every song on the phone, by song, album, artist, genre or folder.
 * Tapping anything starts playback from that list.
 */
@Composable
fun LibraryScreen(
    songs: List<Song>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    genres: List<GenreGroup>,
    folderTree: FolderNode,
    sortOrder: SortOrder,
    hiddenDuplicateCount: Int,
    hiddenPerFolder: Map<String, Int>,
    favourites: Set<Long>,
    currentSongId: Long?,
    isLoading: Boolean,
    onPlay: (Song, List<Song>) -> Unit,
    onFavourite: (Long) -> Unit,
    onSortOrder: (SortOrder) -> Unit,
    onRescan: () -> Unit,
    onOpenGenre: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by rememberSaveable { mutableIntStateOf(SONGS_TAB) }

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Library",
            subtitle = when (songs.size) {
                0 -> "Nothing here yet"
                1 -> "1 song on this phone"
                else -> "${songs.size} songs on this phone"
            },
        )
        if (hiddenDuplicateCount > 0) {
            Text(
                text = if (hiddenDuplicateCount == 1) {
                    "1 duplicate hidden · change it in Settings"
                } else {
                    "$hiddenDuplicateCount duplicates hidden · change it in Settings"
                },
                color = TextSecondary,
                fontSize = 11.sp,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 6.dp),
            )
        }
        PillTabs(
            labels = listOf("Songs", "Albums", "Artists", "Genres", "Folders"),
            selectedIndex = tab,
            onSelect = { tab = it },
        )
        Spacer(Modifier.height(8.dp))

        if (songs.isEmpty()) {
            EmptyState(
                title = "No songs found",
                body = "Nova reads the music the phone already knows about. If you just added files, scan again in a moment.",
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
            SONGS_TAB -> SongsTab(songs, sortOrder, favourites, currentSongId, onPlay, onFavourite, onSortOrder)
            ALBUMS_TAB -> AlbumsTab(albums, currentSongId, onPlay)
            ARTISTS_TAB -> ArtistsTab(artists, currentSongId, onPlay)
            GENRES_TAB -> GenresTab(genres, onOpenGenre)
            else -> FoldersTab(folderTree, hiddenPerFolder, favourites, currentSongId, onPlay, onFavourite)
        }
    }
}

@Composable
private fun SongsTab(
    songs: List<Song>,
    sortOrder: SortOrder,
    favourites: Set<Long>,
    currentSongId: Long?,
    onPlay: (Song, List<Song>) -> Unit,
    onFavourite: (Long) -> Unit,
    onSortOrder: (SortOrder) -> Unit,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize()) {
        SortChips(sortOrder, onSortOrder)

        Box(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalArtworkEnabled provides !listState.isScrollInProgress) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(items = songs, key = { it.id }, contentType = { "song" }) { song ->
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

            if (sortOrder == SortOrder.NAME && songs.size > 30) {
                AlphabetStrip(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .padding(end = 2.dp),
                    onLetter = { letter ->
                        val index = songs.indexOfFirst { song ->
                            val first = song.title.firstOrNull()?.uppercaseChar()
                            when {
                                letter == '#' -> first == null || !first.isLetter()
                                else -> first != null && first >= letter
                            }
                        }
                        if (index >= 0) scope.launch { listState.scrollToItem(index) }
                    },
                )
            }
        }
    }
}

@Composable
private fun SortChips(sortOrder: SortOrder, onSortOrder: (SortOrder) -> Unit) {
    val options = listOf(
        SortOrder.NAME to "Name",
        SortOrder.RECENT to "Recently added",
        SortOrder.DURATION to "Longest",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (order, label) ->
            val selected = order == sortOrder
            Text(
                text = label,
                color = if (selected) TextPrimary else TextSecondary,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) Accent.copy(alpha = 0.25f) else Surface1)
                    .clickable { onSortOrder(order) }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
private fun AlphabetStrip(modifier: Modifier = Modifier, onLetter: (Char) -> Unit) {
    val letters = remember { ('A'..'Z').toList() + '#' }
    var current by remember { mutableIntStateOf(-1) }

    fun letterAt(fraction: Float): Char {
        val index = (fraction * letters.size).toInt().coerceIn(0, letters.lastIndex)
        return letters[index]
    }

    Column(
        modifier = modifier
            .width(26.dp)
            .pointerInput(letters) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        val letter = letterAt(offset.y / size.height.toFloat())
                        current = letters.indexOf(letter)
                        onLetter(letter)
                    },
                    onVerticalDrag = { change, _ ->
                        val letter = letterAt(change.position.y / size.height.toFloat())
                        if (letters.indexOf(letter) != current) {
                            current = letters.indexOf(letter)
                            onLetter(letter)
                        }
                    },
                )
            }
            .pointerInput(letters) {
                detectTapGestures { offset -> onLetter(letterAt(offset.y / size.height.toFloat())) }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        letters.forEach { letter ->
            Text(
                text = letter.toString(),
                color = if (letters.indexOf(letter) == current) Accent else TextSecondary,
                fontSize = 8.sp,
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
            Column(modifier = Modifier.clickable { onPlay(album.songs.first(), album.songs) }) {
                AlbumArt(
                    song = album.songs.first(),
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                    shape = RoundedCornerShape(22.dp),
                    sizePx = 420,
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
                    text = "${album.artist} · ${album.songs.size}",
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
            }
        }
    }
}

@Composable
private fun GenresTab(genres: List<GenreGroup>, onOpenGenre: (String) -> Unit) {
    if (genres.isEmpty()) {
        EmptyState(
            title = "No genres yet",
            body = "Nova reads genre tags from the phone's media index. A file without one is " +
                "filed under Unknown genre.",
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(items = genres, key = { it.name }) { genre ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onOpenGenre(genre.name) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(Surface1),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        tint = Accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = genre.name,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (genre.songs.size == 1) "1 song" else "${genre.songs.size} songs",
                        color = TextSecondary,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun FoldersTab(
    folderTree: FolderNode,
    hiddenPerFolder: Map<String, Int>,
    favourites: Set<Long>,
    currentSongId: Long?,
    onPlay: (Song, List<Song>) -> Unit,
    onFavourite: (Long) -> Unit,
) {
    var currentPath by rememberSaveable { mutableStateOf("") }
    val trail = remember(folderTree, currentPath) { folderTree.findPath(currentPath) ?: listOf(folderTree) }
    val node = trail.last()

    Column(Modifier.fillMaxSize()) {
        if (trail.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = "Up one folder",
                    tint = TextSecondary,
                    modifier = Modifier
                        .size(22.dp)
                        .clickable { currentPath = trail[trail.size - 2].path },
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = trail.drop(1).joinToString(" / ") { it.name },
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        val hiddenInThisFolder = hiddenPerFolder[node.path] ?: 0
        if (hiddenInThisFolder > 0) {
            Text(
                text = if (hiddenInThisFolder == 1) {
                    "1 duplicate copy in this folder is hidden"
                } else {
                    "$hiddenInThisFolder duplicate copies in this folder are hidden"
                },
                color = TextSecondary,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(items = node.folders, key = { "folder-${it.path}" }) { folder ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { currentPath = folder.path }
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Surface1),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = Accent,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = folder.name,
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val hiddenHere = hiddenPerFolder[folder.path] ?: 0
                        Text(
                            text = buildString {
                                append(if (folder.totalSongs == 1) "1 song" else "${folder.totalSongs} songs")
                                if (hiddenHere > 0) {
                                    append(" · ")
                                    append(if (hiddenHere == 1) "1 copy hidden" else "$hiddenHere copies hidden")
                                }
                            },
                            color = TextSecondary,
                            fontSize = 12.sp,
                        )
                    }
                }
            }

            items(items = node.songs, key = { "song-${it.id}" }) { song ->
                SongRow(
                    song = song,
                    isFavourite = favourites.contains(song.id),
                    isCurrent = song.id == currentSongId,
                    onClick = { onPlay(song, node.songs) },
                    onFavourite = { onFavourite(song.id) },
                )
            }
        }
    }
}
