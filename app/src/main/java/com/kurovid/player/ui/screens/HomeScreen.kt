package com.kurovid.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurovid.player.R
import com.kurovid.player.data.FilterChip
import com.kurovid.player.data.KuroSettings
import com.kurovid.player.data.LibraryFilterEngine
import com.kurovid.player.data.LibrarySnapshot
import com.kurovid.player.data.SortField
import com.kurovid.player.data.VideoItem
import com.kurovid.player.ui.components.CompactVideoRow
import com.kurovid.player.ui.components.ContinueWatchingCard
import com.kurovid.player.ui.components.KuroFilterChipRow
import com.kurovid.player.ui.components.PartialAccessBanner
import com.kurovid.player.ui.components.PermissionEmptyState
import com.kurovid.player.ui.components.YouTubeVideoCard
import com.kurovid.player.ui.theme.KuroColors
import com.kurovid.player.ui.theme.LocalKuroAccent

@Composable
fun HomeScreen(
    allVideos: List<VideoItem>,
    filteredVideos: List<VideoItem>,
    library: LibrarySnapshot,
    settings: KuroSettings,
    selectedFilter: FilterChip,
    sortField: SortField,
    isScanning: Boolean,
    hasFullPermission: Boolean,
    hasPartialPermission: Boolean,
    bottomPaddingDp: Int,
    onSelectFilter: (FilterChip) -> Unit,
    onOpenSort: () -> Unit,
    onRequestPermission: () -> Unit,
    onPickFile: () -> Unit,
    onPlayVideo: (VideoItem, List<VideoItem>) -> Unit,
    onVideoMore: (VideoItem) -> Unit
) {
    val accent = LocalKuroAccent.current
    val inProgressVideos = allVideos.filter {
        val pos = library.positions[it.id] ?: 0L
        val watched = it.id in library.watchedIds
        pos > 3000L && !watched && (it.durationMs <= 0L || pos < (it.durationMs * 0.92f).toLong())
    }.sortedByDescending { vid ->
        library.history.find { it.videoId == vid.id }?.watchedAtMs ?: 0L
    }.take(10)

    if (!hasFullPermission && !hasPartialPermission && allVideos.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(KuroColors.Black),
            contentAlignment = Alignment.Center
        ) {
            PermissionEmptyState(
                onGrantClick = onRequestPermission,
                onPickFileClick = onPickFile
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KuroColors.Black),
        contentPadding = PaddingValues(bottom = bottomPaddingDp.dp)
    ) {
        if (hasPartialPermission && !hasFullPermission) {
            item(key = "partial_banner") {
                PartialAccessBanner(onManageClick = onRequestPermission)
            }
        }

        item(key = "filter_chips") {
            KuroFilterChipRow(
                selected = selectedFilter,
                onSelect = onSelectFilter
            )
        }

        // Compact count & sort bar
        item(key = "sort_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (filteredVideos.size == 1) stringResource(R.string.video_count_one)
                    else stringResource(R.string.videos_count, filteredVideos.size),
                    color = KuroColors.TextTertiary,
                    fontSize = 12.sp
                )
                if (isScanning) {
                    Spacer(Modifier.width(8.dp))
                    CircularProgressIndicator(
                        color = accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenSort)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = null,
                        tint = KuroColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = sortFieldLabel(sortField),
                        color = KuroColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Continue Watching horizontal carousel (on All tab)
        if (selectedFilter == FilterChip.ALL && inProgressVideos.isNotEmpty()) {
            item(key = "continue_header") {
                Text(
                    text = stringResource(R.string.continue_watching),
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)
                )
            }
            item(key = "continue_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(bottom = 14.dp)
                ) {
                    items(inProgressVideos, key = { "cw_${it.id}" }) { vid ->
                        ContinueWatchingCard(
                            video = vid,
                            progressFraction = LibraryFilterEngine.progressFraction(vid, library),
                            isFavorite = vid.id in library.favoriteIds,
                            onClick = { onPlayVideo(vid, filteredVideos.ifEmpty { allVideos }) }
                        )
                    }
                }
            }
        }

        if (filteredVideos.isEmpty() && !isScanning) {
            item(key = "empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp, vertical = 64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VideoLibrary,
                        contentDescription = null,
                        tint = KuroColors.TextTertiary,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (allVideos.isEmpty()) stringResource(R.string.no_videos_title)
                        else stringResource(R.string.no_filter_matches),
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    if (allVideos.isEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.no_videos_body),
                            color = KuroColors.TextSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(filteredVideos, key = { it.id }) { video ->
                val progress = LibraryFilterEngine.progressFraction(video, library)
                val isFav = video.id in library.favoriteIds
                val isWatched = video.id in library.watchedIds || progress >= 0.92f
                if (settings.compactFeed) {
                    CompactVideoRow(
                        video = video,
                        progressFraction = progress,
                        isFavorite = isFav,
                        showResolutionBadge = settings.showResolutionBadge,
                        onClick = { onPlayVideo(video, filteredVideos) },
                        onMoreClick = { onVideoMore(video) }
                    )
                } else {
                    YouTubeVideoCard(
                        video = video,
                        progressFraction = progress,
                        isFavorite = isFav,
                        isWatched = isWatched,
                        showResolutionBadge = settings.showResolutionBadge,
                        onClick = { onPlayVideo(video, filteredVideos) },
                        onMoreClick = { onVideoMore(video) }
                    )
                }
            }
        }
    }
}

@Composable
private fun sortFieldLabel(field: SortField): String = when (field) {
    SortField.DATE_ADDED -> stringResource(R.string.sort_date_added)
    SortField.TITLE -> stringResource(R.string.sort_title)
    SortField.DURATION -> stringResource(R.string.sort_duration)
    SortField.SIZE -> stringResource(R.string.sort_size)
    SortField.LAST_PLAYED -> stringResource(R.string.sort_last_played)
}
