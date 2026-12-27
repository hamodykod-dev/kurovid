package com.kurovid.player.ui.player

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurovid.player.R
import com.kurovid.player.data.AspectMode
import com.kurovid.player.data.FormatUtils
import com.kurovid.player.data.RepeatModeOption
import com.kurovid.player.data.VideoBookmark
import com.kurovid.player.player.ActivePlaybackState
import com.kurovid.player.player.SleepTimerMode
import com.kurovid.player.player.TrackOption
import com.kurovid.player.ui.theme.KuroColors
import com.kurovid.player.ui.theme.LocalKuroAccent

enum class PlayerSheetPage {
    MENU,
    SPEED,
    QUALITY,
    AUDIO,
    SUBTITLES,
    ASPECT,
    REPEAT,
    SLEEP,
    BOOST,
    BOOKMARKS
}

@Composable
fun PlayerSettingsSheet(
    initialPage: PlayerSheetPage = PlayerSheetPage.MENU,
    playbackState: ActivePlaybackState,
    aspectMode: AspectMode,
    repeatMode: RepeatModeOption,
    sleepMode: SleepTimerMode,
    sleepRemainingSec: Long,
    audioBoostPercent: Int,
    bookmarks: List<VideoBookmark>,
    onSelectSpeed: (Float) -> Unit,
    onSelectQuality: (TrackOption) -> Unit,
    onSelectAudio: (TrackOption) -> Unit,
    onSelectSubtitle: (TrackOption) -> Unit,
    onPickExternalSubtitle: () -> Unit,
    onShiftSubtitle: (Long) -> Unit,
    onSelectAspect: (AspectMode) -> Unit,
    onSelectRepeat: (RepeatModeOption) -> Unit,
    onSetSleepMinutes: (Int) -> Unit,
    onSetSleepEndOfVideo: () -> Unit,
    onSetAudioBoost: (Int) -> Unit,
    onAddBookmark: (String) -> Unit,
    onJumpBookmark: (Long) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onShowStats: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var page by remember { mutableStateOf(initialPage) }
    val accent = LocalKuroAccent.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xE60F0F14),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 26.dp)
        ) {
            if (page != PlayerSheetPage.MENU) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { page = PlayerSheetPage.MENU }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(
                        text = sheetPageTitle(page),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                HorizontalDivider(color = KuroColors.Divider, modifier = Modifier.padding(bottom = 6.dp))
            }

            when (page) {
                PlayerSheetPage.MENU -> {
                    val qualityLabel = playbackState.videoTracks.firstOrNull { it.isSelected }?.label ?: "Auto"
                    val subLabel = when {
                        playbackState.externalSubtitle != null && playbackState.subtitlesEnabled ->
                            playbackState.externalSubtitle.label
                        playbackState.subtitlesEnabled ->
                            playbackState.subtitleTracks.firstOrNull { it.isSelected && !it.isOff }?.label ?: "On"
                        else -> stringResource(R.string.off)
                    }
                    val audioLabel = playbackState.audioTracks.firstOrNull { it.isSelected }?.label ?: "Default"
                    val sleepLabel = when (sleepMode) {
                        SleepTimerMode.OFF -> stringResource(R.string.off)
                        SleepTimerMode.END_OF_VIDEO -> stringResource(R.string.sleep_end_of_video)
                        SleepTimerMode.MINUTES -> FormatUtils.formatDuration(sleepRemainingSec * 1000L)
                    }

                    PlayerMenuRow(Icons.Rounded.HighQuality, stringResource(R.string.player_quality), qualityLabel) {
                        page = PlayerSheetPage.QUALITY
                    }
                    PlayerMenuRow(
                        Icons.Rounded.Speed,
                        stringResource(R.string.action_speed),
                        FormatUtils.formatSpeed(playbackState.playbackSpeed)
                    ) { page = PlayerSheetPage.SPEED }
                    PlayerMenuRow(Icons.Rounded.Subtitles, stringResource(R.string.player_subtitles), subLabel) {
                        page = PlayerSheetPage.SUBTITLES
                    }
                    PlayerMenuRow(Icons.Rounded.Audiotrack, stringResource(R.string.player_audio_track), audioLabel) {
                        page = PlayerSheetPage.AUDIO
                    }
                    PlayerMenuRow(Icons.Rounded.AspectRatio, stringResource(R.string.player_aspect_mode), aspectLabel(aspectMode)) {
                        page = PlayerSheetPage.ASPECT
                    }
                    PlayerMenuRow(Icons.Rounded.Repeat, stringResource(R.string.action_loop), repeatLabel(repeatMode)) {
                        page = PlayerSheetPage.REPEAT
                    }
                    PlayerMenuRow(Icons.Rounded.GraphicEq, stringResource(R.string.player_audio_boost), "$audioBoostPercent%") {
                        page = PlayerSheetPage.BOOST
                    }
                    PlayerMenuRow(Icons.Rounded.Timer, stringResource(R.string.player_sleep_timer), sleepLabel) {
                        page = PlayerSheetPage.SLEEP
                    }
                    PlayerMenuRow(Icons.Rounded.BookmarkAdd, stringResource(R.string.bookmarks_title), "${bookmarks.size}") {
                        page = PlayerSheetPage.BOOKMARKS
                    }
                    PlayerMenuRow(Icons.Rounded.Info, stringResource(R.string.player_stats), "") {
                        onDismiss(); onShowStats()
                    }
                }

                PlayerSheetPage.SPEED -> {
                    var sliderSpeed by remember(playbackState.playbackSpeed) { mutableFloatStateOf(playbackState.playbackSpeed) }
                    val presets = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f)
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                        Text(
                            text = FormatUtils.formatSpeed(sliderSpeed),
                            color = accent,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = sliderSpeed,
                            onValueChange = {
                                val snapped = (it * 20f).toInt() / 20f
                                sliderSpeed = snapped.coerceIn(0.25f, 3.0f)
                                onSelectSpeed(sliderSpeed)
                            },
                            valueRange = 0.25f..3.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                                inactiveTrackColor = KuroColors.SurfaceChip
                            )
                        )
                    }
                    presets.forEach { sp ->
                        val active = kotlin.math.abs(playbackState.playbackSpeed - sp) < 0.02f
                        SelectionRow(
                            label = if (sp == 1.0f) "1.0x (Normal)" else FormatUtils.formatSpeed(sp),
                            detail = "",
                            selected = active
                        ) {
                            onSelectSpeed(sp)
                            onDismiss()
                        }
                    }
                }

                PlayerSheetPage.QUALITY -> {
                    playbackState.videoTracks.forEach { opt ->
                        SelectionRow(opt.label, opt.detail, opt.isSelected) {
                            onSelectQuality(opt)
                            onDismiss()
                        }
                    }
                }

                PlayerSheetPage.AUDIO -> {
                    if (playbackState.audioTracks.isEmpty()) {
                        EmptySheetNote("No alternate audio tracks detected.")
                    } else {
                        playbackState.audioTracks.forEach { opt ->
                            SelectionRow(opt.label, opt.detail, opt.isSelected) {
                                onSelectAudio(opt)
                                onDismiss()
                            }
                        }
                    }
                }

                PlayerSheetPage.SUBTITLES -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(KuroColors.SurfaceChip)
                            .clickable { onDismiss(); onPickExternalSubtitle() }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = accent)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.player_load_subtitle),
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    playbackState.externalSubtitle?.let { ext ->
                        var offsetSec by remember(ext.offsetMs) { mutableFloatStateOf(ext.offsetMs / 1000f) }
                        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                            Text(
                                text = "${stringResource(R.string.player_subtitle_delay)}: ${String.format("%+.2fs", offsetSec)}",
                                color = KuroColors.TextSecondary,
                                fontSize = 13.sp
                            )
                            Slider(
                                value = offsetSec,
                                onValueChange = { offsetSec = (it * 4f).toInt() / 4f },
                                onValueChangeFinished = { onShiftSubtitle((offsetSec * 1000f).toLong()) },
                                valueRange = -5f..5f,
                                colors = SliderDefaults.colors(
                                    thumbColor = accent,
                                    activeTrackColor = accent,
                                    inactiveTrackColor = KuroColors.SurfaceChip
                                )
                            )
                        }
                    }
                    playbackState.subtitleTracks.forEach { opt ->
                        SelectionRow(
                            label = if (opt.isOff) stringResource(R.string.player_disable_subtitle) else opt.label,
                            detail = opt.detail,
                            selected = opt.isSelected
                        ) {
                            onSelectSubtitle(opt)
                            onDismiss()
                        }
                    }
                }

                PlayerSheetPage.ASPECT -> {
                    AspectMode.entries.forEach { mode ->
                        SelectionRow(aspectLabel(mode), "", mode == aspectMode) {
                            onSelectAspect(mode)
                            onDismiss()
                        }
                    }
                }

                PlayerSheetPage.REPEAT -> {
                    RepeatModeOption.entries.forEach { mode ->
                        SelectionRow(repeatLabel(mode), "", mode == repeatMode) {
                            onSelectRepeat(mode)
                            onDismiss()
                        }
                    }
                }

                PlayerSheetPage.SLEEP -> {
                    SelectionRow(stringResource(R.string.off), "", sleepMode == SleepTimerMode.OFF) {
                        onSetSleepMinutes(0); onDismiss()
                    }
                    listOf(5, 10, 15, 30, 45, 60, 90).forEach { mins ->
                        SelectionRow("$mins min", "", false) {
                            onSetSleepMinutes(mins); onDismiss()
                        }
                    }
                    SelectionRow(
                        stringResource(R.string.sleep_end_of_video),
                        "",
                        sleepMode == SleepTimerMode.END_OF_VIDEO
                    ) {
                        onSetSleepEndOfVideo(); onDismiss()
                    }
                }

                PlayerSheetPage.BOOST -> {
                    var boost by remember(audioBoostPercent) { mutableFloatStateOf(audioBoostPercent.toFloat()) }
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                        Text(
                            text = "${boost.toInt()}%",
                            color = accent,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Boost quiet videos up to +12 dB using Android LoudnessEnhancer.",
                            color = KuroColors.TextSecondary,
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        Slider(
                            value = boost,
                            onValueChange = {
                                boost = it
                                onSetAudioBoost(it.toInt())
                            },
                            valueRange = 100f..200f,
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                                inactiveTrackColor = KuroColors.SurfaceChip
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(100, 125, 150, 175, 200).forEach { preset ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (audioBoostPercent == preset) Color.White else KuroColors.SurfaceChip)
                                        .clickable {
                                            boost = preset.toFloat()
                                            onSetAudioBoost(preset)
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$preset%",
                                        color = if (audioBoostPercent == preset) Color.Black else Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                PlayerSheetPage.BOOKMARKS -> {
                    var note by remember { mutableStateOf("") }
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = note,
                                onValueChange = { note = it },
                                placeholder = {
                                    Text(stringResource(R.string.bookmark_note_hint), color = KuroColors.TextTertiary, fontSize = 13.sp)
                                },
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
                                    onAddBookmark(note)
                                    note = ""
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = if (accent == Color.White) Color.Black else Color.White
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Text(FormatUtils.formatDuration(playbackState.positionMs), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        if (bookmarks.isEmpty()) {
                            EmptySheetNote(stringResource(R.string.no_bookmarks))
                        } else {
                            bookmarks.sortedBy { it.positionMs }.forEach { bm ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onJumpBookmark(bm.positionMs); onDismiss() }
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(accent.copy(alpha = 0.2f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = FormatUtils.formatDuration(bm.positionMs),
                                            color = accent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = bm.note.ifBlank { "Saved moment" },
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { onDeleteBookmark(bm.id) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, tint = KuroColors.TextTertiary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerMenuRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        if (value.isNotEmpty()) {
            Text(text = value, color = KuroColors.TextSecondary, fontSize = 13.sp)
            Spacer(Modifier.width(4.dp))
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = KuroColors.TextTertiary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SelectionRow(
    label: String,
    detail: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val accent = LocalKuroAccent.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(28.dp)) {
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = if (selected) accent else Color.White,
                fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
            if (detail.isNotBlank()) {
                Text(text = detail, color = KuroColors.TextTertiary, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun EmptySheetNote(text: String) {
    Text(
        text = text,
        color = KuroColors.TextSecondary,
        fontSize = 13.sp,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
    )
}

@Composable
private fun sheetPageTitle(page: PlayerSheetPage): String = when (page) {
    PlayerSheetPage.MENU -> stringResource(R.string.player_settings_title)
    PlayerSheetPage.SPEED -> stringResource(R.string.action_speed)
    PlayerSheetPage.QUALITY -> stringResource(R.string.player_quality)
    PlayerSheetPage.AUDIO -> stringResource(R.string.player_audio_track)
    PlayerSheetPage.SUBTITLES -> stringResource(R.string.player_subtitles)
    PlayerSheetPage.ASPECT -> stringResource(R.string.player_aspect_mode)
    PlayerSheetPage.REPEAT -> stringResource(R.string.action_loop)
    PlayerSheetPage.SLEEP -> stringResource(R.string.player_sleep_timer)
    PlayerSheetPage.BOOST -> stringResource(R.string.player_audio_boost)
    PlayerSheetPage.BOOKMARKS -> stringResource(R.string.bookmarks_title)
}

@Composable
fun aspectLabel(mode: AspectMode): String = when (mode) {
    AspectMode.FIT -> stringResource(R.string.aspect_fit)
    AspectMode.CROP -> stringResource(R.string.aspect_crop)
    AspectMode.FILL -> stringResource(R.string.aspect_fill)
    AspectMode.RATIO_16_9 -> stringResource(R.string.aspect_16_9)
    AspectMode.RATIO_4_3 -> stringResource(R.string.aspect_4_3)
}

@Composable
fun repeatLabel(mode: RepeatModeOption): String = when (mode) {
    RepeatModeOption.OFF -> stringResource(R.string.player_repeat_off)
    RepeatModeOption.ONE -> stringResource(R.string.player_repeat_one)
    RepeatModeOption.ALL -> stringResource(R.string.player_repeat_all)
}
