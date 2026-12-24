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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurovid.player.BuildConfig
import com.kurovid.player.R
import com.kurovid.player.data.AccentPreset
import com.kurovid.player.data.AppLanguage
import com.kurovid.player.data.AspectMode
import com.kurovid.player.data.FormatUtils
import com.kurovid.player.data.KuroSettings
import com.kurovid.player.data.SubtitleColorPreset
import com.kurovid.player.ui.components.kuroPressScale
import com.kurovid.player.ui.theme.KuroColors
import com.kurovid.player.ui.theme.LocalKuroAccent

@Composable
fun SettingsScreen(
    settings: KuroSettings,
    onUpdateSettings: ((KuroSettings) -> KuroSettings) -> Unit,
    onApplyLanguage: (AppLanguage) -> Unit,
    onRescan: () -> Unit,
    onClearHistory: () -> Unit,
    onResetProgress: () -> Unit,
    onClearCache: () -> Unit,
    onBack: () -> Unit
) {
    val accent = LocalKuroAccent.current
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KuroColors.Black)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(
                text = stringResource(R.string.settings),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
        HorizontalDivider(color = KuroColors.Divider)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 36.dp)
        ) {
            // Appearance
            item { SectionLabel(stringResource(R.string.settings_appearance)) }
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(stringResource(R.string.settings_accent), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AccentPreset.entries.forEach { preset ->
                            val selected = preset == settings.accentPreset
                            val swatch = Color(preset.hex)
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) Color.White else KuroColors.Hairline,
                                        shape = CircleShape
                                    )
                                    .clickable { onUpdateSettings { it.copy(accentPreset = preset) } },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = if (preset == AccentPreset.PURE_WHITE || preset == AccentPreset.CYAN || preset == AccentPreset.AMBER) Color.Black else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(stringResource(R.string.settings_language), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AppLanguage.AUTO to R.string.settings_lang_auto,
                            AppLanguage.ENGLISH to R.string.settings_lang_en,
                            AppLanguage.ARABIC to R.string.settings_lang_ar
                        ).forEach { (lang, res) ->
                            ChoiceChip(
                                label = stringResource(res),
                                selected = settings.language == lang,
                                modifier = Modifier.weight(1f)
                            ) {
                                onUpdateSettings { it.copy(language = lang) }
                                onApplyLanguage(lang)
                            }
                        }
                    }
                }
            }
            item {
                SettingToggle(
                    title = stringResource(R.string.settings_compact_feed),
                    checked = settings.gridMode
                ) { v -> onUpdateSettings { it.copy(gridMode = v) } }
            }
            item {
                SettingToggle(
                    title = stringResource(R.string.settings_resolution_badge),
                    checked = settings.showResolutionBadge
                ) { v -> onUpdateSettings { it.copy(showResolutionBadge = v) } }
            }

            // Player Defaults
            item { SectionLabel(stringResource(R.string.settings_player)) }
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(
                        "${stringResource(R.string.settings_default_speed)}: ${FormatUtils.formatSpeed(settings.defaultSpeed)}",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { sp ->
                            ChoiceChip(
                                label = FormatUtils.formatSpeed(sp),
                                selected = kotlin.math.abs(settings.defaultSpeed - sp) < 0.02f,
                                modifier = Modifier.weight(1f)
                            ) { onUpdateSettings { it.copy(defaultSpeed = sp) } }
                        }
                    }
                }
            }
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(stringResource(R.string.settings_default_aspect), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            AspectMode.FIT to R.string.aspect_fit,
                            AspectMode.CROP to R.string.aspect_crop,
                            AspectMode.FILL to R.string.aspect_fill
                        ).forEach { (mode, res) ->
                            ChoiceChip(
                                label = stringResource(res),
                                selected = settings.defaultAspectMode == mode,
                                modifier = Modifier.weight(1f)
                            ) { onUpdateSettings { it.copy(defaultAspectMode = mode) } }
                        }
                    }
                }
            }
            item {
                SettingToggle(stringResource(R.string.settings_autoplay), settings.autoPlayNext) { v ->
                    onUpdateSettings { it.copy(autoPlayNext = v) }
                }
            }
            item {
                SettingToggle(stringResource(R.string.settings_remember_pos), settings.rememberPosition) { v ->
                    onUpdateSettings { it.copy(rememberPosition = v) }
                }
            }
            item {
                SettingToggle(stringResource(R.string.settings_auto_pip), settings.autoPip) { v ->
                    onUpdateSettings { it.copy(autoPip = v) }
                }
            }
            item {
                SettingToggle(stringResource(R.string.settings_auto_rotate), settings.autoRotateToVideo) { v ->
                    onUpdateSettings { it.copy(autoRotateToVideo = v) }
                }
            }
            item {
                SettingToggle(stringResource(R.string.settings_background_play), settings.backgroundPlay) { v ->
                    onUpdateSettings { it.copy(backgroundPlay = v) }
                }
            }
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(stringResource(R.string.settings_controls_timeout), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3000L, 4000L, 6000L, 8000L).forEach { ms ->
                            ChoiceChip(
                                label = "${ms / 1000L}s",
                                selected = settings.controlsTimeoutMs == ms,
                                modifier = Modifier.weight(1f)
                            ) { onUpdateSettings { it.copy(controlsTimeoutMs = ms) } }
                        }
                    }
                }
            }

            // Gestures
            item { SectionLabel(stringResource(R.string.settings_gestures)) }
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(stringResource(R.string.settings_double_tap_seek), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(5, 10, 15, 20, 30).forEach { sec ->
                            ChoiceChip(
                                label = "${sec}s",
                                selected = settings.doubleTapSeekSec == sec,
                                modifier = Modifier.weight(1f)
                            ) { onUpdateSettings { it.copy(doubleTapSeekSec = sec) } }
                        }
                    }
                }
            }
            item {
                SettingToggle(stringResource(R.string.settings_horiz_scrub), settings.horizontalSwipeSeek) { v ->
                    onUpdateSettings { it.copy(horizontalSwipeSeek = v) }
                }
            }
            item {
                SettingToggle(stringResource(R.string.settings_long_press_2x), settings.longPress2x) { v ->
                    onUpdateSettings { it.copy(longPress2x = v) }
                }
            }
            item {
                SettingToggle(stringResource(R.string.settings_haptics), settings.hapticsEnabled) { v ->
                    onUpdateSettings { it.copy(hapticsEnabled = v) }
                }
            }

            // Subtitles + Live preview box
            item { SectionLabel(stringResource(R.string.settings_subtitles)) }
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1A1A1A)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "KUROVID Subtitle Preview • معاينة الترجمة",
                            color = Color(settings.subtitleColor.hex),
                            fontSize = settings.subtitleSizeSp.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.Black.copy(alpha = settings.subtitleBgOpacity))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("${stringResource(R.string.settings_sub_size)}: ${settings.subtitleSizeSp.toInt()}sp", color = KuroColors.TextSecondary, fontSize = 13.sp)
                    Slider(
                        value = settings.subtitleSizeSp,
                        onValueChange = { s -> onUpdateSettings { it.copy(subtitleSizeSp = s) } },
                        valueRange = 13f..28f,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = KuroColors.SurfaceChip)
                    )
                    Text("${stringResource(R.string.settings_sub_bg)}: ${(settings.subtitleBgOpacity * 100).toInt()}%", color = KuroColors.TextSecondary, fontSize = 13.sp)
                    Slider(
                        value = settings.subtitleBgOpacity,
                        onValueChange = { o -> onUpdateSettings { it.copy(subtitleBgOpacity = o) } },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = KuroColors.SurfaceChip)
                    )
                    Text(stringResource(R.string.settings_sub_color), color = KuroColors.TextSecondary, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SubtitleColorPreset.entries.forEach { preset ->
                            ChoiceChip(
                                label = preset.label,
                                selected = settings.subtitleColor == preset,
                                modifier = Modifier.weight(1f)
                            ) { onUpdateSettings { it.copy(subtitleColor = preset) } }
                        }
                    }
                }
            }

            // Library & Privacy
            item { SectionLabel(stringResource(R.string.settings_library)) }
            item {
                SettingToggle(stringResource(R.string.settings_hide_short), settings.hideShortClips) { v ->
                    onUpdateSettings { it.copy(hideShortClips = v) }
                }
            }
            item { ActionRow(stringResource(R.string.refresh), onRescan) }
            item { ActionRow(stringResource(R.string.settings_clear_history), onClearHistory) }
            item { ActionRow(stringResource(R.string.settings_reset_progress), onResetProgress) }
            item { ActionRow(stringResource(R.string.settings_clear_cache), onClearCache) }

            // About
            item { SectionLabel(stringResource(R.string.settings_about)) }
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text("KUROVID v${BuildConfig.VERSION_NAME}", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(3.dp))
                    Text(stringResource(R.string.settings_engine), color = KuroColors.TextSecondary, fontSize = 12.sp)
                    Text("True AMOLED Black OLED Video Player", color = KuroColors.TextTertiary, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        color = LocalKuroAccent.current,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingToggle(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val accent = LocalKuroAccent.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (accent == Color.White) Color.Black else Color.White,
                checkedTrackColor = accent,
                uncheckedThumbColor = KuroColors.TextSecondary,
                uncheckedTrackColor = KuroColors.SurfaceChip,
                uncheckedBorderColor = KuroColors.Divider
            )
        )
    }
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg by androidx.compose.animation.animateColorAsState(
        targetValue = if (selected) Color.White else KuroColors.SurfaceChip,
        animationSpec = androidx.compose.animation.core.tween(150),
        label = "choiceBg"
    )
    val fg by androidx.compose.animation.animateColorAsState(
        targetValue = if (selected) Color.Black else Color.White,
        animationSpec = androidx.compose.animation.core.tween(150),
        label = "choiceFg"
    )
    Box(
        modifier = modifier
            .kuroPressScale(0.93f)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun ActionRow(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, fontSize = 15.sp)
    }
}
