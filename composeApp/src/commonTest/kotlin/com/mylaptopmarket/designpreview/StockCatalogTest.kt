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

    @Test
    fun stockRequiresAtLeastOneProductImage() {
        assertEquals(
            "Please upload at least one product image to continue.",
            stockImageProblem(productImages = 0, hasFrontPhoto = false, hindi = false),
        )
        assertEquals(
            "कृपया आगे बढ़ने के लिए कम से कम एक प्रोडक्ट की फोटो अपलोड करें।",
            stockImageProblem(productImages = 0, hasFrontPhoto = false, hindi = true),
        )
        assertEquals(null, stockImageProblem(productImages = 1, hasFrontPhoto = false, hindi = false))
        assertEquals(null, stockImageProblem(productImages = 0, hasFrontPhoto = true, hindi = false))
        assertEquals("✓ Primary photo added", stockPhotoSummary(productImages = 0, hasFrontPhoto = true))
        assertEquals("+ Add more photos (optional)", stockPhotoAction(productImages = 0, hasFrontPhoto = true))
        assertEquals("Required", stockPhotoAction(productImages = 0, hasFrontPhoto = false))
        assertEquals(
            "Please upload at least one product image to continue.",
            stockImageProblem(productImages = 0, hasFrontPhoto = false, hindi = false, sheetOnly = true),
        )
    }

    @Test
    fun conditionBadgeUsesShortGradeLabelAndHidesBlankValues() {
        assertEquals("A+", conditionBadgeLabel("Grade A+ — Like New"))
        assertEquals("A", conditionBadgeLabel("Grade A — Excellent"))
        assertEquals("B", conditionBadgeLabel("Grade B — Good"))
        assertEquals("C", conditionBadgeLabel("Grade C — Fair"))
        assertEquals("D", conditionBadgeLabel("Grade D — Poor / Requires Repair"))
        assertEquals("Mixed", conditionBadgeLabel("Mixed Grades"))
        assertEquals("", conditionBadgeLabel(""))
        assertEquals("", conditionBadgeLabel("Not Specified"))
    }
}
