package com.kurovid.player.ui.player

import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SubtitlesOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.kurovid.player.R
import com.kurovid.player.data.AspectMode
import com.kurovid.player.data.FormatUtils
import com.kurovid.player.data.KuroSettings
import com.kurovid.player.data.LibraryFilterEngine
import com.kurovid.player.data.LibrarySnapshot
import com.kurovid.player.data.RepeatModeOption
import com.kurovid.player.data.VideoItem
import com.kurovid.player.player.ActivePlaybackState
import com.kurovid.player.player.FramePreviewLoader
import com.kurovid.player.player.SleepTimerMode
import com.kurovid.player.player.TrackOption
import com.kurovid.player.ui.components.CompactVideoRow
import com.kurovid.player.ui.components.KuroIconButton
import com.kurovid.player.ui.components.KuroMorphIcon
import com.kurovid.player.ui.components.VideoInfoDialog
import com.kurovid.player.ui.components.kuroPressScale
import com.kurovid.player.ui.theme.KuroColors
import com.kurovid.player.ui.theme.LocalKuroAccent
import com.kurovid.player.ui.theme.LocalKuroAccentEnd
import com.kurovid.player.ui.theme.accentBrush
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Modern 2025/2026 YouTube-inspired Watch Player:
 * - No in-player brightness/volume swipe controls (clean, accidental-touch-free)
 * - Live vertical drag-down anywhere on the video smoothly morphs toward Mini-Player (or exits fullscreen)
 * - Frosted circular pills, gradient red-to-magenta seekbar, icon morphing, and GPU press animations
 */
