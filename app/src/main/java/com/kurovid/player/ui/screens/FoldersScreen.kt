package com.kurovid.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.kurovid.player.R
import com.kurovid.player.data.FormatUtils
import com.kurovid.player.data.KuroSettings
import com.kurovid.player.data.LibraryFilterEngine
import com.kurovid.player.data.LibrarySnapshot
import com.kurovid.player.data.VideoFolder
import com.kurovid.player.data.VideoItem
import com.kurovid.player.ui.components.CompactVideoRow
import com.kurovid.player.ui.components.KuroIconButton
import com.kurovid.player.ui.components.YouTubeGridCard
import com.kurovid.player.ui.components.kuroPressScale
import com.kurovid.player.ui.theme.KuroColors
import com.kurovid.player.ui.theme.LocalKuroAccent

@Composable
fun FoldersScreen(
    allVideos: List<VideoItem>,
    library: LibrarySnapshot,
    settings: KuroSettings,
    isScanning: Boolean,
    topPaddingDp: Int,
    bottomPaddingDp: Int,
    onRefresh: () -> Unit,
    onPlayVideo: (VideoItem, List<VideoItem>) -> Unit,
    onVideoMore: (VideoItem) -> Unit
) {
    val folders = remember(allVideos, settings.hideShortClips) {
        LibraryFilterEngine.groupFolders(allVideos, settings.hideShortClips)
    }
    var activeFolderPath by remember { mutableStateOf<String?>(null) }
    val activeFolder = remember(folders, activeFolderPath) {
        folders.find { it.path == activeFolderPath }
    }
    val accent = LocalKuroAccent.current
    val refreshState = rememberPullToRefreshState()

    BackHandler(enabled = activeFolder != null) {
        activeFolderPath = null
    }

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
        if (activeFolder != null) {
            val pairs = activeFolder.videos.chunked(2)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = topPaddingDp.dp, bottom = bottomPaddingDp.dp)
            ) {
                item(key = "folder_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KuroIconButton(onClick = { activeFolderPath = null }, size = 40.dp) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Spacer(Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeFolder.name,
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${activeFolder.count} • ${FormatUtils.formatFileSize(activeFolder.totalSizeBytes)} • ${FormatUtils.formatDuration(activeFolder.totalDurationMs)}",
                                color = KuroColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Button(
                            onClick = {
                                activeFolder.videos.firstOrNull()?.let {
                                    onPlayVideo(it, activeFolder.videos)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = if (accent == KuroColors.Chrome) Color.Black else Color.White
                            ),
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.kuroPressScale(0.93f).padding(end = 6.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.play_all), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (settings.gridMode) {
                    items(pairs, key = { p -> "fg_${p.first().id}" }) { pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { video ->
                                val prog = LibraryFilterEngine.progressFraction(video, library)
                                YouTubeGridCard(
                                    video = video,
                                    progressFraction = prog,
                                    isFavorite = video.id in library.favoriteIds,
                                    isWatched = video.id in library.watchedIds || prog >= 0.92f,
                                    showResolutionBadge = settings.showResolutionBadge,
                                    onClick = { onPlayVideo(video, activeFolder.videos) },
                                    onMoreClick = { onVideoMore(video) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                } else {
                    items(activeFolder.videos, key = { it.id }) { video ->
                        CompactVideoRow(
                            video = video,
                            progressFraction = LibraryFilterEngine.progressFraction(video, library),
                            isFavorite = video.id in library.favoriteIds,
                            showResolutionBadge = settings.showResolutionBadge,
                            onClick = { onPlayVideo(video, activeFolder.videos) },
                            onMoreClick = { onVideoMore(video) }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = (topPaddingDp + 8).dp, bottom = bottomPaddingDp.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "folders_title") {
                    Text(
                        text = stringResource(R.string.folders_title),
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp)
                    )
                }

                if (folders.isEmpty()) {
                    item(key = "folders_empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = KuroColors.TextTertiary, modifier = Modifier.size(44.dp))
                            Spacer(Modifier.height(10.dp))
                            Text(stringResource(R.string.folders_empty), color = KuroColors.TextSecondary, fontSize = 14.sp)
                        }
                    }
                } else {
                    val folderPairs = folders.chunked(2)
                    items(folderPairs, key = { pair -> "fl_${pair.first().path}" }) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { folder ->
                                FolderGridCard(
                                    folder = folder,
                                    onClick = { activeFolderPath = folder.path },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderGridCard(
    folder: VideoFolder,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(
        modifier = modifier
            .kuroPressScale(0.95f)
            .clip(RoundedCornerShape(14.dp))
            .background(KuroColors.Surface)
            .border(0.7.dp, KuroColors.Divider, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(bottom = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(RoundedCornerShape(12.dp))
                .background(KuroColors.SurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            val preview = folder.previewUris.firstOrNull()
            if (preview != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(preview)
                        .videoFrameMillis(1500L)
                        .crossfade(true)
                        .build(),
                    contentDescription = folder.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Rounded.Folder, contentDescription = null, tint = KuroColors.TextTertiary, modifier = Modifier.size(30.dp))
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xDC000000))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${folder.count}",
                    color = Color.White,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp)) {
            Text(
                text = folder.name,
                color = Color.White,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${FormatUtils.formatFileSize(folder.totalSizeBytes)} • ${FormatUtils.formatDuration(folder.totalDurationMs)}",
                color = KuroColors.TextSecondary,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
