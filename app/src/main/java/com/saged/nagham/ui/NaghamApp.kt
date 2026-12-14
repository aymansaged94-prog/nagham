package com.saged.nagham.ui

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.saged.nagham.data.Song
import com.saged.nagham.ui.components.AlbumArt
import com.saged.nagham.ui.components.MiniPlayerBar
import com.saged.nagham.ui.components.NaghamMotion
import com.saged.nagham.ui.components.motionMs
import com.saged.nagham.ui.components.rememberReducedMotion
import com.saged.nagham.ui.screens.EqualizerScreen
import com.saged.nagham.ui.screens.FavouritesScreen
import com.saged.nagham.ui.screens.GenreDetailScreen
import com.saged.nagham.ui.screens.GenresScreen
import com.saged.nagham.ui.screens.HistoryScreen
import com.saged.nagham.ui.screens.HomeScreen
import com.saged.nagham.ui.screens.LibraryScreen
import com.saged.nagham.ui.screens.LyricsScreen
import com.saged.nagham.ui.screens.NowPlayingScreen
import com.saged.nagham.ui.screens.PlaybackSettingsScreen
import com.saged.nagham.ui.screens.ProfileScreen
import com.saged.nagham.ui.screens.QueueScreen
import com.saged.nagham.ui.screens.SearchScreen
import com.saged.nagham.ui.screens.SettingsScreen
import com.saged.nagham.ui.theme.Accent
import com.saged.nagham.ui.theme.Ink
import com.saged.nagham.ui.theme.TextPrimary
import com.saged.nagham.ui.theme.TextSecondary
import kotlin.math.roundToInt

/** Screen names, in one place so the navigation code stays readable. */
object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val LIBRARY = "library"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"
    const val PLAYER = "player"
    const val QUEUE = "queue"
    const val LYRICS = "lyrics"
    const val EQUALIZER = "equalizer"
    const val PLAYBACK = "playback"
    const val GENRES = "genres"
    const val GENRE = "genre/{genre}"

    fun genre(name: String): String = "genre/" + Uri.encode(name)
}

private data class TabItem(val route: String, val label: String, val icon: ImageVector)

/** A cover that is flying from a card into the player. */
private data class ArtworkMorph(val song: Song, val from: Rect)

/** The profile shown at the top of Home until accounts exist. */
private const val DEFAULT_NAME = "Ayman"
private const val DEFAULT_HANDLE = "@aymansaged94"

