package com.kurovid.player.ui.components

import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.kurovid.player.data.VideoItem
import com.kurovid.player.ui.theme.LocalKuroAccent
import com.kurovid.player.ui.theme.LocalKuroAccentEnd
import com.kurovid.player.ui.theme.accentBrush
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Exact Modern YouTube Floating Corner Mini-Player (matching the live rounded 16:9 PiP card):
 * - Plays live video inside a compact rounded floating window (~184dp × 104dp)
 * - Clean circular Pause/Play (top-left) and Close X (top-right) buttons — zero text clutter
 * - Drag freely to snap to left or right corner above the bottom navigation bar
 * - Swipe off-screen sideways (or drag sharply down) to close playback
 * - Tap the video window (or flick up) to expand straight back into the Watch Player
 */
@Composable
fun FloatingYouTubeMiniPlayer(
    video: VideoItem,
    player: Player?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    nativeAspectRatio: Float,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val accent = LocalKuroAccent.current
    val accentEnd = LocalKuroAccentEnd.current

    val clampedRatio = nativeAspectRatio.coerceIn(1.25f, 1.9f)
    val cardWidthDp = 186.dp
    val cardHeightDp = (186f / clampedRatio).dp
    val sideMarginDp = 12.dp
    val bottomClearanceDp = 82.dp

    var snappedToRight by remember { mutableStateOf(false) } // Default bottom-left like modern YouTube!
    var dragging by remember { mutableStateOf(false) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val parentWPx = with(density) { maxWidth.toPx() }
        val cardWPx = with(density) { cardWidthDp.toPx() }
        val marginPx = with(density) { sideMarginDp.toPx() }
        val maxAnchorX = (parentWPx - cardWPx - marginPx).coerceAtLeast(marginPx)
        val targetAnchorX = if (snappedToRight) maxAnchorX else marginPx

        val animX by animateFloatAsState(
            targetValue = if (dragging) targetAnchorX + dragOffsetX else targetAnchorX,
            animationSpec = if (dragging) {
                spring(stiffness = Spring.StiffnessHigh, dampingRatio = 1f)
            } else {
                spring(stiffness = 460f, dampingRatio = 0.80f)
            },
            label = "miniSnapX"
        )
        val animY by animateFloatAsState(
            targetValue = if (dragging) dragOffsetY else 0f,
            animationSpec = if (dragging) {
                spring(stiffness = Spring.StiffnessHigh, dampingRatio = 1f)
            } else {
                spring(stiffness = 460f, dampingRatio = 0.82f)
            },
            label = "miniSnapY"
        )

        val dismissFade = (1f - (abs(if (dragging) dragOffsetX else 0f) / (cardWPx * 1.35f)) -
            ((if (dragging) dragOffsetY.coerceAtLeast(0f) else 0f) / 300f)).coerceIn(0.25f, 1f)

        val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
        val shape = RoundedCornerShape(14.dp)
        val tapInteraction = remember { MutableInteractionSource() }

        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = bottomClearanceDp)
                .offset { IntOffset(animX.roundToInt(), animY.roundToInt()) }
                .width(cardWidthDp)
                .height(cardHeightDp)
                .graphicsLayer { alpha = dismissFade }
                .clip(shape)
                .background(Color.Black)
                .border(0.8.dp, Color(0x2EFFFFFF), shape)
                .pointerInput(video.id, snappedToRight, maxAnchorX) {
                    detectDragGestures(
                        onDragStart = {
                            dragging = true
                            dragOffsetX = 0f
                            dragOffsetY = 0f
                        },
                        onDragCancel = {
                            dragging = false
                            dragOffsetX = 0f
                            dragOffsetY = 0f
                        },
                        onDragEnd = {
                            val finalX = targetAnchorX + dragOffsetX
                            val dismissLeft = finalX < -cardWPx * 0.25f
                            val dismissRight = finalX > parentWPx - cardWPx * 0.75f
                            val dismissDown = dragOffsetY > 110f
                            val expandUp = dragOffsetY < -140f

                            dragging = false
                            when {
                                dismissLeft || dismissRight || dismissDown -> {
                                    dragOffsetX = 0f
                                    dragOffsetY = 0f
                                    onClose()
                                }
                                expandUp -> {
                                    dragOffsetX = 0f
                                    dragOffsetY = 0f
                                    onExpand()
                                }
                                else -> {
                                    snappedToRight = (finalX + cardWPx / 2f) > (parentWPx / 2f)
                                    dragOffsetX = 0f
                                    dragOffsetY = 0f
                                }
                            }
                        },
                        onDrag = { change, amount ->
                            change.consume()
                            dragOffsetX += amount.x
                            dragOffsetY += amount.y
                        }
                    )
                }
                .clickable(
                    interactionSource = tapInteraction,
                    indication = null,
                    onClick = onExpand
                )
        ) {
            // Static frame behind live surface for zero-black-frame transitions
            if (!video.isStream) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(video.uri)
                        .videoFrameMillis(positionMs.coerceAtLeast(0L))
                        .build(),
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Live video playback inside the floating corner window!
            if (player != null) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            setBackgroundColor(AndroidColor.TRANSPARENT)
                            setShutterBackgroundColor(AndroidColor.TRANSPARENT)
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                        }
                    },
                    update = { pv ->
                        if (pv.player !== player) pv.player = player
                        pv.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Top-left crisp circular Pause / Play button (exact modern YouTube corner placement)
            KuroIconButton(
                onClick = onTogglePlay,
                size = 32.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(7.dp)
                    .background(Color(0x99000000), CircleShape)
            ) {
                KuroMorphIcon(
                    icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = Color.White,
                    size = 19.dp
                )
            }

            // Top-right crisp circular Close X button
            KuroIconButton(
                onClick = onClose,
                size = 30.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
                    .background(Color(0x99000000), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }

            // Thin vibrant gradient progress bar along bottom edge
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(Color(0x40FFFFFF))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .background(accentBrush(accent, accentEnd))
                )
            }
        }
    }
}
