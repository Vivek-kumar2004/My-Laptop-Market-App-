package com.mylaptopmarket.designpreview

fun galleryConsumesDrag(scale: Float, pointerCount: Int, zoomChanged: Boolean): Boolean {
    if (pointerCount >= 2 || zoomChanged) return true
    return scale > 1.01f
}
