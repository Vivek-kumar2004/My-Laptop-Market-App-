package com.mylaptopmarket.model

import kotlinx.serialization.Serializable

@Serializable
data class Product(
    val id: String,
    val name: String,
    val category: String? = null,
    val price: String? = null,
    val originalPrice: String? = null,
    val stockDate: String = "",
    val isNewLot: Boolean = false,
    val description: String,
    val stockStatus: StockStatus,
    val stockCount: Int,
    val providerId: String,
    val providerName: String,
    val providerNumber: String,
    val media: List<Media>,
    val frontImageUrl: String? = null,
    val videoUrl: String? = null,
    val isActive: Boolean = true,
    val providerLogoUrl: String? = null,
    val hasStockSheet: Boolean = false,
    val shopTrusted: Boolean = false,
    val gstVerified: Boolean = false,
    val vendorState: String = "",
    val vendorCity: String = "",
    val vendorUsername: String = "",
    val brand: String = "",
    val ssd: String = "",
    val condition: String = "",
    val priceType: String = "",
    val processor: String = "",
    val generation: String = "",
    val ram: String = "",
    val minOrder: Int = 0,
)

@Serializable
data class StockSheetPage(
    val name: String = "",
    val headers: List<String> = emptyList(),
    val rows: List<List<String>> = emptyList(),
    val truncated: Boolean = false
)

@Serializable
data class StockSheet(
    val originalName: String = "",
    val viewerName: String = "",
    val viewedAt: String = "",
    val headers: List<String> = emptyList(),
    val rows: List<List<String>> = emptyList(),
    val truncated: Boolean = false,
    val sheets: List<StockSheetPage> = emptyList()
) {
    fun worksheets(): List<StockSheetPage> {
        if (sheets.isNotEmpty()) return sheets
        return listOf(
            StockSheetPage(
                name = originalName.ifBlank { "Sheet 1" },
                headers = headers,
                rows = rows,
                truncated = truncated
            )
        )
    }
}

@Serializable
enum class StockStatus {
    AVAILABLE, OUT_OF_STOCK
}

@Serializable
data class Media(
    val url: String,
    val type: MediaType
)

@Serializable
enum class MediaType {
    IMAGE, VIDEO
}

fun Product.coverImageUrl(): String? {
    val front = frontImageUrl?.takeIf { it.isNotBlank() }
    if (front != null) return front
    return media.firstOrNull { it.type == MediaType.IMAGE && it.url.isNotBlank() }?.url
}

fun Product.galleryMedia(): List<Media> {
    val photos = media.filter { it.type == MediaType.IMAGE && it.url.isNotBlank() }
    val front = frontImageUrl?.takeIf { it.isNotBlank() } ?: return photos
    return listOf(Media(front, MediaType.IMAGE)) + photos.filter { it.url != front }
}