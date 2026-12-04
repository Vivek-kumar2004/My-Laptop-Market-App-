package com.mylaptopmarket.ui.components

import com.mylaptopmarket.model.StockStatus

/**
 * Shared measurement rules for the product grid.
 *
 * The stock chip used to share a row with the price and was measured with whatever
 * width was left. A discounted or long price consumed that row, the chip was left
 * only a few pixels wide, and "In Stock" broke onto one letter per line. That
 * multiplied the card height. These functions never hand the chip a leftover sliver.
 */
object ProductCardMetrics {
    /** Width / height. Same image box on every card, close to the previous phone thumbnail. */
    const val ImageAspectRatio = 1.15f
    const val TitleMaxLines = 2
}

fun stockStatusLabel(status: StockStatus): String = when (status) {
    StockStatus.AVAILABLE -> "In Stock"
    StockStatus.OUT_OF_STOCK -> "Out of Stock"
}

fun priceAndStockStacked(rowWidth: Int, priceNatural: Int, badgeNatural: Int, gap: Int): Boolean {
    if (rowWidth <= 0) return true
    // Unbounded width: nothing is squeezing the chip.
    if (rowWidth > 100_000) return false
    // Unknown intrinsics: do not guess a shared row. Give the chip the full width.
    if (priceNatural <= 0 || badgeNatural <= 0) return true
    return priceNatural.toLong() + gap.toLong() + badgeNatural.toLong() > rowWidth
}

data class PriceBadgeWidths(val priceWidth: Int, val badgeWidth: Int)

fun measurePriceAndBadge(rowWidth: Int, badgeNaturalWidth: Int, gap: Int): PriceBadgeWidths {
    if (rowWidth <= 0) return PriceBadgeWidths(0, 0)
    val badge = badgeNaturalWidth.coerceIn(0, rowWidth)
    val remaining = rowWidth - badge
    val price = if (remaining <= gap) 0 else remaining - gap
    return PriceBadgeWidths(priceWidth = price, badgeWidth = badge)
}

fun stockBadgeMaxWidth(rowWidth: Int, priceNatural: Int, badgeNatural: Int, gap: Int): Int {
    if (rowWidth <= 0) return 0
    if (priceAndStockStacked(rowWidth, priceNatural, badgeNatural, gap)) return rowWidth
    return measurePriceAndBadge(rowWidth, badgeNatural, gap).badgeWidth
}

fun priceMaxWidth(rowWidth: Int, priceNatural: Int, badgeNatural: Int, gap: Int): Int {
    if (rowWidth <= 0) return 0
    if (priceAndStockStacked(rowWidth, priceNatural, badgeNatural, gap)) return rowWidth
    return measurePriceAndBadge(rowWidth, badgeNatural, gap).priceWidth
}

/**
 * Phones stay on the existing two-column grid. Wider screens add columns so a card
 * cannot grow to the full tablet width.
 */
fun productGridColumns(availableWidthDp: Float): Int {
    if (availableWidthDp < 600f) return 2
    val inner = (availableWidthDp - 32f).coerceAtLeast(0f)
    val count = ((inner + 14f) / (170f + 14f)).toInt()
    return count.coerceIn(2, 4)
}
