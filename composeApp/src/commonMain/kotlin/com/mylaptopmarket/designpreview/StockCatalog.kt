package com.mylaptopmarket.designpreview

import androidx.compose.ui.graphics.Color

val ssdOptions = listOf(
    "No SSD",
    "64 GB",
    "120 GB",
    "128 GB",
    "240 GB",
    "256 GB",
    "480 GB",
    "500 GB",
    "512 GB",
    "1 TB",
    "2 TB",
    "4 TB",
    "Mixed Configuration",
    "Other / Custom",
)

val conditionGrades = listOf(
    "Grade A+ — Like New",
    "Grade A — Excellent",
    "Grade B — Good",
    "Grade C — Fair",
    "Grade D — Poor / Requires Repair",
    "Mixed Grades",
    "Not Specified",
)

fun conditionColor(value: String): Color {
    val text = value.lowercase()
    return when {
        text.contains("a+") || text.contains("like new") -> Color(0xFF0B6B2E)
        text.contains("grade a") || text.contains("excellent") || text.contains("very good") -> Color(0xFF1F8A3B)
        text.contains("grade b") || (text.contains("good") && !text.contains("very")) -> Color(0xFF0767D8)
        text.contains("grade c") || text.contains("fair") -> Color(0xFFD97706)
        text.contains("grade d") || text.contains("poor") || text.contains("repair") || text.contains("scrap") -> Color(0xFFB42318)
        else -> Color(0xFF687786)
    }
}

fun displayCondition(raw: String): String {
    val value = raw.trim()
    if (value.isBlank()) return ""
    return value
}

fun priceLabel(amount: Int, priceType: String): String {
    if (amount <= 0) return "Ask for price"
    val suffix = when {
        priceType.equals("lot", ignoreCase = true) -> " / lot"
        priceType.equals("unit", ignoreCase = true) -> " / unit"
        else -> ""
    }
    return rupee(amount) + suffix
}

fun Lot.photos(): List<String> =
    imageUrls.ifEmpty { listOfNotNull(imageUrl.takeIf { it.isNotBlank() }) }

fun Lot.hasLinkedLot(): Boolean = id.isNotBlank() && !id.startsWith("short-") && name != "Stock unavailable"

fun Lot.isIndependentShort(): Boolean = independentShort || id.startsWith("short-")
