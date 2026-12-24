package com.kurovid.player.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.material3.IconButton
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

@Composable
fun VideoThumbnailBox(
    video: VideoItem,
    progressFraction: Float,
    showResolutionBadge: Boolean,
    isFavorite: Boolean,
    modifier: Modifier = Modifier,
    cornerRadiusDp: Int = 0
) {
    val context = LocalContext.current
    val accent = LocalKuroAccent.current
    val shape = if (cornerRadiusDp > 0) RoundedCornerShape(cornerRadiusDp.dp) else RoundedCornerShape(0.dp)
    val resBadge = if (showResolutionBadge) FormatUtils.formatResolutionBadge(video.width, video.height) else null

    Box(
        modifier = modifier
            .clip(shape)
            .background(KuroColors.SurfaceElevated)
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
                    modifier = Modifier.size(34.dp)
                )
            }
        } else {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(video.uri)
                    .videoFrameMillis(if (video.durationMs > 3000L) minOf(2500L, video.durationMs / 4L) else 0L)
                    .crossfade(true)
                    .build(),
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Top-left resolution / HD / 4K badge
        if (resBadge != null || isFavorite) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (resBadge != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xB3000000))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = resBadge,
                            color = if (video.is4K) accent else Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.2.sp
                        )
                    }
                }
                if (isFavorite) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color(0xB3000000)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }

        // Bottom-right duration badge (YouTube tabular black pill)
        if (video.durationMs > 0L) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 8.dp, bottom = if (progressFraction > 0f) 10.dp else 8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xD9000000))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = FormatUtils.formatDuration(video.durationMs),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.1.sp
                )
            }
        }

        // Flush red resume bar across bottom edge (signature YouTube UX)
        if (progressFraction > 0.01f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color(0x66FFFFFF))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .background(accent)
                )
            }
        }
    }
}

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
            .fillMaxWidth()
            .background(KuroColors.Black)
            .clickable(onClick = onClick)
    ) {
        VideoThumbnailBox(
            video = video,
            progressFraction = progressFraction,
            showResolutionBadge = showResolutionBadge,
            isFavorite = isFavorite,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 11.dp, bottom = 18.dp),
            verticalAlignment = Alignment.Top
        ) {
            FolderMonogramAvatar(
                folderName = video.folderName,
                size = 38.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    color = if (isWatched) KuroColors.TextSecondary else KuroColors.TextPrimary,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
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
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.size(36.dp)
            ) {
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
            .fillMaxWidth()
            .background(if (isActive) KuroColors.SurfaceElevated else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            VideoThumbnailBox(
                video = video,
                progressFraction = progressFraction,
                showResolutionBadge = showResolutionBadge,
                isFavorite = isFavorite,
                cornerRadiusDp = 8,
                modifier = Modifier
                    .width(146.dp)
                    .aspectRatio(16f / 9f)
            )
            if (isActive) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x88000000)),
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
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = video.title,
                color = if (isActive) accent else Color.White,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = video.folderName,
                color = KuroColors.TextSecondary,
                fontSize = 12.sp,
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
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }
        IconButton(onClick = onMoreClick, modifier = Modifier.size(34.dp)) {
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
            .width(172.dp)
            .clickable(onClick = onClick)
    ) {
        VideoThumbnailBox(
            video = video,
            progressFraction = progressFraction,
            showResolutionBadge = false,
            isFavorite = isFavorite,
            cornerRadiusDp = 10,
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
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = video.folderName,
            color = KuroColors.TextTertiary,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
