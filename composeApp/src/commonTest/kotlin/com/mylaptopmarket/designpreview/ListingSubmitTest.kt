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
    fun vendorAppsAlwaysUseTheLightPalette() {
        assertFalse(useDarkPalette(systemDark = true, ios = true))
        assertFalse(useDarkPalette(systemDark = false, ios = true))
        assertFalse(useDarkPalette(systemDark = true, ios = false))
        assertFalse(useDarkPalette(systemDark = false, ios = false))
    }

    @Test
    fun keyboardInsetIsAppliedOnce() {
        assertEquals(1, keyboardInsetPasses(composeImePadding = true, nativeFocusPan = false, extraSafeArea = false))
        assertEquals(2, keyboardInsetPasses(composeImePadding = true, nativeFocusPan = true, extraSafeArea = false))
    }

    @Test
    fun successfulPublishClearsTheSellFormAndOpensMarket() {
        val store = PreviewStore()
        store.tab(PreviewRoute.Sell)
        store.sell.name = "uys"
        store.sell.quantity = "50"
        store.sell.sellingPrice = "11"
        store.sell.description = "test lot"
        val submitted = store.sell.requestId
        store.completeListing("501", updated = false, submittedRequestId = submitted)
        assertEquals("", store.sell.name)
        assertEquals("", store.sell.quantity)
        assertEquals("", store.sell.sellingPrice)
        assertEquals("", store.sell.description)
        assertTrue(store.sell.requestId != submitted)
        assertEquals(PreviewRoute.Market, store.route)
        assertEquals("Stock published successfully!", store.successBanner?.first)
    }

    @Test
    fun finishedUploadDoesNotClearANewerDraft() {
        val store = PreviewStore()
        store.sell.name = "uys"
        val submitted = store.sell.requestId
        store.sell.reset()
        store.sell.name = "new draft"
        store.completeListing("501", updated = false, submittedRequestId = submitted)
        assertEquals("new draft", store.sell.name)
        assertEquals(PreviewRoute.Market, store.route)
    }
}
