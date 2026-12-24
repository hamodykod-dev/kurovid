package com.kurovid.player.ui.player

import android.graphics.Bitmap
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurovid.player.data.FormatUtils
import com.kurovid.player.data.VideoBookmark
import com.kurovid.player.player.FramePreviewLoader
import com.kurovid.player.ui.theme.LocalKuroAccent
import com.kurovid.player.ui.theme.LocalKuroAccentEnd
import kotlin.math.roundToInt

@Composable
fun YouTubeSeekbar(
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    videoUri: String,
    isStream: Boolean,
    bookmarks: List<VideoBookmark>,
    framePreviewLoader: FramePreviewLoader,
    hapticsEnabled: Boolean,
    showAlwaysThumb: Boolean,
    onSeekPreviewChange: (Boolean, Long) -> Unit,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalKuroAccent.current
    val accentEnd = LocalKuroAccentEnd.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var widthPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val playedFraction = if (durationMs > 0L) {
        if (isDragging) dragFraction else (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val bufferedFraction = if (durationMs > 0L) {
        (bufferedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val previewMs = (dragFraction * durationMs).toLong().coerceIn(0L, durationMs.coerceAtLeast(0L))

    LaunchedEffect(isDragging, previewMs / 2000L, videoUri) {
        if (isDragging && !isStream && durationMs > 0L) {
            previewBitmap = framePreviewLoader.getFrameAt(videoUri, previewMs, isStream)
        } else if (!isDragging) {
            previewBitmap = null
        }
    }

    val trackHeight by animateDpAsState(targetValue = if (isDragging) 5.5.dp else 3.dp, label = "trackH")
    val thumbRadius by animateDpAsState(
        targetValue = when {
            isDragging -> 9.5.dp
            showAlwaysThumb -> 6.5.dp
            else -> 0.dp
        },
        label = "thumbR"
    )

    // Always render seek timeline LTR even on Arabic RTL devices (matches modern YouTube)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) },
            contentAlignment = Alignment.BottomStart
        ) {
            if (isDragging && durationMs > 0L) {
                val cardWidthDp = if (previewBitmap != null) 148.dp else 76.dp
                val cardWidthPx = with(density) { cardWidthDp.toPx() }
                val rawX = (dragFraction * widthPx) - (cardWidthPx / 2f)
                val clampedX = rawX.coerceIn(8f, (widthPx - cardWidthPx - 8f).coerceAtLeast(8f))

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset { IntOffset(clampedX.roundToInt(), with(density) { (-34).dp.roundToPx() }) }
                        .width(cardWidthDp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    previewBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(83.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.5.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xE6000000))
                            .border(0.7.dp, Color(0x33FFFFFF), RoundedCornerShape(8.dp))
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = FormatUtils.formatDuration(previewMs),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .pointerInput(durationMs) {
                        if (durationMs <= 0L) return@pointerInput
                        detectTapGestures { offset ->
                            val frac = (offset.x / widthPx).coerceIn(0f, 1f)
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSeekTo((frac * durationMs).toLong())
                        }
                    }
                    .pointerInput(durationMs) {
                        if (durationMs <= 0L) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                dragFraction = (offset.x / widthPx).coerceIn(0f, 1f)
                                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSeekPreviewChange(true, (dragFraction * durationMs).toLong())
                            },
                            onDragEnd = {
                                val target = (dragFraction * durationMs).toLong()
                                isDragging = false
                                onSeekPreviewChange(false, target)
                                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSeekTo(target)
                            },
                            onDragCancel = {
                                isDragging = false
                                onSeekPreviewChange(false, positionMs)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                dragFraction = (change.position.x / widthPx).coerceIn(0f, 1f)
                                onSeekPreviewChange(true, (dragFraction * durationMs).toLong())
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                ) {
                    val cy = size.height / 2f
                    val hPx = trackHeight.toPx()
                    val radius = CornerRadius(hPx / 2f, hPx / 2f)

                    // Base track
                    drawRoundRect(
                        color = Color(0x4DFFFFFF),
                        topLeft = Offset(0f, cy - hPx / 2f),
                        size = Size(size.width, hPx),
                        cornerRadius = radius
                    )

                    // Buffered track
                    if (bufferedFraction > 0f) {
                        drawRoundRect(
                            color = Color(0x88FFFFFF),
                            topLeft = Offset(0f, cy - hPx / 2f),
                            size = Size(size.width * bufferedFraction, hPx),
                            cornerRadius = radius
                        )
                    }

                    // Bookmark ticks
                    if (durationMs > 0L) {
                        bookmarks.forEach { bm ->
                            val frac = (bm.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                            drawCircle(
                                color = Color(0xFFFFD54F),
                                radius = 3.dp.toPx(),
                                center = Offset(size.width * frac, cy)
                            )
                        }
                    }

                    // Modern YouTube red-to-magenta gradient played track
                    if (playedFraction > 0f) {
                        val playedW = size.width * playedFraction
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(accent, accentEnd),
                                startX = 0f,
                                endX = playedW.coerceAtLeast(1f)
                            ),
                            topLeft = Offset(0f, cy - hPx / 2f),
                            size = Size(playedW, hPx),
                            cornerRadius = radius
                        )
                    }

                    // Glowing thumb dot
                    val thumbPx = thumbRadius.toPx()
                    if (thumbPx > 0.5f) {
                        val cx = (size.width * playedFraction).coerceIn(thumbPx, size.width - thumbPx)
                        if (isDragging) {
                            drawCircle(
                                color = accentEnd.copy(alpha = 0.30f),
                                radius = thumbPx * 2.0f,
                                center = Offset(cx, cy)
                            )
                        }
                        drawCircle(
                            color = accentEnd,
                            radius = thumbPx,
                            center = Offset(cx, cy)
                        )
                    }
                }
            }
        }
    }
}
