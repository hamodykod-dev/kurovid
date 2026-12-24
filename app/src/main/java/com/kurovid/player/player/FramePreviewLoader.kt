package com.kurovid.player.player

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Lightweight LRU-cached video frame extractor for YouTube-style seekbar scrub previews.
 * Works for local content/file URIs and skips remote streams to avoid stalling network buffers.
 */
class FramePreviewLoader(private val context: Context) {

    private val cache = object : LruCache<String, Bitmap>(28) {
        override fun sizeOf(key: String, value: Bitmap): Int = 1
    }
    private val mutex = Mutex()
    private var activeUri: String? = null
    private var retriever: MediaMetadataRetriever? = null

    suspend fun getFrameAt(uriString: String, positionMs: Long, isStream: Boolean): Bitmap? {
        if (isStream || uriString.startsWith("http")) return null
        val bucketSec = (positionMs.coerceAtLeast(0L) / 2000L) * 2L
        val key = "$uriString#$bucketSec"
        cache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            mutex.withLock {
                cache.get(key)?.let { return@withLock it }
                try {
                    if (activeUri != uriString || retriever == null) {
                        releaseLocked()
                        val mmr = MediaMetadataRetriever()
                        mmr.setDataSource(context, Uri.parse(uriString))
                        retriever = mmr
                        activeUri = uriString
                    }
                    val mmr = retriever ?: return@withLock null
                    val timeUs = bucketSec * 1_000_000L
                    val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        mmr.getScaledFrameAtTime(
                            timeUs,
                            MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                            320,
                            180
                        )
                    } else {
                        mmr.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            ?.let { bmp ->
                                Bitmap.createScaledBitmap(bmp, 320, 180, true).also {
                                    if (it != bmp) bmp.recycle()
                                }
                            }
                    }
                    if (raw != null) {
                        cache.put(key, raw)
                    }
                    raw
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    private fun releaseLocked() {
        try {
            retriever?.release()
        } catch (_: Exception) {
        }
        retriever = null
        activeUri = null
    }

    fun release() {
        try {
            retriever?.release()
        } catch (_: Exception) {
        }
        retriever = null
        activeUri = null
        cache.evictAll()
    }
}
