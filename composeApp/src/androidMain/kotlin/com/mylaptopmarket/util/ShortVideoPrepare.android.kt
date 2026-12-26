package com.mylaptopmarket.util

import android.media.MediaMetadataRetriever
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.math.max

actual suspend fun prepareShortVideo(
    bytes: ByteArray,
    mime: String,
    onProgress: (Float) -> Unit,
): PreparedShortVideo = withContext(Dispatchers.IO) {
    if (bytes.size > SHORT_VIDEO_MAX_BYTES) throw VideoTooLargeException()
    onProgress(0.05f)
    val context = applicationContextOrNull()
        ?: return@withContext PreparedShortVideo(bytes, mime, bytes.size, compressed = false)
    val source = File(context.cacheDir, "mlm-short-source.bin")
    source.writeBytes(bytes)
    val retriever = MediaMetadataRetriever()
    var width = 0
    var height = 0
    runCatching {
        retriever.setDataSource(source.absolutePath)
        width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
    }
    retriever.release()
    val longest = max(width, height)
    val alreadyHd = longest in 1..1920 && mime.contains("mp4") && bytes.size <= 40 * 1024 * 1024
    if (alreadyHd) {
        onProgress(1f)
        return@withContext PreparedShortVideo(bytes, "video/mp4", bytes.size, compressed = false, width = width, height = height)
    }
    val output = File(context.cacheDir, "mlm-short-1080p.mp4")
    if (output.exists()) output.delete()
    onProgress(0.2f)
    val ok = suspendCancellableCoroutine { continuation ->
        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .build()
        continuation.invokeOnCancellation { transformer.cancel() }
        transformer.addListener(object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                if (continuation.isActive) continuation.resume(true)
            }

            override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                if (continuation.isActive) continuation.resume(false)
            }
        })
        val edited = EditedMediaItem.Builder(MediaItem.fromUri(source.absolutePath))
            .setEffects(Effects(emptyList(), listOf(Presentation.createForHeight(1080))))
            .build()
        transformer.start(edited, output.absolutePath)
    }
    onProgress(0.9f)
    if (!ok || !output.exists() || output.length() <= 0L || output.length() > SHORT_VIDEO_MAX_BYTES) {
        return@withContext PreparedShortVideo(bytes, mime, bytes.size, compressed = false, width = width, height = height)
    }
    val outputBytes = output.readBytes()
    onProgress(1f)
    PreparedShortVideo(outputBytes, "video/mp4", bytes.size, compressed = true, width = width, height = 1080)
}
