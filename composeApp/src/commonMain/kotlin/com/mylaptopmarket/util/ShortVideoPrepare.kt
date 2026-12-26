package com.mylaptopmarket.util

data class PreparedShortVideo(
    val bytes: ByteArray,
    val mime: String,
    val originalBytes: Int,
    val compressed: Boolean,
    val width: Int = 0,
    val height: Int = 0,
)

expect suspend fun prepareShortVideo(
    bytes: ByteArray,
    mime: String,
    onProgress: (Float) -> Unit = {},
): PreparedShortVideo
