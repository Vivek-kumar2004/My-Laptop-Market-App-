package com.mylaptopmarket.util

fun isUploadedShort(url: String): Boolean {
    val value = url.trim()
    if (value.isBlank()) return false
    if (value.contains("youtu", ignoreCase = true)) return false
    if (value.contains("no-product", ignoreCase = true) || value.contains("no-image", ignoreCase = true)) return false
    val path = value.substringBefore('?').substringBefore('#').lowercase()
    if (path.endsWith(".jpg") || path.endsWith(".jpeg") || path.endsWith(".png") || path.endsWith(".webp") || path.endsWith(".svg") || path.endsWith(".gif")) {
        return false
    }
    return path.endsWith(".mp4") || path.endsWith(".mov") || path.endsWith(".webm") || path.endsWith(".3gp") || path.endsWith(".m4v")
}
