package com.mylaptopmarket.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ShortItem(
    val id: String = "",
    @SerialName("vendor_id") val vendorId: Int? = null,
    @SerialName("product_id") val productId: Int? = null,
    val url: String = "",
    val caption: String = "",
    val hashtags: String = "",
    @SerialName("product_name") val productName: String = "",
    val price: String = "",
    @SerialName("price_type") val priceType: String = "",
    val quantity: String = "",
    val category: String = "",
    val condition: String = "",
    @SerialName("vendor_name") val vendorName: String = "",
    @SerialName("vendor_logo_url") val vendorLogoUrl: String = "",
    @SerialName("vendor_gst_verified") val vendorGstVerified: Int? = null,
    @SerialName("lot_available") val lotAvailable: Boolean = false,
    val independent: Boolean = true,
)

@Serializable
data class ShortFeedResponse(
    val status: Boolean = false,
    val message: String = "",
    val data: List<ShortItem> = emptyList(),
)

@Serializable
data class ShortCreateResponse(
    val status: Boolean = false,
    val message: String? = null,
    val data: ShortItem? = null,
)
