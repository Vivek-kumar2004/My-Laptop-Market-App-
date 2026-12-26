package com.mylaptopmarket.designpreview

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GalleryGestureTest {
    @Test
    fun normalScaleLetsHorizontalSwipesReachThePager() {
        assertFalse(galleryConsumesDrag(scale = 1f, pointerCount = 1, zoomChanged = false))
    }

    @Test
    fun pinchAlwaysZooms() {
        assertTrue(galleryConsumesDrag(scale = 1f, pointerCount = 2, zoomChanged = true))
    }

    @Test
    fun zoomedImageKeepsPanGestures() {
        assertTrue(galleryConsumesDrag(scale = 2.4f, pointerCount = 1, zoomChanged = false))
    }
}
