package com.kurovid.player

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.documentfile.provider.DocumentFile
import coil.imageLoader
import com.kurovid.player.data.AppLanguage
import com.kurovid.player.data.BottomTab
import com.kurovid.player.data.FormatUtils
import com.kurovid.player.data.VideoItem
import com.kurovid.player.ui.components.KuroIconButton
import com.kurovid.player.ui.components.KuroIntroOverlay
import com.kurovid.player.ui.components.KuroMorphIcon
import com.kurovid.player.ui.components.KuroVidWordmark
import com.kurovid.player.ui.components.FloatingYouTubeMiniPlayer
import com.kurovid.player.ui.components.PlaylistPickerSheet
import com.kurovid.player.ui.components.SortSheet
import com.kurovid.player.ui.components.VideoInfoDialog
import com.kurovid.player.ui.components.VideoOptionsSheet
import com.kurovid.player.ui.components.kuroGlassSurface
import com.kurovid.player.ui.components.kuroPressScale
import com.kurovid.player.ui.player.WatchPlayerScreen
import com.kurovid.player.ui.screens.FoldersScreen
import com.kurovid.player.ui.screens.HomeScreen
import com.kurovid.player.ui.screens.LibraryScreen
import com.kurovid.player.ui.screens.SearchScreen
import com.kurovid.player.ui.screens.SettingsScreen
import com.kurovid.player.ui.screens.StreamScreen
import com.kurovid.player.ui.theme.KuroColors
import com.kurovid.player.ui.theme.KuroTheme
import com.kurovid.player.ui.theme.LocalKuroAccent
import com.kurovid.player.viewmodel.KuroViewModel
import com.kurovid.player.viewmodel.PlayerDisplayMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private val viewModel: KuroViewModel by viewModels()
    private var isInPipMode by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK)
        )

        handleIncomingIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsState()
            val videos by viewModel.videos.collectAsState()
            val isScanning by viewModel.isScanning.collectAsState()
            val library by viewModel.library.collectAsState()
            val selectedFilter by viewModel.selectedFilter.collectAsState()
            val sortField by viewModel.sortField.collectAsState()
            val sortAsc by viewModel.sortAscending.collectAsState()
            val currentVideo by viewModel.currentVideo.collectAsState()
            val queue by viewModel.queue.collectAsState()
            val playerMode by viewModel.playerDisplayMode.collectAsState()
            val isFullscreen by viewModel.isFullscreen.collectAsState()
            val isLocked by viewModel.isLocked.collectAsState()
            val aspectMode by viewModel.aspectMode.collectAsState()
            val repeatMode by viewModel.repeatMode.collectAsState()
            val audioBoost by viewModel.audioBoostPercent.collectAsState()
            val playbackState by viewModel.playbackState.collectAsState()
            val controller by viewModel.mediaController.collectAsState()
            val toastMsg by viewModel.toastMessage.collectAsState()
            val sleepMode by viewModel.sleepTimerMode.collectAsState()
            val sleepRemaining by viewModel.sleepRemainingSec.collectAsState()
            val availableUpdate by viewModel.availableUpdate.collectAsState()
            val updateDialogVisible by viewModel.updateDialogVisible.collectAsState()

            val scope = rememberCoroutineScope()
            val hazeState = remember { HazeState() }

            var showIntro by remember { mutableStateOf(intent?.action != Intent.ACTION_VIEW && intent?.action != Intent.ACTION_SEND) }
            var activeTab by remember { mutableStateOf(BottomTab.HOME) }
            var showSearch by remember { mutableStateOf(false) }
            var showSettings by remember { mutableStateOf(false) }
            var showSortSheet by remember { mutableStateOf(false) }
            var optionsVideo by remember { mutableStateOf<VideoItem?>(null) }
            var playlistPickerVideo by remember { mutableStateOf<VideoItem?>(null) }
            var infoVideo by remember { mutableStateOf<VideoItem?>(null) }
            var deleteVideoTarget by remember { mutableStateOf<VideoItem?>(null) }

            var hasFullPerm by remember { mutableStateOf(checkFullVideoPermission()) }
            var hasPartialPerm by remember { mutableStateOf(checkPartialVideoPermission()) }

            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) {
                hasFullPerm = checkFullVideoPermission()
                hasPartialPerm = checkPartialVideoPermission()
                if (hasFullPerm || hasPartialPerm) {
                    viewModel.scanVideos(this)
                }
            }

            val videoPickerLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null) {
                    try {
                        contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (_: Exception) {
                    }
                    viewModel.openExternalUri(uri)
                }
            }

            val subtitlePickerLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null) {
                    val name = DocumentFile.fromSingleUri(this, uri)?.name ?: "subtitle.srt"
                    viewModel.loadExternalSubtitle(uri, name)
                }
            }

            LaunchedEffect(Unit) {
                hasFullPerm = checkFullVideoPermission()
                hasPartialPerm = checkPartialVideoPermission()
                if (hasFullPerm || hasPartialPerm) {
                    viewModel.scanVideos(this@MainActivity)
                }
                delay(900L)
                viewModel.checkForUpdates(manual = false)
            }

            // Hold FLAG_KEEP_SCREEN_ON directly on the Activity window so HyperOS/OEM skins never dim or stop playback
            LaunchedEffect(currentVideo?.id, playerMode, playbackState.isPlaying, playbackState.isBuffering) {
                val keepAwake = currentVideo != null &&
                    playerMode == PlayerDisplayMode.EXPANDED &&
                    (playbackState.isPlaying || playbackState.isBuffering)
                if (keepAwake) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            LaunchedEffect(isFullscreen, playerMode, currentVideo?.id, settings.autoRotateToVideo) {
                applyFullscreenChrome(
                    fullscreen = isFullscreen && playerMode == PlayerDisplayMode.EXPANDED,
                    video = currentVideo,
                    autoRotate = settings.autoRotateToVideo
                )
            }

            LaunchedEffect(toastMsg) {
                toastMsg?.let { msg ->
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                    viewModel.clearToast()
                }
            }

            val filteredVideos = remember(videos, selectedFilter, sortField, sortAsc, library, settings.hideShortClips) {
                viewModel.filteredVideos(videos, selectedFilter, sortField, sortAsc, library, settings)
            }

            val miniPlayerVisible = currentVideo != null && playerMode == PlayerDisplayMode.MINI
            val hasGlassTopBar = activeTab == BottomTab.HOME || activeTab == BottomTab.FOLDERS
            val topPaddingDp = if (hasGlassTopBar) 62 else 8
            val bottomPaddingDp = if (miniPlayerVisible) 104 else 94

            KuroTheme(accentPreset = settings.accentPreset) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(KuroColors.Black)
                ) {
                    // Main edge-to-edge scrolling source feeding real Haze GPU blur to floating glass bars!
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .haze(state = hazeState)
                    ) {
                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = {
                                val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                                (fadeIn(tween(105, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(tween(125, easing = FastOutSlowInEasing)) { w -> dir * (w / 22) }) togetherWith
                                    (fadeOut(tween(75)) +
                                        slideOutHorizontally(tween(90)) { w -> -dir * (w / 28) })
                            },
                            label = "tabTransition",
                            modifier = Modifier.fillMaxSize()
                        ) { tab ->
                            when (tab) {
                                BottomTab.HOME -> HomeScreen(
                                    allVideos = videos,
                                    filteredVideos = filteredVideos,
                                    library = library,
                                    settings = settings,
                                    selectedFilter = selectedFilter,
                                    sortField = sortField,
                                    isScanning = isScanning,
                                    hasFullPermission = hasFullPerm,
                                    hasPartialPermission = hasPartialPerm,
                                    topPaddingDp = topPaddingDp,
                                    bottomPaddingDp = bottomPaddingDp,
                                    onRefresh = { viewModel.scanVideos(this@MainActivity, fromPullToRefresh = true) },
                                    onSelectFilter = viewModel::setFilter,
                                    onToggleGridMode = { viewModel.updateSettings { it.copy(gridMode = !it.gridMode) } },
                                    onOpenSort = { showSortSheet = true },
                                    onRequestPermission = { permissionLauncher.launch(videoPermissionsToRequest()) },
                                    onPickFile = { videoPickerLauncher.launch(arrayOf("video/*")) },
                                    onPlayVideo = { v, q -> viewModel.playVideo(v, q) },
                                    onVideoMore = { optionsVideo = it }
                                )

                                BottomTab.FOLDERS -> FoldersScreen(
                                    allVideos = videos,
                                    library = library,
                                    settings = settings,
                                    isScanning = isScanning,
                                    topPaddingDp = topPaddingDp,
                                    bottomPaddingDp = bottomPaddingDp,
                                    onRefresh = { viewModel.scanVideos(this@MainActivity, fromPullToRefresh = true) },
                                    onPlayVideo = { v, q -> viewModel.playVideo(v, q) },
                                    onVideoMore = { optionsVideo = it }
                                )

                                BottomTab.STREAM -> StreamScreen(
                                    library = library,
                                    bottomPaddingDp = bottomPaddingDp,
                                    onPlayStream = { url, title, ua, ref ->
                                        viewModel.playStreamUrl(url, title, ua, ref)
                                    },
                                    onSaveStream = { url, title, ua, ref ->
                                        viewModel.saveStreamEntry(url, title, ua, ref)
                                    },
                                    onToggleStreamSaved = viewModel::toggleStreamSaved,
                                    onRemoveStream = viewModel::removeStream,
                                    onPickLocalFile = { videoPickerLauncher.launch(arrayOf("video/*")) }
                                )

                                BottomTab.LIBRARY -> LibraryScreen(
                                    allVideos = videos,
                                    library = library,
                                    settings = settings,
                                    bottomPaddingDp = bottomPaddingDp,
                                    availableUpdate = availableUpdate,
                                    onPlayVideo = { v, q, startMs -> viewModel.playVideo(v, q, startMs) },
                                    onVideoMore = { optionsVideo = it },
                                    onCreatePlaylist = viewModel::createPlaylist,
                                    onDeletePlaylist = viewModel::deletePlaylist,
                                    onRemoveBookmark = viewModel::removeBookmark,
                                    onClearHistory = viewModel::clearHistory,
                                    onPickFile = { videoPickerLauncher.launch(arrayOf("video/*")) },
                                    onOpenSearch = { showSearch = true },
                                    onOpenSettings = { showSettings = true },
                                    onOpenUpdate = viewModel::openUpdateDialog,
                                    onCheckUpdates = { viewModel.checkForUpdates(manual = true) }
                                )
                            }
                        }
                    }

                    // Floating Glassmorphism Top App Bar (NO Refresh button — pull down instead!)
                    AnimatedVisibility(
                        visible = hasGlassTopBar,
                        enter = fadeIn(tween(105)) + slideInVertically(tween(125)) { -it / 2 },
                        exit = fadeOut(tween(80)) + slideOutVertically(tween(95)) { -it / 2 },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .kuroGlassSurface(
                                        hazeState = hazeState,
                                        shape = RoundedCornerShape(25.dp),
                                        blurRadius = 24.dp,
                                        tintAlpha = 0.74f,
                                        rimTopAlpha = 0.16f
                                    )
                                    .padding(start = 16.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                KuroVidWordmark(height = 22.dp)
                                Spacer(Modifier.weight(1f))
                                KuroIconButton(onClick = { videoPickerLauncher.launch(arrayOf("video/*")) }, size = 38.dp) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Open file", tint = Color.White, modifier = Modifier.size(24.dp))
                                }
                                KuroIconButton(onClick = { showSearch = true }, size = 38.dp) {
                                    Icon(Icons.Rounded.Search, contentDescription = "Search", tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                                KuroIconButton(onClick = { showSettings = true }, size = 38.dp) {
                                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(21.dp))
                                }
                            }
                        }
                    }

                    // Exact modern YouTube live floating corner Mini-Player (snaps left/right above bottom nav)
                    AnimatedVisibility(
                        visible = miniPlayerVisible && !isInPipMode,
                        enter = fadeIn(tween(95)),
                        exit = fadeOut(tween(85)),
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                    ) {
                        currentVideo?.let { active ->
                            FloatingYouTubeMiniPlayer(
                                video = active,
                                player = controller,
                                isPlaying = playbackState.isPlaying,
                                positionMs = playbackState.positionMs,
                                durationMs = playbackState.durationMs,
                                nativeAspectRatio = playbackState.nativeAspectRatio,
                                onExpand = viewModel::expandPlayer,
                                onTogglePlay = viewModel::togglePlayPause,
                                onClose = viewModel::closePlayer
                            )
                        }
                    }

                    // Floating AMOLED Obsidian Glass Bottom Navigation Pill
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(bottom = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        KuroGlassBottomNav(
                            selected = activeTab,
                            hazeState = hazeState,
                            onSelect = { activeTab = it }
                        )
                    }

                    // Search full-screen overlay
                    AnimatedVisibility(
                        visible = showSearch,
                        enter = fadeIn(tween(95)) + slideInVertically(tween(120)) { -it / 20 },
                        exit = fadeOut(tween(80))
                    ) {
                        SearchScreen(
                            allVideos = videos,
                            library = library,
                            settings = settings,
                            onPlayVideo = { v, q ->
                                showSearch = false
                                viewModel.playVideo(v, q)
                            },
                            onVideoMore = { optionsVideo = it },
                            onCommitQuery = viewModel::pushSearchQuery,
                            onClearHistory = viewModel::clearSearchHistory,
                            onBack = { showSearch = false }
                        )
                    }

                    // Settings full-screen overlay
                    AnimatedVisibility(
                        visible = showSettings,
                        enter = fadeIn(tween(100)) + slideInHorizontally(tween(130, easing = FastOutSlowInEasing)) { it / 10 },
                        exit = fadeOut(tween(85)) + slideOutHorizontally(tween(100)) { it / 12 }
                    ) {
                        SettingsScreen(
                            settings = settings,
                            availableUpdateVersion = availableUpdate?.latestVersion,
                            onUpdateSettings = viewModel::updateSettings,
                            onApplyLanguage = { lang -> applyLanguage(lang) },
                            onRescan = {
                                viewModel.scanVideos(this@MainActivity, fromPullToRefresh = true)
                                viewModel.showToast("Scanning library…")
                            },
                            onClearHistory = {
                                viewModel.clearHistory()
                                viewModel.showToast(getString(R.string.cleared_toast))
                            },
                            onResetProgress = {
                                viewModel.resetPositions()
                                viewModel.showToast(getString(R.string.cleared_toast))
                            },
                            onClearCache = {
                                scope.launch {
                                    try {
                                        imageLoader.memoryCache?.clear()
                                        imageLoader.diskCache?.clear()
                                    } catch (_: Exception) {
                                    }
                                    viewModel.showToast(getString(R.string.cache_cleared))
                                }
                            },
                            onCheckUpdates = { viewModel.checkForUpdates(manual = true) },
                            onBack = { showSettings = false }
                        )
                    }

                    // Expanded YouTube Premium Watch Player overlay
                    AnimatedVisibility(
                        visible = currentVideo != null && (playerMode == PlayerDisplayMode.EXPANDED || isInPipMode),
                        enter = slideInVertically(
                            spring(stiffness = 560f, dampingRatio = 0.86f)
                        ) { it / 4 } + fadeIn(tween(100)),
                        exit = slideOutVertically(tween(140, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(100))
                    ) {
                        currentVideo?.let { active ->
                            WatchPlayerScreen(
                                video = active,
                                player = controller,
                                playbackState = playbackState,
                                queue = queue,
                                library = library,
                                settings = settings,
                                isFullscreen = isFullscreen,
                                isInPip = isInPipMode,
                                isLocked = isLocked,
                                aspectMode = aspectMode,
                                repeatMode = repeatMode,
                                sleepMode = sleepMode,
                                sleepRemainingSec = sleepRemaining,
                                audioBoostPercent = audioBoost,
                                framePreviewLoader = viewModel.framePreviewLoader,
                                onMinimize = viewModel::minimizePlayer,
                                onToggleFullscreen = viewModel::toggleFullscreen,
                                onSetLocked = viewModel::setLocked,
                                onTogglePlay = viewModel::togglePlayPause,
                                onSeekTo = viewModel::seekTo,
                                onSeekBy = viewModel::seekBy,
                                onNext = { viewModel.playNextIfAvailable(false) },
                                onPrevious = viewModel::playPrevious,
                                onSelectSpeed = viewModel::setPlaybackSpeed,
                                onSelectQuality = viewModel::selectVideoTrack,
                                onSelectAudio = viewModel::selectAudioTrack,
                                onSelectSubtitle = viewModel::selectSubtitleTrack,
                                onToggleSubtitleQuick = viewModel::toggleSubtitlesQuick,
                                onPickExternalSubtitle = { subtitlePickerLauncher.launch(arrayOf("*/*")) },
                                onShiftSubtitle = viewModel::shiftExternalSubtitle,
                                onSetAspect = viewModel::setAspectMode,
                                onCycleAspect = viewModel::cycleAspectMode,
                                onSetRepeat = viewModel::setRepeatMode,
                                onCycleRepeat = viewModel::cycleRepeatMode,
                                onSetSleepMinutes = viewModel::setSleepTimerMinutes,
                                onSetSleepEndOfVideo = viewModel::setSleepTimerEndOfVideo,
                                onSetAudioBoost = viewModel::setAudioBoost,
                                onAddBookmark = { note -> viewModel.addBookmark(active, playbackState.positionMs, note) },
                                onDeleteBookmark = viewModel::removeBookmark,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenPlaylistPicker = { playlistPickerVideo = it },
                                onPlayQueueVideo = { v -> viewModel.playVideo(v, queue) },
                                onEnterPip = { enterKuroPip() },
                                onShare = { shareVideo(it) },
                                onRetry = viewModel::retryPlayback,
                                onQueueVideoMore = { optionsVideo = it }
                            )
                        }
                    }

                    // Cinema-grade cold-launch Intro Reveal animation
                    if (showIntro) {
                        KuroIntroOverlay(onFinished = { showIntro = false })
                    }
                }

                // Shared Glassmorphism Sheets & Dialogs
                optionsVideo?.let { vid ->
                    val isFav = vid.id in library.favoriteIds
                    val isWatched = vid.id in library.watchedIds
                    VideoOptionsSheet(
                        video = vid,
                        isFavorite = isFav,
                        isWatched = isWatched,
                        onDismiss = { optionsVideo = null },
                        onPlayNext = { viewModel.addPlayNext(vid) },
                        onToggleFavorite = { viewModel.toggleFavorite(vid.id) },
                        onAddToPlaylist = { playlistPickerVideo = vid },
                        onToggleWatched = { viewModel.setWatched(vid.id, !isWatched) },
                        onInfo = { infoVideo = vid },
                        onShare = { shareVideo(vid) },
                        onDelete = if (!vid.isStream) ({ deleteVideoTarget = vid }) else null
                    )
                }

                if (showSortSheet) {
                    SortSheet(
                        currentField = sortField,
                        ascending = sortAsc,
                        onSelect = { field, asc -> viewModel.setSort(field, asc) },
                        onDismiss = { showSortSheet = false }
                    )
                }

                playlistPickerVideo?.let { vid ->
                    PlaylistPickerSheet(
                        videoId = vid.id,
                        playlists = library.playlists,
                        onTogglePlaylist = { plId -> viewModel.toggleVideoInPlaylist(plId, vid.id) },
                        onCreatePlaylist = viewModel::createPlaylist,
                        onDismiss = { playlistPickerVideo = null }
                    )
                }

                infoVideo?.let { vid ->
                    VideoInfoDialog(
                        video = vid,
                        stats = if (vid.id == currentVideo?.id) playbackState.techStats else null,
                        onDismiss = { infoVideo = null }
                    )
                }

                deleteVideoTarget?.let { vid ->
                    AlertDialog(
                        onDismissRequest = { deleteVideoTarget = null },
                        containerColor = Color(0xEC141418),
                        title = { Text(stringResource(R.string.action_delete_confirm_title), color = Color.White, fontWeight = FontWeight.Bold) },
                        text = {
                            Text(
                                text = stringResource(R.string.action_delete_confirm_body, vid.title),
                                color = KuroColors.TextSecondary
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                viewModel.deleteDeviceVideo(vid) { ok ->
                                    if (!ok) viewModel.showToast("System denied deletion for this file")
                                }
                                deleteVideoTarget = null
                            }) {
                                Text(stringResource(R.string.delete), color = Color(0xFFFF4D67), fontWeight = FontWeight.Bold)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { deleteVideoTarget = null }) {
                                Text(stringResource(R.string.cancel), color = KuroColors.TextSecondary)
                            }
                        }
                    )
                }

                if (updateDialogVisible) {
                    availableUpdate?.let { info ->
                        val accent = LocalKuroAccent.current
                        AlertDialog(
                            onDismissRequest = viewModel::dismissUpdateDialog,
                            containerColor = Color(0xEC141418),
                            title = {
                                Text(
                                    text = stringResource(R.string.update_available_title, info.latestVersion),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            text = {
                                Text(
                                    text = info.releaseNotes.ifBlank { stringResource(R.string.update_available_body) },
                                    color = KuroColors.TextSecondary,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    viewModel.dismissUpdateDialog()
                                    try {
                                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.downloadUrl)))
                                    } catch (_: Exception) {
                                        try {
                                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.releasePageUrl)))
                                        } catch (_: Exception) {
                                        }
                                    }
                                }) {
                                    Text(stringResource(R.string.update_download), color = accent, fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = viewModel::dismissUpdateDialog) {
                                    Text(stringResource(R.string.update_later), color = KuroColors.TextSecondary)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        intent ?: return
        when (intent.action) {
            Intent.ACTION_VIEW -> intent.data?.let { viewModel.openExternalUri(it) }
            Intent.ACTION_SEND -> {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
                if (FormatUtils.isValidStreamUrl(sharedText)) {
                    viewModel.playStreamUrl(sharedText)
                }
            }
        }
    }

    private fun applyLanguage(language: AppLanguage) {
        val locales = if (language == AppLanguage.AUTO) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(language.tag)
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }

    private fun applyFullscreenChrome(fullscreen: Boolean, video: VideoItem?, autoRotate: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (fullscreen) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            if (autoRotate && video != null) {
                requestedOrientation = if (video.isPortrait) {
                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                }
            }
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    private fun enterKuroPip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            val video = viewModel.currentVideo.value
            val rational = if (video != null && video.width > 0 && video.height > 0) {
                val ratio = video.width.toFloat() / video.height.toFloat()
                val clamped = ratio.coerceIn(0.45f, 2.35f)
                Rational((clamped * 1000).toInt(), 1000)
            } else {
                Rational(16, 9)
            }
            enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(rational).build())
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val cfg = viewModel.settings.value
        val active = viewModel.currentVideo.value
        val playing = viewModel.playbackState.value.isPlaying
        if (cfg.autoPip && active != null && playing && viewModel.playerDisplayMode.value == PlayerDisplayMode.EXPANDED) {
            enterKuroPip()
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
    }

    override fun onPause() {
        super.onPause()
        viewModel.saveCurrentPositionNow(force = true)
        val inPipNow = isInPipMode || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode)
        val shouldKeepPlaying = inPipNow || isChangingConfigurations || viewModel.settings.value.backgroundPlay
        if (!shouldKeepPlaying) {
            viewModel.mediaController.value?.pause()
        }
    }

    private fun shareVideo(video: VideoItem) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            if (video.isStream) {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, video.uri)
            } else {
                type = video.mimeType.ifBlank { "video/*" }
                putExtra(Intent.EXTRA_STREAM, Uri.parse(video.uri))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        try {
            startActivity(Intent.createChooser(shareIntent, video.title))
        } catch (_: Exception) {
        }
    }

    private fun videoPermissionsToRequest(): Array<String> = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            Manifest.permission.POST_NOTIFICATIONS
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.POST_NOTIFICATIONS
        )
        else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    private fun checkFullVideoPermission(): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_VIDEO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED
    }

    private fun checkPartialVideoPermission(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            ) == PackageManager.PERMISSION_GRANTED
    }
}

