package com.mylaptopmarket.model

import kotlin.test.Test
import kotlin.test.assertEquals

class StockSheetWorksheetsTest {
    @Test
    fun usesNamedSheetsWhenTheApiSendsThem() {
        val sheet = StockSheet(
            originalName = "stock.xlsx",
            headers = listOf("Model"),
            rows = listOf(listOf("T480")),
            sheets = listOf(
                StockSheetPage(name = "Laptops", headers = listOf("Model"), rows = listOf(listOf("T480"))),
                StockSheetPage(name = "Chargers", headers = listOf("Part"), rows = listOf(listOf("USB-C")))
            )
        )

        assertEquals(listOf("Laptops", "Chargers"), sheet.worksheets().map { it.name })
        assertEquals("USB-C", sheet.worksheets()[1].rows.single().single())
    }

    @Test
    fun keepsASingleSheetForOlderApiResponses() {
        val sheet = StockSheet(
            originalName = "legacy.xlsx",
            headers = listOf("Model"),
            rows = listOf(listOf("E7470"))
        )

        assertEquals("legacy.xlsx", sheet.worksheets().single().name)
        assertEquals("E7470", sheet.worksheets().single().rows.single().single())
    }
}
