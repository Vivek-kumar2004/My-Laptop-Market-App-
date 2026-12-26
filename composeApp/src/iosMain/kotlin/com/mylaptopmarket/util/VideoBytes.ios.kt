package com.mylaptopmarket.util

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfURL
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class)
internal fun readVideoUrl(url: NSURL): Pair<ByteArray, String>? {
    val path = url.path ?: return null
    val attributes = NSFileManager.defaultManager.attributesOfItemAtPath(path, error = null)
    val size = (attributes?.get(NSFileSize) as? Number)?.toLong() ?: -1L
    if (size > SHORT_VIDEO_MAX_BYTES) throw VideoTooLargeException()
    val data = NSData.dataWithContentsOfURL(url) ?: return null
    if (data.length.toLong() > SHORT_VIDEO_MAX_BYTES) throw VideoTooLargeException()
    val bytes = data.toVideoBytes()
    if (bytes.isEmpty()) return null
    val mime = if (path.endsWith(".mov", ignoreCase = true) || path.endsWith(".qt", ignoreCase = true)) {
        "video/quicktime"
    } else {
        "video/mp4"
    }
    return bytes to mime
}

internal class VideoTooLargeException : Exception(SHORT_VIDEO_OVER_LIMIT)

@OptIn(ExperimentalForeignApi::class)
internal fun NSData.toVideoBytes(): ByteArray {
    val count = this.length
    val size = count.toInt()
    if (size <= 0) return ByteArray(0)
    val source = this.bytes ?: return ByteArray(0)
    val out = ByteArray(size)
    out.usePinned { pinned ->
        memcpy(pinned.addressOf(0), source, count.convert())
    }
    return out
}
