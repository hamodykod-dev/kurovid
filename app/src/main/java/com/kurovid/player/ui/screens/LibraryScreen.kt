package com.kurovid.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.kurovid.player.data.AppUpdateInfo
import com.kurovid.player.data.FormatUtils
import com.kurovid.player.data.KuroSettings
import com.kurovid.player.data.LibraryFilterEngine
import com.kurovid.player.data.LibrarySnapshot
import com.kurovid.player.data.VideoItem
import com.kurovid.player.ui.components.CompactVideoRow
import com.kurovid.player.ui.components.KuroIconButton
import com.kurovid.player.ui.components.KuroLogoMark
import com.kurovid.player.ui.components.VideoThumbnailBox
import com.kurovid.player.ui.components.kuroPressScale
import com.kurovid.player.ui.theme.KuroColors
import com.kurovid.player.ui.theme.LocalKuroAccent
import com.kurovid.player.ui.theme.LocalKuroAccentEnd

private enum class YouChipFilter { RECENTS, FAVORITES, PLAYLISTS, BOOKMARKS }

private sealed interface YouDetailView {
    data object History : YouDetailView
    data object Favorites : YouDetailView
    data object WatchLater : YouDetailView
    data object Bookmarks : YouDetailView
    data class Playlist(val id: String) : YouDetailView
}

