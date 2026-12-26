package com.mylaptopmarket.designpreview

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class Dealer(
    val id: String,
    val name: String,
    val city: String,
    val badge: String,
    val score: Int,
    val initials: String,
    val about: String,
    val phone: String = "",
    val verified: Boolean = false,
    val logoUrl: String = "",
    val username: String = "",
    val state: String = "",
)

data class Lot(
    val id: String,
    val brand: String,
    val name: String,
    val cpu: String,
    val generation: String,
    val ram: String,
    val storage: String,
    val gradeA: Int,
    val gradeB: Int,
    val units: Int,
    val price: Int,
    val city: String,
    val dealerId: String,
    val imageUrl: String = "",
    val imageUrls: List<String> = emptyList(),
    val videoUrl: String = "",
    val linkedVideoUrl: String = "",
    val description: String = "",
    val category: String = "",
    val originalPrice: Int = 0,
    val stockDate: String = "",
    val isNewLot: Boolean = false,
    val hasStockSheet: Boolean = false,
    val ssd: String = "",
    val condition: String = "",
    val priceType: String = "",
    val minOrder: Int = 0,
    val caption: String = "",
    val hashtags: String = "",
    val independentShort: Boolean = false,
    val linkedLotId: String = "",
    val processor: String = "",
    val state: String = "",
    val isActive: Boolean = true,
) {
    fun videoForSave(): String = linkedVideoUrl.ifBlank { videoUrl }
}

data class Requirement(
    val id: String,
    val title: String,
    val spec: String,
    val budget: String,
    val place: String,
    val whenLabel: String,
    val urgent: Boolean,
    val category: String = "",
    val quantityLabel: String = "",
    val description: String = "",
    val vendors: String = "",
    val dealerId: String = "",
    val dealerName: String = "",
    val dealerVerified: Boolean = false,
    val location: String = "",
)

data class OfferDraft(
    val lotId: String,
    val quantity: Int,
    val price: Int,
)

data class SellDraft(
    val name: String,
    val quantity: Int,
    val price: Int,
    val condition: String,
    val category: String = "",
    val description: String = "",
    val originalPrice: Int = 0,
    val frontPhoto: Boolean = false,
    val imageCount: Int = 0,
    val video: Boolean = false,
)

class SellWizard {
    var step by mutableStateOf(1)
    var name by mutableStateOf("")
    var quantity by mutableStateOf("")
    var category by mutableStateOf("")
    var description by mutableStateOf("")
    var condition by mutableStateOf("")
    var originalPrice by mutableStateOf("")
    var sellingPrice by mutableStateOf("")
    var priceType by mutableStateOf("unit")
    var processor by mutableStateOf("")
    var generation by mutableStateOf("")
    var ram by mutableStateOf("")
    var ssd by mutableStateOf("")
    var customSsd by mutableStateOf("")
    var minOrder by mutableStateOf("")
    var frontPhoto by mutableStateOf(false)
    var images by mutableStateOf(0)
    var video by mutableStateOf(false)
    var frontBytes by mutableStateOf<ByteArray?>(null)
    var imageBytes by mutableStateOf(listOf<ByteArray>())
    var sheetName by mutableStateOf<String?>(null)
    var sheetBytes by mutableStateOf<ByteArray?>(null)
    var requestId by mutableStateOf(com.mylaptopmarket.util.newListingRequestId())

    fun reset() {
        step = 1
        name = ""
        quantity = ""
        category = ""
        description = ""
        condition = ""
        originalPrice = ""
        sellingPrice = ""
        priceType = "unit"
        processor = ""
        generation = ""
        ram = ""
        ssd = ""
        customSsd = ""
        minOrder = ""
        frontPhoto = false
        images = 0
        video = false
        frontBytes = null
        imageBytes = emptyList()
        sheetName = null
        sheetBytes = null
        requestId = com.mylaptopmarket.util.newListingRequestId()
    }
}

data class PreviewOrder(
    val id: String,
    val lotId: String,
    val quantity: Int,
    val price: Int,
    val step: Int,
)

