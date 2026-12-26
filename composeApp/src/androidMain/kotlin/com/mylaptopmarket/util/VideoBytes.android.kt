package com.mylaptopmarket.util

import android.content.Context
import android.net.Uri
import java.io.ByteArrayOutputStream

internal fun readVideoBytes(context: Context, uri: Uri): Pair<ByteArray, String>? {
    val mime = context.contentResolver.getType(uri) ?: "video/mp4"
    val declared = context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
    if (declared > SHORT_VIDEO_MAX_BYTES) {
        throw VideoTooLargeException()
    }
    val input = context.contentResolver.openInputStream(uri) ?: return null
    input.use { stream ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        var total = 0
        while (true) {
            val read = stream.read(buffer)
            if (read <= 0) break
            total += read
            if (total > SHORT_VIDEO_MAX_BYTES) throw VideoTooLargeException()
            output.write(buffer, 0, read)
        }
        val bytes = output.toByteArray()
        if (bytes.isEmpty()) return null
        return bytes to mime
    }
}

internal class VideoTooLargeException : Exception(SHORT_VIDEO_OVER_LIMIT)
