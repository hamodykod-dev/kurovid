package com.kurovid.player.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.MimeTypes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

object SubtitleHelper {

    fun detectMimeType(fileName: String, sampleContent: String = ""): String {
        val lower = fileName.lowercase(Locale.US)
        return when {
            lower.endsWith(".vtt") || sampleContent.trimStart().startsWith("WEBVTT") -> MimeTypes.TEXT_VTT
            lower.endsWith(".ass") || lower.endsWith(".ssa") || sampleContent.contains("[Script Info]") -> MimeTypes.TEXT_SSA
            else -> MimeTypes.APPLICATION_SUBRIP
        }
    }

    suspend fun copyAndShiftSubtitle(
        context: Context,
        sourceUri: Uri,
        displayName: String,
        offsetMs: Long
    ): ExternalSubtitle? = withContext(Dispatchers.IO) {
        try {
            val rawText = context.contentResolver.openInputStream(sourceUri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: return@withContext null

            val mime = detectMimeType(displayName, rawText)
            val shifted = if (offsetMs == 0L) rawText else shiftSubtitlesText(rawText, offsetMs, mime)
            val ext = when (mime) {
                MimeTypes.TEXT_VTT -> "vtt"
                MimeTypes.TEXT_SSA -> "ass"
                else -> "srt"
            }
            val outDir = File(context.cacheDir, "subtitles").apply { mkdirs() }
            val outFile = File(outDir, "active_sub_${System.currentTimeMillis()}.$ext")
            outFile.writeText(shifted, Charsets.UTF_8)

            // Prune older temp subtitle files
            outDir.listFiles()
                ?.sortedByDescending { it.lastModified() }
                ?.drop(5)
                ?.forEach { it.delete() }

            ExternalSubtitle(
                uri = Uri.fromFile(outFile).toString(),
                label = displayName.substringBeforeLast('.').ifBlank { "External Subtitle" },
                mimeType = mime,
                offsetMs = offsetMs
            )
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Shifts SRT (`HH:MM:SS,mmm --> HH:MM:SS,mmm`) and WebVTT (`HH:MM:SS.mmm --> HH:MM:SS.mmm`)
     * timestamps by [offsetMs]. Positive offsets delay captions; negative offsets advance them.
     */
    fun shiftSubtitlesText(text: String, offsetMs: Long, mimeType: String): String {
        if (offsetMs == 0L) return text
        val srtRegex = Regex("(\\d{2}):(\\d{2}):(\\d{2})([,.])(\\d{3})\\s*-->\\s*(\\d{2}):(\\d{2}):(\\d{2})([,.])(\\d{3})")
        val separator = if (mimeType == MimeTypes.TEXT_VTT) '.' else ','
        return srtRegex.replace(text) { match ->
            val g = match.groupValues
            val startMs = toMillis(g[1].toLong(), g[2].toLong(), g[3].toLong(), g[5].toLong())
            val endMs = toMillis(g[6].toLong(), g[7].toLong(), g[8].toLong(), g[10].toLong())
            val shiftedStart = (startMs + offsetMs).coerceAtLeast(0L)
            val shiftedEnd = (endMs + offsetMs).coerceAtLeast(shiftedStart + 100L)
            "${fromMillis(shiftedStart, separator)} --> ${fromMillis(shiftedEnd, separator)}"
        }
    }

    private fun toMillis(h: Long, m: Long, s: Long, ms: Long): Long {
        return h * 3_600_000L + m * 60_000L + s * 1000L + ms
    }

    private fun fromMillis(totalMs: Long, separator: Char): String {
        val safe = totalMs.coerceAtLeast(0L)
        val h = safe / 3_600_000L
        val m = (safe % 3_600_000L) / 60_000L
        val s = (safe % 60_000L) / 1000L
        val ms = safe % 1000L
        return String.format(Locale.US, "%02d:%02d:%02d%c%03d", h, m, s, separator, ms)
    }
}
