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
        assertEquals("2/50 words", listingTitleCounter("HP EliteBook"))
    }

    @Test
    fun rejectsTitlesOverFiftyWords() {
        val title = (1..51).joinToString(" ") { "word$it" }
        assertEquals("Product title can be at most 50 words.", listingTitleProblem(title))
        assertEquals(50, listingWordCount(clampListingTitle(title)))
        assertNull(listingTitleProblem("HP EliteBook 840 G7"))
        assertTrue(listingTitleProblem("", hindi = true)!!.contains("नाम"))
    }
}
