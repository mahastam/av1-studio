package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.example.model.VideoMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Extracts real metadata and a scaled thumbnail preview from any Photo Picker / SAF video URI.
 */
class VideoMetadataExtractor(private val context: Context) {

    suspend fun extract(uri: Uri): Result<VideoMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            var displayName = "video.mp4"
            var sizeBytes = 0L

            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        displayName = cursor.getString(nameIdx) ?: displayName
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            }

            if (sizeBytes <= 0L) {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    if (afd.length > 0L) sizeBytes = afd.length
                }
            }

            val retriever = MediaMetadataRetriever()
            var durationMs = 0L
            var width = 0
            var height = 0
            var rotation = 0
            var bitrate = 0L
            var mimeType = context.contentResolver.getType(uri) ?: "video/mp4"
            var thumbnail: Bitmap? = null

            try {
                retriever.setDataSource(context, uri)
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toIntOrNull() ?: 0
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toIntOrNull() ?: 0
                rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                    ?.toIntOrNull() ?: 0
                bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                    ?.toLongOrNull() ?: 0L
                mimeType = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                    ?: mimeType

                val frameTimeUs = if (durationMs > 1500L) 1_000_000L else 0L
                thumbnail = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    retriever.getScaledFrameAtTime(
                        frameTimeUs,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        640,
                        360
                    )
                } else {
                    retriever.getFrameAtTime(frameTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                }
            } finally {
                runCatching { retriever.release() }
            }

            // Probe FPS & exact video track mime via MediaExtractor
            var fps = 30f
            var trackMime = mimeType
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(context, uri, null)
                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val m = format.getString(MediaFormat.KEY_MIME) ?: continue
                    if (m.startsWith("video/")) {
                        trackMime = m
                        if (format.containsKey(MediaFormat.KEY_FRAME_RATE)) {
                            fps = runCatching { format.getInteger(MediaFormat.KEY_FRAME_RATE).toFloat() }
                                .getOrElse {
                                    runCatching { format.getFloat(MediaFormat.KEY_FRAME_RATE) }.getOrDefault(30f)
                                }
                        }
                        break
                    }
                }
            } catch (_: Exception) {
                // Keep retriever defaults
            } finally {
                runCatching { extractor.release() }
            }

            if (bitrate <= 0L && sizeBytes > 0L && durationMs > 0L) {
                bitrate = (sizeBytes * 8L * 1000L) / durationMs
            }

            VideoMetadata(
                uri = uri,
                displayName = displayName,
                sizeBytes = sizeBytes,
                durationMs = durationMs,
                width = width,
                height = height,
                rotation = rotation,
                bitrateBps = bitrate,
                frameRate = fps.coerceIn(1f, 240f),
                mimeType = trackMime,
                thumbnail = thumbnail
            )
        }
    }
}
