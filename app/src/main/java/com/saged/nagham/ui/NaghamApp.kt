package com.saged.nagham.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.saged.nagham.ui.components.GlassSurface
import com.saged.nagham.ui.components.MiniPlayer
import com.saged.nagham.ui.components.NaghamMotion
import com.saged.nagham.ui.components.motionMs
import com.saged.nagham.ui.components.rememberReducedMotion
import com.saged.nagham.ui.screens.FavouritesScreen
import com.saged.nagham.ui.screens.HistoryScreen
import com.saged.nagham.ui.screens.HomeScreen
import com.saged.nagham.ui.screens.LibraryScreen
import com.saged.nagham.ui.screens.NowPlayingScreen
import com.saged.nagham.ui.screens.QueueScreen
import com.saged.nagham.ui.screens.SearchScreen
import com.saged.nagham.ui.screens.SettingsScreen
import com.saged.nagham.ui.theme.Accent
import com.saged.nagham.ui.theme.Ink
import com.saged.nagham.ui.theme.TextSecondary
import kotlin.math.roundToInt

/** Screen names, in one place so the navigation code stays readable. */
object Routes {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val SEARCH = "search"
    const val FAVOURITES = "favourites"
    const val SETTINGS = "settings"
    const val PLAYER = "player"
    const val QUEUE = "queue"
    const val HISTORY = "history"
}

private data class TabItem(val route: String, val label: String, val icon: ImageVector)

/** A cover that is flying from a card into the player. */
private data class ArtworkMorph(val song: Song, val from: Rect)

/** The profile shown at the top of Home until Settings can edit it. */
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

    var morph by remember { mutableStateOf<ArtworkMorph?>(null) }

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

    val showChrome = currentRoute != Routes.PLAYER && currentRoute != Routes.QUEUE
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
                            MiniPlayer(
                                state = playerState,
                                onOpen = openPlayer,
                                onTogglePlay = { viewModel.togglePlayPause() },
                                onNext = { viewModel.next() },
                            )
                        }
                        BottomBar(
                            currentRoute = currentRoute,
                            reduceMotion = reduceMotion,
                            onSelect = selectTab,
                        )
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
                exitTransition = {
                    fadeOut(tween(quick))
                },
                popEnterTransition = {
                    fadeIn(tween(quick))
                },
                popExitTransition = {
                    slideOutHorizontally(tween(motion)) { width -> width / 8 } + fadeOut(tween(motion))
                },
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        displayName = DEFAULT_NAME,
                        handle = DEFAULT_HANDLE,
                        recentPlays = recentPlays,
                        songs = sortedSongs,
                        favourites = favourites,
                        playerState = playerState,
                        onOpenQueue = { navController.navigate(Routes.QUEUE) },
                        onOpenSearch = { navController.navigate(Routes.SEARCH) },
                        onOpenSettings = { selectTab(Routes.SETTINGS) },
                        onOpenHistory = { selectTab(Routes.HISTORY) },
                        onOpenFavourites = { selectTab(Routes.FAVOURITES) },
                        onOpenNowPlaying = openPlayer,
                        onPlay = { song, list, bounds ->
                            if (bounds != null) morph = ArtworkMorph(song, bounds)
                            viewModel.play(song, list)
                            navController.navigate(Routes.PLAYER)
                        },
                        onShuffleAll = {
                            viewModel.playShuffled(sortedSongs)
                            navController.navigate(Routes.PLAYER)
                        },
                    )
                }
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
 * The cover flying from the card it was tapped on into the player.
 *
 * A dark curtain hides the player underneath while it travels, then fades as
 * the cover lands on the player's own artwork, which sits exactly where this
 * animation ends, so the hand-over is invisible at the last frame.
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
        val topPx = with(density) { (topInset + 68.dp).toPx() }
        val sidePx = with(density) { 24.dp.toPx() }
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

        Box(
            Modifier
                .fillMaxSize()
                .background(Ink.copy(alpha = 1f - curtain)),
        )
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
                shape = RoundedCornerShape(lerp(26f, 28f, p).dp),
                sizePx = 900,
            )
        }
    }
}

@Composable
private fun BottomBar(currentRoute: String?, reduceMotion: Boolean, onSelect: (String) -> Unit) {
    val tabs = listOf(
        TabItem(Routes.HOME, "Home", Icons.Rounded.Home),
        TabItem(Routes.LIBRARY, "Library", Icons.Rounded.LibraryMusic),
        TabItem(Routes.PLAYER, "Playing", Icons.Rounded.PlayArrow),
        TabItem(Routes.HISTORY, "History", Icons.Rounded.History),
        TabItem(Routes.SETTINGS, "Profile", Icons.Rounded.Person),
    )
    val duration = motionMs(NaghamMotion.BASE, reduceMotion)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            blurRadius = 22.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val glow by animateFloatAsState(
                        targetValue = if (selected) 1f else 0f,
                        animationSpec = tween(duration),
                        label = "tabGlow",
                    )
                    val tint by animateColorAsState(
                        targetValue = if (selected) Accent else TextSecondary,
                        animationSpec = tween(duration),
                        label = "tabTint",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Accent.copy(alpha = 0.16f * glow))
                            .clickable { onSelect(tab.route) }
                            .padding(vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            color = tint,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}
