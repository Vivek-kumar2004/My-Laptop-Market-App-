package com.mylaptopmarket.util

const val LISTING_TITLE_MAX_WORDS = 10
const val LISTING_TITLE_LIMIT_MESSAGE = "Product name cannot exceed 10 words."

fun listingWords(text: String): List<String> =
    text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }

fun listingWordCount(text: String): Int = listingWords(text).size

fun listingTitleCounter(text: String, maxWords: Int = LISTING_TITLE_MAX_WORDS): String =
    "${listingWordCount(text)}/$maxWords words"

fun listingTitleProblem(
    text: String,
    hindi: Boolean = false,
    maxWords: Int = LISTING_TITLE_MAX_WORDS,
    previousTitle: String? = null,
): String? {
    val count = listingWordCount(text)
    if (count == 0) {
        return if (hindi) "प्रोडक्ट का नाम लिखें" else "Add the product name"
    }
    val unchangedHistorical = previousTitle != null &&
        listingWords(text) == listingWords(previousTitle) &&
        listingWordCount(previousTitle) > maxWords
    if (count > maxWords && !unchangedHistorical) {
        return if (hindi) {
            "प्रोडक्ट नाम $maxWords शब्दों से अधिक नहीं हो सकता।"
        } else {
            LISTING_TITLE_LIMIT_MESSAGE
        }
    }
    return null
}

fun clampListingTitle(text: String, maxWords: Int = LISTING_TITLE_MAX_WORDS): String {
    val words = listingWords(text)
    if (words.size <= maxWords) return text
    return words.take(maxWords).joinToString(" ")
}
