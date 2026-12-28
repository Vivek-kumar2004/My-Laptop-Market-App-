package com.mylaptopmarket.designpreview

import com.mylaptopmarket.model.Product
import com.mylaptopmarket.model.RequirementGroup
import com.mylaptopmarket.model.coverImageUrl
import com.mylaptopmarket.model.galleryMedia
import com.mylaptopmarket.util.isUploadedShort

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
            badge = "",
            score = 0,
            initials = initialsOf(name),
            about = buildString {
                append("$name is a live shop on My Laptop Market.")
                if (city.isNotBlank() && city != "India") append(" $city.")
                if (phone.isNotBlank()) append(" Phone $phone.")
            },
            phone = phone,
            verified = first.gstVerified,
            logoUrl = rows.firstNotNullOfOrNull { row ->
                row.providerLogoUrl?.takeIf { com.mylaptopmarket.ui.adaptive.isUploadedDealerLogo(it) }
            }.orEmpty(),
            username = first.vendorUsername,
            state = first.vendorState,
        )
    }
    val lots = products.map { product ->
        val parsed = parseSpecs("${product.name}\n${product.description}")
        Lot(
            id = product.id,
            brand = product.brand.ifBlank { brandOf(product.name) },
            name = product.name,
            cpu = product.processor.ifBlank { parsed.cpu },
            generation = product.generation.ifBlank { parsed.generation },
            ram = product.ram.ifBlank { parsed.ram },
            storage = product.ssd.ifBlank { parsed.storage },
            gradeA = 0,
            gradeB = 0,
            units = product.stockCount.coerceAtLeast(0),
            price = amountOf(product.price),
            city = place(product.vendorCity, product.vendorState),
            dealerId = product.providerId,
            imageUrl = product.coverImageUrl().orEmpty(),
            imageUrls = product.galleryMedia().map { it.url }.filter { it.isNotBlank() }.distinct(),
            videoUrl = product.videoUrl.orEmpty().takeIf { isUploadedShort(it) }.orEmpty(),
            linkedVideoUrl = product.videoUrl.orEmpty(),
            description = product.description.trim(),
            category = product.category?.trim().orEmpty(),
            originalPrice = amountOf(product.originalPrice),
            stockDate = product.stockDate,
            isNewLot = product.isNewLot,
            hasStockSheet = product.hasStockSheet,
            ssd = product.ssd,
            condition = product.condition,
            priceType = product.priceType,
            minOrder = product.minOrder,
            processor = product.processor,
            state = product.vendorState,
            isActive = product.isActive,
        )
    }
    return lots to dealers
}

fun shortsToLots(items: List<com.mylaptopmarket.model.ShortItem>, catalog: List<Lot>): List<Lot> {
    return items.mapNotNull { item ->
        if (!isUploadedShort(item.url)) return@mapNotNull null
        val linkedId = item.productId?.takeIf { item.lotAvailable }?.toString().orEmpty()
        val linked = catalog.firstOrNull { it.id == linkedId }
        val independent = item.independent || linkedId.isBlank()
        Lot(
            id = if (independent) "short-${item.id}" else linkedId.ifBlank { "short-${item.id}" },
            brand = linked?.brand.orEmpty(),
            name = item.productName.ifBlank { linked?.name ?: item.caption.ifBlank { "Short" } },
            cpu = linked?.cpu.orEmpty(),
            generation = linked?.generation.orEmpty(),
            ram = linked?.ram.orEmpty(),
            storage = linked?.storage.orEmpty(),
            gradeA = 0,
            gradeB = 0,
            units = item.quantity.toIntOrNull() ?: linked?.units ?: 0,
            price = item.price.substringBefore('.').filter { it.isDigit() }.toIntOrNull() ?: linked?.price ?: 0,
            city = linked?.city.orEmpty(),
            dealerId = item.vendorId?.toString() ?: linked?.dealerId.orEmpty(),
            imageUrl = linked?.imageUrl.orEmpty(),
            imageUrls = linked?.imageUrls.orEmpty(),
            videoUrl = item.url,
            linkedVideoUrl = item.url,
            description = item.caption.ifBlank { linked?.description.orEmpty() },
            category = item.category.ifBlank { linked?.category.orEmpty() },
            originalPrice = linked?.originalPrice ?: 0,
            ssd = linked?.ssd.orEmpty(),
            condition = item.condition.ifBlank { linked?.condition.orEmpty() },
            priceType = item.priceType.ifBlank { linked?.priceType.orEmpty() },
            caption = item.caption,
            hashtags = item.hashtags,
            independentShort = independent,
            linkedLotId = linkedId,
        )
    }.distinctBy { it.videoUrl }
}

fun catalogShorts(catalog: List<Lot>): List<Lot> =
    catalog.filter { isUploadedShort(it.videoUrl) }.map { it.copy(linkedLotId = it.id, independentShort = false) }

fun requirementGroupsToPreview(groups: List<RequirementGroup>): List<Requirement> = groups.map { group ->
    val vendors = group.vendors.joinToString("\n") { vendor ->
        val qty = vendor.quantity?.let { "$it units" } ?: "Quantity open"
        val note = vendor.description?.trim().orEmpty()
        buildString {
            append("${vendor.shopName} · $qty")
            if (note.isNotBlank()) append("\n$note")
        }
    }
    val whenLabel = group.latestAt?.take(16)?.replace('T', ' ')?.ifBlank { "Live" } ?: "Live"
    val first = group.vendors.firstOrNull()
    Requirement(
        id = group.titleKey.ifBlank { group.title },
        title = group.title.ifBlank { "Requirement" },
        spec = group.category.ifBlank { "Live requirement" },
        budget = group.quantity?.let { "$it units asked" } ?: "Quantity open",
        place = first?.location?.ifBlank { null } ?: first?.shopName ?: "Dealers",
        whenLabel = whenLabel,
        urgent = (group.quantity ?: 0) >= 20,
        category = group.category,
        quantityLabel = group.quantity?.toString().orEmpty(),
        description = group.description?.trim().orEmpty(),
        vendors = vendors,
        dealerId = first?.id?.takeIf { it > 0 }?.toString().orEmpty(),
        dealerName = first?.shopName.orEmpty(),
        dealerVerified = first?.verified == true,
        location = first?.location.orEmpty(),
    )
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
