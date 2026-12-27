package com.kurovid.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurovid.player.R
import com.kurovid.player.data.FormatUtils
import com.kurovid.player.data.Playlist
import com.kurovid.player.data.SortField
import com.kurovid.player.data.VideoItem
import com.kurovid.player.player.VideoTechStats
import com.kurovid.player.ui.theme.KuroColors
import com.kurovid.player.ui.theme.LocalKuroAccent

@Composable
fun VideoOptionsSheet(
    video: VideoItem,
    isFavorite: Boolean,
    isWatched: Boolean,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleWatched: () -> Unit,
    onInfo: () -> Unit,
    onShare: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xE8101014),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                Text(
                    text = video.title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${video.folderName} • ${FormatUtils.formatFileSize(video.sizeBytes)}",
                    color = KuroColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
            HorizontalDivider(color = KuroColors.Divider, modifier = Modifier.padding(vertical = 8.dp))

            SheetActionItem(Icons.Rounded.QueuePlayNext, stringResource(R.string.play_next)) {
                onPlayNext(); onDismiss()
            }
            SheetActionItem(
                icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                label = if (isFavorite) stringResource(R.string.action_favorited) else stringResource(R.string.action_favorite),
                tint = if (isFavorite) LocalKuroAccent.current else Color.White
            ) {
                onToggleFavorite(); onDismiss()
            }
            SheetActionItem(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.add_to_playlist)) {
                onDismiss(); onAddToPlaylist()
            }
            SheetActionItem(
                icon = if (isWatched) Icons.Rounded.RadioButtonUnchecked else Icons.Rounded.CheckCircle,
                label = if (isWatched) stringResource(R.string.action_mark_unwatched) else stringResource(R.string.action_mark_watched)
            ) {
                onToggleWatched(); onDismiss()
            }
            SheetActionItem(Icons.Rounded.Info, stringResource(R.string.info)) {
                onDismiss(); onInfo()
            }
            SheetActionItem(Icons.Rounded.Share, stringResource(R.string.share)) {
                onShare(); onDismiss()
            }
            if (onDelete != null && !video.isStream) {
                SheetActionItem(
                    icon = Icons.Rounded.DeleteOutline,
                    label = stringResource(R.string.delete),
                    tint = Color(0xFFFF4D67)
                ) {
                    onDismiss(); onDelete()
                }
            }
        }
    }
}

@Composable
private fun SheetActionItem(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(18.dp))
        Text(text = label, color = tint, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun SortSheet(
    currentField: SortField,
    ascending: Boolean,
    onSelect: (SortField, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalKuroAccent.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xE8101014),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Text(
                text = stringResource(R.string.sort_by),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            val fields = listOf(
                SortField.DATE_ADDED to R.string.sort_date_added,
                SortField.TITLE to R.string.sort_title,
                SortField.DURATION to R.string.sort_duration,
                SortField.SIZE to R.string.sort_size,
                SortField.LAST_PLAYED to R.string.sort_last_played
            )
            fields.forEach { (field, res) ->
                val active = field == currentField
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(field, ascending); onDismiss() }
                        .padding(horizontal = 20.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(res),
                        color = if (active) accent else Color.White,
                        fontSize = 15.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                    if (active) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    }
                }
            }
            HorizontalDivider(color = KuroColors.Divider, modifier = Modifier.padding(vertical = 8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OrderPill(
                    label = stringResource(R.string.sort_desc),
                    selected = !ascending,
                    modifier = Modifier.weight(1f)
                ) { onSelect(currentField, false); onDismiss() }
                OrderPill(
                    label = stringResource(R.string.sort_asc),
                    selected = ascending,
                    modifier = Modifier.weight(1f)
                ) { onSelect(currentField, true); onDismiss() }
            }
        }
    }
}

@Composable
private fun OrderPill(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color.White else KuroColors.SurfaceChip)
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.Black else Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun PlaylistPickerSheet(
    videoId: String,
    playlists: List<Playlist>,
    onTogglePlaylist: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf("") }
    val accent = LocalKuroAccent.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xE8101014),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
        ) {
            Text(
                text = stringResource(R.string.add_to_playlist),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text(stringResource(R.string.playlist_name_hint), color = KuroColors.TextTertiary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = KuroColors.Divider,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = accent
                    ),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onCreatePlaylist(newName.trim())
                            newName = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = if (accent == Color.White) Color.Black else Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(52.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                }
            }
            Spacer(Modifier.height(12.dp))
            if (playlists.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_playlists),
                    color = KuroColors.TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(playlists, key = { it.id }) { pl ->
                        val included = videoId in pl.videoIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onTogglePlaylist(pl.id) }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (included) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (included) accent else KuroColors.TextSecondary
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = pl.name,
                                color = Color.White,
                                fontSize = 15.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${pl.videoIds.size}",
                                color = KuroColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VideoInfoDialog(
    video: VideoItem,
    stats: VideoTechStats? = null,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KuroColors.SurfaceElevated,
        titleContentColor = Color.White,
        textContentColor = KuroColors.TextSecondary,
        title = {
            Text(
                text = stringResource(R.string.player_stats),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoRow("Title", video.title)
                InfoRow("Folder", video.folderPath)
                InfoRow("Format", FormatUtils.formatContainer(video.mimeType, video.displayName))
                if (video.width > 0 || (stats?.width ?: 0) > 0) {
                    val w = if ((stats?.width ?: 0) > 0) stats!!.width else video.width
                    val h = if ((stats?.height ?: 0) > 0) stats!!.height else video.height
                    InfoRow("Resolution", "${w} × ${h}")
                }
                if (video.durationMs > 0L) InfoRow("Duration", FormatUtils.formatDuration(video.durationMs))
                if (video.sizeBytes > 0L) InfoRow("Size", FormatUtils.formatFileSize(video.sizeBytes))
                stats?.videoCodec?.takeIf { it.isNotBlank() }?.let { InfoRow("Video codec", it) }
                stats?.frameRate?.takeIf { it > 0f }?.let { InfoRow("Frame rate", String.format("%.2f fps", it)) }
                stats?.videoBitrateKbps?.takeIf { it > 0 }?.let { InfoRow("Video bitrate", "$it kbps") }
                stats?.audioCodec?.takeIf { it.isNotBlank() }?.let { InfoRow("Audio codec", it) }
                if ((stats?.sampleRateHz ?: 0) > 0) InfoRow("Audio", "${stats!!.channelCount}ch • ${stats.sampleRateHz / 1000} kHz")
                InfoRow("URI", video.uri)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close), color = LocalKuroAccent.current, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = KuroColors.TextTertiary,
            fontSize = 12.sp,
            modifier = Modifier.width(96.dp)
        )
        Text(
            text = value,
            color = Color.White,
            fontSize = 12.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
