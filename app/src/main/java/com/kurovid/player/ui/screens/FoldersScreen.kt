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
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import com.kurovid.player.ui.theme.KuroColors
import com.kurovid.player.ui.theme.LocalKuroAccent

@Composable
fun FoldersScreen(
    allVideos: List<VideoItem>,
    library: LibrarySnapshot,
    settings: KuroSettings,
    bottomPaddingDp: Int,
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

    BackHandler(enabled = activeFolder != null) {
        activeFolderPath = null
    }

    if (activeFolder != null) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(KuroColors.Black),
            contentPadding = PaddingValues(bottom = bottomPaddingDp.dp)
        ) {
            item(key = "folder_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { activeFolderPath = null }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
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
                            contentColor = if (accent == Color.White) Color.Black else Color.White
                        ),
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.play_all), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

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
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KuroColors.Black),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = bottomPaddingDp.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "folders_title") {
            Text(
                text = stringResource(R.string.folders_title),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp)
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
            items(folders, key = { it.path }) { folder ->
                FolderCard(
                    folder = folder,
                    onClick = { activeFolderPath = folder.path }
                )
            }
        }
    }
}

@Composable
private fun FolderCard(
    folder: VideoFolder,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KuroColors.Surface)
            .border(1.dp, KuroColors.Divider, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(120.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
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
                Icon(Icons.Rounded.Folder, contentDescription = null, tint = KuroColors.TextTertiary)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xD9000000))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${folder.count}",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = folder.name,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = if (folder.count == 1) stringResource(R.string.video_count_one)
                else stringResource(R.string.videos_count, folder.count),
                color = KuroColors.TextSecondary,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${FormatUtils.formatFileSize(folder.totalSizeBytes)} • ${FormatUtils.formatDuration(folder.totalDurationMs)}",
                color = KuroColors.TextTertiary,
                fontSize = 11.sp
            )
        }
    }
}