sealed interface PreviewRoute {
    data object Home : PreviewRoute
    data object Market : PreviewRoute
    data object Saved : PreviewRoute
    data object Sell : PreviewRoute
    data object Orders : PreviewRoute
    data object Profile : PreviewRoute
    data object EditProfile : PreviewRoute
    data object Settings : PreviewRoute
    data class Videos(val startId: String? = null) : PreviewRoute
    data class LotDetail(val id: String) : PreviewRoute
    data class EditLot(val id: String) : PreviewRoute
    data class MakeOffer(val id: String) : PreviewRoute
    data object MyOffers : PreviewRoute
    data object Filters : PreviewRoute
    data class RequirementDetail(val id: String) : PreviewRoute
    data object PostRequirement : PreviewRoute
    data class DealerProfile(val id: String) : PreviewRoute
    data object DealerNetwork : PreviewRoute
    data object MyStock : PreviewRoute
    data object Requirements : PreviewRoute
    data object PartnerVerification : PreviewRoute
    data object FavDealers : PreviewRoute
    data class Messages(val dealerId: String?) : PreviewRoute
    data object Notifications : PreviewRoute
    data object NotificationSettings : PreviewRoute
    data class Checkout(val lotId: String) : PreviewRoute
    data class Tracking(val orderId: String) : PreviewRoute
    data class RaiseIssue(val orderId: String) : PreviewRoute
    data class StockSheet(val productId: String) : PreviewRoute
}

data class FinishProfile(
    val vendorId: Int,
    val email: String,
    val signupToken: String = "",
)

