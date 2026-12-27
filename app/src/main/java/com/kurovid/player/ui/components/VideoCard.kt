package com.kurovid.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.kurovid.player.data.FormatUtils
import com.kurovid.player.data.VideoItem
import com.kurovid.player.ui.theme.KuroColors
import com.kurovid.player.ui.theme.LocalKuroAccent
import com.kurovid.player.ui.theme.LocalKuroAccentEnd
import com.kurovid.player.ui.theme.accentBrush

@Composable
fun VideoThumbnailBox(
    video: VideoItem,
    progressFraction: Float,
    showResolutionBadge: Boolean,
    isFavorite: Boolean,
    modifier: Modifier = Modifier,
    cornerRadiusDp: Int = 12,
    compactBadge: Boolean = false
) {
    val context = LocalContext.current
    val accent = LocalKuroAccent.current
    val accentEnd = LocalKuroAccentEnd.current
    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    val resBadge = if (showResolutionBadge) FormatUtils.formatResolutionBadge(video.width, video.height) else null

    Box(
        modifier = modifier
            .clip(shape)
            .background(KuroColors.SurfaceElevated)
            .border(0.6.dp, Color(0x14FFFFFF), shape)
    ) {
        if (video.isStream) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Wifi,
                    contentDescription = null,
                    tint = KuroColors.TextTertiary,
                    modifier = Modifier.size(if (compactBadge) 24.dp else 34.dp)
                )
            }
        } else {
            // Subtle fallback icon visible only if a clip frame cannot be decoded immediately
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF141418)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color(0x38FFFFFF),
                    modifier = Modifier.size(if (compactBadge) 26.dp else 38.dp)
                )
            }
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(video.uri)
                    .videoFrameMillis(if (video.durationMs > 2000L) minOf(1200L, video.durationMs / 6L) else 0L)
                    .crossfade(true)
                    .build(),
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Top-left resolution / HD / 4K badge + Favorite heart
        if (resBadge != null || isFavorite) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(if (compactBadge) 6.dp else 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (resBadge != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xC9000000))
                            .padding(horizontal = if (compactBadge) 4.dp else 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = resBadge,
                            color = if (video.is4K) accent else Color.White,
                            fontSize = if (compactBadge) 9.sp else 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.2.sp
                        )
                    }
                }
                if (isFavorite) {
                    Box(
                        modifier = Modifier
                            .size(if (compactBadge) 18.dp else 20.dp)
                            .clip(CircleShape)
                            .background(Color(0xC9000000)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(if (compactBadge) 10.dp else 12.dp)
                        )
                    }
                }
            }
        }

        // Bottom-right duration badge (modern YouTube rounded pill)
        if (video.durationMs > 0L) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = if (compactBadge) 6.dp else 8.dp,
                        bottom = if (progressFraction > 0f) (if (compactBadge) 7.dp else 10.dp) else (if (compactBadge) 6.dp else 8.dp)
                    )
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xDC000000))
                    .padding(horizontal = if (compactBadge) 5.dp else 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = FormatUtils.formatDuration(video.durationMs),
                    color = Color.White,
                    fontSize = if (compactBadge) 10.sp else 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.1.sp
                )
            }
        }

        // Modern YouTube gradient resume bar across bottom edge
        if (progressFraction > 0.01f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color(0x55FFFFFF))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .background(accentBrush(accent, accentEnd))
                )
            }
        }
    }
}

/**
 * Primary 2×2 Grid Video Card — crisp modern YouTube styling with fast press bounce.
 */
