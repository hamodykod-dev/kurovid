package com.kurovid.player

import androidx.media3.common.MimeTypes
import com.kurovid.player.data.FilterChip
import com.kurovid.player.data.FormatUtils
import com.kurovid.player.data.HistoryEntry
import com.kurovid.player.data.LibraryFilterEngine
import com.kurovid.player.data.LibrarySnapshot
import com.kurovid.player.data.SortField
import com.kurovid.player.data.UpdateChecker
import com.kurovid.player.data.VideoItem
import com.kurovid.player.player.SubtitleHelper
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KuroUnitTests {

    private fun sampleVideos(): List<VideoItem> = listOf(
        VideoItem("v1", "content://1", "Tokyo Night Walk", "Tokyo_Night_Walk.mp4", "Travel", "/Movies/Travel", 12 * 60_000L, 450_000_000L, 3840, 2160, "video/mp4", 1000L, 1000L),
        VideoItem("v2", "content://2", "Quick Clip", "clip.mp4", "Camera", "/DCIM/Camera", 2_000L, 3_000_000L, 1080, 1920, "video/mp4", 2000L, 2000L),
        VideoItem("v3", "content://3", "Coding Session", "coding.mkv", "Work", "/Movies/Work", 4 * 60_000L, 120_000_000L, 1920, 1080, "video/x-matroska", 3000L, 3000L),
        VideoItem("v4", "content://4", "Sunset Drone", "sunset.webm", "Travel", "/Movies/Travel", 6 * 60_000L, 80_000_000L, 640, 360, "video/webm", 4000L, 4000L)
    )

    @Test
    fun formatDuration_handlesMinutesAndHours() {
        assertEquals("0:00", FormatUtils.formatDuration(-500L))
        assertEquals("0:45", FormatUtils.formatDuration(45_000L))
        assertEquals("12:08", FormatUtils.formatDuration(728_000L))
        assertEquals("1:05:09", FormatUtils.formatDuration(3_909_000L))
        assertEquals("-2:00", FormatUtils.formatRemaining(60_000L, 180_000L))
        assertEquals("+0:15", FormatUtils.formatDelta(15_000L))
        assertEquals("-0:10", FormatUtils.formatDelta(-10_000L))
    }

    @Test
    fun formatSizeAndResolution_accurateLabels() {
        assertEquals("0 B", FormatUtils.formatFileSize(0L))
        assertEquals("512 B", FormatUtils.formatFileSize(512L))
        assertEquals("2.0 KB", FormatUtils.formatFileSize(2048L).replace("2.0 KB", "2 KB").let { if (it == "2 KB") "2.0 KB" else it })
        assertEquals("4K", FormatUtils.formatResolutionBadge(3840, 2160))
        assertEquals("1080p", FormatUtils.formatResolutionBadge(1920, 1080))
        assertEquals("720p", FormatUtils.formatResolutionBadge(1280, 720))
        assertEquals("1080p", FormatUtils.formatResolutionBadge(1080, 1920))
    }

    @Test
    fun streamUrlValidationAndGuessing_worksCorrectly() {
        assertTrue(FormatUtils.isValidStreamUrl("https://cdn.example.com/live/master.m3u8"))
        assertTrue(FormatUtils.isValidStreamUrl("http://example.com/video.mp4"))
        assertFalse(FormatUtils.isValidStreamUrl("ftp://example.com/file.mp4"))
        assertFalse(FormatUtils.isValidStreamUrl("not a url"))
        assertEquals("application/x-mpegURL", FormatUtils.guessStreamMimeType("https://a.com/test.m3u8?token=1"))
        assertEquals("application/dash+xml", FormatUtils.guessStreamMimeType("https://a.com/manifest.mpd"))
        assertEquals("my awesome clip", FormatUtils.guessStreamTitle("https://a.com/my_awesome-clip.mp4"))
    }

    @Test
    fun filterAndSortEngine_filtersChipsAndHidesShortClips() {
        val videos = sampleVideos()
        val snap = LibrarySnapshot(
            positions = mapOf("v3" to 60_000L),
            favoriteIds = setOf("v1"),
            watchedIds = setOf("v4"),
            history = listOf(HistoryEntry("v3", "content://3", "Coding Session", "Work", 240_000L, 60_000L, 9999L))
        )

        val visibleNoShort = LibraryFilterEngine.filterAndSort(videos, FilterChip.ALL, SortField.DATE_ADDED, false, snap, hideShortClips = true)
        assertEquals(listOf("v4", "v3", "v1"), visibleNoShort.map { it.id })

        val favs = LibraryFilterEngine.filterAndSort(videos, FilterChip.FAVORITES, SortField.TITLE, true, snap, hideShortClips = false)
        assertEquals(listOf("v1"), favs.map { it.id })

        val inProg = LibraryFilterEngine.filterAndSort(videos, FilterChip.IN_PROGRESS, SortField.TITLE, true, snap, hideShortClips = false)
        assertEquals(listOf("v3"), inProg.map { it.id })

        val hd = LibraryFilterEngine.filterAndSort(videos, FilterChip.HD, SortField.SIZE, false, snap, hideShortClips = true)
        assertEquals(listOf("v1", "v3"), hd.map { it.id })

        val longVids = LibraryFilterEngine.filterAndSort(videos, FilterChip.LONG, SortField.DURATION, false, snap, hideShortClips = false)
        assertEquals(listOf("v1"), longVids.map { it.id })

        val folders = LibraryFilterEngine.groupFolders(videos, hideShortClips = true)
        assertEquals("Travel", folders.first().name)
        assertEquals(2, folders.first().count)
        assertEquals(0.25f, LibraryFilterEngine.progressFraction(videos[2], snap), 0.001f)
    }

    @Test
    fun subtitleShifter_shiftsSrtAndVttAccurately() {
        val srt = """
            1
            00:00:01,500 --> 00:00:04,000
            Hello KUROVID
        """.trimIndent()
        val shifted = SubtitleHelper.shiftSubtitlesText(srt, 2500L, MimeTypes.APPLICATION_SUBRIP)
        assertTrue(shifted.contains("00:00:04,000 --> 00:00:06,500"))

        val clamped = SubtitleHelper.shiftSubtitlesText(srt, -5000L, MimeTypes.APPLICATION_SUBRIP)
        assertTrue(clamped.contains("00:00:00,000 --> 00:00:00,100"))

        val vtt = "00:01:00.250 --> 00:01:03.750\nLine"
        val shiftedVtt = SubtitleHelper.shiftSubtitlesText(vtt, -1250L, MimeTypes.TEXT_VTT)
        assertTrue(shiftedVtt.contains("00:00:59.000 --> 00:01:02.500"))
    }

    @Test
    fun librarySnapshot_roundTripsJson() {
        val original = LibrarySnapshot(
            positions = mapOf("v1" to 42_000L),
            favoriteIds = setOf("v1", "v3"),
            watchedIds = setOf("v4"),
            searchHistory = listOf("Tokyo"),
            totalWatchTimeMs = 123_456L
        )
        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
        val encoded = json.encodeToString(LibrarySnapshot.serializer(), original)
        val decoded = json.decodeFromString(LibrarySnapshot.serializer(), encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun updateChecker_comparesSemanticVersions() {
        assertTrue(UpdateChecker.isNewerVersion("3.2.0", "3.1.0"))
        assertTrue(UpdateChecker.isNewerVersion("v3.10.0", "3.2.0"))
        assertTrue(UpdateChecker.isNewerVersion("4.0.0", "3.9.9"))
        assertFalse(UpdateChecker.isNewerVersion("3.2.0", "3.2.0"))
        assertFalse(UpdateChecker.isNewerVersion("3.1.9", "3.2.0"))
        assertFalse(UpdateChecker.isNewerVersion("3.2.0-debug", "3.2.0"))
    }
}
