package com.mylaptopmarket.designpreview

import com.mylaptopmarket.model.Product
import com.mylaptopmarket.model.coverImageUrl

private val knownBrands = listOf(
    "HP", "Dell", "Lenovo", "Apple", "Acer", "ASUS", "Asus", "Microsoft", "Samsung", "HPE", "Cisco",
)

fun productsToCatalog(products: List<Product>): Pair<List<Lot>, List<Dealer>> {
    val dealers = products.groupBy { it.providerId }.map { (id, rows) ->
        val first = rows.first()
        val name = first.providerName.ifBlank { "Dealer" }
        val city = place(first.vendorCity, first.vendorState)
        val phone = first.providerNumber.takeUnless { it.isBlank() || it == "Number Not Available" }.orEmpty()
        Dealer(
            id = id,
            name = name,
            city = city,
            badge = if (first.shopTrusted) "Trusted" else "Dealer",
            score = 0,
            initials = initialsOf(name),
            about = buildString {
                append("$name is a live shop on My Laptop Market.")
                if (city.isNotBlank() && city != "India") append(" $city.")
                if (phone.isNotBlank()) append(" Phone $phone.")
            },
            phone = phone,
        )
    }
    val lots = products.map { product ->
        val parsed = parseSpecs("${product.name}\n${product.description}")
        Lot(
            id = product.id,
            brand = brandOf(product.name),
            name = product.name,
            cpu = parsed.cpu,
            generation = parsed.generation,
            ram = parsed.ram,
            storage = parsed.storage,
            gradeA = 0,
            gradeB = 0,
            units = product.stockCount.coerceAtLeast(0),
            price = amountOf(product.price),
            city = place(product.vendorCity, product.vendorState),
            dealerId = product.providerId,
            imageUrl = product.coverImageUrl().orEmpty(),
            description = product.description.trim(),
            category = product.category?.trim().orEmpty(),
            originalPrice = amountOf(product.originalPrice),
        )
    }
    return lots to dealers
}

private fun place(city: String, state: String): String {
    val parts = listOf(city, state).map { it.trim() }.filter { it.isNotBlank() }.distinct()
    return parts.joinToString(", ").ifBlank { "India" }
}

private fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (parts.isEmpty()) return "DL"
    if (parts.size == 1) return parts[0].take(2).uppercase()
    return "${parts[0].first()}${parts[1].first()}".uppercase()
}

private fun brandOf(name: String): String {
    val hit = knownBrands.firstOrNull { name.startsWith(it, ignoreCase = true) }
    if (hit != null) return hit
    return name.trim().substringBefore(' ').ifBlank { "IT" }
}

private fun amountOf(raw: String?): Int {
    val digits = raw?.substringBefore('.')?.filter { it.isDigit() }.orEmpty()
    return digits.toIntOrNull() ?: 0
}

private data class SpecBits(val cpu: String, val generation: String, val ram: String, val storage: String)

private fun parseSpecs(text: String): SpecBits {
    val cpu = Regex("""(?i)\b(i[3579]|ryzen\s*[3579]|core\s*i[3579])\b""").find(text)?.value
        ?.replace(Regex("(?i)core\\s*"), "")
        ?.replace(Regex("\\s+"), " ")
        ?.trim()
        .orEmpty()
    val generation = Regex("""(?i)\b(\d{1,2})\s*(?:th|st|nd|rd)?\s*gen(?:eration)?\b""").find(text)?.let { match ->
        "${match.groupValues[1]}th Gen"
    }.orEmpty()
    val ram = Regex("""(?i)\b(\d+)\s*GB\s*RAM\b""").find(text)?.let { "${it.groupValues[1]} GB" }.orEmpty()
    val storage = Regex("""(?i)\b(\d+)\s*(GB|TB)\s*(SSD|NVMe|HDD)\b""").find(text)?.let {
        "${it.groupValues[1]} ${it.groupValues[2].uppercase()} ${it.groupValues[3].uppercase()}"
    }.orEmpty()
    return SpecBits(cpu, generation, ram, storage)
}
