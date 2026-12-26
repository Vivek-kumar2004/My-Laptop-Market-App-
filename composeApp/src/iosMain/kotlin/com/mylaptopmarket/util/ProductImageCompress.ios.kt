package com.mylaptopmarket.util

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.Foundation.dataWithBytes
import platform.UIKit.UIGraphicsBeginImageContextWithOptions
import platform.UIKit.UIGraphicsEndImageContext
import platform.UIKit.UIGraphicsGetImageFromCurrentImageContext
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.posix.memcpy
import kotlin.math.max
import kotlin.math.sqrt

@OptIn(ExperimentalForeignApi::class)
actual fun compressProductImage(original: ByteArray): CompressedImage? {
    if (original.isEmpty()) return null
    val data = original.toNSData() ?: return null
    val image = UIImage.imageWithData(data) ?: return null
    val prepared = image.scaledForProductUpload()
    val bytes = prepared.toAdaptiveJpeg() ?: return null
    var width = 0
    var height = 0
    prepared.size.useContents {
        width = this.width.toInt()
        height = this.height.toInt()
    }
    return CompressedImage(bytes, original.size, width, height)
}

@OptIn(ExperimentalForeignApi::class)
private fun UIImage.scaledForProductUpload(): UIImage {
    var srcW = 0.0
    var srcH = 0.0
    size.useContents {
        srcW = width
        srcH = height
    }
    if (srcW <= 0.0 || srcH <= 0.0) return this
    val pixels = srcW * srcH
    val longest = max(srcW, srcH)
    if (pixels <= PRODUCT_IMAGE_TARGET_PIXELS && longest <= PRODUCT_IMAGE_MAX_EDGE) {
        return this
    }
    val pixelScale = sqrt(PRODUCT_IMAGE_TARGET_PIXELS / pixels)
    val edgeScale = PRODUCT_IMAGE_MAX_EDGE / longest
    val scale = minOf(1.0, pixelScale, edgeScale)
    val newWidth = srcW * scale
    val newHeight = srcH * scale
    UIGraphicsBeginImageContextWithOptions(CGSizeMake(newWidth, newHeight), true, 1.0)
    drawInRect(CGRectMake(0.0, 0.0, newWidth, newHeight))
    val scaled = UIGraphicsGetImageFromCurrentImageContext()
    UIGraphicsEndImageContext()
    return scaled ?: this
}

@OptIn(ExperimentalForeignApi::class)
private fun UIImage.toAdaptiveJpeg(): ByteArray? {
    var quality = 0.88
    var output: ByteArray? = null
    while (quality >= 0.72) {
        val data = UIImageJPEGRepresentation(this, quality) ?: return output
        output = data.toByteArray()
        if (output.size <= 2_400_000) break
        quality -= 0.04
    }
    return output
}

@OptIn(ExperimentalForeignApi::class)
private fun ByteArray.toNSData(): NSData? {
    if (isEmpty()) return NSData()
    return usePinned { pinned ->
        NSData.dataWithBytes(pinned.addressOf(0), size.toULong())
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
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
