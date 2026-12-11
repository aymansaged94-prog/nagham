package com.saged.nagham.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.saged.nagham.ui.components.MiniPlayer
import com.saged.nagham.ui.screens.FavouritesScreen
import com.saged.nagham.ui.screens.LibraryScreen
import com.saged.nagham.ui.screens.NowPlayingScreen
import com.saged.nagham.ui.screens.SearchScreen
import com.saged.nagham.ui.screens.SettingsScreen
import com.saged.nagham.ui.theme.Accent
import com.saged.nagham.ui.theme.Ink
import com.saged.nagham.ui.theme.TextSecondary

/** Screen names, in one place so the navigation code stays readable. */
object Routes {
    const val LIBRARY = "library"
    const val SEARCH = "search"
    const val FAVOURITES = "favourites"
    const val SETTINGS = "settings"
    const val PLAYER = "player"
}

private data class TabItem(val route: String, val label: String, val icon: ImageVector)

@Composable
fun NaghamApp(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val songs by viewModel.songs.collectAsStateWithLifecycle()
    val sortedSongs by viewModel.sortedSongs.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val folderTree by viewModel.folderTree.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val hideDuplicates by viewModel.hideDuplicates.collectAsStateWithLifecycle()
    val hiddenDuplicateCount by viewModel.hiddenDuplicateCount.collectAsStateWithLifecycle()
    val hiddenPerFolder by viewModel.hiddenPerFolder.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val sleepRemainingMs by viewModel.sleepRemainingMs.collectAsStateWithLifecycle()
    val favourites by viewModel.favourites.collectAsStateWithLifecycle()
    val playlist by viewModel.playlist.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

    // Music can arrive while the app is open (a download finishing, a new file
    // copied over). Re-reading the library on every return keeps the list honest.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message -> snackbarHostState.showSnackbar(message) }
    }

    val openPlayer: () -> Unit = { navController.navigate(Routes.PLAYER) }
    val selectTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = Ink,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Top,
        ),
        bottomBar = {
            if (currentRoute != Routes.PLAYER) {
                Column(Modifier.navigationBarsPadding()) {
                    MiniPlayer(
                        state = playerState,
                        onOpen = openPlayer,
                        onTogglePlay = { viewModel.togglePlayPause() },
                        onNext = { viewModel.next() },
                    )
                    BottomBar(currentRoute = currentRoute, onSelect = selectTab)
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.LIBRARY,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Routes.LIBRARY) {
                LibraryScreen(
                    songs = sortedSongs,
                    albums = albums,
                    artists = artists,
                    folderTree = folderTree,
                    sortOrder = sortOrder,
                    hiddenDuplicateCount = hiddenDuplicateCount,
                    hiddenPerFolder = hiddenPerFolder,
                    favourites = favourites,
                    currentSongId = playerState.song?.id,
                    isLoading = isLoading,
                    onPlay = { song, list ->
                        viewModel.play(song, list)
                        openPlayer()
                    },
                    onFavourite = { viewModel.toggleFavourite(it) },
                    onSortOrder = { viewModel.setSortOrder(it) },
                    onRescan = { viewModel.refresh(force = true) },
                )
            }
            composable(Routes.SEARCH) {
                SearchScreen(
                    results = searchResults,
                    query = query,
                    onQuery = { viewModel.setQuery(it) },
                    favourites = favourites,
                    currentSongId = playerState.song?.id,
                    onPlay = { song, list ->
                        viewModel.play(song, list)
                        openPlayer()
                    },
                    onFavourite = { viewModel.toggleFavourite(it) },
                )
            }
            composable(Routes.FAVOURITES) {
                FavouritesScreen(
                    songs = songs,
                    favourites = favourites,
                    playlist = playlist,
                    currentSongId = playerState.song?.id,
                    onPlay = { song, list ->
                        viewModel.play(song, list)
                        openPlayer()
                    },
                    onFavourite = { viewModel.toggleFavourite(it) },
                    onRemoveFromPlaylist = { viewModel.removeFromPlaylist(it) },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    songCount = sortedSongs.size,
                    albumCount = albums.size,
                    artistCount = artists.size,
                    favouriteCount = favourites.size,
                    hiddenDuplicateCount = hiddenDuplicateCount,
                    hideDuplicates = hideDuplicates,
                    isLoading = isLoading,
                    onRescan = { viewModel.refresh(force = true) },
                    onToggleDuplicates = { viewModel.setHideDuplicates(it) },
                )
            }
            composable(Routes.PLAYER) {
                NowPlayingScreen(
                    state = playerState,
                    isFavourite = playerState.song?.let { favourites.contains(it.id) } == true,
                    onClose = { navController.popBackStack() },
                    onTogglePlay = { viewModel.togglePlayPause() },
                    onNext = { viewModel.next() },
                    onPrevious = { viewModel.previous() },
                    onSeek = { viewModel.seekTo(it) },
                    onToggleShuffle = { viewModel.toggleShuffle() },
                    onCycleRepeat = { viewModel.cycleRepeat() },
                    onToggleFavourite = { playerState.song?.let { viewModel.toggleFavourite(it.id) } },
                    onAddToPlaylist = { playerState.song?.let { viewModel.addToPlaylist(it.id) } },
                    sleepRemainingMs = sleepRemainingMs,
                    onStartSleepTimer = { viewModel.startSleepTimer(it) },
                    onCancelSleepTimer = { viewModel.cancelSleepTimer() },
                )
            }
        }
    }
}

@Composable
private fun BottomBar(currentRoute: String?, onSelect: (String) -> Unit) {
    val tabs = listOf(
        TabItem(Routes.LIBRARY, "Library", Icons.Rounded.LibraryMusic),
        TabItem(Routes.SEARCH, "Search", Icons.Rounded.Search),
        TabItem(Routes.FAVOURITES, "Liked", Icons.Rounded.Favorite),
        TabItem(Routes.SETTINGS, "Settings", Icons.Rounded.Settings),
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { tab ->
            val selected = currentRoute == tab.route
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelect(tab.route) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = if (selected) Accent else TextSecondary,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = tab.label,
                    color = if (selected) Accent else TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}
