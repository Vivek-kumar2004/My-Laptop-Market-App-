package com.mylaptopmarket.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ListingTitleTest {
    @Test
    fun countsEnglishAndHindiWordsIgnoringExtraSpaces() {
        assertEquals(2, listingWordCount("HP  EliteBook"))
        assertEquals(3, listingWordCount("  एचपी एलीट बुक "))
        assertEquals(0, listingWordCount("   "))
        assertEquals("2/10 words", listingTitleCounter("HP EliteBook"))
    }

    @Test
    fun rejectsTitlesOverTenWords() {
        val ten = (1..10).joinToString(" ") { "word$it" }
        val eleven = (1..11).joinToString(" ") { "word$it" }
        assertNull(listingTitleProblem(ten))
        assertEquals("Product name cannot exceed 10 words.", listingTitleProblem(eleven))
        assertEquals("Product name cannot exceed 10 words.", listingTitleProblem("  $eleven  "))
        assertTrue(listingTitleProblem("", hindi = true)!!.contains("नाम"))
        assertEquals(10, listingWordCount(ten))
    }

    @Test
    fun historicalTitleMayStayLongerWhenUnchanged() {
        val historical = (1..14).joinToString(" ") { "old$it" }
        assertNull(listingTitleProblem(historical, previousTitle = historical))
        assertEquals(
            "Product name cannot exceed 10 words.",
            listingTitleProblem("$historical extra", previousTitle = historical),
        )
    }
}
