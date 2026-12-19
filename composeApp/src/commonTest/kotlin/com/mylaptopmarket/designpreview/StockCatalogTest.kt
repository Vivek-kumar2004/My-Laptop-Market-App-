package com.mylaptopmarket.designpreview

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StockCatalogTest {
    @Test
    fun priceLabelUsesStoredType() {
        assertEquals("₹18,750 / unit", priceLabel(18750, "unit"))
        assertEquals("₹30,00,000 / lot", priceLabel(3000000, "lot"))
        assertEquals("₹30,00,000", priceLabel(3000000, ""))
        assertEquals("Ask for price", priceLabel(0, "unit"))
    }

    @Test
    fun unspecifiedConditionIsNotTreatedAsNoSsd() {
        assertEquals("", displayCondition(""))
        assertTrue(ssdOptions.contains("No SSD"))
        assertFalse(conditionGrades.contains("No SSD"))
    }

    @Test
    fun independentShortIdsAreNotLots() {
        val lot = Lot("short-12", "", "Short", "", "", "", "", 0, 0, 0, 0, "", "1", independentShort = true)
        assertTrue(lot.isIndependentShort())
        assertFalse(lot.hasLinkedLot())
    }
}