@Composable
fun LibraryScreen(
    allVideos: List<VideoItem>,
    library: LibrarySnapshot,
    settings: KuroSettings,
    bottomPaddingDp: Int,
    availableUpdate: AppUpdateInfo? = null,
    onPlayVideo: (VideoItem, List<VideoItem>, Long?) -> Unit,
    onVideoMore: (VideoItem) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onClearHistory: () -> Unit,
    onPickFile: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUpdate: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    val accent = LocalKuroAccent.current
    val accentEnd = LocalKuroAccentEnd.current

    var showCreatePlaylist by remember { mutableStateOf(false) }
    var selectedChip by remember { mutableStateOf(YouChipFilter.RECENTS) }
    var detailView by remember { mutableStateOf<YouDetailView?>(null) }
    var recapDismissed by remember { mutableStateOf(false) }
    var updateCardDismissed by remember(availableUpdate?.latestVersion) { mutableStateOf(false) }

    val videoMap = remember(allVideos) { allVideos.associateBy { it.id } }
    val historyVideos = remember(library.history, videoMap) {
        library.history.mapNotNull { h -> videoMap[h.videoId] }
    }
    val favoriteVideos = remember(library.favoriteIds, allVideos) {
        allVideos.filter { it.id in library.favoriteIds }
    }
    val watchLaterVideos = remember(library.positions, allVideos) {
        allVideos.filter { vid ->
            val pos = library.positions[vid.id] ?: 0L
            pos > 3000L && (vid.durationMs <= 0L || pos < (vid.durationMs * 0.92f).toLong())
        }.sortedByDescending { library.positions[it.id] ?: 0L }
    }
    val totalStorage = remember(allVideos) { allVideos.sumOf { it.sizeBytes } }

    BackHandler(enabled = detailView != null) { detailView = null }

    // Drill-down views for History, Favorites, Watch later, Bookmarks, or Playlists
    val currentDetail = detailView
    if (currentDetail != null) {
        when (currentDetail) {
            is YouDetailView.History -> VideoCollectionDetail(
                title = stringResource(R.string.history_title),
                videos = historyVideos,
                emptyText = stringResource(R.string.no_history),
                library = library,
                settings = settings,
                bottomPaddingDp = bottomPaddingDp,
                onBack = { detailView = null },
                onPlayVideo = onPlayVideo,
                onVideoMore = onVideoMore,
                onClearAll = if (historyVideos.isNotEmpty()) onClearHistory else null
            )

            is YouDetailView.Favorites -> VideoCollectionDetail(
                title = stringResource(R.string.favorites_title),
                videos = favoriteVideos,
                emptyText = stringResource(R.string.no_favorites),
                library = library,
                settings = settings,
                bottomPaddingDp = bottomPaddingDp,
                onBack = { detailView = null },
                onPlayVideo = onPlayVideo,
                onVideoMore = onVideoMore
            )

            is YouDetailView.WatchLater -> VideoCollectionDetail(
                title = stringResource(R.string.you_watch_later),
                videos = watchLaterVideos,
                emptyText = stringResource(R.string.you_no_watch_later),
                library = library,
                settings = settings,
                bottomPaddingDp = bottomPaddingDp,
                onBack = { detailView = null },
                onPlayVideo = onPlayVideo,
                onVideoMore = onVideoMore
            )

            is YouDetailView.Bookmarks -> BookmarksDetailView(
                library = library,
                allVideos = allVideos,
                videoMap = videoMap,
                bottomPaddingDp = bottomPaddingDp,
                onBack = { detailView = null },
                onPlayVideo = onPlayVideo,
                onRemoveBookmark = onRemoveBookmark
            )

            is YouDetailView.Playlist -> {
                val pl = library.playlists.find { it.id == currentDetail.id }
                if (pl == null) {
                    detailView = null
                } else {
                    val plVideos = pl.videoIds.mapNotNull { videoMap[it] }
                    VideoCollectionDetail(
                        title = pl.name,
                        videos = plVideos,
                        emptyText = stringResource(R.string.no_playlists),
                        library = library,
                        settings = settings,
                        bottomPaddingDp = bottomPaddingDp,
                        onBack = { detailView = null },
                        onPlayVideo = onPlayVideo,
                        onVideoMore = onVideoMore,
                        onDelete = {
                            onDeletePlaylist(pl.id)
                            detailView = null
                        }
                    )
                }
            }
        }
        return
    }

    val privateLabel = stringResource(R.string.you_private)
    val playlistLabel = stringResource(R.string.you_playlist_label)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KuroColors.Black),
        contentPadding = PaddingValues(bottom = bottomPaddingDp.dp)
    ) {
        // Modern YouTube "You" top utility bar: compact account/app pill + Bell, Search, Settings
        item(key = "you_topbar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .kuroPressScale(0.94f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(Color(0xFF1E1E22))
                        .border(0.6.dp, Color(0x1EFFFFFF), RoundedCornerShape(17.dp))
                        .clickable(onClick = onOpenSettings)
                        .padding(start = 9.dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    KuroLogoMark(size = 18.dp)
                    Text(
                        text = "KUROVID",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = Color(0xFFD0D0D6),
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(Modifier.weight(1f))

                KuroIconButton(
                    onClick = { if (availableUpdate != null) onOpenUpdate() else onCheckUpdates() },
                    size = 40.dp
                ) {
                    Box {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Updates",
                            tint = Color.White,
                            modifier = Modifier.size(23.dp)
                        )
                        if (availableUpdate != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 1.dp, y = (-1).dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF2D55))
                                    .border(1.dp, Color.Black, CircleShape)
                            )
                        }
                    }
                }
                KuroIconButton(onClick = onOpenSearch, size = 40.dp) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = Color.White,
                        modifier = Modifier.size(23.dp)
                    )
                }
                KuroIconButton(onClick = onOpenSettings, size = 40.dp) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Circular avatar + title + handle/meta row
        item(key = "you_profile") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF141418))
                        .border(0.8.dp, Color(0x28FFFFFF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    KuroLogoMark(size = 64.dp)
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "KUROVID",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    val countText = if (allVideos.size == 1) stringResource(R.string.video_count_one)
                    else stringResource(R.string.videos_count, allVideos.size)
                    Text(
                        text = "${stringResource(R.string.you_handle)} • $countText • ${FormatUtils.formatFileSize(totalStorage)}",
                        color = KuroColors.TextSecondary,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Two wide pill action buttons (matching YouTube "View channel" + "Get Premium")
        item(key = "you_actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .kuroPressScale(0.96f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(21.dp))
                        .background(Color.White)
                        .clickable(onClick = onPickFile),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.you_open_file),
                        color = Color.Black,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .kuroPressScale(0.96f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(21.dp))
                        .background(Color(0xFF212124))
                        .border(0.6.dp, Color(0x1CFFFFFF), RoundedCornerShape(21.dp))
                        .clickable { showCreatePlaylist = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.new_playlist),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        // Dismissible promo / update / watch recap card
        if (availableUpdate != null && !updateCardDismissed) {
            item(key = "you_update_card") {
                YouBannerCard(
                    icon = Icons.Rounded.SystemUpdate,
                    iconBrush = Brush.linearGradient(listOf(accent, accentEnd)),
                    title = stringResource(R.string.update_available_title, availableUpdate.latestVersion),
                    body = stringResource(R.string.update_available_body),
                    onClick = onOpenUpdate,
                    onDismiss = { updateCardDismissed = true }
                )
            }
        } else if (!recapDismissed) {
            item(key = "you_recap_card") {
                YouBannerCard(
                    icon = Icons.Rounded.AutoAwesome,
                    iconBrush = Brush.linearGradient(listOf(accent, Color(0xFF2A2A34))),
                    title = stringResource(R.string.you_recap_title),
                    body = stringResource(
                        R.string.you_recap_body,
                        FormatUtils.formatWatchHours(library.totalWatchTimeMs),
                        allVideos.size,
                        FormatUtils.formatFileSize(totalStorage)
                    ),
                    onClick = { detailView = YouDetailView.History },
                    onDismiss = { recapDismissed = true }
                )
            }
        }

        // History › horizontal carousel
        item(key = "you_history_hdr") {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { detailView = YouDetailView.History }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.history_title),
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.weight(1f))
                if (historyVideos.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.clear_all),
                        color = KuroColors.TextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onClearHistory)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        item(key = "you_history_strip") {
            if (historyVideos.isEmpty()) {
                InlineEmptyText(stringResource(R.string.no_history))
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
                ) {
                    items(historyVideos.take(15), key = { "yh_${it.id}" }) { vid ->
                        YouHistoryCard(
                            video = vid,
                            progressFraction = LibraryFilterEngine.progressFraction(vid, library),
                            isFavorite = vid.id in library.favoriteIds,
                            onClick = { onPlayVideo(vid, historyVideos, null) },
                            onMoreClick = { onVideoMore(vid) }
                        )
                    }
                }
            }
        }

        // Library header + filter chip strip
        item(key = "you_lib_hdr") {
            Text(
                text = stringResource(R.string.you_library_section),
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 8.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                val chips = listOf(
                    YouChipFilter.RECENTS to R.string.you_recents,
                    YouChipFilter.FAVORITES to R.string.favorites_title,
                    YouChipFilter.PLAYLISTS to R.string.playlists_title,
                    YouChipFilter.BOOKMARKS to R.string.bookmarks_title
                )
                items(chips, key = { it.first.name }) { (chip, labelRes) ->
                    val active = selectedChip == chip
                    val bg by animateColorAsState(
                        targetValue = if (active) Color.White else Color(0xFF212124),
                        animationSpec = tween(100),
                        label = "youChipBg"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (active) Color.Black else Color(0xFFF1F1F1),
                        animationSpec = tween(100),
                        label = "youChipFg"
                    )
                    Box(
                        modifier = Modifier
                            .kuroPressScale(0.92f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(bg)
                            .border(
                                width = 0.6.dp,
                                color = if (active) Color.White else Color(0x1CFFFFFF),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { selectedChip = chip }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            color = fg,
                            fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Stacked-tab Library rows (exact visual grammar from modern YouTube screenshots)
        if (selectedChip == YouChipFilter.RECENTS || selectedChip == YouChipFilter.FAVORITES) {
            item(key = "stack_favorites") {
                val favCount = if (favoriteVideos.size == 1) stringResource(R.string.video_count_one)
                else stringResource(R.string.videos_count, favoriteVideos.size)
                StackedLibraryRow(
                    title = stringResource(R.string.favorites_title),
                    subtitle = "$privateLabel • $favCount",
                    coverVideo = favoriteVideos.firstOrNull(),
                    badgeIcon = Icons.Rounded.Favorite,
                    tabTint = Color(0xFF56444A),
                    onClick = { detailView = YouDetailView.Favorites },
                    onPlayAll = if (favoriteVideos.isNotEmpty()) ({ onPlayVideo(favoriteVideos.first(), favoriteVideos, null) }) else null
                )
            }
        }

        if (selectedChip == YouChipFilter.RECENTS) {
            item(key = "stack_watch_later") {
                val wlCount = if (watchLaterVideos.size == 1) stringResource(R.string.video_count_one)
                else stringResource(R.string.videos_count, watchLaterVideos.size)
                StackedLibraryRow(
                    title = stringResource(R.string.you_watch_later),
                    subtitle = "$privateLabel • $wlCount",
                    coverVideo = watchLaterVideos.firstOrNull(),
                    badgeIcon = Icons.Rounded.Schedule,
                    tabTint = Color(0xFF47484E),
                    onClick = { detailView = YouDetailView.WatchLater },
                    onPlayAll = if (watchLaterVideos.isNotEmpty()) ({ onPlayVideo(watchLaterVideos.first(), watchLaterVideos, null) }) else null
                )
            }
        }

        if (selectedChip == YouChipFilter.RECENTS || selectedChip == YouChipFilter.BOOKMARKS) {
            val firstBmVideo = library.bookmarks.firstOrNull()?.let { videoMap[it.videoId] }
            item(key = "stack_bookmarks") {
                StackedLibraryRow(
                    title = stringResource(R.string.bookmarks_title),
                    subtitle = "$privateLabel • ${library.bookmarks.size}",
                    coverVideo = firstBmVideo,
                    badgeIcon = Icons.Rounded.Bookmark,
                    tabTint = Color(0xFF414954),
                    onClick = { detailView = YouDetailView.Bookmarks },
                    onPlayAll = null
                )
            }
        }

        if (selectedChip == YouChipFilter.RECENTS || selectedChip == YouChipFilter.PLAYLISTS) {
            if (library.playlists.isEmpty() && selectedChip == YouChipFilter.PLAYLISTS) {
                item(key = "you_pl_empty") {
                    InlineEmptyText(stringResource(R.string.no_playlists))
                }
            } else {
                items(library.playlists, key = { "stack_pl_${it.id}" }) { pl ->
                    val plVideos = pl.videoIds.mapNotNull { videoMap[it] }
                    val countText = if (plVideos.size == 1) stringResource(R.string.video_count_one)
                    else stringResource(R.string.videos_count, plVideos.size)
                    StackedLibraryRow(
                        title = pl.name,
                        subtitle = "$privateLabel • $playlistLabel • $countText",
                        coverVideo = plVideos.firstOrNull(),
                        badgeIcon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        tabTint = Color(0xFF4D4742),
                        onClick = { detailView = YouDetailView.Playlist(pl.id) },
                        onPlayAll = if (plVideos.isNotEmpty()) ({ onPlayVideo(plVideos.first(), plVideos, null) }) else null,
                        onDelete = { onDeletePlaylist(pl.id) }
                    )
                }
            }
        }
    }

    if (showCreatePlaylist) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            containerColor = Color(0xF018181C),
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
private fun YouBannerCard(
    icon: ImageVector,
    iconBrush: Brush,
    title: String,
    body: String,
    onClick: () -> Unit,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .kuroPressScale(0.98f)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF1D1D21))
            .border(0.6.dp, Color(0x18FFFFFF), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBrush),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = body,
                color = KuroColors.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Dismiss",
                tint = Color(0xFFC8C8CE),
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun YouHistoryCard(
    video: VideoItem,
    progressFraction: Float,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(150.dp)
            .kuroPressScale(0.95f)
            .clickable(onClick = onClick)
    ) {
        VideoThumbnailBox(
            video = video,
            progressFraction = progressFraction,
            showResolutionBadge = false,
            isFavorite = isFavorite,
            cornerRadiusDp = 10,
            compactBadge = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    color = Color.White,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = video.folderName,
                    color = KuroColors.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            KuroIconButton(onClick = onMoreClick, size = 24.dp) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Options",
                    tint = Color(0xFFC8C8CE),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Exact modern YouTube stacked-tab playlist row:
 * - Subtle top folder-tab cap bar centered behind the rounded 16:9 cover thumbnail
 * - Bottom-right circular dark icon badge
 * - Bold title + muted metadata + right 3-dot overflow menu
 */
@Composable
private fun StackedLibraryRow(
    title: String,
    subtitle: String,
    coverVideo: VideoItem?,
    badgeIcon: ImageVector,
    tabTint: Color,
    onClick: () -> Unit,
    onPlayAll: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .kuroPressScale(0.98f)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.width(132.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Overlapping top stacked folder cap (matches YouTube Library screenshots)
            Box(
                modifier = Modifier
                    .width(110.dp)
                    .height(5.5.dp)
                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                    .background(tabTint)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1A1A1F))
                    .border(0.6.dp, Color(0x1CFFFFFF), RoundedCornerShape(10.dp))
            ) {
                if (coverVideo != null && !coverVideo.isStream) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(coverVideo.uri)
                            .videoFrameMillis(if (coverVideo.durationMs > 2000L) minOf(1200L, coverVideo.durationMs / 6L) else 0L)
                            .crossfade(true)
                            .build(),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(tabTint.copy(alpha = 0.52f), Color(0xFF141418))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = Color(0x88FFFFFF),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                // Bottom-right circular dark icon badge
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(0xD9000000))
                        .border(0.6.dp, Color(0x28FFFFFF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle,
                color = KuroColors.TextSecondary,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box {
            KuroIconButton(
                onClick = {
                    if (onPlayAll != null || onDelete != null) menuExpanded = true else onClick()
                },
                size = 36.dp
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Options",
                    tint = Color(0xFFD0D0D6),
                    modifier = Modifier.size(20.dp)
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = Color(0xF51A1A20)
            ) {
                if (onPlayAll != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.play_all), color = Color.White) },
                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = Color.White) },
                        onClick = {
                            menuExpanded = false
                            onPlayAll()
                        }
                    )
                }
                if (onDelete != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.delete), color = Color(0xFFFF4D67)) },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = Color(0xFFFF4D67)) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoCollectionDetail(
    title: String,
    videos: List<VideoItem>,
    emptyText: String,
    library: LibrarySnapshot,
    settings: KuroSettings,
    bottomPaddingDp: Int,
    onBack: () -> Unit,
    onPlayVideo: (VideoItem, List<VideoItem>, Long?) -> Unit,
    onVideoMore: (VideoItem) -> Unit,
    onClearAll: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val accent = LocalKuroAccent.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KuroColors.Black),
        contentPadding = PaddingValues(bottom = bottomPaddingDp.dp)
    ) {
        item(key = "detail_hdr") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (videos.size == 1) stringResource(R.string.video_count_one)
                        else stringResource(R.string.videos_count, videos.size),
                        color = KuroColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                if (videos.isNotEmpty()) {
                    Button(
                        onClick = { onPlayVideo(videos.first(), videos, null) },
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
                if (onClearAll != null) {
                    TextButton(onClick = onClearAll) {
                        Text(stringResource(R.string.clear_all), color = KuroColors.TextSecondary, fontSize = 12.sp)
                    }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = Color(0xFFFF4D67))
                    }
                }
            }
        }
        if (videos.isEmpty()) {
            item(key = "detail_empty") { InlineEmptyText(emptyText) }
        } else {
            items(videos, key = { it.id }) { vid ->
                CompactVideoRow(
                    video = vid,
                    progressFraction = LibraryFilterEngine.progressFraction(vid, library),
                    isFavorite = vid.id in library.favoriteIds,
                    showResolutionBadge = settings.showResolutionBadge,
                    onClick = { onPlayVideo(vid, videos, null) },
                    onMoreClick = { onVideoMore(vid) }
                )
            }
        }
    }
}

@Composable
private fun BookmarksDetailView(
    library: LibrarySnapshot,
    allVideos: List<VideoItem>,
    videoMap: Map<String, VideoItem>,
    bottomPaddingDp: Int,
    onBack: () -> Unit,
    onPlayVideo: (VideoItem, List<VideoItem>, Long?) -> Unit,
    onRemoveBookmark: (String) -> Unit
) {
    val accent = LocalKuroAccent.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KuroColors.Black),
        contentPadding = PaddingValues(bottom = bottomPaddingDp.dp)
    ) {
        item(key = "bm_detail_hdr") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = stringResource(R.string.bookmarks_title),
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (library.bookmarks.isEmpty()) {
            item(key = "bm_detail_empty") { InlineEmptyText(stringResource(R.string.no_bookmarks)) }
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
                            fontSize = 11.5.sp,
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
}

@Composable
private fun InlineEmptyText(text: String) {
    Text(
        text = text,
        color = KuroColors.TextTertiary,
        fontSize = 13.sp,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
    )
}
