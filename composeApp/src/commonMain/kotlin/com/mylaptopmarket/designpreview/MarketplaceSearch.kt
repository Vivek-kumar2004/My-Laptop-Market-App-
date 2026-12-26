package com.mylaptopmarket.designpreview

private val SEARCH_ALIASES = mapOf(
    "bangalore" to listOf("bengaluru", "bangalore"),
    "bengaluru" to listOf("bengaluru", "bangalore"),
    "bombay" to listOf("mumbai", "bombay"),
    "mumbai" to listOf("mumbai", "bombay"),
    "madras" to listOf("chennai", "madras"),
    "chennai" to listOf("chennai", "madras"),
    "calcutta" to listOf("kolkata", "calcutta"),
    "kolkata" to listOf("kolkata", "calcutta"),
    "gurgaon" to listOf("gurugram", "gurgaon"),
    "gurugram" to listOf("gurugram", "gurgaon"),
    "macbook" to listOf("macbook", "mac book", "apple"),
    "i5" to listOf("i5", "core i5", "intel core i5"),
    "i7" to listOf("i7", "core i7", "intel core i7"),
    "i3" to listOf("i3", "core i3", "intel core i3"),
    "16gb" to listOf("16gb", "16 gb"),
    "8gb" to listOf("8gb", "8 gb"),
    "512gb" to listOf("512gb", "512 gb"),
    "256gb" to listOf("256gb", "256 gb"),
)

fun normalizeSearchText(raw: String): String {
    val lowered = raw.lowercase()
    val cleaned = buildString(lowered.length) {
        lowered.forEach { ch ->
            when {
                ch.isLetterOrDigit() -> append(ch)
                ch.isWhitespace() -> append(' ')
                else -> append(' ')
            }
        }
    }
    return cleaned.replace(Regex("\\s+"), " ").trim()
}

fun searchTokens(query: String): List<String> =
    normalizeSearchText(query).split(' ').filter { it.isNotBlank() }

fun tokenVariants(token: String): List<String> {
    val compact = token.replace(" ", "")
    val aliases = SEARCH_ALIASES[token] ?: SEARCH_ALIASES[compact] ?: emptyList()
    return (listOf(token, compact) + aliases).map { normalizeSearchText(it) }.filter { it.isNotBlank() }.distinct()
}

fun lotSearchHaystack(lot: Lot, dealer: Dealer): String = normalizeSearchText(
    listOf(
        lot.name,
        lot.brand,
        lot.cpu,
        lot.processor,
        lot.generation,
        lot.ram,
        lot.ssd,
        lot.storage,
        lot.city,
        lot.state,
        lot.category,
        lot.description,
        lot.condition,
        dealer.name,
        dealer.username,
        dealer.city,
        dealer.state,
    ).joinToString(" "),
)

fun lotMatchesQuery(lot: Lot, dealer: Dealer, query: String): Boolean {
    val tokens = searchTokens(query)
    if (tokens.isEmpty()) return true
    val haystack = lotSearchHaystack(lot, dealer)
    val compactHaystack = haystack.replace(" ", "")
    return tokens.all { token ->
        tokenVariants(token).any { variant ->
            haystack.contains(variant) || compactHaystack.contains(variant.replace(" ", ""))
        }
    }
}

fun lotSearchRank(lot: Lot, dealer: Dealer, query: String): Int {
    val needle = normalizeSearchText(query)
    if (needle.isBlank()) return 50
    val name = normalizeSearchText(lot.name)
    val brand = normalizeSearchText(lot.brand)
    val shop = normalizeSearchText(dealer.name)
    return when {
        name == needle -> 0
        brand == needle -> 1
        name.startsWith(needle) -> 2
        brand.startsWith(needle) -> 3
        shop == needle || shop.startsWith(needle) -> 4
        name.contains(needle) -> 5
        brand.contains(needle) -> 6
        else -> 10
    }
}

fun filterAndRankLots(
    lots: List<Lot>,
    dealers: List<Dealer>,
    query: String,
): List<Lot> {
    val dealerById = dealers.associateBy { it.id }
    return lots
        .filter { lot ->
            val dealer = dealerById[lot.dealerId] ?: Dealer(
                lot.dealerId, "Dealer", lot.city, "", 0, "DL", "",
            )
            lotMatchesQuery(lot, dealer, query)
        }
        .sortedWith(
            compareBy<Lot> { lot ->
                val dealer = dealerById[lot.dealerId] ?: Dealer(
                    lot.dealerId, "Dealer", lot.city, "", 0, "DL", "",
                )
                lotSearchRank(lot, dealer, query)
            }.thenByDescending { it.id.toIntOrNull() ?: 0 },
        )
}
