package com.mylaptopmarket.util

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.dataWithBytes
import platform.Foundation.writeToURL

@OptIn(ExperimentalForeignApi::class)
actual fun writeTempVideo(bytes: ByteArray, mime: String): String {
    val ext = if (mime.contains("quicktime")) "mov" else "mp4"
    val path = NSTemporaryDirectory() + "mlm-short-preview.$ext"
    val url = NSURL.fileURLWithPath(path)
    val data = bytes.usePinned { pinned ->
        NSData.dataWithBytes(pinned.addressOf(0), bytes.size.toULong())
    }
    data.writeToURL(url, true)
    return url.absoluteString ?: path
}
