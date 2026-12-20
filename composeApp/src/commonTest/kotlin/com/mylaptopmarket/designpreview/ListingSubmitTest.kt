package com.mylaptopmarket.designpreview

import com.mylaptopmarket.ui.theme.useDarkPalette
import com.mylaptopmarket.util.ListingSubmitGuard
import com.mylaptopmarket.util.keyboardInsetPasses
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ListingSubmitTest {
    @Test
    fun saveGuardAllowsOnlyOneSubmissionAtATime() {
        val guard = ListingSubmitGuard()
        assertTrue(guard.tryStart())
        assertFalse(guard.tryStart())
        guard.finish()
        assertTrue(guard.tryStart())
    }

    @Test
    fun editingKeepsALinkedYoutubeShortOnTheLot() {
        val lot = Lot(
            "127", "Lenovo", "Lenovo T490 Lot", "", "", "", "", 0, 0, 1, 10000, "Delhi", "1",
            videoUrl = "",
            linkedVideoUrl = "https://youtube.com/shorts/-x4Zynlnqvg",
        )
        assertEquals("https://youtube.com/shorts/-x4Zynlnqvg", lot.videoForSave())
    }

    @Test
    fun catalogRefreshKeepsOneRowPerListingId() {
        val store = PreviewStore()
        val first = Lot("244", "Apple", "MacBook Air A1466", "", "", "", "", 0, 0, 33, 7600, "Delhi", "656")
        val duplicate = first.copy(price = 7500)
        store.applyCatalog(listOf(first, duplicate), emptyList())
        store.mergeLots(listOf(duplicate.copy(price = 7400)))
        assertEquals(listOf("244"), store.catalog.map { it.id })
        assertEquals(7400, store.catalog.single().price)
    }

    @Test
    fun iosNeverUsesTheDarkPalette() {
        assertFalse(useDarkPalette(systemDark = true, ios = true))
        assertFalse(useDarkPalette(systemDark = false, ios = true))
        assertTrue(useDarkPalette(systemDark = true, ios = false))
        assertFalse(useDarkPalette(systemDark = false, ios = false))
    }

    @Test
    fun keyboardInsetIsAppliedOnce() {
        assertEquals(1, keyboardInsetPasses(composeImePadding = true, nativeFocusPan = false, extraSafeArea = false))
        assertEquals(2, keyboardInsetPasses(composeImePadding = true, nativeFocusPan = true, extraSafeArea = false))
    }
}
