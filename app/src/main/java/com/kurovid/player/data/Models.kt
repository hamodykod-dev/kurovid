package com.kurovid.player.data

import kotlinx.serialization.Serializable

@Serializable
data class VideoItem(
    val id: String,
    val uri: String,
    val title: String,
    val displayName: String,
    val folderName: String,
    val folderPath: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val dateAddedSec: Long,
    val dateModifiedSec: Long,
    val isStream: Boolean = false,
    val customHeaders: Map<String, String> = emptyMap()
) {
    val isPortrait: Boolean get() = height > width && width > 0
    val isHdOrAbove: Boolean get() = maxOf(width, height) >= 1280 || minOf(width, height) >= 720
    val is4K: Boolean get() = maxOf(width, height) >= 3840 || minOf(width, height) >= 2160
}

data class VideoFolder(
    val name: String,
    val path: String,
    val videos: List<VideoItem>,
    val totalSizeBytes: Long,
    val totalDurationMs: Long
) {
    val previewUris: List<String> get() = videos.take(3).map { it.uri }
    val count: Int get() = videos.size
}

@Serializable
data class Playlist(
    val id: String,
    val name: String,
    val videoIds: List<String> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis()
)

@Serializable
data class StreamEntry(
    val id: String,
    val url: String,
    val title: String,
    val userAgent: String = "",
    val referer: String = "",
    val isSaved: Boolean = false,
    val lastOpenedMs: Long = System.currentTimeMillis()
)

