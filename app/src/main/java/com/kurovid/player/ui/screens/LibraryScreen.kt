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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurovid.player.R
import com.kurovid.player.data.FormatUtils
import com.kurovid.player.data.KuroSettings
import com.kurovid.player.data.LibraryFilterEngine
import com.kurovid.player.data.LibrarySnapshot
import com.kurovid.player.data.VideoItem
import com.kurovid.player.ui.components.CompactVideoRow
import com.kurovid.player.ui.components.ContinueWatchingCard
import com.kurovid.player.ui.components.KuroLogoMark
import com.kurovid.player.ui.theme.KuroColors
import com.kurovid.player.ui.theme.LocalKuroAccent

@Composable
fun LibraryScreen(
    allVideos: List<VideoItem>,
    library: LibrarySnapshot,
    settings: KuroSettings,
    bottomPaddingDp: Int,
    onPlayVideo: (VideoItem, List<VideoItem>, Long?) -> Unit,
    onVideoMore: (VideoItem) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val accent = LocalKuroAccent.current
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var activePlaylistId by remember { mutableStateOf<String?>(null) }

    val activePlaylist = remember(library.playlists, activePlaylistId) {
        library.playlists.find { it.id == activePlaylistId }
    }

    val videoMap = remember(allVideos) { allVideos.associateBy { it.id } }

    BackHandler(enabled = activePlaylist != null) { activePlaylistId = null }

    if (activePlaylist != null) {
        val plVideos = activePlaylist.videoIds.mapNotNull { videoMap[it] }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(KuroColors.Black),
            contentPadding = PaddingValues(bottom = bottomPaddingDp.dp)
        ) {
            item(key = "pl_hdr") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { activePlaylistId = null }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activePlaylist.name,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (plVideos.size == 1) stringResource(R.string.video_count_one)
                            else stringResource(R.string.videos_count, plVideos.size),
                            color = KuroColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    if (plVideos.isNotEmpty()) {
                        Button(
                            onClick = { onPlayVideo(plVideos.first(), plVideos, null) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = if (accent == Color.White) Color.Black else Color.White
                            ),
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.play_all), fontSize = 12.sp)
                        }
                    }
                    IconButton(onClick = {
                        onDeletePlaylist(activePlaylist.id)
                        activePlaylistId = null
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = Color(0xFFFF4D67))
                    }
                }
            }
            items(plVideos, key = { it.id }) { vid ->
                CompactVideoRow(
                    video = vid,
                    progressFraction = LibraryFilterEngine.progressFraction(vid, library),
                    isFavorite = vid.id in library.favoriteIds,
                    showResolutionBadge = settings.showResolutionBadge,
                    onClick = { onPlayVideo(vid, plVideos, null) },
                    onMoreClick = { onVideoMore(vid) }
                )
            }
        }
        return
    }

    val historyVideos = remember(library.history, videoMap) {
        library.history.mapNotNull { h -> videoMap[h.videoId] }.take(15)
    }
    val favoriteVideos = remember(library.favoriteIds, allVideos) {
        allVideos.filter { it.id in library.favoriteIds }
    }
    val totalStorage = remember(allVideos) { allVideos.sumOf { it.sizeBytes } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KuroColors.Black),
        contentPadding = PaddingValues(bottom = bottomPaddingDp.dp)
    ) {
        // Profile-style KUROVID header (inspired by YouTube's "You" tab)
        item(key = "profile_hdr") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(KuroColors.SurfaceElevated)
                        .border(1.dp, KuroColors.Hairline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    KuroLogoMark(height = 20.dp)
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "KUROVID",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = stringResource(R.string.library_subtitle),
                        color = KuroColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color.White)
                }
            }
        }

        // Stats strip
        item(key = "stats_strip") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile(stringResource(R.string.stat_videos), "${allVideos.size}", Modifier.weight(1f))
                StatTile(stringResource(R.string.stat_watch_time), FormatUtils.formatWatchHours(library.totalWatchTimeMs), Modifier.weight(1f))
                StatTile(stringResource(R.string.stat_storage), FormatUtils.formatFileSize(totalStorage), Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
        }

        // History strip
        item(key = "history_hdr") {
            SectionRowHeader(
                title = stringResource(R.string.history_title),
                actionLabel = if (historyVideos.isNotEmpty()) stringResource(R.string.clear_all) else null,
                onAction = onClearHistory
            )
        }
        item(key = "history_body") {
            if (historyVideos.isEmpty()) {
                InlineEmptyText(stringResource(R.string.no_history))
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    items(historyVideos, key = { "hist_${it.id}" }) { vid ->
                        ContinueWatchingCard(
                            video = vid,
                            progressFraction = LibraryFilterEngine.progressFraction(vid, library),
                            isFavorite = vid.id in library.favoriteIds,
                            onClick = { onPlayVideo(vid, historyVideos, null) }
                        )
                    }
                }
            }
        }

        // Favorites strip
        item(key = "fav_hdr") {
            SectionRowHeader(title = stringResource(R.string.favorites_title))
        }
        item(key = "fav_body") {
            if (favoriteVideos.isEmpty()) {
                InlineEmptyText(stringResource(R.string.no_favorites))
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    items(favoriteVideos, key = { "fav_${it.id}" }) { vid ->
                        ContinueWatchingCard(
                            video = vid,
                            progressFraction = LibraryFilterEngine.progressFraction(vid, library),
                            isFavorite = true,
                            onClick = { onPlayVideo(vid, favoriteVideos, null) }
                        )
                    }
                }
            }
        }

        // Playlists
        item(key = "pl_section_hdr") {
            SectionRowHeader(
                title = stringResource(R.string.playlists_title),
                actionLabel = stringResource(R.string.new_playlist),
                onAction = { showCreatePlaylist = true }
            )
        }
        if (library.playlists.isEmpty()) {
            item(key = "pl_empty") { InlineEmptyText(stringResource(R.string.no_playlists)) }
        } else {
            items(library.playlists, key = { it.id }) { pl ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { activePlaylistId = pl.id }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(KuroColors.SurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pl.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(
                            text = if (pl.videoIds.size == 1) stringResource(R.string.video_count_one)
                            else stringResource(R.string.videos_count, pl.videoIds.size),
                            color = KuroColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    IconButton(onClick = { onDeletePlaylist(pl.id) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = KuroColors.TextTertiary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Bookmarks across all videos
        item(key = "bm_hdr") {
            Spacer(Modifier.height(10.dp))
            SectionRowHeader(title = stringResource(R.string.bookmarks_title))
        }
        if (library.bookmarks.isEmpty()) {
            item(key = "bm_empty") { InlineEmptyText(stringResource(R.string.no_bookmarks)) }
        } else {
            items(library.bookmarks, key = { it.id }) { bm ->
                val targetVideo = videoMap[bm.videoId]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (targetVideo != null) {
                                onPlayVideo(targetVideo, allVideos, bm.positionMs)
                            } else if (bm.videoUri.startsWith("http")) {
                                val streamItem = VideoItem(
                                    id = bm.videoId,
                                    uri = bm.videoUri,
                                    title = bm.videoTitle,
                                    displayName = bm.videoTitle,
                                    folderName = "Network Stream",
                                    folderPath = "stream",
                                    durationMs = 0L,
                                    sizeBytes = 0L,
                                    width = 0,
                                    height = 0,
                                    mimeType = FormatUtils.guessStreamMimeType(bm.videoUri),
                                    dateAddedSec = System.currentTimeMillis() / 1000L,
                                    dateModifiedSec = System.currentTimeMillis() / 1000L,
                                    isStream = true
                                )
                                onPlayVideo(streamItem, listOf(streamItem), bm.positionMs)
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bm.note.ifBlank { bm.videoTitle },
                            color = Color.White,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${bm.videoTitle} • ${FormatUtils.formatDuration(bm.positionMs)}",
                            color = KuroColors.TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onRemoveBookmark(bm.id) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = KuroColors.TextTertiary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }

    if (showCreatePlaylist) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            containerColor = KuroColors.SurfaceElevated,
            title = { Text(stringResource(R.string.new_playlist), color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(stringResource(R.string.playlist_name_hint), color = KuroColors.TextTertiary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = KuroColors.Divider,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = accent
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        onCreatePlaylist(name.trim())
                        showCreatePlaylist = false
                    }
                }) {
                    Text(stringResource(R.string.create), color = accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylist = false }) {
                    Text(stringResource(R.string.cancel), color = KuroColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(KuroColors.Surface)
            .border(1.dp, KuroColors.Divider, RoundedCornerShape(12.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = value, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(text = label, color = KuroColors.TextTertiary, fontSize = 11.sp)
    }
}

@Composable
private fun SectionRowHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                color = LocalKuroAccent.current,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun InlineEmptyText(text: String) {
    Text(
        text = text,
        color = KuroColors.TextTertiary,
        fontSize = 13.sp,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}
