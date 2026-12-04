package com.mylaptopmarket.ui.components

import com.mylaptopmarket.model.StockStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProductCardLayoutTest {
    @Test
    fun stockLabelsStaySingleHorizontalPhrases() {
        listOf(StockStatus.AVAILABLE, StockStatus.OUT_OF_STOCK).forEach { status ->
            val label = stockStatusLabel(status)
            assertFalse(label.contains('\n'), label)
            assertTrue(label.length > 3, label)
            assertTrue(label.contains(' '), label)
        }
        assertEquals("In Stock", stockStatusLabel(StockStatus.AVAILABLE))
        assertEquals("Out of Stock", stockStatusLabel(StockStatus.OUT_OF_STOCK))
    }

    @Test
    fun widePriceCannotLeaveTheBadgeAFewPixelsWide() {
        // Phone card content is about 130px. A cut price wants ~120 and the chip wants ~78.
        // The old row gave the chip the leftover 10px, so each letter of "In Stock" wrapped.
        val row = 130
        val price = 120
        val badge = 78
        val gap = 6
        assertTrue(priceAndStockStacked(row, price, badge, gap))
        assertEquals(row, stockBadgeMaxWidth(row, price, badge, gap))
        assertTrue(stockBadgeMaxWidth(row, price, badge, gap) > 40)
    }

    @Test
    fun badgeKeepsItsNaturalWidthWhenTheRowHasRoom() {
        val width = stockBadgeMaxWidth(rowWidth = 300, priceNatural = 80, badgeNatural = 78, gap = 6)
        assertEquals(78, width)
        assertEquals(216, priceMaxWidth(300, 80, 78, 6))
        assertFalse(priceAndStockStacked(300, 80, 78, 6))
    }

    @Test
    fun unknownIntrinsicWidthUsesTheFullRow() {
        assertTrue(priceAndStockStacked(130, priceNatural = 0, badgeNatural = 0, gap = 6))
        assertEquals(130, stockBadgeMaxWidth(130, 0, 0, 6))
        assertEquals(0, stockBadgeMaxWidth(0, 80, 78, 6))
    }

    @Test
    fun exactFitStaysOnOneRow() {
        assertFalse(priceAndStockStacked(164, priceNatural = 80, badgeNatural = 78, gap = 6))
        assertEquals(78, stockBadgeMaxWidth(164, 80, 78, 6))
        assertEquals(80, priceMaxWidth(164, 80, 78, 6))
    }

    @Test
    fun badgeWiderThanTheRowIsCappedInsteadOfWrapping() {
        val plan = measurePriceAndBadge(rowWidth = 70, badgeNaturalWidth = 90, gap = 6)
        assertEquals(70, plan.badgeWidth)
        assertEquals(0, plan.priceWidth)
    }

    @Test
    fun imageBoxIsWiderThanItIsTall() {
        assertTrue(ProductCardMetrics.ImageAspectRatio > 1f)
        assertTrue(ProductCardMetrics.ImageAspectRatio < 2f)
        assertEquals(2, ProductCardMetrics.TitleMaxLines)
    }

    @Test
    fun phonesStayTwoColumnsAndTabletsAddColumns() {
        assertEquals(2, productGridColumns(320f))
        assertEquals(2, productGridColumns(360f))
        assertEquals(2, productGridColumns(411f))
        assertEquals(2, productGridColumns(480f))
        assertEquals(2, productGridColumns(599f))
        assertEquals(3, productGridColumns(600f))
        assertEquals(4, productGridColumns(840f))
        assertEquals(4, productGridColumns(1280f))
    }

    @Test
    fun pricesFormatForIndianCurrencyAndMissingValues() {
        assertEquals("Call for Price", formatRupee(null))
        assertEquals("Call for Price", formatRupee(""))
        assertEquals("Call for Price", formatRupee("0"))
        assertEquals("Call for Price", formatRupee("-5"))
        assertEquals("₹999", formatRupee("999"))
        assertEquals("₹1,500", formatRupee("1500"))
        assertEquals("₹15,000", formatRupee("15000"))
        assertEquals("₹1,00,000", formatRupee("100000"))
        assertEquals("₹1,00,00,000", formatRupee("10000000"))
        assertEquals("₹99.5", formatRupee("99.5"))
    }

    @Test
    fun cutPriceOnlyShowsWhenTheOriginalIsHigher() {
        assertTrue(showsCutPrice("45000", "52000"))
        assertFalse(showsCutPrice("52000", "45000"))
        assertFalse(showsCutPrice("45000", null))
        assertFalse(showsCutPrice(null, "52000"))
        assertFalse(showsCutPrice("0", "52000"))
    }

    @Test
    fun stockDateFormatsAndIgnoresBlankValues() {
        assertEquals("4 Dec 2026", formatStockDate("2026-12-04"))
        assertEquals("4 Dec 2026", formatStockDate("2026-12-04T10:15:00"))
        assertEquals("", formatStockDate(""))
        assertEquals("", formatStockDate("not-a-date"))
    }
}
