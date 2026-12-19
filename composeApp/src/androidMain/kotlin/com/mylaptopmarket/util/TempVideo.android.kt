package com.mylaptopmarket.util

import java.io.File

actual fun writeTempVideo(bytes: ByteArray, mime: String): String {
    val ext = when {
        mime.contains("quicktime") -> "mov"
        mime.contains("webm") -> "webm"
        else -> "mp4"
    }
    val file = File.createTempFile("mlm-short-preview", ".$ext")
    file.writeBytes(bytes)
    return file.absolutePath
}
