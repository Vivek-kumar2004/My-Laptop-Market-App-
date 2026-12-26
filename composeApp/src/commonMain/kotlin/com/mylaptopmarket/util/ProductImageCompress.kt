package com.mylaptopmarket.util

const val PRODUCT_IMAGE_MAX_EDGE = 3600
const val PRODUCT_IMAGE_TARGET_PIXELS = 9_000_000
const val PRODUCT_IMAGE_UPLOAD_MAX_BYTES = 8 * 1024 * 1024
const val SHORT_VIDEO_MAX_BYTES = 100 * 1024 * 1024
const val SHORT_VIDEO_OVER_LIMIT =
    "This video exceeds the 100 MB limit.\nPlease select a smaller video."

data class CompressedImage(
    val bytes: ByteArray,
    val originalBytes: Int,
    val width: Int,
    val height: Int,
)

expect fun compressProductImage(original: ByteArray): CompressedImage?

fun compressedProductImages(images: List<ByteArray>): List<ByteArray> =
    images.mapNotNull { original ->
        if (original.isEmpty()) null
        else compressProductImage(original)?.bytes?.takeIf { it.isNotEmpty() }
    }
