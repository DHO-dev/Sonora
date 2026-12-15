package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.firebase.AiRecommendationService
import com.example.data.firebase.configureAppCheck
import com.example.data.local.LocalMusicLibraryRepository
import com.example.data.local.OfflinePreferences
import com.example.data.local.SonoraDatabase
import com.example.data.remote.DownloadRepository
import com.example.data.remote.MusicCatalogRepository
import com.example.model.Track
import com.example.model.UiState
import com.example.player.PlayerController
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.TastePreferencesSheet
import com.example.ui.screens.FullPlayerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryFilter
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.SearchScreen
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.ui.theme.SonoraIcons
import com.example.ui.theme.SonoraTheme
import com.example.ui.viewmodel.SonoraViewModel
import java.io.File

private object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val LIBRARY = "library"
    const val PLAYLIST_DETAIL = "playlist/{playlistId}"
    fun playlistDetail(id: String) = "playlist/$id"
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize Firebase App Check with launch intent before any UI or ViewModels.
        configureAppCheck(this, intent)

        Coil.setImageLoader {
            ImageLoader.Builder(applicationContext)
                .memoryCache {
                    MemoryCache.Builder(applicationContext)
                        .maxSizePercent(0.20)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(File(applicationContext.cacheDir, "coil_cover_cache"))
                        .maxSizeBytes(50L * 1024L * 1024L)
                        .build()
                }
                .respectCacheHeaders(false)
                .build()
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        setContent {
            SonoraTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    SonoraMainShell()
                }
            }
        }
    }
}

