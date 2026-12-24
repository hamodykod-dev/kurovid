package com.kurovid.player.data

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object MediaStoreScanner {

    suspend fun scanDeviceVideos(context: Context): List<VideoItem> = withContext(Dispatchers.IO) {
        val videos = mutableListOf<VideoItem>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.Video.Media.DISPLAY_NAME)
            add(MediaStore.Video.Media.TITLE)
            add(MediaStore.Video.Media.DURATION)
            add(MediaStore.Video.Media.SIZE)
            add(MediaStore.Video.Media.WIDTH)
            add(MediaStore.Video.Media.HEIGHT)
            add(MediaStore.Video.Media.MIME_TYPE)
            add(MediaStore.Video.Media.DATE_ADDED)
            add(MediaStore.Video.Media.DATE_MODIFIED)
            add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Video.Media.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Video.Media.DATA)
            }
        }.toTypedArray()

        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"

        try {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                val titleCol = cursor.getColumnIndex(MediaStore.Video.Media.TITLE)
                val durCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
                val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
                val mimeCol = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)
                val addedCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
                val modCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_MODIFIED)
                val bucketCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val pathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                } else {
                    @Suppress("DEPRECATION")
                    cursor.getColumnIndex(MediaStore.Video.Media.DATA)
                }

                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(collection, mediaId)
                    val displayName = nameCol.takeIf { it >= 0 }?.let { cursor.getString(it) }
                        ?: cursor.getString(titleCol.coerceAtLeast(0))
                        ?: "Video $mediaId"
                    val rawTitle = titleCol.takeIf { it >= 0 }?.let { cursor.getString(it) }
                    val cleanTitle = FormatUtils.cleanVideoTitle(
                        if (!displayName.isNullOrBlank()) displayName else (rawTitle ?: "Video")
                    )
                    val duration = durCol.takeIf { it >= 0 }?.let { cursor.getLong(it) } ?: 0L
                    val size = sizeCol.takeIf { it >= 0 }?.let { cursor.getLong(it) } ?: 0L
                    val width = widthCol.takeIf { it >= 0 }?.let { cursor.getInt(it) } ?: 0
                    val height = heightCol.takeIf { it >= 0 }?.let { cursor.getInt(it) } ?: 0
                    val mime = mimeCol.takeIf { it >= 0 }?.let { cursor.getString(it) } ?: "video/mp4"
                    val dateAdded = addedCol.takeIf { it >= 0 }?.let { cursor.getLong(it) } ?: 0L
                    val dateMod = modCol.takeIf { it >= 0 }?.let { cursor.getLong(it) } ?: 0L

                    val rawPath = pathCol.takeIf { it >= 0 }?.let { cursor.getString(it) }.orEmpty()
                    val folderPath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        rawPath.trimEnd('/').ifEmpty { "Internal Storage" }
                    } else {
                        File(rawPath).parent ?: "Internal Storage"
                    }
                    val folderName = bucketCol.takeIf { it >= 0 }?.let { cursor.getString(it) }
                        ?.takeIf { it.isNotBlank() }
                        ?: folderPath.substringAfterLast('/').ifEmpty { "Videos" }

                    videos.add(
                        VideoItem(
                            id = "media_$mediaId",
                            uri = contentUri.toString(),
                            title = cleanTitle,
                            displayName = displayName,
                            folderName = folderName,
                            folderPath = folderPath,
                            durationMs = duration.coerceAtLeast(0L),
                            sizeBytes = size.coerceAtLeast(0L),
                            width = width.coerceAtLeast(0),
                            height = height.coerceAtLeast(0),
                            mimeType = mime,
                            dateAddedSec = dateAdded,
                            dateModifiedSec = dateMod,
                            isStream = false
                        )
                    )
                }
            }
        } catch (_: Exception) {
            // Permission revoked or MediaStore unavailable
        }
        videos
    }

    suspend fun resolveSingleUri(context: Context, uri: Uri): VideoItem = withContext(Dispatchers.IO) {
        var displayName = DocumentFile.fromSingleUri(context, uri)?.name
            ?: uri.lastPathSegment?.substringAfterLast('/')
            ?: "Video"
        var size = DocumentFile.fromSingleUri(context, uri)?.length() ?: 0L
        var mime = context.contentResolver.getType(uri) ?: "video/*"
        var duration = 0L
        var width = 0
        var height = 0

        if (uri.scheme == "http" || uri.scheme == "https" || uri.scheme == "rtsp") {
            return@withContext VideoItem(
                id = "stream_${uri.toString().hashCode()}",
                uri = uri.toString(),
                title = FormatUtils.guessStreamTitle(uri.toString()),
                displayName = uri.lastPathSegment ?: uri.toString(),
                folderName = "Network Stream",
                folderPath = "stream",
                durationMs = 0L,
                sizeBytes = 0L,
                width = 0,
                height = 0,
                mimeType = FormatUtils.guessStreamMimeType(uri.toString()),
                dateAddedSec = System.currentTimeMillis() / 1000L,
                dateModifiedSec = System.currentTimeMillis() / 1000L,
                isStream = true
            )
        }

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 0
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 0
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0
            if (rotation == 90 || rotation == 270) {
                val tmp = width
                width = height
                height = tmp
            }
            if (mime == "video/*") {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)?.let {
                    mime = it
                }
            }
        } catch (_: Exception) {
            // Fallback to basic metadata
        } finally {
            try { retriever.release() } catch (_: Exception) {}
        }

        VideoItem(
            id = "uri_${uri.toString().hashCode()}",
            uri = uri.toString(),
            title = FormatUtils.cleanVideoTitle(displayName),
            displayName = displayName,
            folderName = "External File",
            folderPath = "external",
            durationMs = duration,
            sizeBytes = size,
            width = width,
            height = height,
            mimeType = mime,
            dateAddedSec = System.currentTimeMillis() / 1000L,
            dateModifiedSec = System.currentTimeMillis() / 1000L,
            isStream = false
        )
    }

    suspend fun deleteVideo(context: Context, video: VideoItem): Boolean = withContext(Dispatchers.IO) {
        if (video.isStream) return@withContext false
        return@withContext try {
            val rows = context.contentResolver.delete(Uri.parse(video.uri), null, null)
            rows > 0
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }
}
