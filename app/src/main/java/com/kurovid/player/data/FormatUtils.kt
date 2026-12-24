package com.kurovid.player.data

import java.net.URI
import java.util.Locale
import kotlin.math.abs

object FormatUtils {

    fun formatDuration(ms: Long): String {
        val safeMs = ms.coerceAtLeast(0L)
        val totalSeconds = safeMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun formatRemaining(positionMs: Long, durationMs: Long): String {
        val remaining = (durationMs - positionMs).coerceAtLeast(0L)
        return "-${formatDuration(remaining)}"
    }

    fun formatDelta(deltaMs: Long): String {
        val prefix = if (deltaMs >= 0L) "+" else "-"
        return "$prefix${formatDuration(abs(deltaMs))}"
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatWatchHours(totalMs: Long): String {
        val totalMinutes = totalMs / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L -> "${hours}h ${minutes}m"
            totalMinutes > 0L -> "${totalMinutes}m"
            else -> "${(totalMs / 1000L).coerceAtLeast(0L)}s"
        }
    }

    fun formatSpeed(speed: Float): String {
        return if (speed % 1f == 0f) {
            String.format(Locale.US, "%.1fx", speed)
        } else {
            String.format(Locale.US, "%sx", speed.toString().trimEnd('0').trimEnd('.'))
        }
    }

    fun formatResolutionBadge(width: Int, height: Int): String? {
        if (width <= 0 || height <= 0) return null
        val shortSide = minOf(width, height)
        val longSide = maxOf(width, height)
        return when {
            shortSide >= 2160 || longSide >= 3840 -> "4K"
            shortSide >= 1440 || longSide >= 2560 -> "2K"
            shortSide >= 1080 || longSide >= 1920 -> "1080p"
            shortSide >= 720 || longSide >= 1280 -> "720p"
            shortSide >= 480 -> "480p"
            else -> "SD"
        }
    }

    fun formatRelativeDate(epochSec: Long, nowSec: Long = System.currentTimeMillis() / 1000L): String {
        if (epochSec <= 0L) return ""
        val diff = (nowSec - epochSec).coerceAtLeast(0L)
        return when {
            diff < 60L -> "Just now"
            diff < 3600L -> "${diff / 60L}m ago"
            diff < 86_400L -> "${diff / 3600L}h ago"
            diff < 604_800L -> "${diff / 86_400L}d ago"
            diff < 2_592_000L -> "${diff / 604_800L}w ago"
            diff < 31_536_000L -> "${diff / 2_592_000L}mo ago"
            else -> "${diff / 31_536_000L}y ago"
        }
    }

    fun formatContainer(mimeType: String, displayName: String): String {
        val ext = displayName.substringAfterLast('.', "").uppercase(Locale.US)
        if (ext.length in 2..5) return ext
        return when {
            mimeType.contains("mpegurl", ignoreCase = true) -> "HLS"
            mimeType.contains("dash", ignoreCase = true) -> "DASH"
            mimeType.contains("matroska", ignoreCase = true) -> "MKV"
            mimeType.contains("webm", ignoreCase = true) -> "WEBM"
            mimeType.contains("mp4", ignoreCase = true) -> "MP4"
            mimeType.contains("quicktime", ignoreCase = true) -> "MOV"
            else -> "VIDEO"
        }
    }

    fun isValidStreamUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase(Locale.US)
            (scheme == "http" || scheme == "https" || scheme == "rtsp") && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun guessStreamMimeType(url: String): String {
        val lower = url.lowercase(Locale.US).substringBefore('?')
        return when {
            lower.endsWith(".m3u8") -> "application/x-mpegURL"
            lower.endsWith(".mpd") -> "application/dash+xml"
            lower.endsWith(".mkv") -> "video/x-matroska"
            lower.endsWith(".webm") -> "video/webm"
            lower.endsWith(".mov") -> "video/quicktime"
            lower.endsWith(".mp4") || lower.endsWith(".m4v") -> "video/mp4"
            else -> "video/*"
        }
    }

    fun guessStreamTitle(url: String): String {
        return try {
            val uri = URI(url.trim())
            val segment = uri.path?.substringAfterLast('/')?.substringBeforeLast('.')
            if (!segment.isNullOrBlank() && segment.length > 2) {
                segment.replace('_', ' ').replace('-', ' ').replace("%20", " ")
            } else {
                uri.host ?: "Network Stream"
            }
        } catch (_: Exception) {
            "Network Stream"
        }
    }

    fun cleanVideoTitle(displayName: String): String {
        val withoutExt = displayName.substringBeforeLast('.')
        return withoutExt
            .replace('_', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifEmpty { displayName }
    }

    fun folderInitials(folderName: String): String {
        val parts = folderName.trim().split(Regex("[\\s_-]+")).filter { it.isNotEmpty() }
        return when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.size == 1 -> parts[0].take(2).uppercase(Locale.US)
            else -> "KV"
        }
    }
}
