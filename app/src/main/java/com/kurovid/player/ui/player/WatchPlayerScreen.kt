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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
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
import com.kurovid.player.ui.components.kuroFrostedOverlay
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
 * KUROVID v3.0 YouTube Premium-inspired Watch Player:
 * - Zero accidental hold/drag seeking or brightness/volume swipes
 * - Zero "Resumed from..." popup pill
 * - Native original video resolution & live aspect ratio
 * - Velocity-aware YouTube Premium vertical swipe-down to smoothly minimize (portrait) or exit fullscreen
 * - Glassmorphism floating pill controls with dynamic subtitle clearance in fullscreen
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
    framePreviewLoader: FramePreviewLoader,
    onMinimize: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onSetLocked: (Boolean) -> Unit,
    onTogglePlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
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
    onQueueVideoMore: (VideoItem) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val accent = LocalKuroAccent.current
    val accentEnd = LocalKuroAccentEnd.current

    var controlsVisible by remember { mutableStateOf(true) }
    var isScrubbingBar by remember { mutableStateOf(false) }
    var scrubBarPreviewMs by remember { mutableLongStateOf(0L) }
    var showRemaining by remember { mutableStateOf(false) }
    var showUnlockPill by remember { mutableStateOf(false) }

    var doubleTapSide by remember { mutableStateOf<SeekRippleSide?>(null) }
    var doubleTapTotalSec by remember { mutableIntStateOf(0) }
    var doubleTapJob by remember { mutableStateOf<Job?>(null) }
    var pendingSingleTapJob by remember { mutableStateOf<Job?>(null) }

    // YouTube Premium live vertical swipe-down minimize state
    var dragY by remember { mutableFloatStateOf(0f) }
    var isDraggingDown by remember { mutableStateOf(false) }
    val animDragY by animateFloatAsState(
        targetValue = dragY,
        animationSpec = if (isDraggingDown) {
            spring(stiffness = Spring.StiffnessHigh, dampingRatio = 1f)
        } else {
            spring(stiffness = 480f, dampingRatio = 0.86f)
        },
        label = "ytDragY"
    )
    val collapseFraction = (animDragY / 560f).coerceIn(0f, 1f)
    val sheetCornerDp by animateDpAsState(
        targetValue = if (collapseFraction > 0.02f) (24f * collapseFraction).dp else 0.dp,
        label = "ytCorner"
    )

    // Native video aspect ratio (snappily animated per video)
    val targetNativeRatio = playbackState.nativeAspectRatio.coerceIn(0.66f, 2.35f)
    val smoothAspectRatio by animateFloatAsState(
        targetValue = targetNativeRatio,
        animationSpec = tween(140),
        label = "nativeRatio"
    )

    var centerPillText by remember { mutableStateOf<String?>(null) }
    var centerPillJob by remember { mutableStateOf<Job?>(null) }

    var sheetPage by remember { mutableStateOf<PlayerSheetPage?>(null) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var titleExpanded by remember { mutableStateOf(false) }

    val videoBookmarks = remember(library.bookmarks, video.id) {
        library.bookmarks.filter { it.videoId == video.id }
    }

    DisposableEffect(Unit) {
        onDispose {
            pendingSingleTapJob?.cancel()
            doubleTapJob?.cancel()
            centerPillJob?.cancel()
        }
    }

    LaunchedEffect(controlsVisible, playbackState.isPlaying, isScrubbingBar, isLocked, sheetPage) {
        if (controlsVisible && playbackState.isPlaying && !isScrubbingBar && !isLocked && sheetPage == null) {
            delay(settings.controlsTimeoutMs)
            controlsVisible = false
        }
    }

    LaunchedEffect(showUnlockPill) {
        if (showUnlockPill) {
            delay(1800L)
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
            delay(680L)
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
            delay(520L)
            doubleTapSide = null
            doubleTapTotalSec = 0
        }
    }

    val isFavorite = video.id in library.favoriteIds

    val playerViewport: @Composable (Modifier) -> Unit = { vpModifier ->
        // Keep physical Left/Right seek gestures, double-tap ripple, and seekbar LTR even in Arabic RTL
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = vpModifier
                .background(Color.Black)
                .pointerInput(isLocked, settings.doubleTapSeekSec) {
                    var lastTapTime = 0L
                    var lastTapSide: Int = 0 // -1 left, 0 center, 1 right
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (down.isConsumed) return@awaitEachGesture
                        val downPos = down.position
                        var moved = false
                        var childConsumed = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change != null && change.isConsumed) {
                                childConsumed = true
                            }
                            if (change == null || !change.pressed) {
                                if (!moved && !childConsumed) {
                                    val now = android.os.SystemClock.uptimeMillis()
                                    val third = size.width / 3f
                                    val side = when {
                                        downPos.x < third -> -1
                                        downPos.x > third * 2f -> 1
                                        else -> 0
                                    }
                                    if (isLocked) {
                                        showUnlockPill = !showUnlockPill
                                    } else if (side != 0 && side == lastTapSide && (now - lastTapTime) < 260L) {
                                        pendingSingleTapJob?.cancel()
                                        lastTapTime = 0L
                                        lastTapSide = 0
                                        controlsVisible = false
                                        triggerDoubleTapSeek(isRight = side > 0)
                                    } else {
                                        pendingSingleTapJob?.cancel()
                                        lastTapTime = now
                                        lastTapSide = side
                                        pendingSingleTapJob = scope.launch {
                                            delay(65L)
                                            controlsVisible = !controlsVisible
                                        }
                                    }
                                }
                                break
                            }
                            if ((change.position - downPos).getDistance() > 20f) {
                                moved = true
                            }
                        }
                    }
                }
                // Only two clean, non-annoying gestures: vertical drag down (YouTube Premium minimize/exit) & pinch zoom
                .pointerInput(isLocked, isFullscreen) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (isLocked || down.isConsumed) return@awaitEachGesture

                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)
                        var totalDx = 0f
                        var totalDy = 0f
                        var mode = 0 // 0=none, 1=vertical drag down, 2=pinch
                        var lastZoomAt = 0L

                        while (true) {
                            val event = awaitPointerEvent()
                            val pressedCount = event.changes.count { it.pressed }
                            if (pressedCount == 0) {
                                if (mode == 1) {
                                    val velocityY = velocityTracker.calculateVelocity().y
                                    isDraggingDown = false
                                    if (!isFullscreen && (dragY > 210f || velocityY > 560f)) {
                                        dragY = 0f
                                        onMinimize()
                                    } else if (isFullscreen && (dragY > 150f || velocityY > 520f)) {
                                        dragY = 0f
                                        onToggleFullscreen()
                                    } else {
                                        dragY = 0f
                                    }
                                }
                                break
                            }

                            if (pressedCount >= 2) {
                                val zoom = event.calculateZoom()
                                val now = System.currentTimeMillis()
                                if (abs(zoom - 1f) > 0.09f && now - lastZoomAt > 500L) {
                                    mode = 2
                                    isDraggingDown = false
                                    dragY = 0f
                                    lastZoomAt = now
                                    val nextMode = if (zoom > 1f) AspectMode.CROP else AspectMode.FIT
                                    onSetAspect(nextMode)
                                    triggerCenterPill(if (nextMode == AspectMode.CROP) "ZOOM" else "FIT")
                                }
                                continue
                            }

                            val change = event.changes.firstOrNull() ?: continue
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val delta = change.positionChange()
                            totalDx += delta.x
                            totalDy += delta.y

                            if (mode == 0 && totalDy > 20f && totalDy > abs(totalDx) * 1.45f) {
                                mode = 1
                                isDraggingDown = true
                            }

                            if (mode == 1) {
                                change.consume()
                                dragY = totalDy.coerceIn(0f, 560f)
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
                        setShutterBackgroundColor(AndroidColor.TRANSPARENT)
                        setKeepContentOnPlayerReset(true)
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    }
                },
                update = { pv ->
                    if (pv.player !== player) pv.player = player
                    pv.resizeMode = when (aspectMode) {
                        AspectMode.CROP -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        AspectMode.FILL, AspectMode.RATIO_16_9, AspectMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                    pv.subtitleView?.let { sv ->
                        sv.setFractionalTextSize(0.0533f * (settings.subtitleSizeSp / 19f))
                        // Push subtitles cleanly above fullscreen bottom bar so they stay 100% legible
                        sv.setBottomPaddingFraction(
                            if (isFullscreen && controlsVisible && !isLocked) 0.28f else 0.06f
                        )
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

            CenterStatusPill(
                visible = centerPillText != null,
                text = centerPillText.orEmpty(),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp)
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

            // Snappy airy YouTube Controls Overlay (NO heavy dark shadow!)
            AnimatedVisibility(
                visible = controlsVisible && !isLocked && playbackState.errorMessage == null,
                enter = fadeIn(tween(65)),
                exit = fadeOut(tween(95)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0x6B000000),
                                0.22f to Color.Transparent,
                                0.72f to Color.Transparent,
                                1f to Color(0x7D000000)
                            )
                        )
                ) {
                    // Subtle drag indicator at top center in portrait
                    if (!isFullscreen) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp)
                                .width(32.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.36f))
                        )
                    }

                    // Top bar — clean floating minimal white icons matching real YouTube
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 8.dp, vertical = if (isFullscreen) 10.dp else 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        KuroIconButton(
                            onClick = { if (isFullscreen) onToggleFullscreen() else onMinimize() },
                            size = 38.dp
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Rounded.CloseFullscreen else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Minimize",
                                tint = Color.White,
                                modifier = Modifier.size(25.dp)
                            )
                        }

                        if (isFullscreen) {
                            Spacer(Modifier.width(4.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = video.title,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subMeta = buildString {
                                    append(video.folderName)
                                    FormatUtils.formatResolutionBadge(playbackState.videoWidth, playbackState.videoHeight)
                                        ?.let { append(" • $it") }
                                }
                                Text(text = subMeta, color = Color(0xD9FFFFFF), fontSize = 11.5.sp, maxLines = 1)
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
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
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
                                if (playbackState.subtitleTracks.any { !it.isOff }) onToggleSubtitleQuick()
                                else sheetPage = PlayerSheetPage.SUBTITLES
                            },
                            size = 38.dp
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                KuroMorphIcon(
                                    icon = if (playbackState.subtitlesEnabled) Icons.Rounded.Subtitles else Icons.Rounded.SubtitlesOff,
                                    contentDescription = "Subtitles",
                                    tint = Color.White,
                                    size = 21.dp
                                )
                                if (playbackState.subtitlesEnabled) {
                                    Box(
                                        modifier = Modifier
                                            .width(14.dp)
                                            .height(2.dp)
                                            .background(accentBrush(accent, accentEnd))
                                    )
                                }
                            }
                        }
                        KuroIconButton(onClick = onEnterPip, size = 38.dp) {
                            Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "PiP", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        KuroIconButton(onClick = { onSetLocked(true); showUnlockPill = true }, size = 38.dp) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = "Lock", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        KuroIconButton(onClick = { sheetPage = PlayerSheetPage.MENU }, size = 38.dp) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(21.dp))
                        }
                    }

                    // Center transport cluster — light airy translucent circles (clear video underneath!)
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(if (isFullscreen) 24.dp else 28.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KuroIconButton(
                            onClick = onPrevious,
                            size = 44.dp,
                            modifier = Modifier.background(Color(0x3D000000), CircleShape)
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(26.dp))
                        }

                        if (isFullscreen) {
                            KuroIconButton(
                                onClick = { triggerDoubleTapSeek(isRight = false) },
                                size = 44.dp,
                                modifier = Modifier.background(Color(0x3D000000), CircleShape)
                            ) {
                                Icon(Icons.Rounded.Replay10, contentDescription = "Rewind 10s", tint = Color.White, modifier = Modifier.size(25.dp))
                            }
                        }

                        KuroIconButton(
                            onClick = onTogglePlay,
                            size = if (isFullscreen) 64.dp else 58.dp,
                            modifier = Modifier.background(Color(0x52000000), CircleShape)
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
                                modifier = Modifier.background(Color(0x3D000000), CircleShape)
                            ) {
                                Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(25.dp))
                            }
                        }

                        KuroIconButton(
                            onClick = onNext,
                            size = 44.dp,
                            modifier = Modifier.background(Color(0x3D000000), CircleShape)
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                    }

                    // Bottom bar: subtle timestamp, seekbar, clean fullscreen pills
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(
                                start = 14.dp,
                                end = 10.dp,
                                bottom = if (isFullscreen) 10.dp else 14.dp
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
                                    .background(Color(0x42000000))
                                    .clickable { showRemaining = !showRemaining }
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(timeDisplay, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                if (playbackState.durationMs > 0L) {
                                    Text(
                                        text = " / ${FormatUtils.formatDuration(playbackState.durationMs)}",
                                        color = Color(0xD6FFFFFF),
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
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(FormatUtils.formatSpeed(playbackState.playbackSpeed), color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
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

            // Flush edge-to-edge seekbar in Portrait mode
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
    }

    // Single persistent layout tree — AndroidView/SurfaceView stays mounted across Portrait <-> Fullscreen
    // eliminating the hardware SurfaceView destroy/recreate black flash and delay completely!
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (isFullscreen || isInPip) Color.Black
                else Color.Black.copy(alpha = (1f - collapseFraction * 0.85f).coerceIn(0f, 1f))
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (isFullscreen) {
                        translationY = animDragY * 0.40f
                        val s = 1f - (collapseFraction * 0.06f)
                        scaleX = s
                        scaleY = s
                    } else if (!isInPip) {
                        translationY = animDragY
                        val s = 1f - (collapseFraction * 0.14f)
                        scaleX = s
                        scaleY = s
                    } else {
                        translationY = 0f
                        scaleX = 1f
                        scaleY = 1f
                    }
                }
                .then(
                    if (isFullscreen || isInPip) Modifier
                    else Modifier
                        .clip(RoundedCornerShape(topStart = sheetCornerDp, topEnd = sheetCornerDp))
                        .background(KuroColors.Black)
                        .statusBarsPadding()
                )
        ) {
            // Child 0 ALWAYS stays playerViewport — zero SurfaceView recreation!
            playerViewport(
                if (isFullscreen || isInPip) Modifier.fillMaxSize()
                else Modifier.fillMaxWidth().aspectRatio(smoothAspectRatio)
            )

            if (!isFullscreen && !isInPip) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .graphicsLayer { alpha = (1f - collapseFraction * 1.45f).coerceIn(0f, 1f) }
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
                            val realW = maxOf(playbackState.videoWidth, video.width)
                            val realH = maxOf(playbackState.videoHeight, video.height)
                            val infoLine = buildString {
                                append(video.folderName)
                                if (realW > 0 && realH > 0) append(" • ${realW}×${realH}")
                                if (video.sizeBytes > 0L) append(" • ${FormatUtils.formatFileSize(video.sizeBytes)}")
                                append(" • ${FormatUtils.formatContainer(video.mimeType, video.displayName)}")
                            }
                            Text(text = infoLine, color = KuroColors.TextSecondary, fontSize = 12.5.sp)
                        }
                    }

                    // Glassy YouTube Action Pills Bar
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
                                                .kuroFrostedOverlay(RoundedCornerShape(12.dp), Color(0xCC141418), rimTopAlpha = 0.22f)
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

                    item { Spacer(Modifier.height(34.dp)) }
                }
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
    val fillColor by animateColorAsState(
        targetValue = if (active) accent.copy(alpha = 0.30f) else Color(0x42000000),
        animationSpec = tween(120),
        label = "fsPillBg"
    )
    Row(
        modifier = Modifier
            .kuroPressScale(0.92f)
            .kuroFrostedOverlay(RoundedCornerShape(20.dp), fillColor = fillColor, rimTopAlpha = if (active) 0.30f else 0.14f, rimWidth = 0.55.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        KuroMorphIcon(icon, null, Color.White, size = 16.dp)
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
    val fill by animateColorAsState(
        targetValue = if (highlighted) accent.copy(alpha = 0.22f) else Color(0xCC18181C),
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
            .kuroFrostedOverlay(RoundedCornerShape(20.dp), fillColor = fill, rimTopAlpha = if (highlighted) 0.45f else 0.22f)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        KuroMorphIcon(icon = icon, contentDescription = null, tint = contentColor, size = 18.dp)
        Text(text = label, color = contentColor, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
    }
}