@Composable
private fun SonoraMainShell() {
    val context = LocalContext.current

    val viewModel: SonoraViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val roomDb = SonoraDatabase.getInstance(app)
                val offlinePrefs = OfflinePreferences(app)
                val libraryRepo = LocalMusicLibraryRepository(roomDb.libraryDao(), offlinePrefs)
                val catalogRepo = MusicCatalogRepository(cacheDir = app.cacheDir)
                val downloadRepo = DownloadRepository(app, roomDb.downloadedTrackDao())
                val aiService = AiRecommendationService()
                val playerController = PlayerController(
                    context = app,
                    downloadRepository = downloadRepo,
                    onTrackStarted = {},
                )
                SonoraViewModel(
                    libraryRepository = libraryRepo,
                    catalogRepository = catalogRepo,
                    downloadRepository = downloadRepo,
                    aiRecommendationService = aiService,
                    offlinePreferences = offlinePrefs,
                    playerController = playerController,
                )
            }
        }
    )

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {},
    )

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.toastMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val favoriteGenres by viewModel.favoriteGenres.collectAsStateWithLifecycle()
    val playlistsState by viewModel.playlistsState.collectAsStateWithLifecycle()
    val likedTracks by viewModel.likedTracks.collectAsStateWithLifecycle()
    val likedTrackIds by viewModel.likedTrackIds.collectAsStateWithLifecycle()
    val downloadedTracks by viewModel.downloadedTracks.collectAsStateWithLifecycle()
    val totalDownloadedBytes by viewModel.totalDownloadedBytes.collectAsStateWithLifecycle()
    val offlineModeEnabled by viewModel.offlineModeEnabled.collectAsStateWithLifecycle()
    val activeDownloads by viewModel.activeDownloads.collectAsStateWithLifecycle()
    val recommendedMixesState by viewModel.recommendedMixesState.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()
    val trendingTracksState by viewModel.trendingTracksState.collectAsStateWithLifecycle()
    val selectedHomeGenre by viewModel.selectedHomeGenre.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchTracksState by viewModel.searchTracksState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()

    var libraryFilter by remember { mutableStateOf(LibraryFilter.PLAYLISTS) }
    var isFullPlayerVisible by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var pendingTrackForPlaylist by remember { mutableStateOf<Track?>(null) }
    var pendingInitialTrackForNewPlaylist by remember { mutableStateOf<Track?>(null) }
    var showTasteEditorSheet by remember { mutableStateOf(false) }

    val tabs = remember {
        listOf(
            NavTab(Routes.HOME, "Accueil", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
            NavTab(Routes.SEARCH, "Rechercher", Icons.Filled.Search, Icons.Outlined.Search, "nav_search"),
            NavTab(Routes.LIBRARY, "Bibliothèque", SonoraIcons.LibraryMusicFilled, SonoraIcons.LibraryMusicOutlined, "nav_library"),
        )
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 680.dp

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = if (playerState.currentTrack != null) 72.dp else 8.dp),
                    )
                },
                bottomBar = {
                    if (!isWideScreen) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
                        ) {
                            if (playerState.currentTrack != null) {
                                MiniPlayerBar(
                                    playerState = playerState,
                                    isLiked = playerState.currentTrack?.id in likedTrackIds,
                                    onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                                    onNext = { viewModel.playerController.skipNext() },
                                    onToggleLike = {
                                        playerState.currentTrack?.let { viewModel.toggleLike(it) }
                                    },
                                    onOpenFullPlayer = { isFullPlayerVisible = true },
                                )
                            }
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                windowInsets = WindowInsets.navigationBars,
                            ) {
                                tabs.forEach { tab ->
                                    val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                        modifier = Modifier.testTag(tab.testTag),
                                    )
                                }
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (isWideScreen) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding(),
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    ),
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .statusBarsPadding(),
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.HOME,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            composable(Routes.HOME) {
                                HomeScreen(
                                    offlineModeEnabled = offlineModeEnabled,
                                    likedTracksCount = likedTracks.size,
                                    downloadedTracks = downloadedTracks,
                                    playlistsState = playlistsState,
                                    recommendedMixesState = recommendedMixesState,
                                    recentHistory = recentHistory,
                                    trendingTracksState = trendingTracksState,
                                    selectedGenre = selectedHomeGenre,
                                    likedTrackIds = likedTrackIds,
                                    activeDownloads = activeDownloads,
                                    playerState = playerState,
                                    onGenreSelected = { viewModel.loadTrending(it) },
                                    onRefreshMixes = { viewModel.refreshAiRecommendations() },
                                    onOpenTasteEditor = { showTasteEditorSheet = true },
                                    onPlayTrack = { track, queue -> viewModel.playTrack(track, queue) },
                                    onToggleLike = { viewModel.toggleLike(it) },
                                    onDownloadTrack = { viewModel.downloadTrack(it) },
                                    onDownloadMix = { viewModel.downloadPlaylist(it) },
                                    onAddToPlaylist = { pendingTrackForPlaylist = it },
                                    onOpenPlaylist = { pid ->
                                        navController.navigate(Routes.playlistDetail(pid))
                                    },
                                    onOpenLikedTab = {
                                        libraryFilter = LibraryFilter.LIKED
                                        navigateToTab(Routes.LIBRARY)
                                    },
                                    onOpenDownloadsTab = {
                                        libraryFilter = LibraryFilter.DOWNLOADS
                                        navigateToTab(Routes.LIBRARY)
                                    },
                                )
                            }

                            composable(Routes.SEARCH) {
                                SearchScreen(
                                    query = searchQuery,
                                    searchResultsState = searchTracksState,
                                    likedTrackIds = likedTrackIds,
                                    activeDownloads = activeDownloads,
                                    playerState = playerState,
                                    onQueryChange = { viewModel.updateSearchQuery(it) },
                                    onSearchSubmit = { viewModel.executeSearch(it) },
                                    onPlayTrack = { track, queue -> viewModel.playTrack(track, queue) },
                                    onToggleLike = { viewModel.toggleLike(it) },
                                    onDownloadTrack = { viewModel.downloadTrack(it) },
                                    onAddToPlaylist = { pendingTrackForPlaylist = it },
                                )
                            }

                            composable(Routes.LIBRARY) {
                                LibraryScreen(
                                    selectedFilter = libraryFilter,
                                    offlineModeEnabled = offlineModeEnabled,
                                    playlistsState = playlistsState,
                                    likedTracks = likedTracks,
                                    downloadedTracks = downloadedTracks,
                                    totalDownloadedBytes = totalDownloadedBytes,
                                    likedTrackIds = likedTrackIds,
                                    activeDownloads = activeDownloads,
                                    playerState = playerState,
                                    onSelectFilter = { libraryFilter = it },
                                    onToggleOfflineMode = { viewModel.setOfflineMode(it) },
                                    onCreatePlaylistClick = {
                                        pendingInitialTrackForNewPlaylist = null
                                        showCreatePlaylistDialog = true
                                    },
                                    onOpenPlaylist = { pid ->
                                        navController.navigate(Routes.playlistDetail(pid))
                                    },
                                    onDeletePlaylist = { viewModel.deletePlaylist(it) },
                                    onPlayTrack = { track, queue -> viewModel.playTrack(track, queue) },
                                    onToggleLike = { viewModel.toggleLike(it) },
                                    onDownloadTrack = { viewModel.downloadTrack(it) },
                                    onRemoveDownload = { viewModel.removeDownload(it) },
                                    onDownloadAllLiked = { viewModel.downloadPlaylist(likedTracks) },
                                    onAddToPlaylist = { pendingTrackForPlaylist = it },
                                )
                            }

                            composable(
                                route = Routes.PLAYLIST_DETAIL,
                                arguments = listOf(navArgument("playlistId") { type = NavType.StringType }),
                            ) { entry ->
                                val playlistId = entry.arguments?.getString("playlistId").orEmpty()
                                val playlist = (playlistsState as? UiState.Success)?.data
                                    ?.firstOrNull { it.id == playlistId }
                                val tracksState by remember(playlistId) {
                                    viewModel.observePlaylistTracks(playlistId)
                                }.collectAsStateWithLifecycle(initialValue = UiState.Loading)

                                PlaylistDetailScreen(
                                    playlist = playlist,
                                    tracksState = tracksState,
                                    likedTrackIds = likedTrackIds,
                                    activeDownloads = activeDownloads,
                                    playerState = playerState,
                                    onBack = { navController.popBackStack() },
                                    onRenamePlaylist = { name, desc ->
                                        viewModel.renamePlaylist(playlistId, name, desc)
                                    },
                                    onDeletePlaylist = { viewModel.deletePlaylist(playlistId) },
                                    onPlayTrack = { track, queue -> viewModel.playTrack(track, queue) },
                                    onShufflePlay = { tracks ->
                                        val shuffled = tracks.shuffled()
                                        shuffled.firstOrNull()?.let { viewModel.playTrack(it, shuffled) }
                                    },
                                    onDownloadAll = { viewModel.downloadPlaylist(it) },
                                    onToggleLike = { viewModel.toggleLike(it) },
                                    onDownloadTrack = { viewModel.downloadTrack(it) },
                                    onRemoveTrackFromPlaylist = { trackId ->
                                        viewModel.removeTrackFromPlaylist(playlistId, trackId)
                                    },
                                )
                            }
                        }

                        if (isWideScreen && playerState.currentTrack != null) {
                            MiniPlayerBar(
                                playerState = playerState,
                                isLiked = playerState.currentTrack?.id in likedTrackIds,
                                onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                                onNext = { viewModel.playerController.skipNext() },
                                onToggleLike = {
                                    playerState.currentTrack?.let { viewModel.toggleLike(it) }
                                },
                                onOpenFullPlayer = { isFullPlayerVisible = true },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 12.dp),
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isFullPlayerVisible && playerState.currentTrack != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                val activeTrack = playerState.currentTrack
                if (activeTrack != null) {
                    FullPlayerScreen(
                        playerState = playerState,
                        isLiked = activeTrack.id in likedTrackIds,
                        downloadProgress = activeDownloads[activeTrack.id],
                        onCollapse = { isFullPlayerVisible = false },
                        onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                        onNext = { viewModel.playerController.skipNext() },
                        onPrevious = { viewModel.playerController.skipPrevious() },
                        onSeekTo = { viewModel.playerController.seekTo(it) },
                        onToggleShuffle = { viewModel.playerController.toggleShuffle() },
                        onCycleRepeat = { viewModel.playerController.cycleRepeatMode() },
                        onToggleLike = { viewModel.toggleLike(it) },
                        onDownloadTrack = { viewModel.downloadTrack(it) },
                        onAddToPlaylist = { pendingTrackForPlaylist = it },
                        onSelectQueueTrack = { viewModel.playTrack(it, playerState.queue) },
                    )
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onDismiss = {
                showCreatePlaylistDialog = false
                pendingInitialTrackForNewPlaylist = null
            },
            onConfirm = { name, desc ->
                showCreatePlaylistDialog = false
                viewModel.createPlaylist(name, desc, pendingInitialTrackForNewPlaylist)
                pendingInitialTrackForNewPlaylist = null
            },
        )
    }

    pendingTrackForPlaylist?.let { targetTrack ->
        val playlists = (playlistsState as? UiState.Success)?.data.orEmpty()
        AddToPlaylistSheet(
            track = targetTrack,
            playlists = playlists,
            onDismiss = { pendingTrackForPlaylist = null },
            onSelectPlaylist = { playlist ->
                pendingTrackForPlaylist = null
                viewModel.addTrackToPlaylist(playlist.id, playlist.name, targetTrack)
            },
            onCreateNewPlaylist = {
                pendingInitialTrackForNewPlaylist = targetTrack
                pendingTrackForPlaylist = null
                showCreatePlaylistDialog = true
            },
        )
    }

    if (showTasteEditorSheet) {
        TastePreferencesSheet(
            currentGenres = favoriteGenres,
            onDismiss = { showTasteEditorSheet = false },
            onSave = { updated ->
                showTasteEditorSheet = false
                viewModel.updateFavoriteGenres(updated)
            },
        )
    }
}
