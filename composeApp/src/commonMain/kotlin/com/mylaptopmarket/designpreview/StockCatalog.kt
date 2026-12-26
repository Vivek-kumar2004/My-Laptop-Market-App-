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
        text.contains("mixed") -> Color(0xFF7C3AED)
        else -> Color(0xFF687786)
    }
}

const val STOCK_IMAGE_REQUIRED_EN = "Please upload at least one product image to continue."
const val STOCK_IMAGE_REQUIRED_HI = "कृपया आगे बढ़ने के लिए कम से कम एक प्रोडक्ट की फोटो अपलोड करें।"

fun stockImageProblem(
    productImages: Int,
    hasFrontPhoto: Boolean,
    hindi: Boolean,
    sheetOnly: Boolean = false,
): String? {
    if (productImages > 0 || hasFrontPhoto) return null
    return if (hindi) STOCK_IMAGE_REQUIRED_HI else STOCK_IMAGE_REQUIRED_EN
}

fun stockPhotoSummary(productImages: Int, hasFrontPhoto: Boolean): String {
    return if (productImages > 0 || hasFrontPhoto) "✓ Primary photo added" else "Add a primary photo"
}

fun stockPhotoAction(productImages: Int, hasFrontPhoto: Boolean): String {
    return if (productImages > 0 || hasFrontPhoto) "+ Add more photos (optional)" else "Required"
}

fun conditionBadgeLabel(raw: String): String {
    val value = raw.trim()
    if (value.isBlank() || value.equals("Not Specified", ignoreCase = true)) return ""
    val text = value.lowercase()
    return when {
        text.contains("a+") || text.contains("like new") -> "A+"
        text.contains("mixed") -> "Mixed"
        text.contains("grade a") || text.contains("excellent") -> "A"
        text.contains("grade b") || (text.contains("good") && !text.contains("very")) -> "B"
        text.contains("grade c") || text.contains("fair") -> "C"
        text.contains("grade d") || text.contains("poor") || text.contains("repair") -> "D"
        else -> ""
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
