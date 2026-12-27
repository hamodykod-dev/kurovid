package com.kurovid.player.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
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
import com.kurovid.player.ui.components.ContinueWatchingCard
import com.kurovid.player.ui.components.KuroFilterChipRow
import com.kurovid.player.ui.components.KuroMorphIcon
import com.kurovid.player.ui.components.PartialAccessBanner
import com.kurovid.player.ui.components.PermissionEmptyState
import com.kurovid.player.ui.components.YouTubeGridCard
import com.kurovid.player.ui.components.YouTubeVideoCard
import com.kurovid.player.ui.components.kuroPressScale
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
    topPaddingDp: Int,
    bottomPaddingDp: Int,
    onRefresh: () -> Unit,
    onSelectFilter: (FilterChip) -> Unit,
    onToggleGridMode: () -> Unit,
    onOpenSort: () -> Unit,
    onRequestPermission: () -> Unit,
    onPickFile: () -> Unit,
    onPlayVideo: (VideoItem, List<VideoItem>) -> Unit,
    onVideoMore: (VideoItem) -> Unit
) {
    val accent = LocalKuroAccent.current
    val refreshState = rememberPullToRefreshState()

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
                .background(KuroColors.Black)
                .padding(top = topPaddingDp.dp),
            contentAlignment = Alignment.Center
        ) {
            PermissionEmptyState(
                onGrantClick = onRequestPermission,
                onPickFileClick = onPickFile
            )
        }
        return
    }

    val chunkedPairs = filteredVideos.chunked(2)

    PullToRefreshBox(
        isRefreshing = isScanning,
        onRefresh = onRefresh,
        state = refreshState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = refreshState,
                isRefreshing = isScanning,
                containerColor = Color(0xEB18181E),
                color = accent,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = (topPaddingDp + 6).dp)
            )
        },
        modifier = Modifier
            .fillMaxSize()
            .background(KuroColors.Black)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = topPaddingDp.dp, bottom = bottomPaddingDp.dp)
        ) {
            if (hasPartialPermission && !hasFullPermission) {
                item(key = "partial_banner") {
                    PartialAccessBanner(onManageClick = onRequestPermission)
                }
            }

            item(key = "filter_chips") {
                KuroFilterChipRow(
                    selected = selectedFilter,
                    onSelect = onSelectFilter,
                    onOpenSort = onOpenSort
                )
            }

            item(key = "meta_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (filteredVideos.size == 1) stringResource(R.string.video_count_one)
                        else stringResource(R.string.videos_count, filteredVideos.size),
                        color = KuroColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = " • ${sortFieldLabel(sortField)}",
                        color = KuroColors.TextTertiary,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.weight(1f))
                    Row(
                        modifier = Modifier
                            .kuroPressScale(0.92f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(KuroColors.SurfaceChip)
                            .border(0.7.dp, KuroColors.Hairline, RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleGridMode)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        KuroMorphIcon(
                            icon = if (settings.gridMode) Icons.Rounded.GridView else Icons.Rounded.ViewAgenda,
                            contentDescription = "Toggle layout",
                            tint = Color.White,
                            size = 15.dp
                        )
                        AnimatedContent(
                            targetState = settings.gridMode,
                            transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(90)) },
                            label = "layoutText"
                        ) { isGrid ->
                            Text(
                                text = if (isGrid) "2×2" else stringResource(R.string.list_view),
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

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
                        modifier = Modifier.padding(bottom = 12.dp)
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
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = KuroColors.TextTertiary, modifier = Modifier.size(44.dp))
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
            } else if (settings.gridMode) {
                items(chunkedPairs, key = { pair -> "grid_${pair.first().id}" }) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { video ->
                            val progress = LibraryFilterEngine.progressFraction(video, library)
                            val isFav = video.id in library.favoriteIds
                            val isWatched = video.id in library.watchedIds || progress >= 0.92f
                            YouTubeGridCard(
                                video = video,
                                progressFraction = progress,
                                isFavorite = isFav,
                                isWatched = isWatched,
                                showResolutionBadge = settings.showResolutionBadge,
                                onClick = { onPlayVideo(video, filteredVideos) },
                                onMoreClick = { onVideoMore(video) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                items(filteredVideos, key = { it.id }) { video ->
                    val progress = LibraryFilterEngine.progressFraction(video, library)
                    val isFav = video.id in library.favoriteIds
                    val isWatched = video.id in library.watchedIds || progress >= 0.92f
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