@Composable
fun NaghamApp(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val reduceMotion = rememberReducedMotion()

    val sortedSongs by viewModel.sortedSongs.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val genres by viewModel.genres.collectAsStateWithLifecycle()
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
    val recentPlays by viewModel.recentPlays.collectAsStateWithLifecycle()
    val queue by viewModel.queue.collectAsStateWithLifecycle()
    val queueIndex by viewModel.queueIndex.collectAsStateWithLifecycle()
    val equalizer by viewModel.equalizer.collectAsStateWithLifecycle()
    val playbackPreferences by viewModel.playbackPreferences.collectAsStateWithLifecycle()
    val lyricsState by viewModel.lyrics.collectAsStateWithLifecycle()
    val customerId by viewModel.customerId.collectAsStateWithLifecycle()

    var morph by remember { mutableStateOf<ArtworkMorph?>(null) }

    LaunchedEffect(Unit) { viewModel.ensureCustomerId() }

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

    LaunchedEffect(currentRoute) {
        if (currentRoute != Routes.PLAYER) morph = null
    }

    val openPlayer: () -> Unit = { navController.navigate(Routes.PLAYER) }
    val selectTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val tabRoutes = setOf(
        Routes.HOME,
        Routes.SEARCH,
        Routes.LIBRARY,
        Routes.PROFILE,
        Routes.SETTINGS,
    )
    val showChrome = currentRoute == null || currentRoute in tabRoutes
    val motion = motionMs(NaghamMotion.BASE, reduceMotion)
    val quick = motionMs(NaghamMotion.FAST, reduceMotion)

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Ink,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Horizontal + WindowInsetsSides.Top,
            ),
            bottomBar = {
                if (showChrome) {
                    Column(Modifier.navigationBarsPadding()) {
                        AnimatedVisibility(
                            visible = playerState.song != null,
                            enter = slideInVertically(tween(motion)) { height -> height } + fadeIn(tween(motion)),
                            exit = slideOutVertically(tween(quick)) { height -> height } + fadeOut(tween(quick)),
                        ) {
                            MiniPlayerBar(
                                state = playerState,
                                onOpen = openPlayer,
                                onTogglePlay = { viewModel.togglePlayPause() },
                            )
                        }
                        NovaBottomBar(currentRoute = currentRoute, onSelect = selectTab)
                    }
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier.padding(innerPadding),
                enterTransition = {
                    val route = targetState.destination.route
                    if (route == Routes.PLAYER || initialState.destination.route == Routes.PLAYER) {
                        fadeIn(tween(quick))
                    } else {
                        slideInHorizontally(tween(motion)) { width -> width / 8 } + fadeIn(tween(motion))
                    }
                },
                exitTransition = { fadeOut(tween(quick)) },
                popEnterTransition = { fadeIn(tween(quick)) },
                popExitTransition = {
                    slideOutHorizontally(tween(motion)) { width -> width / 8 } + fadeOut(tween(motion))
                },
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        displayName = DEFAULT_NAME,
                        handle = DEFAULT_HANDLE,
                        songs = sortedSongs,
                        albums = albums,
                        artists = artists,
                        recentPlays = recentPlays,
                        favourites = favourites,
                        playerState = playerState,
                        onOpenSettings = { selectTab(Routes.SETTINGS) },
                        onPlay = { song, list, ->
                            viewModel.play(song, list)
                            openPlayer()
                        },
                        onOpenArtist = { selectTab(Routes.LIBRARY) },
                        onOpenLibrary = { selectTab(Routes.LIBRARY) },
                        onOpenFavourites = { navController.navigate(Routes.FAVOURITES) },
                        onOpenRecent = { navController.navigate(Routes.HISTORY) },
                        onPlayPauseCurrent = { viewModel.togglePlayPause() },
                        onShuffleAll = {
                            viewModel.playShuffled(sortedSongs)
                            openPlayer()
                        },
                    )
                }
                composable(Routes.LIBRARY) {
                    LibraryScreen(
                        songs = sortedSongs,
                        albums = albums,
                        artists = artists,
                        genres = genres,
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
                        onOpenGenre = { name -> navController.navigate(Routes.genre(name)) },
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
                composable(Routes.PROFILE) {
                    ProfileScreen(
                        displayName = DEFAULT_NAME,
                        handle = DEFAULT_HANDLE,
                        customerId = customerId,
                        songCount = sortedSongs.size,
                        albumCount = albums.size,
                        artistCount = artists.size,
                        onOpenPlayback = { navController.navigate(Routes.PLAYBACK) },
                        onOpenSettings = { selectTab(Routes.SETTINGS) },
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
                        equalizerEnabled = equalizer.enabled,
                        equalizerAttached = equalizer.attached,
                        onRescan = { viewModel.refresh(force = true) },
                        onToggleDuplicates = { viewModel.setHideDuplicates(it) },
                        onOpenEqualizer = { navController.navigate(Routes.EQUALIZER) },
                        onOpenPlayback = { navController.navigate(Routes.PLAYBACK) },
                        onOpenLibrary = { selectTab(Routes.LIBRARY) },
                    )
                }
                composable(Routes.FAVOURITES) {
                    FavouritesScreen(
                        songs = sortedSongs,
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
                composable(Routes.HISTORY) {
                    HistoryScreen(
                        recentPlays = recentPlays,
                        favourites = favourites,
                        currentSongId = playerState.song?.id,
                        onBack = { navController.popBackStack() },
                        onPlay = { song, list ->
                            viewModel.play(song, list)
                            openPlayer()
                        },
                        onFavourite = { viewModel.toggleFavourite(it) },
                    )
                }
                composable(Routes.QUEUE) {
                    QueueScreen(
                        queue = queue,
                        currentIndex = queueIndex,
                        shuffle = playerState.shuffle,
                        onBack = { navController.popBackStack() },
                        onJump = { viewModel.jumpToQueueIndex(it) },
                        onToggleShuffle = { viewModel.toggleShuffle() },
                    )
                }
                composable(Routes.GENRES) {
                    GenresScreen(
                        genres = genres,
                        onBack = { navController.popBackStack() },
                        onOpenGenre = { name -> navController.navigate(Routes.genre(name)) },
                    )
                }
                composable(Routes.GENRE) { entry ->
                    val name = Uri.decode(entry.arguments?.getString("genre").orEmpty())
                    val songs = genres.firstOrNull { it.name == name }?.songs.orEmpty()
                    GenreDetailScreen(
                        genre = name,
                        songs = songs,
                        currentSongId = playerState.song?.id,
                        onBack = { navController.popBackStack() },
                        onPlay = { song, list ->
                            viewModel.play(song, list)
                            openPlayer()
                        },
                    )
                }
                composable(Routes.EQUALIZER) {
                    EqualizerScreen(
                        state = equalizer,
                        onBack = { navController.popBackStack() },
                        onEnabled = { viewModel.setEqualizerEnabled(it) },
                        onPreset = { viewModel.setEqualizerPreset(it) },
                        onBand = { band, level -> viewModel.setEqualizerBand(band, level) },
                        onBassBoost = { viewModel.setBassBoost(it) },
                    )
                }
                composable(Routes.PLAYBACK) {
                    PlaybackSettingsScreen(
                        preferences = playbackPreferences,
                        onBack = { navController.popBackStack() },
                        onOfflineMode = { viewModel.setOfflineMode(it) },
                        onGapless = { viewModel.setGapless(it) },
                        onAutoplay = { viewModel.setAutoplay(it) },
                        onHideUnplayable = { viewModel.setHideUnplayable(it) },
                        onNormalize = { viewModel.setNormalizeVolume(it) },
                        onVolumeLevel = { viewModel.setVolumeLevel(it) },
                    )
                }
                composable(Routes.LYRICS) {
                    LyricsScreen(
                        state = playerState,
                        lyricsState = lyricsState,
                        onBack = { navController.popBackStack() },
                        onTogglePlay = { viewModel.togglePlayPause() },
                        onOpenPlayer = { navController.popBackStack() },
                    )
                }
                composable(Routes.PLAYER) {
                    NowPlayingScreen(
                        state = playerState,
                        isFavourite = playerState.song?.let { favourites.contains(it.id) } == true,
                        library = sortedSongs,
                        playlistSongs = playlist,
                        lyricsState = lyricsState,
                        sleepRemainingMs = sleepRemainingMs,
                        onClose = { navController.popBackStack() },
                        onTogglePlay = { viewModel.togglePlayPause() },
                        onNext = { viewModel.next() },
                        onPrevious = { viewModel.previous() },
                        onSeek = { viewModel.seekTo(it) },
                        onToggleShuffle = { viewModel.toggleShuffle() },
                        onCycleRepeat = { viewModel.cycleRepeat() },
                        onToggleFavourite = { playerState.song?.let { viewModel.toggleFavourite(it.id) } },
                        onOpenEqualizer = { navController.navigate(Routes.EQUALIZER) },
                        onOpenQueue = { navController.navigate(Routes.QUEUE) },
                        onOpenLyrics = { navController.navigate(Routes.LYRICS) },
                        onStartSleepTimer = { viewModel.startSleepTimer(it) },
                        onCancelSleepTimer = { viewModel.cancelSleepTimer() },
                        onPlaySong = { song, list -> viewModel.play(song, list) },
                        onOpenArtist = { selectTab(Routes.LIBRARY) },
                    )
                }
            }
        }

        morph?.let { active ->
            ArtworkMorphOverlay(
                song = active.song,
                from = active.from,
                reduceMotion = reduceMotion,
                onDone = { morph = null },
            )
        }
    }
}