class PreviewStore {
    var stack by mutableStateOf(listOf<PreviewRoute>(PreviewRoute.Market))
    var hindi by mutableStateOf(false)
    var saved by mutableStateOf(setOf<String>())
    var category by mutableStateOf("All categories")
    var condition by mutableStateOf("")
    var ssd by mutableStateOf("")
    var ram by mutableStateOf("")
    var processor by mutableStateOf("")
    var generation by mutableStateOf("")
    var dealerQuery by mutableStateOf("")
    var verifiedOnly by mutableStateOf(false)
    var minPrice by mutableStateOf("")
    var maxPrice by mutableStateOf("")
    var minQuantity by mutableStateOf("")
    var state by mutableStateOf("All states")
    var searchGeneration by mutableStateOf(0)
    var highlightLotId by mutableStateOf<String?>(null)
    var successBanner by mutableStateOf<Pair<String, String>?>(null)
    var marketPane by mutableStateOf("stock")
    var unreadNotifications by mutableStateOf(0)
    var followed by mutableStateOf(setOf<String>())
    var brand by mutableStateOf("All stock")
    var city by mutableStateOf("All locations")
    var sort by mutableStateOf("Recommended")
    var query by mutableStateOf("")
    var searchOpen by mutableStateOf(false)
    var photoViewerId by mutableStateOf<String?>(null)
    var recentSearches by mutableStateOf(listOf<String>())
    var messageDrafts by mutableStateOf(mapOf<String, String>())
    var marketIndex by mutableStateOf(0)
    var marketOffset by mutableStateOf(0)
    var requirementIndex by mutableStateOf(0)
    var requirementOffset by mutableStateOf(0)
    var marketVisible by mutableStateOf(24)
    var savedPane by mutableStateOf("stock")
    var offers by mutableStateOf(listOf<OfferDraft>())
    var drafts by mutableStateOf(listOf<SellDraft>())
    var posted by mutableStateOf(listOf<Requirement>())
    var orders by mutableStateOf(listOf<PreviewOrder>())
    var disputes by mutableStateOf(setOf<String>())
    var notes by mutableStateOf(listOf<Pair<String, String>>())
    var messageNames by mutableStateOf(mapOf<String, String>())
    var unreadMessages by mutableStateOf(0)
    var officialSupportId by mutableStateOf<Int?>(null)
    var toast by mutableStateOf<String?>(null)
    var menuOpen by mutableStateOf(false)
    var finishProfile by mutableStateOf<FinishProfile?>(null)
    var ready by mutableStateOf(false)
    var failed by mutableStateOf(false)
    var loadError by mutableStateOf("")
    var reload by mutableStateOf(0)
    var catalog by mutableStateOf(emptyList<Lot>())
    var shorts by mutableStateOf(emptyList<Lot>())
    var dealers by mutableStateOf(emptyList<Dealer>())
    var liveRequirements by mutableStateOf(emptyList<Requirement>())
    var orderSide by mutableStateOf("Buying")
    val sell = SellWizard()
    var sellSaving by mutableStateOf(false)
    val listingScope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main,
    )

    val route: PreviewRoute get() = stack.last()

    fun open(route: PreviewRoute) {
        stack = stack + route
    }

    fun openFromMenu(route: PreviewRoute) {
        menuOpen = false
        open(route)
    }

    fun replace(route: PreviewRoute) {
        stack = stack.dropLast(1) + route
    }

    fun back() {
        if (stack.size > 1) stack = stack.dropLast(1)
    }

    fun tab(route: PreviewRoute) {
        stack = listOf(route)
    }

    fun completeListing(
        productId: String?,
        updated: Boolean,
        submittedRequestId: String? = null,
        saved: Lot? = null,
        pendingApproval: Boolean = false,
    ) {
        val sameDraft = submittedRequestId.isNullOrBlank() || sell.requestId == submittedRequestId
        if (!updated && sameDraft) sell.reset()
        if (saved != null) mergeLots(listOf(saved))
        highlightLotId = productId?.takeIf { it.isNotBlank() }
        marketPane = "stock"
        query = ""
        searchOpen = false
        sellSaving = false
        successBanner = when {
            pendingApproval && updated -> "Stock updated successfully!" to "Your changes are waiting for approval."
            pendingApproval -> "Stock published successfully!" to "Your listing is waiting for approval."
            updated -> "Stock updated successfully!" to "Your changes have been saved."
            else -> "Stock published successfully!" to "Your listing is now available in the marketplace."
        }
        tab(PreviewRoute.Market)
    }

    fun refreshQuietly() {
        failed = false
        loadError = ""
        reload += 1
    }

    fun rememberSearch(value: String) {
        val needle = value.trim()
        if (needle.isBlank()) return
        recentSearches = (listOf(needle) + recentSearches.filterNot { it.equals(needle, ignoreCase = true) }).take(6)
    }

    fun show(message: String) {
        toast = message
    }

    fun openOfficialSupport() {
        val id = officialSupportId
        if (id != null) {
            messageNames = messageNames + (id.toString() to "My Laptop Market")
            open(PreviewRoute.Messages(id.toString()))
        } else {
            tab(PreviewRoute.Messages(null))
        }
    }

    fun retry() {
        failed = false
        ready = false
        loadError = ""
        reload += 1
    }

    fun mergeLots(extra: List<Lot>) {
        if (extra.isEmpty()) return
        val incoming = extra.associateBy { it.id }
        val known = catalog.map { it.id }.toSet()
        catalog = (catalog.map { incoming[it.id] ?: it } + extra.filter { it.id !in known }).distinctBy { it.id }
    }

    fun applyCatalog(lots: List<Lot>, shops: List<Dealer>) {
        catalog = lots.distinctBy { it.id }
        dealers = shops
        if (brand != "All stock" && brandOptions().none { it == brand }) brand = "All stock"
        if (city != "All locations" && locationOptions().none { it == city }) city = "All locations"
        if (state != "All states" && stateOptions().none { it == state }) state = "All states"
    }

    fun stateOptions(): List<String> {
        val names = (catalog.map { it.state } + dealers.map { it.state })
            .map { it.trim() }
            .filter { it.isNotBlank() && it != "India" }
            .distinct()
            .sorted()
        return listOf("All states") + names
    }

    fun brandOptions(): List<String> {
        val names = catalog.map { it.brand }.filter { it.isNotBlank() }
            .groupingBy { it }.eachCount().entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(6)
        return listOf("All stock") + names
    }

    fun locationOptions(): List<String> {
        val names = catalog
            .filter { state == "All states" || it.state.equals(state, ignoreCase = true) }
            .map { it.city.substringBefore(',').trim() }
            .filter { it.isNotBlank() && it != "India" }
            .distinct()
            .sorted()
        return listOf("All locations") + names
    }

    fun lots(): List<Lot> {
        val needle = query.trim()
        var list = catalog.distinctBy { it.id }.filter { lot ->
            val dealer = this.dealer(lot.dealerId)
            val brandOk = brand == "All stock" || lot.brand.equals(brand, ignoreCase = true)
            val stateOk = state == "All states" || lot.state.equals(state, ignoreCase = true) ||
                dealer.state.equals(state, ignoreCase = true)
            val cityName = lot.city.substringBefore(',').trim()
            val cityOk = city == "All locations" || cityName.equals(city, ignoreCase = true) ||
                lot.city.equals(city, ignoreCase = true)
            val categoryOk = category == "All categories" || lot.category.equals(category, ignoreCase = true)
            val conditionOk = condition.isBlank() || lot.condition.equals(condition, ignoreCase = true)
            val ssdOk = ssd.isBlank() || lot.ssd.equals(ssd, ignoreCase = true) || lot.storage.contains(ssd, ignoreCase = true)
            val ramOk = ram.isBlank() || lot.ram.contains(ram, ignoreCase = true)
            val processorOk = processor.isBlank() || lot.cpu.contains(processor, ignoreCase = true) ||
                lot.processor.contains(processor, ignoreCase = true)
            val generationOk = generation.isBlank() || lot.generation.contains(generation, ignoreCase = true)
            val dealerOk = dealerQuery.isBlank() || dealer.name.contains(dealerQuery, ignoreCase = true) ||
                dealer.username.contains(dealerQuery, ignoreCase = true)
            val verifiedOk = !verifiedOnly || dealer.verified
            val minPriceOk = minPrice.toIntOrNull()?.let { lot.price >= it } ?: true
            val maxPriceOk = maxPrice.toIntOrNull()?.let { lot.price <= it } ?: true
            val quantityOk = minQuantity.toIntOrNull()?.let { lot.units >= it } ?: true
            val queryOk = needle.isEmpty() || lotMatchesQuery(lot, dealer, needle)
            val activeOk = needle.isNotEmpty() || lot.isActive
            brandOk && stateOk && cityOk && categoryOk && conditionOk && ssdOk && ramOk &&
                processorOk && generationOk && dealerOk && verifiedOk && minPriceOk && maxPriceOk &&
                quantityOk && queryOk && activeOk
        }
        if (route is PreviewRoute.Saved) list = list.filter { it.id in saved }
        list = when (sort) {
            "Price: low to high" -> list.sortedBy { it.price }
            "Price: high to low" -> list.sortedByDescending { it.price }
            else -> if (needle.isBlank()) list else filterAndRankLots(list, dealers, needle)
        }
        return list
    }

    fun requirements(): List<Requirement> = posted + liveRequirements

    fun categoryOptions(): List<String> {
        val names = catalog.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
        return listOf("All categories") + names
    }

    fun activeFilterCount(): Int {
        var count = 0
        if (brand != "All stock") count += 1
        if (city != "All locations") count += 1
        if (sort != "Recommended") count += 1
        if (category != "All categories") count += 1
        if (condition.isNotBlank()) count += 1
        if (ssd.isNotBlank()) count += 1
        if (ram.isNotBlank()) count += 1
        if (processor.isNotBlank()) count += 1
        if (generation.isNotBlank()) count += 1
        if (dealerQuery.isNotBlank()) count += 1
        if (verifiedOnly) count += 1
        if (minPrice.isNotBlank() || maxPrice.isNotBlank()) count += 1
        if (minQuantity.isNotBlank()) count += 1
        if (state != "All states") count += 1
        return count
    }

    fun clearFilters() {
        brand = "All stock"
        city = "All locations"
        state = "All states"
        sort = "Recommended"
        category = "All categories"
        condition = ""
        ssd = ""
        ram = ""
        processor = ""
        generation = ""
        dealerQuery = ""
        verifiedOnly = false
        minPrice = ""
        maxPrice = ""
        minQuantity = ""
        query = ""
        marketIndex = 0
        marketOffset = 0
        marketVisible = 24
    }
}