@Serializable
data class VideoBookmark(
    val id: String,
    val videoId: String,
    val videoTitle: String,
    val videoUri: String,
    val positionMs: Long,
    val note: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Serializable
data class HistoryEntry(
    val videoId: String,
    val uri: String,
    val title: String,
    val folderName: String,
    val durationMs: Long,
    val lastPositionMs: Long,
    val watchedAtMs: Long,
    val isStream: Boolean = false
)

@Serializable
data class LibrarySnapshot(
    val positions: Map<String, Long> = emptyMap(),
    val watchedIds: Set<String> = emptySet(),
    val favoriteIds: Set<String> = emptySet(),
    val playlists: List<Playlist> = emptyList(),
    val history: List<HistoryEntry> = emptyList(),
    val bookmarks: List<VideoBookmark> = emptyList(),
    val streams: List<StreamEntry> = emptyList(),
    val searchHistory: List<String> = emptyList(),
    val totalWatchTimeMs: Long = 0L
)

enum class FilterChip(val id: String) {
    ALL("all"),
    RECENT("recent"),
    UNWATCHED("unwatched"),
    IN_PROGRESS("in_progress"),
    FAVORITES("favorites"),
    HD("hd"),
    LONG("long"),
    SHORT("short")
}

enum class SortField(val id: String) {
    DATE_ADDED("date_added"),
    TITLE("title"),
    DURATION("duration"),
    SIZE("size"),
    LAST_PLAYED("last_played")
}

enum class AspectMode(val id: String) {
    FIT("fit"),
    CROP("crop"),
    FILL("fill"),
    RATIO_16_9("16_9"),
    RATIO_4_3("4_3");

    fun next(): AspectMode = entries[(ordinal + 1) % entries.size]
}

enum class RepeatModeOption(val id: String) {
    OFF("off"),
    ONE("one"),
    ALL("all");

    fun next(): RepeatModeOption = entries[(ordinal + 1) % entries.size]
}

enum class AccentPreset(val id: String, val hex: Long, val label: String) {
    YOUTUBE_RED("red", 0xFFFF0033, "Crimson Red"),
    PURE_WHITE("white", 0xFFFFFFFF, "Pure White"),
    CYAN("cyan", 0xFF00E5FF, "Cyber Cyan"),
    AMBER("amber", 0xFFFFB300, "Cinema Amber"),
    NEON_PINK("pink", 0xFFFF2A85, "Neon Rose")
}

enum class SubtitleColorPreset(val id: String, val hex: Long, val label: String) {
    WHITE("white", 0xFFFFFFFF, "White"),
    YELLOW("yellow", 0xFFFFE047, "Yellow"),
    CYAN("cyan", 0xFF5EFCE8, "Cyan")
}

enum class AppLanguage(val id: String, val tag: String) {
    AUTO("auto", ""),
    ENGLISH("en", "en"),
    ARABIC("ar", "ar")
}

enum class BottomTab {
    HOME,
    FOLDERS,
    STREAM,
    LIBRARY
}

data class KuroSettings(
    val accentPreset: AccentPreset = AccentPreset.YOUTUBE_RED,
    val language: AppLanguage = AppLanguage.AUTO,
    val compactFeed: Boolean = false,
    val showResolutionBadge: Boolean = true,
    val defaultSpeed: Float = 1.0f,
    val defaultAspectMode: AspectMode = AspectMode.FIT,
    val autoPlayNext: Boolean = true,
    val rememberPosition: Boolean = true,
    val autoPip: Boolean = true,
    val autoRotateToVideo: Boolean = true,
    val backgroundPlay: Boolean = true,
    val controlsTimeoutMs: Long = 4000L,
    val doubleTapSeekSec: Int = 10,
    val swipeBrightnessVolume: Boolean = true,
    val horizontalSwipeSeek: Boolean = true,
    val longPress2x: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val subtitleSizeSp: Float = 19f,
    val subtitleBgOpacity: Float = 0.65f,
    val subtitleColor: SubtitleColorPreset = SubtitleColorPreset.WHITE,
    val hideShortClips: Boolean = false
)

object LibraryFilterEngine {
    fun filterAndSort(
        videos: List<VideoItem>,
        chip: FilterChip,
        sortField: SortField,
        ascending: Boolean,
        snapshot: LibrarySnapshot,
        hideShortClips: Boolean,
        folderPathFilter: String? = null,
        query: String = ""
    ): List<VideoItem> {
        val lastPlayedMap = snapshot.history.associate { it.videoId to it.watchedAtMs }
        val normalizedQuery = query.trim().lowercase()
        val nowSec = System.currentTimeMillis() / 1000L
        val sevenDaysSec = 7L * 24L * 3600L

        val filtered = videos.filter { video ->
            if (hideShortClips && video.durationMs in 1..2999) return@filter false
            if (folderPathFilter != null && video.folderPath != folderPathFilter) return@filter false
            if (normalizedQuery.isNotEmpty()) {
                val matches = video.title.lowercase().contains(normalizedQuery) ||
                    video.folderName.lowercase().contains(normalizedQuery) ||
                    video.displayName.lowercase().contains(normalizedQuery)
                if (!matches) return@filter false
            }

            val pos = snapshot.positions[video.id] ?: 0L
            val isWatched = video.id in snapshot.watchedIds ||
                (video.durationMs > 0 && pos >= (video.durationMs * 0.92f).toLong())
            val isInProgress = pos > 3000L && !isWatched

            when (chip) {
                FilterChip.ALL -> true
                FilterChip.RECENT -> (nowSec - video.dateAddedSec) <= sevenDaysSec ||
                    lastPlayedMap.containsKey(video.id)
                FilterChip.UNWATCHED -> !isWatched && pos <= 3000L
                FilterChip.IN_PROGRESS -> isInProgress
                FilterChip.FAVORITES -> video.id in snapshot.favoriteIds
                FilterChip.HD -> video.isHdOrAbove
                FilterChip.LONG -> video.durationMs >= 10L * 60L * 1000L
                FilterChip.SHORT -> video.durationMs in 1L..(5L * 60L * 1000L)
            }
        }

        val comparator: Comparator<VideoItem> = when (sortField) {
            SortField.DATE_ADDED -> compareBy { it.dateAddedSec }
            SortField.TITLE -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            SortField.DURATION -> compareBy { it.durationMs }
            SortField.SIZE -> compareBy { it.sizeBytes }
            SortField.LAST_PLAYED -> compareBy { lastPlayedMap[it.id] ?: 0L }
        }

        return if (ascending) filtered.sortedWith(comparator)
        else filtered.sortedWith(comparator.reversed())
    }

    fun groupFolders(videos: List<VideoItem>, hideShortClips: Boolean): List<VideoFolder> {
        val visible = if (hideShortClips) videos.filterNot { it.durationMs in 1..2999 } else videos
        return visible
            .groupBy { it.folderPath }
            .map { (path, list) ->
                val sorted = list.sortedByDescending { it.dateAddedSec }
                VideoFolder(
                    name = sorted.first().folderName,
                    path = path,
                    videos = sorted,
                    totalSizeBytes = sorted.sumOf { it.sizeBytes },
                    totalDurationMs = sorted.sumOf { it.durationMs }
                )
            }
            .sortedByDescending { it.count }
    }

    fun progressFraction(video: VideoItem, snapshot: LibrarySnapshot): Float {
        if (video.durationMs <= 0L) return 0f
        if (video.id in snapshot.watchedIds) return 1f
        val pos = snapshot.positions[video.id] ?: 0L
        if (pos <= 2000L) return 0f
        return (pos.toFloat() / video.durationMs.toFloat()).coerceIn(0f, 1f)
    }
}
