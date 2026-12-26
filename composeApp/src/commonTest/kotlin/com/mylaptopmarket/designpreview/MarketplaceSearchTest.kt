package com.mylaptopmarket.designpreview

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MarketplaceSearchTest {
    private val dealer = Dealer("7", "A S Traders", "Delhi", "", 0, "AS", "", username = "astraders", state = "Delhi")

    private fun lot(
        id: String,
        name: String,
        brand: String,
        city: String = "Delhi",
        state: String = "Delhi",
        ram: String = "8 GB",
        ssd: String = "512 GB",
        cpu: String = "i5",
    ) = Lot(
        id, brand, name, cpu, "11th Gen", ram, ssd, 0, 0, 4, 24500, city, dealer.id,
        description = "Business laptop",
        category = "Laptops",
        ssd = ssd,
        processor = cpu,
        state = state,
    )

    @Test
    fun hpSearchIsCaseInsensitiveAndPartial() {
        val lots = listOf(
            lot("1", "HP EliteBook 840", "HP"),
            lot("2", "Hp ProBook", "Hp"),
            lot("3", "hp notebook", "hp"),
            lot("4", "hP ZBook", "hP"),
            lot("5", "Dell Latitude", "Dell"),
        )
        val hits = filterAndRankLots(lots, listOf(dealer), "hp").map { it.id }
        assertEquals(setOf("1", "2", "3", "4"), hits.toSet())
        assertTrue("5" !in hits)
        assertTrue(filterAndRankLots(lots, listOf(dealer), "HP").any { it.name.contains("EliteBook") })
        assertTrue(filterAndRankLots(lots, listOf(dealer), "Hp").any { it.name.contains("ProBook") })
    }

    @Test
    fun combinedQueriesMatchCityBrandAndSpecs() {
        val lots = listOf(
            lot("1", "HP EliteBook 840", "HP", city = "Delhi", ram = "16 GB"),
            lot("2", "Dell Latitude", "Dell", city = "Mumbai", state = "Maharashtra", cpu = "i7", ssd = "512 GB"),
            lot("3", "Lenovo ThinkPad", "Lenovo", cpu = "i5"),
            lot("4", "MacBook Pro", "Apple", ram = "16 GB"),
            lot("5", "ASUS ExpertBook", "ASUS", city = "Bengaluru", state = "Karnataka"),
        )
        assertTrue(filterAndRankLots(lots, listOf(dealer), "hp delhi").any { it.id == "1" })
        assertTrue(filterAndRankLots(lots, listOf(dealer), "dell mumbai").any { it.id == "2" })
        assertTrue(filterAndRankLots(lots, listOf(dealer), "lenovo i5").any { it.id == "3" })
        assertTrue(filterAndRankLots(lots, listOf(dealer), "macbook 16gb").any { it.id == "4" })
        assertTrue(filterAndRankLots(lots, listOf(dealer), "hp elitebook 840").any { it.id == "1" })
        assertTrue(filterAndRankLots(lots, listOf(dealer), "asus bangalore").any { it.id == "5" })
        assertTrue(filterAndRankLots(lots, listOf(dealer), "dell i7 512gb").any { it.id == "2" })
        assertTrue(filterAndRankLots(lots, listOf(dealer), "A S Traders").any { it.id == "1" })
        assertTrue(filterAndRankLots(lots, listOf(dealer), "laptop maharashtra").any { it.id == "2" })
    }
}