/**
 * Floating 2026 Liquid-Glass Bottom Navigation Pill powered by Haze GPU backdrop blur,
 * specular glass rim highlight, animated capsule indicator, and Outlined <-> Filled icon morphing.
 */
@Composable
private fun KuroGlassBottomNav(
    selected: BottomTab,
    hazeState: HazeState,
    onSelect: (BottomTab) -> Unit
) {
    val pillShape = RoundedCornerShape(30.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .height(64.dp)
            .kuroGlassSurface(
                hazeState = hazeState,
                shape = pillShape,
                blurRadius = 24.dp,
                tintAlpha = 0.74f,
                rimTopAlpha = 0.16f
            )
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassNavItem(Icons.Outlined.Home, Icons.Rounded.Home, stringResource(R.string.nav_home), selected == BottomTab.HOME) {
            onSelect(BottomTab.HOME)
        }
        GlassNavItem(Icons.Outlined.Folder, Icons.Rounded.Folder, stringResource(R.string.nav_folders), selected == BottomTab.FOLDERS) {
            onSelect(BottomTab.FOLDERS)
        }
        GlassNavItem(Icons.Outlined.Wifi, Icons.Rounded.Wifi, stringResource(R.string.nav_stream), selected == BottomTab.STREAM) {
            onSelect(BottomTab.STREAM)
        }
        GlassNavItem(Icons.Outlined.AccountCircle, Icons.Rounded.AccountCircle, stringResource(R.string.nav_library), selected == BottomTab.LIBRARY) {
            onSelect(BottomTab.LIBRARY)
        }
    }
}

@Composable
private fun GlassNavItem(
    outlinedIcon: ImageVector,
    filledIcon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val accent = LocalKuroAccent.current
    val capsuleBg by animateColorAsState(
        targetValue = if (selected) Color(0x30FFFFFF) else Color.Transparent,
        animationSpec = tween(110),
        label = "navCapBg"
    )
    val capsuleW by animateDpAsState(
        targetValue = if (selected) 56.dp else 36.dp,
        animationSpec = spring(stiffness = 780f, dampingRatio = 0.78f),
        label = "navCapW"
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) Color.White else Color(0xFFC8C8CE),
        animationSpec = tween(100),
        label = "navIconTint"
    )
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .kuroPressScale(0.89f)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .width(capsuleW)
                .height(30.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(capsuleBg),
            contentAlignment = Alignment.Center
        ) {
            KuroMorphIcon(
                icon = if (selected) filledIcon else outlinedIcon,
                contentDescription = label,
                tint = iconTint,
                size = 21.dp
            )
        }
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accent)
                )
            }
            Text(
                text = label,
                color = iconTint,
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}
