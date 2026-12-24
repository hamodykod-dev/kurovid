package com.kurovid.player.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

class LibraryDatabase(context: Context) {

    private val storageFile = File(context.filesDir, "kurovid_library.json")
    private val tempFile = File(context.filesDir, "kurovid_library.json.tmp")
    private val mutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private val _snapshot = MutableStateFlow(loadInitial())
    val snapshot: StateFlow<LibrarySnapshot> = _snapshot.asStateFlow()

    private fun loadInitial(): LibrarySnapshot {
        return try {
            if (!storageFile.exists()) return LibrarySnapshot()
            val text = storageFile.readText(Charsets.UTF_8)
            json.decodeFromString<LibrarySnapshot>(text)
        } catch (_: Exception) {
            LibrarySnapshot()
        }
    }

    private suspend fun mutate(transform: (LibrarySnapshot) -> LibrarySnapshot) {
        mutex.withLock {
            val next = transform(_snapshot.value)
            _snapshot.value = next
            withContext(Dispatchers.IO) {
                try {
                    val encoded = json.encodeToString(LibrarySnapshot.serializer(), next)
                    tempFile.writeText(encoded, Charsets.UTF_8)
                    if (!tempFile.renameTo(storageFile)) {
                        storageFile.writeText(encoded, Charsets.UTF_8)
                        tempFile.delete()
                    }
                } catch (_: Exception) {
                    // Best-effort atomic persistence
                }
            }
        }
    }

    suspend fun savePosition(video: VideoItem, positionMs: Long, watchedDeltaMs: Long = 0L) {
        if (video.durationMs <= 0L && !video.isStream) return
        val nearEnd = video.durationMs > 0L && positionMs >= (video.durationMs * 0.92f).toLong()
        mutate { s ->
            val newPositions = s.positions.toMutableMap()
            val newWatched = s.watchedIds.toMutableSet()
            if (nearEnd) {
                newPositions.remove(video.id)
                newWatched.add(video.id)
            } else if (positionMs > 2000L) {
                newPositions[video.id] = positionMs
                newWatched.remove(video.id)
            }
            val now = System.currentTimeMillis()
            val entry = HistoryEntry(
                videoId = video.id,
                uri = video.uri,
                title = video.title,
                folderName = video.folderName,
                durationMs = video.durationMs,
                lastPositionMs = if (nearEnd) video.durationMs else positionMs,
                watchedAtMs = now,
                isStream = video.isStream
            )
            val newHistory = (listOf(entry) + s.history.filterNot { it.videoId == video.id }).take(120)
            s.copy(
                positions = newPositions,
                watchedIds = newWatched,
                history = newHistory,
                totalWatchTimeMs = s.totalWatchTimeMs + watchedDeltaMs.coerceAtLeast(0L)
            )
        }
    }

    suspend fun recordOpen(video: VideoItem) {
        val now = System.currentTimeMillis()
        mutate { s ->
            val entry = HistoryEntry(
                videoId = video.id,
                uri = video.uri,
                title = video.title,
                folderName = video.folderName,
                durationMs = video.durationMs,
                lastPositionMs = s.positions[video.id] ?: 0L,
                watchedAtMs = now,
                isStream = video.isStream
            )
            val newHistory = (listOf(entry) + s.history.filterNot { it.videoId == video.id }).take(120)
            s.copy(history = newHistory)
        }
    }

    suspend fun toggleFavorite(videoId: String) {
        mutate { s ->
            val set = s.favoriteIds.toMutableSet()
            if (!set.add(videoId)) set.remove(videoId)
            s.copy(favoriteIds = set)
        }
    }

    suspend fun setWatched(videoId: String, watched: Boolean) {
        mutate { s ->
            val watchedSet = s.watchedIds.toMutableSet()
            val posMap = s.positions.toMutableMap()
            if (watched) {
                watchedSet.add(videoId)
                posMap.remove(videoId)
            } else {
                watchedSet.remove(videoId)
                posMap.remove(videoId)
            }
            s.copy(watchedIds = watchedSet, positions = posMap)
        }
    }

    suspend fun createPlaylist(name: String): Playlist {
        val trimmed = name.trim().ifEmpty { "Playlist" }
        val playlist = Playlist(id = UUID.randomUUID().toString(), name = trimmed)
        mutate { s -> s.copy(playlists = listOf(playlist) + s.playlists) }
        return playlist
    }

    suspend fun deletePlaylist(playlistId: String) {
        mutate { s -> s.copy(playlists = s.playlists.filterNot { it.id == playlistId }) }
    }

    suspend fun toggleVideoInPlaylist(playlistId: String, videoId: String) {
        mutate { s ->
            val updated = s.playlists.map { pl ->
                if (pl.id != playlistId) pl
                else {
                    val list = pl.videoIds.toMutableList()
                    if (videoId in list) list.remove(videoId) else list.add(videoId)
                    pl.copy(videoIds = list)
                }
            }
            s.copy(playlists = updated)
        }
    }

    suspend fun addBookmark(video: VideoItem, positionMs: Long, note: String) {
        val bm = VideoBookmark(
            id = UUID.randomUUID().toString(),
            videoId = video.id,
            videoTitle = video.title,
            videoUri = video.uri,
            positionMs = positionMs.coerceAtLeast(0L),
            note = note.trim()
        )
        mutate { s -> s.copy(bookmarks = listOf(bm) + s.bookmarks) }
    }

    suspend fun removeBookmark(bookmarkId: String) {
        mutate { s -> s.copy(bookmarks = s.bookmarks.filterNot { it.id == bookmarkId }) }
    }

    suspend fun upsertStream(entry: StreamEntry) {
        mutate { s ->
            val existing = s.streams.find { it.url == entry.url }
            val merged = entry.copy(
                id = existing?.id ?: entry.id,
                isSaved = entry.isSaved || (existing?.isSaved == true),
                lastOpenedMs = System.currentTimeMillis()
            )
            val rest = s.streams.filterNot { it.url == entry.url }
            s.copy(streams = (listOf(merged) + rest).take(80))
        }
    }

    suspend fun toggleStreamSaved(streamId: String) {
        mutate { s ->
            s.copy(streams = s.streams.map {
                if (it.id == streamId) it.copy(isSaved = !it.isSaved) else it
            })
        }
    }

    suspend fun removeStream(streamId: String) {
        mutate { s -> s.copy(streams = s.streams.filterNot { it.id == streamId }) }
    }

    suspend fun pushSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        mutate { s ->
            val next = (listOf(trimmed) + s.searchHistory.filterNot { it.equals(trimmed, ignoreCase = true) }).take(15)
            s.copy(searchHistory = next)
        }
    }

    suspend fun clearSearchHistory() {
        mutate { s -> s.copy(searchHistory = emptyList()) }
    }

    suspend fun removeHistoryItem(videoId: String) {
        mutate { s -> s.copy(history = s.history.filterNot { it.videoId == videoId }) }
    }

    suspend fun clearHistory() {
        mutate { s -> s.copy(history = emptyList()) }
    }

    suspend fun resetPositions() {
        mutate { s -> s.copy(positions = emptyMap(), watchedIds = emptySet()) }
    }
}
