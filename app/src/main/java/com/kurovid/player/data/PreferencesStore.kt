package com.kurovid.player.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kuroDataStore: DataStore<Preferences> by preferencesDataStore(name = "kurovid_settings")

class PreferencesStore(private val context: Context) {

    private object Keys {
        val ACCENT = stringPreferencesKey("accent_preset")
        val LANGUAGE = stringPreferencesKey("app_language")
        val COMPACT_FEED = booleanPreferencesKey("compact_feed")
        val RESOLUTION_BADGE = booleanPreferencesKey("show_resolution_badge")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val DEFAULT_ASPECT = stringPreferencesKey("default_aspect")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val REMEMBER_POSITION = booleanPreferencesKey("remember_position")
        val AUTO_PIP = booleanPreferencesKey("auto_pip")
        val AUTO_ROTATE = booleanPreferencesKey("auto_rotate")
        val BACKGROUND_PLAY = booleanPreferencesKey("background_play")
        val CONTROLS_TIMEOUT = longPreferencesKey("controls_timeout_ms")
        val DOUBLE_TAP_SEEK = intPreferencesKey("double_tap_seek_sec")
        val SWIPE_BRIGHT_VOL = booleanPreferencesKey("swipe_brightness_volume")
        val HORIZ_SWIPE_SEEK = booleanPreferencesKey("horizontal_swipe_seek")
        val LONG_PRESS_2X = booleanPreferencesKey("long_press_2x")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val SUB_SIZE = floatPreferencesKey("subtitle_size_sp")
        val SUB_BG = floatPreferencesKey("subtitle_bg_opacity")
        val SUB_COLOR = stringPreferencesKey("subtitle_color")
        val HIDE_SHORT = booleanPreferencesKey("hide_short_clips")
    }

    val settingsFlow: Flow<KuroSettings> = context.kuroDataStore.data.map { prefs ->
        KuroSettings(
            accentPreset = AccentPreset.entries.find { it.id == prefs[Keys.ACCENT] }
                ?: AccentPreset.YOUTUBE_RED,
            language = AppLanguage.entries.find { it.id == prefs[Keys.LANGUAGE] }
                ?: AppLanguage.AUTO,
            compactFeed = prefs[Keys.COMPACT_FEED] ?: false,
            showResolutionBadge = prefs[Keys.RESOLUTION_BADGE] ?: true,
            defaultSpeed = (prefs[Keys.DEFAULT_SPEED] ?: 1.0f).coerceIn(0.25f, 3.0f),
            defaultAspectMode = AspectMode.entries.find { it.id == prefs[Keys.DEFAULT_ASPECT] }
                ?: AspectMode.FIT,
            autoPlayNext = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            rememberPosition = prefs[Keys.REMEMBER_POSITION] ?: true,
            autoPip = prefs[Keys.AUTO_PIP] ?: true,
            autoRotateToVideo = prefs[Keys.AUTO_ROTATE] ?: true,
            backgroundPlay = prefs[Keys.BACKGROUND_PLAY] ?: true,
            controlsTimeoutMs = prefs[Keys.CONTROLS_TIMEOUT] ?: 4000L,
            doubleTapSeekSec = prefs[Keys.DOUBLE_TAP_SEEK] ?: 10,
            swipeBrightnessVolume = prefs[Keys.SWIPE_BRIGHT_VOL] ?: true,
            horizontalSwipeSeek = prefs[Keys.HORIZ_SWIPE_SEEK] ?: true,
            longPress2x = prefs[Keys.LONG_PRESS_2X] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            subtitleSizeSp = prefs[Keys.SUB_SIZE] ?: 19f,
            subtitleBgOpacity = prefs[Keys.SUB_BG] ?: 0.65f,
            subtitleColor = SubtitleColorPreset.entries.find { it.id == prefs[Keys.SUB_COLOR] }
                ?: SubtitleColorPreset.WHITE,
            hideShortClips = prefs[Keys.HIDE_SHORT] ?: false
        )
    }

