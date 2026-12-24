package com.kurovid.player.ui.player

import android.app.Activity
import android.content.Context
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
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
import com.kurovid.player.ui.components.VideoInfoDialog
import com.kurovid.player.ui.theme.KuroColors
import com.kurovid.player.ui.theme.LocalKuroAccent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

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
    val context = LocalContext.current
    val activity = context as? Activity
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val accent = LocalKuroAccent.current

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    var controlsVisible by remember { mutableStateOf(true) }
    var isScrubbingBar by remember { mutableStateOf(false) }
    var scrubBarPreviewMs by remember { mutableLongStateOf(0L) }
    var showRemaining by remember { mutableStateOf(false) }
    var showUnlockPill by remember { mutableStateOf(false) }
    var isBoosting2x by remember { mutableStateOf(false) }

    var doubleTapSide by remember { mutableStateOf<SeekRippleSide?>(null) }
    var doubleTapTotalSec by remember { mutableIntStateOf(0) }
    var doubleTapJob by remember { mutableStateOf<Job?>(null) }

    var showBrightnessHud by remember { mutableStateOf(false) }
    var brightnessLevel by remember {
        mutableFloatStateOf(activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.5f)
    }
    var showVolumeHud by remember { mutableStateOf(false) }
    var volumeLevel by remember {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume)
    }
    var hudHideJob by remember { mutableStateOf<Job?>(null) }

    var horizScrubActive by remember { mutableStateOf(false) }
    var horizScrubStartMs by remember { mutableLongStateOf(0L) }
    var horizScrubTargetMs by remember { mutableLongStateOf(0L) }
    var horizScrubDeltaMs by remember { mutableLongStateOf(0L) }

    var centerPillText by remember { mutableStateOf<String?>(null) }
    var centerPillJob by remember { mutableStateOf<Job?>(null) }

    var sheetPage by remember { mutableStateOf<PlayerSheetPage?>(null) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var titleExpanded by remember { mutableStateOf(false) }

    val videoBookmarks = remember(library.bookmarks, video.id) {
        library.bookmarks.filter { it.videoId == video.id }
    }

    // Keep screen on while actively playing in watch view
    DisposableEffect(playbackState.isPlaying) {
        view.keepScreenOn = playbackState.isPlaying
        onDispose { view.keepScreenOn = false }
    }

    // Auto-hide controls after timeout
    LaunchedEffect(controlsVisible, playbackState.isPlaying, isScrubbingBar, isLocked, sheetPage) {
        if (controlsVisible && playbackState.isPlaying && !isScrubbingBar && !isLocked && sheetPage == null) {
            delay(settings.controlsTimeoutMs)
            controlsVisible = false
        }
    }

    // Auto-hide unlock pill when locked
    LaunchedEffect(showUnlockPill) {
        if (showUnlockPill) {
            delay(2500L)
            showUnlockPill = false
        }
    }

    // Back handler: exit fullscreen first, otherwise minimize to mini-player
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
            delay(1100L)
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
            delay(750L)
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
                .pointerInput(isLocked, settings.swipeBrightnessVolume, settings.horizontalSwipeSeek, playbackState.durationMs, isFullscreen) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (isLocked) return@awaitEachGesture

                        var totalDx = 0f
                        var totalDy = 0f
                        var gestureMode = 0 // 0=none, 1=horiz scrub, 2=brightness, 3=volume, 4=vertical window swipe, 5=pinch
                        var lastZoomAt = 0L
                        val slop = 18f
                        val isLeftHalf = down.position.x < size.width / 2f

                        while (true) {
                            val event = awaitPointerEvent()
                            val pressedCount = event.changes.count { it.pressed }
                            if (pressedCount == 0) {
                                if (gestureMode == 1) {
                                    horizScrubActive = false
                                    onSeekTo(horizScrubTargetMs)
                                } else if (gestureMode == 2 || gestureMode == 3) {
                                    hudHideJob?.cancel()
                                    hudHideJob = scope.launch {
                                        delay(700L)
                                        showBrightnessHud = false
                                        showVolumeHud = false
                                    }
                                } else if (gestureMode == 4) {
                                    if (!isFullscreen && totalDy > 140f) {
                                        onMinimize()
                                    } else if (isFullscreen && totalDy > 160f) {
                                        onToggleFullscreen()
                                    }
                                }
                                break
                            }

                            if (pressedCount >= 2) {
                                val zoom = event.calculateZoom()
                                val now = System.currentTimeMillis()
                                if (abs(zoom - 1f) > 0.08f && now - lastZoomAt > 500L) {
                                    gestureMode = 5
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
                                        hudHideJob?.cancel()
                                    }
                                } else if (abs(totalDy) > slop && abs(totalDy) > abs(totalDx) * 1.35f) {
                                    val isCenterStrip = down.position.x in (size.width * 0.38f)..(size.width * 0.62f)
                                    if (settings.swipeBrightnessVolume && !isCenterStrip) {
                                        gestureMode = if (isLeftHalf) 2 else 3
                                        hudHideJob?.cancel()
                                        if (gestureMode == 2) showBrightnessHud = true
                                        else {
                                            volumeLevel = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume
                                            showVolumeHud = true
                                        }
                                    } else {
                                        gestureMode = 4
                                    }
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
                                    val step = -delta.y / (size.height * 0.75f)
                                    brightnessLevel = (brightnessLevel + step).coerceIn(0.02f, 1.0f)
                                    activity?.window?.let { win ->
                                        val lp = win.attributes
                                        lp.screenBrightness = brightnessLevel
                                        win.attributes = lp
                                    }
                                }
                                3 -> {
                                    change.consume()
                                    val step = -delta.y / (size.height * 0.75f)
                                    volumeLevel = (volumeLevel + step).coerceIn(0f, 1f)
                                    val newStreamVol = (volumeLevel * maxVolume).toInt().coerceIn(0, maxVolume)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newStreamVol, 0)
                                }
                            }
                        }
                    }
                }
        ) {
            // ExoPlayer surface wrapped cleanly in AndroidView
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

            // If in PiP, render clean unobstructed video only
            if (isInPip) return@Box

            // Double tap seek ripple
            DoubleTapSeekOverlay(
                side = doubleTapSide,
                accumulatedSeconds = doubleTapTotalSec
            )

            // Buffering spinner
            if (playbackState.isBuffering && playbackState.errorMessage == null) {
                CircularProgressIndicator(
                    color = accent,
                    strokeWidth = 3.dp,
                    modifier = Modifier
                        .size(44.dp)
                        .align(Alignment.Center)
                )
            }

            // Long-press 2x speed pill
            SpeedBoostPill(
                visible = isBoosting2x,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp)
            )

            // Vertical Brightness HUD (left side)
            VerticalLevelHud(
                visible = showBrightnessHud,
                isBrightness = true,
                levelFraction = brightnessLevel,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 18.dp)
            )

            // Vertical Volume HUD (right side)
            VerticalLevelHud(
                visible = showVolumeHud,
                isBrightness = false,
                levelFraction = volumeLevel,
                extraLabel = if (audioBoostPercent > 100 && volumeLevel >= 0.99f) "${audioBoostPercent}%" else null,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 18.dp)
            )

            // Horizontal scrub preview pill
            HorizontalScrubPill(
                visible = horizScrubActive,
                targetMs = horizScrubTargetMs,
                deltaMs = horizScrubDeltaMs,
                durationMs = playbackState.durationMs,
                modifier = Modifier.align(Alignment.Center)
            )

            // Brief status pill (e.g., aspect ratio change on pinch)
            CenterStatusPill(
                visible = centerPillText != null && !horizScrubActive && !isBoosting2x,
                text = centerPillText.orEmpty(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 48.dp)
            )

            // Resume notice pill
            ResumeNoticePill(
                positionMs = if (!isLocked && !isBoosting2x) resumeNoticeMs else null,
                onStartOver = {
                    onDismissResume()
                    onSeekTo(0L)
                },
                onDismiss = onDismissResume,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (isFullscreen) 78.dp else 44.dp)
            )

            // Locked screen pill
            if (isLocked) {
                LockedScreenPill(
                    visible = showUnlockPill,
                    onUnlock = {
                        onSetLocked(false)
                        controlsVisible = true
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp)
                )
            }

            // Full YouTube-style Controls Overlay
            AnimatedVisibility(
                visible = controlsVisible && !isLocked && playbackState.errorMessage == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0xCC000000),
                                0.35f to Color(0x55000000),
                                0.65f to Color(0x55000000),
                                1f to Color(0xCC000000)
                            )
                        )
                ) {
                    // Top bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 6.dp, vertical = if (isFullscreen) 12.dp else 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { if (isFullscreen) onToggleFullscreen() else onMinimize() }) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Rounded.CloseFullscreen else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Minimize",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        if (isFullscreen) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = video.title,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = video.folderName,
                                    color = Color(0xCCFFFFFF),
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }

                        if (sleepMode != SleepTimerMode.OFF) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accent.copy(alpha = 0.25f))
                                    .clickable { sheetPage = PlayerSheetPage.SLEEP }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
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

                        // Subtitles quick CC toggle with YouTube underline indicator
                        IconButton(
                            onClick = {
                                if (playbackState.subtitleTracks.any { !it.isOff }) {
                                    onToggleSubtitleQuick()
                                } else {
                                    sheetPage = PlayerSheetPage.SUBTITLES
                                }
                            }
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.Subtitles,
                                    contentDescription = "Subtitles",
                                    tint = if (playbackState.subtitlesEnabled) Color.White else Color(0xCCFFFFFF),
                                    modifier = Modifier.size(22.dp)
                                )
                                if (playbackState.subtitlesEnabled) {
                                    Spacer(Modifier.height(2.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(16.dp)
                                            .height(2.dp)
                                            .background(accent)
                                    )
                                }
                            }
                        }

                        IconButton(onClick = onEnterPip) {
                            Icon(
                                imageVector = Icons.Rounded.PictureInPictureAlt,
                                contentDescription = "PiP",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        IconButton(onClick = { onSetLocked(true); showUnlockPill = true }) {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = "Lock",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        IconButton(onClick = { sheetPage = PlayerSheetPage.MENU }) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Center transport controls (Prev / Play-Pause / Next)
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(if (isFullscreen) 42.dp else 28.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onPrevious,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0x55000000))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "Previous",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(if (isFullscreen) 68.dp else 60.dp)
                                .clip(CircleShape)
                                .background(Color(0x88000000))
                                .clickable(onClick = onTogglePlay),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!playbackState.isBuffering) {
                                Icon(
                                    imageVector = when {
                                        playbackState.isEnded -> Icons.Rounded.Replay
                                        playbackState.isPlaying -> Icons.Rounded.Pause
                                        else -> Icons.Rounded.PlayArrow
                                    },
                                    contentDescription = "Play/Pause",
                                    tint = Color.White,
                                    modifier = Modifier.size(if (isFullscreen) 40.dp else 36.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onNext,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0x55000000))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Next",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    // Bottom metadata + fullscreen toggle row
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(
                                start = 14.dp,
                                end = 8.dp,
                                bottom = if (isFullscreen) 16.dp else 14.dp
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
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { showRemaining = !showRemaining }
                                    .padding(vertical = 4.dp, horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = timeDisplay,
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (playbackState.durationMs > 0L) {
                                    Text(
                                        text = " / ${FormatUtils.formatDuration(playbackState.durationMs)}",
                                        color = Color(0xB3FFFFFF),
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            Spacer(Modifier.width(10.dp))

                            if (playbackState.playbackSpeed != 1.0f) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0x55FFFFFF))
                                        .clickable { sheetPage = PlayerSheetPage.SPEED }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = FormatUtils.formatSpeed(playbackState.playbackSpeed),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(Modifier.weight(1f))

                            if (isFullscreen) {
                                IconButton(
                                    onClick = {
                                        val next = onCycleAspect()
                                        triggerCenterPill(next.name.replace('_', ':'))
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AspectRatio,
                                        contentDescription = "Aspect ratio",
                                        tint = Color.White,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }

                            IconButton(onClick = onToggleFullscreen) {
                                Icon(
                                    imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                    contentDescription = "Fullscreen",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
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
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                )
            }

            // Error Overlay
            playbackState.errorMessage?.let { err ->
                PlayerErrorOverlay(
                    message = err,
                    onRetry = onRetry
                )
            }
        }
    }

    if (isFullscreen || isInPip) {
        playerViewport(Modifier.fillMaxSize())
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(KuroColors.Black)
                .statusBarsPadding()
        ) {
            playerViewport(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            )

            // Scrollable YouTube-style Watch Details + Action Pills + Up Next Queue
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
                            lineHeight = 24.sp,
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
                            val fmt = FormatUtils.formatContainer(video.mimeType, video.displayName)
                            append(" • $fmt")
                        }
                        Text(
                            text = infoLine,
                            color = KuroColors.TextSecondary,
                            fontSize = 12.5.sp
                        )
                    }
                }

                // Signature YouTube horizontal action pills bar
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
                            ActionPill(
                                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                label = stringResource(R.string.save)
                            ) { onOpenPlaylistPicker(video) }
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
                                icon = Icons.Rounded.Subtitles,
                                label = stringResource(R.string.action_subtitle),
                                highlighted = playbackState.subtitlesEnabled
                            ) { sheetPage = PlayerSheetPage.SUBTITLES }
                        }
                        item {
                            ActionPill(
                                icon = Icons.Rounded.PictureInPictureAlt,
                                label = stringResource(R.string.action_pip)
                            ) { onEnterPip() }
                        }
                        item {
                            ActionPill(
                                icon = Icons.Rounded.Headphones,
                                label = stringResource(R.string.action_background)
                            ) { onMinimize() }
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
                            ActionPill(
                                icon = Icons.Rounded.Info,
                                label = stringResource(R.string.info)
                            ) { showInfoDialog = true }
                        }
                        item {
                            ActionPill(
                                icon = Icons.Rounded.Share,
                                label = stringResource(R.string.share)
                            ) { onShare(video) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = KuroColors.Divider)
                }

                // Bookmarks strip (if any exist for this video)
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
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(KuroColors.SurfaceElevated)
                                            .border(1.dp, KuroColors.Hairline, RoundedCornerShape(10.dp))
                                            .clickable { onSeekTo(bm.positionMs) }
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = FormatUtils.formatDuration(bm.positionMs),
                                            color = accent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (bm.note.isNotBlank()) {
                                            Text(
                                                text = bm.note,
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Up Next Queue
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
        VideoInfoDialog(
            video = video,
            stats = playbackState.techStats,
            onDismiss = { showInfoDialog = false }
        )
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
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (highlighted) accent.copy(alpha = 0.22f) else KuroColors.SurfaceChip)
            .border(
                width = 1.dp,
                color = if (highlighted) accent.copy(alpha = 0.6f) else Color.Transparent,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) accent else Color.White,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            color = if (highlighted) accent else Color.White,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
