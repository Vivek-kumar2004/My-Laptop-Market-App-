package com.mylaptopmarket.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

actual fun compressProductImage(original: ByteArray): CompressedImage? {
    if (original.isEmpty()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(original, 0, original.size, bounds)
    val srcW = bounds.outWidth
    val srcH = bounds.outHeight
    if (srcW <= 0 || srcH <= 0) return null

    val pixels = srcW.toLong() * srcH.toLong()
    val scale = when {
        pixels <= PRODUCT_IMAGE_TARGET_PIXELS && max(srcW, srcH) <= PRODUCT_IMAGE_MAX_EDGE -> 1.0
        else -> {
            val pixelScale = sqrt(PRODUCT_IMAGE_TARGET_PIXELS.toDouble() / pixels.toDouble())
            val edgeScale = PRODUCT_IMAGE_MAX_EDGE.toDouble() / max(srcW, srcH).toDouble()
            minOf(1.0, pixelScale, edgeScale)
        }
    }
    val targetW = max(1, (srcW * scale).roundToInt())
    val targetH = max(1, (srcH * scale).roundToInt())
    var sample = 1
    while (srcW / (sample * 2) >= targetW && srcH / (sample * 2) >= targetH) {
        sample *= 2
    }
    val decoded = BitmapFactory.decodeByteArray(
        original,
        0,
        original.size,
        BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        },
    ) ?: return null
    val oriented = decoded.orientFromExif(original)
    if (oriented !== decoded) decoded.recycle()
    val scaled = if (oriented.width != targetW || oriented.height != targetH) {
        Bitmap.createScaledBitmap(oriented, targetW, targetH, true).also {
            if (it !== oriented) oriented.recycle()
        }
    } else {
        oriented
    }
    val bytes = scaled.toAdaptiveJpeg()
    val width = scaled.width
    val height = scaled.height
    scaled.recycle()
    if (bytes.isEmpty()) return null
    return CompressedImage(bytes, original.size, width, height)
}

private fun Bitmap.orientFromExif(original: ByteArray): Bitmap {
    val orientation = runCatching {
        ExifInterface(ByteArrayInputStream(original)).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
        )
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
        else -> return this
    }
    return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
}

private fun Bitmap.toAdaptiveJpeg(): ByteArray {
    var quality = 88
    var output = ByteArray(0)
    while (quality >= 72) {
        val stream = ByteArrayOutputStream()
        compress(Bitmap.CompressFormat.JPEG, quality, stream)
        output = stream.toByteArray()
        if (output.size <= 2_400_000) break
        quality -= 4
    }
    return output
}
