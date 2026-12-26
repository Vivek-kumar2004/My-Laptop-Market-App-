package com.mylaptopmarket.util

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.AVFoundation.AVAssetExportPreset1920x1080
import platform.AVFoundation.AVAssetExportSession
import platform.AVFoundation.AVAssetExportSessionStatusCompleted
import platform.AVFoundation.AVAssetTrack
import platform.AVFoundation.AVFileTypeMPEG4
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.AVURLAsset
import platform.AVFoundation.naturalSize
import platform.AVFoundation.tracksWithMediaType
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfURL
import kotlin.coroutines.resume
import kotlin.math.max

@OptIn(ExperimentalForeignApi::class)
actual suspend fun prepareShortVideo(
    bytes: ByteArray,
    mime: String,
    onProgress: (Float) -> Unit,
): PreparedShortVideo {
    if (bytes.size > SHORT_VIDEO_MAX_BYTES) {
        throw VideoTooLargeException()
    }
    onProgress(0.05f)
    val sourcePath = writeTempVideo(bytes, mime).removePrefix("file://")
    val sourceUrl = NSURL.fileURLWithPath(sourcePath)
    val asset = AVURLAsset(uRL = sourceUrl, options = null)
    val track = asset.tracksWithMediaType(AVMediaTypeVideo).firstOrNull() as? AVAssetTrack
    var width = 0
    var height = 0
    track?.naturalSize?.useContents {
        width = this.width.toInt()
        height = this.height.toInt()
    }
    val longest = max(width, height)
    val alreadyHd = longest in 1..1920 && bytes.size <= 40 * 1024 * 1024 && mime.contains("mp4")
    if (alreadyHd) {
        onProgress(1f)
        return PreparedShortVideo(bytes, "video/mp4", bytes.size, compressed = false, width = width, height = height)
    }
    val outputPath = NSTemporaryDirectory() + "mlm-short-1080p.mp4"
    NSFileManager.defaultManager.removeItemAtPath(outputPath, error = null)
    val outputUrl = NSURL.fileURLWithPath(outputPath)
    val session = AVAssetExportSession(asset = asset, presetName = AVAssetExportPreset1920x1080)
        ?: return PreparedShortVideo(bytes, mime, bytes.size, compressed = false, width = width, height = height)
    session.outputURL = outputUrl
    session.outputFileType = AVFileTypeMPEG4
    session.shouldOptimizeForNetworkUse = true
    onProgress(0.2f)
    val exported = suspendCancellableCoroutine { continuation ->
        session.exportAsynchronouslyWithCompletionHandler {
            continuation.resume(session.status == AVAssetExportSessionStatusCompleted)
        }
        continuation.invokeOnCancellation { session.cancelExport() }
    }
    onProgress(session.progress.coerceIn(0.2f, 0.95f).let { if (it <= 0.2f) 0.9f else it })
    if (!exported) {
        return PreparedShortVideo(bytes, mime, bytes.size, compressed = false, width = width, height = height)
    }
    val attributes = NSFileManager.defaultManager.attributesOfItemAtPath(outputPath, error = null)
    val size = (attributes?.get(NSFileSize) as? Number)?.toInt() ?: 0
    if (size <= 0 || size > SHORT_VIDEO_MAX_BYTES) {
        return PreparedShortVideo(bytes, mime, bytes.size, compressed = false, width = width, height = height)
    }
    val outputBytes = NSData.dataWithContentsOfURL(outputUrl)?.toVideoBytes()
        ?: return PreparedShortVideo(bytes, mime, bytes.size, compressed = false, width = width, height = height)
    onProgress(1f)
    return PreparedShortVideo(outputBytes, "video/mp4", bytes.size, compressed = true, width = 1920, height = 1080)
}