fun rupee(amount: Int): String {
    val digits = amount.toString()
    if (digits.length <= 3) return "₹$digits"
    val head = digits.dropLast(3)
    val tail = digits.takeLast(3)
    val grouped = head.reversed().chunked(2).joinToString(",").reversed()
    return "₹$grouped,$tail"
}

fun PreviewStore.dealer(id: String): Dealer = dealers.firstOrNull { it.id == id }
    ?: Dealer(id, "Dealer", "India", "Live", 0, "DL", "This shop is not in the current stock list.")

fun PreviewStore.lot(id: String): Lot = catalog.firstOrNull { it.id == id }
    ?: Lot(id, "", "Stock unavailable", "", "", "", "", 0, 0, 0, 0, "", id)

val previewDealers = listOf(
    Dealer(
        id = "gts",
        name = "Global Tech Solutions",
        city = "New Delhi",
        badge = "Trusted",
        score = 95,
        initials = "GTS",
        about = "Explore refurbished business IT stock from Global Tech Solutions, based in New Delhi. Connect directly to discuss quantities, specifications and delivery.",
    ),
    Dealer(
        id = "lw",
        name = "Laptop World",
        city = "Mumbai",
        badge = "Verified",
        score = 94,
        initials = "LW",
        about = "Laptop World lists refurbished business laptops from Mumbai. This is a sample profile for the design preview.",
    ),
    Dealer(
        id = "ish",
        name = "IT Stock Hub",
        city = "Bengaluru",
        badge = "Verified",
        score = 93,
        initials = "ISH",
        about = "IT Stock Hub shares bulk refurbished stock from Bengaluru. This is a sample profile for the design preview.",
    ),
    Dealer(
        id = "ngc",
        name = "NextGen Computers",
        city = "Pune",
        badge = "Verified",
        score = 92,
        initials = "NGC",
        about = "NextGen Computers lists refurbished laptops from Pune. This is a sample profile for the design preview.",
    ),
)

