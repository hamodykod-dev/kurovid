package com.kurovid.player.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurovid.player.R
import com.kurovid.player.data.FormatUtils
import com.kurovid.player.data.LibrarySnapshot
import com.kurovid.player.data.StreamEntry
import com.kurovid.player.ui.theme.KuroColors
import com.kurovid.player.ui.theme.LocalKuroAccent

@Composable
fun StreamScreen(
    library: LibrarySnapshot,
    bottomPaddingDp: Int,
    onPlayStream: (url: String, title: String, userAgent: String, referer: String) -> Unit,
    onSaveStream: (url: String, title: String, userAgent: String, referer: String) -> Unit,
    onToggleStreamSaved: (String) -> Unit,
    onRemoveStream: (String) -> Unit,
    onPickLocalFile: () -> Unit
) {
    val accent = LocalKuroAccent.current
    val clipboard = LocalClipboardManager.current

    var urlInput by remember { mutableStateOf("") }
    var titleInput by remember { mutableStateOf("") }
    var userAgent by remember { mutableStateOf("") }
    var referer by remember { mutableStateOf("") }
    var showHeaders by remember { mutableStateOf(false) }
    var urlError by remember { mutableStateOf(false) }

    val savedStreams = remember(library.streams) { library.streams.filter { it.isSaved } }
    val recentStreams = remember(library.streams) { library.streams.filterNot { it.isSaved } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KuroColors.Black),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = bottomPaddingDp.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "stream_header") {
            Column {
                Text(
                    text = stringResource(R.string.stream_title),
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.stream_subtitle),
                    color = KuroColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }

        item(key = "stream_card") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(KuroColors.Surface)
                    .border(1.dp, KuroColors.Divider, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = {
                        urlInput = it
                        urlError = false
                    },
                    label = { Text(stringResource(R.string.stream_url_label), color = KuroColors.TextSecondary) },
                    placeholder = { Text(stringResource(R.string.stream_url_placeholder), color = KuroColors.TextTertiary) },
                    isError = urlError,
                    singleLine = true,
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                val pasted = clipboard.getText()?.text?.trim().orEmpty()
                                if (pasted.isNotEmpty()) {
                                    urlInput = pasted
                                    urlError = false
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste", tint = accent)
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = KuroColors.Divider,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = accent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (urlError) {
                    Text(
                        text = stringResource(R.string.stream_invalid_url),
                        color = Color(0xFFFF4D67),
                        fontSize = 12.sp
                    )
                }

                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text(stringResource(R.string.stream_title_optional), color = KuroColors.TextSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = KuroColors.Divider,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = accent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showHeaders = !showHeaders }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.stream_headers_toggle),
                        color = KuroColors.TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (showHeaders) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = KuroColors.TextSecondary
                    )
                }

                AnimatedVisibility(visible = showHeaders) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = userAgent,
                            onValueChange = { userAgent = it },
                            label = { Text(stringResource(R.string.stream_user_agent), color = KuroColors.TextSecondary) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accent,
                                unfocusedBorderColor = KuroColors.Divider,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = accent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = referer,
                            onValueChange = { referer = it },
                            label = { Text(stringResource(R.string.stream_referer), color = KuroColors.TextSecondary) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accent,
                                unfocusedBorderColor = KuroColors.Divider,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = accent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (FormatUtils.isValidStreamUrl(urlInput)) {
                                onPlayStream(urlInput, titleInput, userAgent, referer)
                            } else {
                                urlError = true
                            }
                        },
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = if (accent == Color.White) Color.Black else Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.stream_play_now), fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            if (FormatUtils.isValidStreamUrl(urlInput)) {
                                onSaveStream(urlInput, titleInput, userAgent, referer)
                            } else {
                                urlError = true
                            }
                        },
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, KuroColors.Hairline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier.height(46.dp)
                    ) {
                        Icon(Icons.Rounded.BookmarkBorder, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Open local file button via SAF
        item(key = "pick_local") {
            OutlinedButton(
                onClick = onPickLocalFile,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, KuroColors.Hairline),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = KuroColors.Surface,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.stream_pick_local), fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }

        if (savedStreams.isNotEmpty()) {
            item(key = "saved_hdr") {
                Text(
                    text = stringResource(R.string.stream_saved),
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(savedStreams, key = { "sv_${it.id}" }) { entry ->
                StreamHistoryRow(
                    entry = entry,
                    onPlay = { onPlayStream(entry.url, entry.title, entry.userAgent, entry.referer) },
                    onToggleSave = { onToggleStreamSaved(entry.id) },
                    onDelete = { onRemoveStream(entry.id) }
                )
            }
        }

        item(key = "recent_hdr") {
            Text(
                text = stringResource(R.string.stream_recent),
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (recentStreams.isEmpty()) {
            item(key = "recent_empty") {
                Text(
                    text = stringResource(R.string.stream_empty_recent),
                    color = KuroColors.TextTertiary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        } else {
            items(recentStreams, key = { "rc_${it.id}" }) { entry ->
                StreamHistoryRow(
                    entry = entry,
                    onPlay = { onPlayStream(entry.url, entry.title, entry.userAgent, entry.referer) },
                    onToggleSave = { onToggleStreamSaved(entry.id) },
                    onDelete = { onRemoveStream(entry.id) }
                )
            }
        }
    }
}

@Composable
private fun StreamHistoryRow(
    entry: StreamEntry,
    onPlay: () -> Unit,
    onToggleSave: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = LocalKuroAccent.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KuroColors.Surface)
            .clickable(onClick = onPlay)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(KuroColors.SurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Wifi, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.url,
                    color = KuroColors.TextTertiary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onToggleSave, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = if (entry.isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "Bookmark",
                    tint = if (entry.isSaved) accent else KuroColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete",
                    tint = KuroColors.TextTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        HorizontalDivider(color = KuroColors.Divider)
    }
}