@Composable
fun WatchPlayerScreen(
    video: VideoItem,
    player: Player?,
    playbackState: ActivePlaybackState,
    queue: List<VideoItem>,
    library: LibrarySnapshot,
    settings: KuroSettings,
    isFullscreen: Boolean,
    isInPip: Boolean,
    isLocked: Boolean,
    aspectMode: AspectMode,
    repeatMode: RepeatModeOption,
    sleepMode: SleepTimerMode,
    sleepRemainingSec: Long,
    audioBoostPercent: Int,
    resumeNoticeMs: Long?,
    framePreviewLoader: FramePreviewLoader,
    onMinimize: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onSetLocked: (Boolean) -> Unit,
    onTogglePlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onStartBoost2x: () -> Unit,
    onStopBoost2x: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectQuality: (TrackOption) -> Unit,
    onSelectAudio: (TrackOption) -> Unit,
    onSelectSubtitle: (TrackOption) -> Unit,
    onToggleSubtitleQuick: () -> Unit,
    onPickExternalSubtitle: () -> Unit,
    onShiftSubtitle: (Long) -> Unit,
    onSetAspect: (AspectMode) -> Unit,
    onCycleAspect: () -> AspectMode,
    onSetRepeat: (RepeatModeOption) -> Unit,
    onCycleRepeat: () -> Unit,
    onSetSleepMinutes: (Int) -> Unit,
    onSetSleepEndOfVideo: () -> Unit,
    onSetAudioBoost: (Int) -> Unit,
    onAddBookmark: (String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenPlaylistPicker: (VideoItem) -> Unit,
    onPlayQueueVideo: (VideoItem) -> Unit,
    onEnterPip: () -> Unit,
    onShare: (VideoItem) -> Unit,
    onRetry: () -> Unit,
    onDismissResume: () -> Unit,
    onQueueVideoMore: (VideoItem) -> Unit
) {
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val accent = LocalKuroAccent.current
    val accentEnd = LocalKuroAccentEnd.current

    var controlsVisible by remember { mutableStateOf(true) }
    var isScrubbingBar by remember { mutableStateOf(false) }
    var scrubBarPreviewMs by remember { mutableLongStateOf(0L) }
    var showRemaining by remember { mutableStateOf(false) }
    var showUnlockPill by remember { mutableStateOf(false) }
    var isBoosting2x by remember { mutableStateOf(false) }

    var doubleTapSide by remember { mutableStateOf<SeekRippleSide?>(null) }
    var doubleTapTotalSec by remember { mutableIntStateOf(0) }
    var doubleTapJob by remember { mutableStateOf<Job?>(null) }

    var horizScrubActive by remember { mutableStateOf(false) }
    var horizScrubStartMs by remember { mutableLongStateOf(0L) }
    var horizScrubTargetMs by remember { mutableLongStateOf(0L) }
    var horizScrubDeltaMs by remember { mutableLongStateOf(0L) }

    // Live vertical drag-to-minimize / exit-fullscreen progress
    var verticalDragOffsetY by remember { mutableFloatStateOf(0f) }
    val animatedDragY by animateFloatAsState(
        targetValue = verticalDragOffsetY,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.88f),
        label = "watchDragY"
    )
    val dragProgress = (animatedDragY / 480f).coerceIn(0f, 1f)
    val cornerDp by animateDpAsState(targetValue = if (dragProgress > 0.04f) (20f * dragProgress).dp else 0.dp, label = "watchCorner")

    var centerPillText by remember { mutableStateOf<String?>(null) }
    var centerPillJob by remember { mutableStateOf<Job?>(null) }

    var sheetPage by remember { mutableStateOf<PlayerSheetPage?>(null) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var titleExpanded by remember { mutableStateOf(false) }

    val videoBookmarks = remember(library.bookmarks, video.id) {
        library.bookmarks.filter { it.videoId == video.id }
    }

    DisposableEffect(playbackState.isPlaying) {
        view.keepScreenOn = playbackState.isPlaying
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(controlsVisible, playbackState.isPlaying, isScrubbingBar, isLocked, sheetPage) {
        if (controlsVisible && playbackState.isPlaying && !isScrubbingBar && !isLocked && sheetPage == null) {
            delay(settings.controlsTimeoutMs)
            controlsVisible = false
        }
    }

    LaunchedEffect(showUnlockPill) {
        if (showUnlockPill) {
            delay(2500L)
            showUnlockPill = false
        }
    }

    BackHandler(enabled = !isInPip) {
        when {
            isLocked -> showUnlockPill = true
            isFullscreen -> onToggleFullscreen()
            else -> onMinimize()
        }
    }

    fun triggerCenterPill(label: String) {
        centerPillJob?.cancel()
        centerPillText = label
        centerPillJob = scope.launch {
            delay(1050L)
            centerPillText = null
        }
    }

    fun triggerDoubleTapSeek(isRight: Boolean) {
        doubleTapJob?.cancel()
        val deltaSec = settings.doubleTapSeekSec
        val targetSide = if (isRight) SeekRippleSide.RIGHT else SeekRippleSide.LEFT
        doubleTapTotalSec = if (doubleTapSide == targetSide) doubleTapTotalSec + deltaSec else deltaSec
        doubleTapSide = targetSide
        if (settings.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onSeekBy(if (isRight) deltaSec * 1000L else -deltaSec * 1000L)
        doubleTapJob = scope.launch {
            delay(720L)
            doubleTapSide = null
            doubleTapTotalSec = 0
        }
    }

    val isFavorite = video.id in library.favoriteIds

    val playerViewport: @Composable (Modifier) -> Unit = { vpModifier ->
        Box(
            modifier = vpModifier
                .background(Color.Black)
                .pointerInput(isLocked, settings.doubleTapSeekSec, settings.longPress2x) {
                    detectTapGestures(
                        onTap = {
                            if (isLocked) {
                                showUnlockPill = !showUnlockPill
                            } else {
                                controlsVisible = !controlsVisible
                            }
                        },
                        onDoubleTap = { offset ->
                            if (isLocked) {
                                showUnlockPill = true
                                return@detectTapGestures
                            }
                            val third = size.width / 3f
                            when {
                                offset.x < third -> triggerDoubleTapSeek(isRight = false)
                                offset.x > third * 2f -> triggerDoubleTapSeek(isRight = true)
                                else -> {
                                    onTogglePlay()
                                    controlsVisible = true
                                }
                            }
                        },
                        onLongPress = {
                            if (!isLocked && settings.longPress2x) {
                                isBoosting2x = true
                                if (settings.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onStartBoost2x()
                            }
                        },
                        onPress = {
                            tryAwaitRelease()
                            if (isBoosting2x) {
                                isBoosting2x = false
                                onStopBoost2x()
                            }
                        }
                    )
                }
                .pointerInput(isLocked, settings.horizontalSwipeSeek, playbackState.durationMs, isFullscreen) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        if (isLocked) return@awaitEachGesture

                        var totalDx = 0f
                        var totalDy = 0f
                        var gestureMode = 0 // 0=none, 1=horiz scrub, 2=vertical minimize/exit fullscreen, 3=pinch
                        var lastZoomAt = 0L
                        val slop = 18f

                        while (true) {
                            val event = awaitPointerEvent()
                            val pressedCount = event.changes.count { it.pressed }
                            if (pressedCount == 0) {
                                when (gestureMode) {
                                    1 -> {
                                        horizScrubActive = false
                                        onSeekTo(horizScrubTargetMs)
                                    }
                                    2 -> {
                                        if (!isFullscreen && verticalDragOffsetY > 175f) {
                                            verticalDragOffsetY = 0f
                                            onMinimize()
                                        } else if (isFullscreen && totalDy > 150f) {
                                            verticalDragOffsetY = 0f
                                            onToggleFullscreen()
                                        } else {
                                            verticalDragOffsetY = 0f
                                        }
                                    }
                                }
                                break
                            }

                            if (pressedCount >= 2) {
                                val zoom = event.calculateZoom()
                                val now = System.currentTimeMillis()
                                if (abs(zoom - 1f) > 0.08f && now - lastZoomAt > 480L) {
                                    gestureMode = 3
                                    lastZoomAt = now
                                    val nextMode = if (zoom > 1f) AspectMode.CROP else AspectMode.FIT
                                    onSetAspect(nextMode)
                                    triggerCenterPill(if (nextMode == AspectMode.CROP) "ZOOM / CROP" else "FIT")
                                }
                                continue
                            }

                            val change = event.changes.firstOrNull() ?: continue
                            val delta = change.positionChange()
                            totalDx += delta.x
                            totalDy += delta.y

                            if (gestureMode == 0) {
                                if (abs(totalDx) > slop && abs(totalDx) > abs(totalDy) * 1.25f) {
                                    if (settings.horizontalSwipeSeek && playbackState.durationMs > 0L) {
                                        gestureMode = 1
                                        horizScrubActive = true
                                        horizScrubStartMs = playbackState.positionMs
                                        horizScrubTargetMs = playbackState.positionMs
                                        horizScrubDeltaMs = 0L
                                    }
                                } else if (totalDy > slop && abs(totalDy) > abs(totalDx) * 1.3f) {
                                    gestureMode = 2
                                }
                            }

                            when (gestureMode) {
                                1 -> {
                                    change.consume()
                                    val msPerPx = (playbackState.durationMs.coerceAtLeast(30_000L).toFloat() / (size.width * 1.8f))
                                        .coerceIn(80f, 380f)
                                    horizScrubDeltaMs = (totalDx * msPerPx).toLong()
                                    horizScrubTargetMs = (horizScrubStartMs + horizScrubDeltaMs)
                                        .coerceIn(0L, playbackState.durationMs)
                                }
                                2 -> {
                                    change.consume()
                                    if (!isFullscreen) {
                                        verticalDragOffsetY = totalDy.coerceIn(0f, 480f)
                                    }
                                }
                            }
                        }
                    }
                }
        ) {
            val aspectBoxModifier = when (aspectMode) {
                AspectMode.RATIO_16_9 -> Modifier.aspectRatio(16f / 9f).align(Alignment.Center)
                AspectMode.RATIO_4_3 -> Modifier.aspectRatio(4f / 3f).align(Alignment.Center)
                else -> Modifier.fillMaxSize()
            }

            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        setBackgroundColor(AndroidColor.BLACK)
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    }
                },
                update = { pv ->
                    if (pv.player !== player) {
                        pv.player = player
                    }
                    pv.resizeMode = when (aspectMode) {
                        AspectMode.CROP -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        AspectMode.FILL, AspectMode.RATIO_16_9, AspectMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                    pv.subtitleView?.let { sv ->
                        sv.setFractionalTextSize(0.0533f * (settings.subtitleSizeSp / 19f))
                        val bgAlpha = (settings.subtitleBgOpacity * 255).toInt().coerceIn(0, 255)
                        val bgColor = AndroidColor.argb(bgAlpha, 0, 0, 0)
                        val fgColor = settings.subtitleColor.hex.toInt()
                        sv.setStyle(
                            CaptionStyleCompat(
                                fgColor,
                                bgColor,
                                AndroidColor.TRANSPARENT,
                                CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                                AndroidColor.BLACK,
                                null
                            )
                        )
                    }
                },
                modifier = aspectBoxModifier
            )

            if (isInPip) return@Box

            DoubleTapSeekOverlay(side = doubleTapSide, accumulatedSeconds = doubleTapTotalSec)

            if (playbackState.isBuffering && playbackState.errorMessage == null) {
                CircularProgressIndicator(
                    color = accent,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(44.dp).align(Alignment.Center)
                )
            }

            SpeedBoostPill(
                visible = isBoosting2x,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp)
            )

            HorizontalScrubPill(
                visible = horizScrubActive,
                targetMs = horizScrubTargetMs,
                deltaMs = horizScrubDeltaMs,
                durationMs = playbackState.durationMs,
                modifier = Modifier.align(Alignment.Center)
            )

            CenterStatusPill(
                visible = centerPillText != null && !horizScrubActive && !isBoosting2x,
                text = centerPillText.orEmpty(),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp)
            )

            ResumeNoticePill(
                positionMs = if (!isLocked && !isBoosting2x) resumeNoticeMs else null,
                onStartOver = {
                    onDismissResume()
                    onSeekTo(0L)
                },
                onDismiss = onDismissResume,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (isFullscreen) 120.dp else 44.dp)
            )

            if (isLocked) {
                LockedScreenPill(
                    visible = showUnlockPill,
                    onUnlock = {
                        onSetLocked(false)
                        controlsVisible = true
                    },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp)
                )
            }

            // Modern YouTube Controls Overlay
            AnimatedVisibility(
                visible = controlsVisible && !isLocked && playbackState.errorMessage == null,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(180)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0xCC000000),
                                0.3f to Color(0x40000000),
                                0.7f to Color(0x40000000),
                                1f to Color(0xD9000000)
                            )
                        )
                ) {
                    // Top bar — frosted circular icon controls
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 10.dp, vertical = if (isFullscreen) 12.dp else 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        KuroIconButton(
                            onClick = { if (isFullscreen) onToggleFullscreen() else onMinimize() },
                            size = 38.dp,
                            modifier = Modifier.background(Color(0x44000000), CircleShape)
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Rounded.CloseFullscreen else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Minimize",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        if (isFullscreen) {
                            Spacer(Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = video.title,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = video.folderName,
                                    color = Color(0xCCFFFFFF),
                                    fontSize = 11.5.sp,
                                    maxLines = 1
                                )
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }

                        if (sleepMode != SleepTimerMode.OFF) {
                            Box(
                                modifier = Modifier
                                    .kuroPressScale(0.92f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accentBrush(accent, accentEnd))
                                    .clickable { sheetPage = PlayerSheetPage.SLEEP }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = if (sleepMode == SleepTimerMode.END_OF_VIDEO) "END"
                                    else FormatUtils.formatDuration(sleepRemainingSec * 1000L),
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        KuroIconButton(
                            onClick = {
                                if (playbackState.subtitleTracks.any { !it.isOff }) {
                                    onToggleSubtitleQuick()
                                } else {
                                    sheetPage = PlayerSheetPage.SUBTITLES
                                }
                            },
                            size = 36.dp
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                KuroMorphIcon(
                                    icon = if (playbackState.subtitlesEnabled) Icons.Rounded.Subtitles else Icons.Rounded.SubtitlesOff,
                                    contentDescription = "Subtitles",
                                    tint = Color.White,
                                    size = 21.dp
                                )
                                if (playbackState.subtitlesEnabled) {
                                    Spacer(Modifier.height(1.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(15.dp)
                                            .height(2.dp)
                                            .background(accentBrush(accent, accentEnd))
                                    )
                                }
                            }
                        }

                        KuroIconButton(onClick = onEnterPip, size = 36.dp) {
                            Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "PiP", tint = Color.White, modifier = Modifier.size(20.dp))
                        }

                        KuroIconButton(onClick = { onSetLocked(true); showUnlockPill = true }, size = 36.dp) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = "Lock", tint = Color.White, modifier = Modifier.size(20.dp))
                        }

                        KuroIconButton(onClick = { sheetPage = PlayerSheetPage.MENU }, size = 36.dp) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(21.dp))
                        }
                    }

                    // Center transport cluster — clean, high-contrast, unmistakable
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(if (isFullscreen) 26.dp else 26.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KuroIconButton(
                            onClick = onPrevious,
                            size = 44.dp,
                            modifier = Modifier.background(Color(0x55000000), CircleShape)
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(26.dp))
                        }

                        if (isFullscreen) {
                            KuroIconButton(
                                onClick = { triggerDoubleTapSeek(isRight = false) },
                                size = 44.dp,
                                modifier = Modifier.background(Color(0x55000000), CircleShape)
                            ) {
                                Icon(Icons.Rounded.Replay10, contentDescription = "Rewind 10s", tint = Color.White, modifier = Modifier.size(25.dp))
                            }
                        }

                        KuroIconButton(
                            onClick = onTogglePlay,
                            size = if (isFullscreen) 68.dp else 60.dp,
                            modifier = Modifier
                                .background(Color(0x99000000), CircleShape)
                                .border(1.dp, Color(0x33FFFFFF), CircleShape)
                        ) {
                            if (!playbackState.isBuffering) {
                                KuroMorphIcon(
                                    icon = when {
                                        playbackState.isEnded -> Icons.Rounded.Replay
                                        playbackState.isPlaying -> Icons.Rounded.Pause
                                        else -> Icons.Rounded.PlayArrow
                                    },
                                    contentDescription = "Play/Pause",
                                    tint = Color.White,
                                    size = if (isFullscreen) 38.dp else 34.dp
                                )
                            }
                        }

                        if (isFullscreen) {
                            KuroIconButton(
                                onClick = { triggerDoubleTapSeek(isRight = true) },
                                size = 44.dp,
                                modifier = Modifier.background(Color(0x55000000), CircleShape)
                            ) {
                                Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(25.dp))
                            }
                        }

                        KuroIconButton(
                            onClick = onNext,
                            size = 44.dp,
                            modifier = Modifier.background(Color(0x55000000), CircleShape)
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                    }

                    // Bottom metadata, seekbar & modern fullscreen action pills
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(
                                start = 14.dp,
                                end = 10.dp,
                                bottom = if (isFullscreen) 12.dp else 14.dp
                            )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val timeDisplay = if (isScrubbingBar) {
                                FormatUtils.formatDuration(scrubBarPreviewMs)
                            } else if (showRemaining && playbackState.durationMs > 0L) {
                                FormatUtils.formatRemaining(playbackState.positionMs, playbackState.durationMs)
                            } else {
                                FormatUtils.formatDuration(playbackState.positionMs)
                            }
                            Row(
                                modifier = Modifier
                                    .kuroPressScale(0.95f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x55000000))
                                    .clickable { showRemaining = !showRemaining }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(timeDisplay, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                if (playbackState.durationMs > 0L) {
                                    Text(
                                        text = " / ${FormatUtils.formatDuration(playbackState.durationMs)}",
                                        color = Color(0xCCFFFFFF),
                                        fontSize = 11.5.sp
                                    )
                                }
                            }

                            if (playbackState.playbackSpeed != 1.0f) {
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .kuroPressScale(0.92f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(accentBrush(accent, accentEnd))
                                        .clickable { sheetPage = PlayerSheetPage.SPEED }
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = FormatUtils.formatSpeed(playbackState.playbackSpeed),
                                        color = Color.White,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(Modifier.weight(1f))

                            KuroIconButton(onClick = onToggleFullscreen, size = 38.dp) {
                                KuroMorphIcon(
                                    icon = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                    contentDescription = "Fullscreen",
                                    tint = Color.White,
                                    size = 26.dp
                                )
                            }
                        }

                        if (isFullscreen) {
                            YouTubeSeekbar(
                                positionMs = playbackState.positionMs,
                                bufferedMs = playbackState.bufferedPositionMs,
                                durationMs = playbackState.durationMs,
                                videoUri = video.uri,
                                isStream = video.isStream,
                                bookmarks = videoBookmarks,
                                framePreviewLoader = framePreviewLoader,
                                hapticsEnabled = settings.hapticsEnabled,
                                showAlwaysThumb = true,
                                onSeekPreviewChange = { active, ms ->
                                    isScrubbingBar = active
                                    scrubBarPreviewMs = ms
                                },
                                onSeekTo = onSeekTo
                            )
                            // Modern YouTube 2025/2026 Fullscreen Quick Action Pills
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 6.dp)
                            ) {
                                item {
                                    FullscreenPill(
                                        icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        label = stringResource(if (isFavorite) R.string.action_favorited else R.string.action_favorite),
                                        active = isFavorite
                                    ) { onToggleFavorite(video.id) }
                                }
                                item {
                                    FullscreenPill(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.save)) {
                                        onOpenPlaylistPicker(video)
                                    }
                                }
                                item {
                                    FullscreenPill(
                                        Icons.Rounded.Speed,
                                        FormatUtils.formatSpeed(playbackState.playbackSpeed),
                                        active = playbackState.playbackSpeed != 1.0f
                                    ) { sheetPage = PlayerSheetPage.SPEED }
                                }
                                item {
                                    FullscreenPill(Icons.Rounded.AspectRatio, aspectLabel(aspectMode)) {
                                        val next = onCycleAspect()
                                        triggerCenterPill(next.name.replace('_', ':'))
                                    }
                                }
                                item {
                                    FullscreenPill(Icons.Rounded.BookmarkAdd, stringResource(R.string.action_bookmark)) {
                                        sheetPage = PlayerSheetPage.BOOKMARKS
                                    }
                                }
                                item {
                                    FullscreenPill(Icons.Rounded.Info, stringResource(R.string.info)) {
                                        showInfoDialog = true
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Flush edge-to-edge seekbar in Portrait mode (signature YouTube seam!)
            if (!isFullscreen && !isLocked && playbackState.errorMessage == null) {
                YouTubeSeekbar(
                    positionMs = playbackState.positionMs,
                    bufferedMs = playbackState.bufferedPositionMs,
                    durationMs = playbackState.durationMs,
                    videoUri = video.uri,
                    isStream = video.isStream,
                    bookmarks = videoBookmarks,
                    framePreviewLoader = framePreviewLoader,
                    hapticsEnabled = settings.hapticsEnabled,
                    showAlwaysThumb = controlsVisible,
                    onSeekPreviewChange = { active, ms ->
                        isScrubbingBar = active
                        scrubBarPreviewMs = ms
                    },
                    onSeekTo = onSeekTo,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            playbackState.errorMessage?.let { err ->
                PlayerErrorOverlay(message = err, onRetry = onRetry)
            }
        }
    }

    if (isFullscreen || isInPip) {
        playerViewport(Modifier.fillMaxSize())
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = animatedDragY
                    val s = 1f - (dragProgress * 0.08f)
                    scaleX = s
                    scaleY = s
                    alpha = 1f - (dragProgress * 0.25f)
                }
                .clip(RoundedCornerShape(topStart = cornerDp, topEnd = cornerDp))
                .background(KuroColors.Black)
                .statusBarsPadding()
        ) {
            playerViewport(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(KuroColors.Black)
            ) {
                item(key = "watch_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { titleExpanded = !titleExpanded }
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = video.title,
                            color = Color.White,
                            fontSize = 18.sp,
                            lineHeight = 23.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = if (titleExpanded) 8 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        val infoLine = buildString {
                            append(video.folderName)
                            FormatUtils.formatResolutionBadge(
                                maxOf(video.width, playbackState.techStats.width),
                                maxOf(video.height, playbackState.techStats.height)
                            )?.let { append(" • $it") }
                            if (video.sizeBytes > 0L) append(" • ${FormatUtils.formatFileSize(video.sizeBytes)}")
                            append(" • ${FormatUtils.formatContainer(video.mimeType, video.displayName)}")
                        }
                        Text(text = infoLine, color = KuroColors.TextSecondary, fontSize = 12.5.sp)
                    }
                }

                // Modern YouTube horizontal action pills bar with animated active state + press spring
                item(key = "watch_actions") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            ActionPill(
                                icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                label = stringResource(if (isFavorite) R.string.action_favorited else R.string.action_favorite),
                                highlighted = isFavorite
                            ) { onToggleFavorite(video.id) }
                        }
                        item {
                            ActionPill(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.save)) {
                                onOpenPlaylistPicker(video)
                            }
                        }
                        item {
                            ActionPill(
                                icon = Icons.Rounded.Speed,
                                label = FormatUtils.formatSpeed(playbackState.playbackSpeed),
                                highlighted = playbackState.playbackSpeed != 1.0f
                            ) { sheetPage = PlayerSheetPage.SPEED }
                        }
                        item {
                            ActionPill(
                                icon = if (playbackState.subtitlesEnabled) Icons.Rounded.Subtitles else Icons.Rounded.SubtitlesOff,
                                label = stringResource(R.string.action_subtitle),
                                highlighted = playbackState.subtitlesEnabled
                            ) { sheetPage = PlayerSheetPage.SUBTITLES }
                        }
                        item {
                            ActionPill(Icons.Rounded.PictureInPictureAlt, stringResource(R.string.action_pip)) {
                                onEnterPip()
                            }
                        }
                        item {
                            ActionPill(Icons.Rounded.Headphones, stringResource(R.string.action_background)) {
                                onMinimize()
                            }
                        }
                        item {
                            ActionPill(
                                icon = if (repeatMode == RepeatModeOption.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                label = repeatLabel(repeatMode),
                                highlighted = repeatMode != RepeatModeOption.OFF
                            ) { onCycleRepeat() }
                        }
                        item {
                            ActionPill(
                                icon = Icons.Rounded.BookmarkAdd,
                                label = stringResource(R.string.action_bookmark),
                                highlighted = videoBookmarks.isNotEmpty()
                            ) { sheetPage = PlayerSheetPage.BOOKMARKS }
                        }
                        item {
                            ActionPill(Icons.Rounded.Info, stringResource(R.string.info)) {
                                showInfoDialog = true
                            }
                        }
                        item {
                            ActionPill(Icons.Rounded.Share, stringResource(R.string.share)) {
                                onShare(video)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = KuroColors.Divider)
                }

                if (videoBookmarks.isNotEmpty()) {
                    item(key = "bookmarks_strip") {
                        Column(modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)) {
                            Text(
                                text = stringResource(R.string.bookmarks_title),
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(videoBookmarks.sortedBy { it.positionMs }, key = { it.id }) { bm ->
                                    Row(
                                        modifier = Modifier
                                            .kuroPressScale(0.93f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(KuroColors.SurfaceElevated)
                                            .border(0.8.dp, KuroColors.Hairline, RoundedCornerShape(10.dp))
                                            .clickable { onSeekTo(bm.positionMs) }
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(FormatUtils.formatDuration(bm.positionMs), color = accentEnd, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        if (bm.note.isNotBlank()) {
                                            Text(bm.note, color = Color.White, fontSize = 12.sp, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "up_next_label") {
                    Text(
                        text = stringResource(R.string.up_next),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }

                items(queue, key = { it.id }) { item ->
                    CompactVideoRow(
                        video = item,
                        progressFraction = LibraryFilterEngine.progressFraction(item, library),
                        isFavorite = item.id in library.favoriteIds,
                        showResolutionBadge = settings.showResolutionBadge,
                        isActive = item.id == video.id,
                        onClick = { onPlayQueueVideo(item) },
                        onMoreClick = { onQueueVideoMore(item) }
                    )
                }

                item { Spacer(Modifier.height(32.dp)) }
            }
        }
    }

    sheetPage?.let { currentPage ->
        PlayerSettingsSheet(
            initialPage = currentPage,
            playbackState = playbackState,
            aspectMode = aspectMode,
            repeatMode = repeatMode,
            sleepMode = sleepMode,
            sleepRemainingSec = sleepRemainingSec,
            audioBoostPercent = audioBoostPercent,
            bookmarks = videoBookmarks,
            onSelectSpeed = onSelectSpeed,
            onSelectQuality = onSelectQuality,
            onSelectAudio = onSelectAudio,
            onSelectSubtitle = onSelectSubtitle,
            onPickExternalSubtitle = onPickExternalSubtitle,
            onShiftSubtitle = onShiftSubtitle,
            onSelectAspect = onSetAspect,
            onSelectRepeat = onSetRepeat,
            onSetSleepMinutes = onSetSleepMinutes,
            onSetSleepEndOfVideo = onSetSleepEndOfVideo,
            onSetAudioBoost = onSetAudioBoost,
            onAddBookmark = onAddBookmark,
            onJumpBookmark = onSeekTo,
            onDeleteBookmark = onDeleteBookmark,
            onShowStats = { showInfoDialog = true },
            onDismiss = { sheetPage = null }
        )
    }

    if (showInfoDialog) {
        VideoInfoDialog(video = video, stats = playbackState.techStats, onDismiss = { showInfoDialog = false })
    }
}

@Composable
private fun FullscreenPill(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    val accent = LocalKuroAccent.current
    val bg by animateColorAsState(
        targetValue = if (active) accent.copy(alpha = 0.28f) else Color(0x40FFFFFF),
        animationSpec = tween(150),
        label = "fsPillBg"
    )
    Row(
        modifier = Modifier
            .kuroPressScale(0.92f)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(0.8.dp, if (active) accent.copy(alpha = 0.65f) else Color(0x28FFFFFF), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        KuroMorphIcon(icon, null, if (active) Color.White else Color.White, size = 16.dp)
        Text(label, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ActionPill(
    icon: ImageVector,
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val accent = LocalKuroAccent.current
    val bg by animateColorAsState(
        targetValue = if (highlighted) accent.copy(alpha = 0.22f) else KuroColors.SurfaceChip,
        animationSpec = tween(160),
        label = "actPillBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (highlighted) accent else Color.White,
        animationSpec = tween(160),
        label = "actPillFg"
    )
    Row(
        modifier = Modifier
            .kuroPressScale(0.92f)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(
                width = 0.8.dp,
                color = if (highlighted) accent.copy(alpha = 0.6f) else KuroColors.Hairline,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        KuroMorphIcon(icon = icon, contentDescription = null, tint = contentColor, size = 18.dp)
        Text(text = label, color = contentColor, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
    }
}