@Composable
fun YouTubeGridCard(
    video: VideoItem,
    progressFraction: Float,
    isFavorite: Boolean,
    isWatched: Boolean,
    showResolutionBadge: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val metaLine = buildString {
        append(video.folderName)
        if (video.sizeBytes > 0L) {
            append(" • ")
            append(FormatUtils.formatFileSize(video.sizeBytes))
        }
    }

    Column(
        modifier = modifier
            .kuroPressScale(0.95f)
            .clip(RoundedCornerShape(14.dp))
            .background(KuroColors.Surface)
            .border(0.7.dp, KuroColors.Divider, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(bottom = 10.dp)
    ) {
        VideoThumbnailBox(
            video = video,
            progressFraction = progressFraction,
            showResolutionBadge = showResolutionBadge,
            isFavorite = isFavorite,
            cornerRadiusDp = 12,
            compactBadge = true,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 9.dp, end = 2.dp, top = 8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    color = if (isWatched) KuroColors.TextSecondary else KuroColors.TextPrimary,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.height(33.dp)
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isWatched) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = KuroColors.TextTertiary,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                    }
                    Text(
                        text = metaLine,
                        color = KuroColors.TextSecondary,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            KuroIconButton(onClick = onMoreClick, size = 28.dp) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Options",
                    tint = KuroColors.TextSecondary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

/**
 * Modern YouTube 2025/2026 Feed Card (rounded 14dp thumbnail with side breathing room).
 */
@Composable
fun YouTubeVideoCard(
    video: VideoItem,
    progressFraction: Float,
    isFavorite: Boolean,
    isWatched: Boolean,
    showResolutionBadge: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val metaLine = buildString {
        append(video.folderName)
        if (video.sizeBytes > 0L) {
            append(" • ")
            append(FormatUtils.formatFileSize(video.sizeBytes))
        }
        val rel = FormatUtils.formatRelativeDate(video.dateAddedSec)
        if (rel.isNotEmpty()) {
            append(" • ")
            append(rel)
        }
    }

    Column(
        modifier = modifier
            .kuroPressScale(0.975f)
            .fillMaxWidth()
            .background(KuroColors.Black)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        VideoThumbnailBox(
            video = video,
            progressFraction = progressFraction,
            showResolutionBadge = showResolutionBadge,
            isFavorite = isFavorite,
            cornerRadiusDp = 14,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            FolderMonogramAvatar(
                folderName = video.folderName,
                size = 36.dp
            )
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    color = if (isWatched) KuroColors.TextSecondary else KuroColors.TextPrimary,
                    fontSize = 14.5.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isWatched) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = KuroColors.TextTertiary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = metaLine,
                        color = KuroColors.TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            KuroIconButton(onClick = onMoreClick, size = 34.dp) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Options",
                    tint = KuroColors.TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun CompactVideoRow(
    video: VideoItem,
    progressFraction: Float,
    isFavorite: Boolean,
    showResolutionBadge: Boolean,
    isActive: Boolean = false,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalKuroAccent.current
    Row(
        modifier = modifier
            .kuroPressScale(0.975f)
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isActive) Color(0xCC18181E) else Color.Transparent)
            .border(
                width = if (isActive) 0.9.dp else 0.dp,
                color = if (isActive) Color(0x38FFFFFF) else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(start = 6.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            VideoThumbnailBox(
                video = video,
                progressFraction = progressFraction,
                showResolutionBadge = showResolutionBadge,
                isFavorite = isFavorite,
                cornerRadiusDp = 10,
                compactBadge = true,
                modifier = Modifier
                    .width(138.dp)
                    .aspectRatio(16f / 9f)
            )
            if (isActive) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x99000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = video.title,
                color = if (isActive) accent else Color.White,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = video.folderName,
                color = KuroColors.TextSecondary,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (video.sizeBytes > 0L || video.width > 0) {
                val extra = buildString {
                    FormatUtils.formatResolutionBadge(video.width, video.height)?.let { append(it) }
                    if (video.sizeBytes > 0L) {
                        if (isNotEmpty()) append(" • ")
                        append(FormatUtils.formatFileSize(video.sizeBytes))
                    }
                }
                Text(
                    text = extra,
                    color = KuroColors.TextTertiary,
                    fontSize = 10.5.sp,
                    maxLines = 1
                )
            }
        }
        KuroIconButton(onClick = onMoreClick, size = 34.dp) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Options",
                tint = KuroColors.TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun ContinueWatchingCard(
    video: VideoItem,
    progressFraction: Float,
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .kuroPressScale(0.95f)
            .width(168.dp)
            .clickable(onClick = onClick)
    ) {
        VideoThumbnailBox(
            video = video,
            progressFraction = progressFraction,
            showResolutionBadge = false,
            isFavorite = isFavorite,
            cornerRadiusDp = 12,
            compactBadge = true,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = video.title,
            color = Color.White,
            fontSize = 12.5.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = video.folderName,
            color = KuroColors.TextTertiary,
            fontSize = 10.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