/**
 * The five tabs, with the dot under the active one doing the work instead of a
 * filled pill: quieter, and it leaves the bar looking like part of the background.
 */
@Composable
private fun NovaBottomBar(currentRoute: String?, onSelect: (String) -> Unit) {
    val tabs = listOf(
        TabItem(Routes.HOME, "Home", Icons.Rounded.Home),
        TabItem(Routes.SEARCH, "Search", Icons.Rounded.Search),
        TabItem(Routes.LIBRARY, "Library", Icons.Rounded.LibraryMusic),
        TabItem(Routes.PROFILE, "Profile", Icons.Rounded.Person),
        TabItem(Routes.SETTINGS, "Settings", Icons.Rounded.Settings),
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Ink.copy(alpha = 0.94f))
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        tabs.forEach { tab ->
            val selected = currentRoute == tab.route
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelect(tab.route) }
                    .padding(vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = if (selected) TextPrimary else TextSecondary,
                    modifier = Modifier.size(21.dp),
                )
                Spacer(Modifier.height(5.dp))
                Box(
                    Modifier
                        .size(width = if (selected) 16.dp else 4.dp, height = 3.dp)
                        .clip(CircleShape)
                        .background(if (selected) Accent else Color.Transparent),
                )
            }
        }
    }
}

/**
 * The cover flying from the card it was tapped on into the player.
 *
 * A dark curtain hides the player underneath while it travels, then fades as the
 * cover lands on the player's own artwork, which sits exactly where this animation
 * ends, so the hand-over is invisible at the last frame.
 */
@Composable
private fun ArtworkMorphOverlay(
    song: Song,
    from: Rect,
    reduceMotion: Boolean,
    onDone: () -> Unit,
) {
    val density = LocalDensity.current
    val progress = remember { Animatable(0f) }
    val duration = motionMs(NaghamMotion.SLOW, reduceMotion)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val widthPx = with(density) { maxWidth.toPx() }
        val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val topPx = with(density) { (topInset + 96.dp).toPx() }
        val sidePx = with(density) { 22.dp.toPx() }
        val side = (widthPx - sidePx * 2f).coerceAtLeast(1f)
        val target = Rect(sidePx, topPx, sidePx + side, topPx + side)

        LaunchedEffect(song.id) {
            progress.animateTo(1f, tween(duration, easing = FastOutSlowInEasing))
            onDone()
        }

        val p = progress.value
        val rect = Rect(
            left = lerp(from.left, target.left, p),
            top = lerp(from.top, target.top, p),
            right = lerp(from.right, target.right, p),
            bottom = lerp(from.bottom, target.bottom, p),
        )
        val curtain = ((p - 0.5f) / 0.5f).coerceIn(0f, 1f)

        Box(Modifier.fillMaxSize().background(Ink.copy(alpha = 1f - curtain)))
        Box(
            modifier = Modifier
                .offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
                .size(
                    width = with(density) { rect.width.toDp() },
                    height = with(density) { rect.height.toDp() },
                ),
        ) {
            AlbumArt(
                song = song,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(lerp(22f, 24f, p).dp),
                sizePx = 900,
            )
        }
    }
}