val previewLots = listOf(
    Lot("hp-840", "HP", "HP EliteBook 840 G7", "i5", "10th Gen", "16 GB", "512 GB SSD", 100, 20, 120, 24500, "New Delhi", "gts"),
    Lot("dell-5420", "Dell", "Dell Latitude 5420", "i5", "11th Gen", "16 GB", "256 GB SSD", 71, 14, 85, 26800, "Mumbai", "lw"),
    Lot("t490", "Lenovo", "Lenovo ThinkPad T490", "i5", "8th Gen", "8 GB", "256 GB SSD", 167, 33, 200, 19200, "Bengaluru", "ish"),
    Lot("probook", "HP", "HP ProBook 440 G8", "i5", "11th Gen", "8 GB", "512 GB SSD", 50, 10, 60, 28500, "Pune", "ngc"),
)

val previewRequirements = listOf(
    Requirement(
        id = "req-hp",
        title = "50 × HP business laptops",
        spec = "i5 10th Gen+ · 16 GB · Grade A",
        budget = "₹22,000–25,000 / unit",
        place = "Delhi NCR",
        whenLabel = "Today",
        urgent = true,
    ),
    Requirement(
        id = "req-mon",
        title = "30 × Dell 24” monitors",
        spec = "Full HD · Grade A/B · With stand",
        budget = "₹4,500–6,000 / unit",
        place = "Mumbai",
        whenLabel = "This week",
        urgent = false,
    ),
)

val cities = listOf("All locations", "New Delhi", "Mumbai", "Bengaluru", "Pune")
val sorts = listOf("Recommended", "Price: low to high", "Price: high to low")
val brands = listOf("All stock", "HP", "Dell", "Lenovo")
val conditions = conditionGrades
val sellCategories = listOf(
    "Business Laptops",
    "Workstations",
    "Monitors",
    "Desktops & Mini PCs",
    "Accessories & Parts",
)
val sellConditions = conditionGrades
val sellImageSlots = listOf("Keyboard", "Ports", "Screen", "Lot stack")
val shipmentSteps = listOf("Offer accepted", "Packed", "Shipped", "Out for delivery", "Delivered")