    suspend fun update(transform: (KuroSettings) -> KuroSettings) {
        context.kuroDataStore.edit { prefs ->
            val current = KuroSettings(
                accentPreset = AccentPreset.entries.find { it.id == prefs[Keys.ACCENT] }
                    ?: AccentPreset.YOUTUBE_RED,
                language = AppLanguage.entries.find { it.id == prefs[Keys.LANGUAGE] }
                    ?: AppLanguage.AUTO,
                compactFeed = prefs[Keys.COMPACT_FEED] ?: false,
                showResolutionBadge = prefs[Keys.RESOLUTION_BADGE] ?: true,
                defaultSpeed = (prefs[Keys.DEFAULT_SPEED] ?: 1.0f).coerceIn(0.25f, 3.0f),
                defaultAspectMode = AspectMode.entries.find { it.id == prefs[Keys.DEFAULT_ASPECT] }
                    ?: AspectMode.FIT,
                autoPlayNext = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
                rememberPosition = prefs[Keys.REMEMBER_POSITION] ?: true,
                autoPip = prefs[Keys.AUTO_PIP] ?: true,
                autoRotateToVideo = prefs[Keys.AUTO_ROTATE] ?: true,
                backgroundPlay = prefs[Keys.BACKGROUND_PLAY] ?: true,
                controlsTimeoutMs = prefs[Keys.CONTROLS_TIMEOUT] ?: 4000L,
                doubleTapSeekSec = prefs[Keys.DOUBLE_TAP_SEEK] ?: 10,
                swipeBrightnessVolume = prefs[Keys.SWIPE_BRIGHT_VOL] ?: true,
                horizontalSwipeSeek = prefs[Keys.HORIZ_SWIPE_SEEK] ?: true,
                longPress2x = prefs[Keys.LONG_PRESS_2X] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
                subtitleSizeSp = prefs[Keys.SUB_SIZE] ?: 19f,
                subtitleBgOpacity = prefs[Keys.SUB_BG] ?: 0.65f,
                subtitleColor = SubtitleColorPreset.entries.find { it.id == prefs[Keys.SUB_COLOR] }
                    ?: SubtitleColorPreset.WHITE,
                hideShortClips = prefs[Keys.HIDE_SHORT] ?: false
            )
            val updated = transform(current)
            prefs[Keys.ACCENT] = updated.accentPreset.id
            prefs[Keys.LANGUAGE] = updated.language.id
            prefs[Keys.COMPACT_FEED] = updated.compactFeed
            prefs[Keys.RESOLUTION_BADGE] = updated.showResolutionBadge
            prefs[Keys.DEFAULT_SPEED] = updated.defaultSpeed
            prefs[Keys.DEFAULT_ASPECT] = updated.defaultAspectMode.id
            prefs[Keys.AUTO_PLAY_NEXT] = updated.autoPlayNext
            prefs[Keys.REMEMBER_POSITION] = updated.rememberPosition
            prefs[Keys.AUTO_PIP] = updated.autoPip
            prefs[Keys.AUTO_ROTATE] = updated.autoRotateToVideo
            prefs[Keys.BACKGROUND_PLAY] = updated.backgroundPlay
            prefs[Keys.CONTROLS_TIMEOUT] = updated.controlsTimeoutMs
            prefs[Keys.DOUBLE_TAP_SEEK] = updated.doubleTapSeekSec
            prefs[Keys.SWIPE_BRIGHT_VOL] = updated.swipeBrightnessVolume
            prefs[Keys.HORIZ_SWIPE_SEEK] = updated.horizontalSwipeSeek
            prefs[Keys.LONG_PRESS_2X] = updated.longPress2x
            prefs[Keys.HAPTICS] = updated.hapticsEnabled
            prefs[Keys.SUB_SIZE] = updated.subtitleSizeSp
            prefs[Keys.SUB_BG] = updated.subtitleBgOpacity
            prefs[Keys.SUB_COLOR] = updated.subtitleColor.id
            prefs[Keys.HIDE_SHORT] = updated.hideShortClips
        }
    }
}
