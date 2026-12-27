package com.kurovid.player.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val latestVersion: String,
    val title: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val releasePageUrl: String
)

/**
 * Lightweight GitHub Releases update checker (zero extra libraries, 5s timeout).
 * Automatically alerts KUROVID v3.2.0+ users whenever a newer release is published.
 */
object UpdateChecker {

    private const val LATEST_RELEASE_API = "https://api.github.com/repos/hamodykod-dev/kurovid/releases/latest"
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkForUpdate(currentVersion: String): AppUpdateInfo? = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "KUROVID/$currentVersion")
            }
            if (conn.responseCode !in 200..299) return@withContext null
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = json.parseToJsonElement(body).jsonObject

            val tag = root["tag_name"]?.jsonPrimitive?.content.orEmpty()
            val cleanLatest = tag.removePrefix("v").trim()
            if (cleanLatest.isEmpty() || !isNewerVersion(cleanLatest, currentVersion)) {
                return@withContext null
            }

            val title = root["name"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } ?: "KUROVID v$cleanLatest"
            val notes = root["body"]?.jsonPrimitive?.content.orEmpty()
            val htmlUrl = root["html_url"]?.jsonPrimitive?.content
                ?: "https://github.com/hamodykod-dev/kurovid/releases/latest"

            // Prefer attached .apk asset; fallback to direct APK link in release notes or releases/ path
            val assetApkUrl = root["assets"]?.jsonArray
                ?.mapNotNull { it.jsonObject["browser_download_url"]?.jsonPrimitive?.content }
                ?.firstOrNull { it.endsWith(".apk", ignoreCase = true) }

            val notesApkRegex = Regex("https://github\\.com/[^\\s)\\]]+\\.apk")
            val notesApkUrl = notesApkRegex.find(notes)?.value

            val fallbackApk = "https://github.com/hamodykod-dev/kurovid/raw/main/releases/KUROVID-v$cleanLatest.apk"

            AppUpdateInfo(
                latestVersion = cleanLatest,
                title = title,
                releaseNotes = notes
                    .replace(Regex("### Direct Download[\\s\\S]*?\\n\\n"), "")
                    .trim()
                    .take(600),
                downloadUrl = assetApkUrl ?: notesApkUrl ?: fallbackApk,
                releasePageUrl = htmlUrl
            )
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Compares dotted numeric semantic versions (e.g. "3.2.0" > "3.1.0", "3.10.0" > "3.2.0").
     */
    fun isNewerVersion(candidate: String, current: String): Boolean {
        val cParts = candidate.removePrefix("v").substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val curParts = current.removePrefix("v").substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val len = maxOf(cParts.size, curParts.size)
        for (i in 0 until len) {
            val a = cParts.getOrElse(i) { 0 }
            val b = curParts.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }
}
