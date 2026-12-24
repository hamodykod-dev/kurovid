package com.kurovid.player.player

import androidx.media3.common.TrackGroup

data class TrackOption(
    val id: String,
    val label: String,
    val language: String = "",
    val detail: String = "",
    val groupIndex: Int = -1,
    val trackIndex: Int = -1,
    val trackGroup: TrackGroup? = null,
    val isSelected: Boolean = false,
    val isAuto: Boolean = false,
    val isOff: Boolean = false
)

data class VideoTechStats(
    val videoCodec: String = "",
    val audioCodec: String = "",
    val width: Int = 0,
    val height: Int = 0,
    val frameRate: Float = 0f,
    val videoBitrateKbps: Int = 0,
    val audioBitrateKbps: Int = 0,
    val sampleRateHz: Int = 0,
    val channelCount: Int = 0,
    val droppedFrames: Long = 0L,
    val container: String = ""
)

data class ExternalSubtitle(
    val uri: String,
    val label: String,
    val mimeType: String,
    val offsetMs: Long = 0L
)

enum class SleepTimerMode {
    OFF,
    MINUTES,
    END_OF_VIDEO
}

data class ActivePlaybackState(
    val videoId: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isEnded: Boolean = false,
    val positionMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val errorMessage: String? = null,
    val videoTracks: List<TrackOption> = emptyList(),
    val audioTracks: List<TrackOption> = emptyList(),
    val subtitleTracks: List<TrackOption> = emptyList(),
    val subtitlesEnabled: Boolean = false,
    val externalSubtitle: ExternalSubtitle? = null,
    val techStats: VideoTechStats = VideoTechStats()
)
