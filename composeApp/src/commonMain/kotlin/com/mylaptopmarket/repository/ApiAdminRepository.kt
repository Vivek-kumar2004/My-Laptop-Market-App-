package com.mylaptopmarket.repository

import com.mylaptopmarket.network.AdminSession
import com.mylaptopmarket.network.AdminSessionManager
import com.mylaptopmarket.network.KtorClient
import io.ktor.client.call.body
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

@Serializable
data class AdminLoginResponse(
    val success: Boolean = false,
    val message: String? = null,
    val token: String? = null,
    val admin: AdminUserData? = null
)

@Serializable
data class AdminUserData(
    val id: Int = 0,
    val username: String = ""
)

@Serializable
data class AdminDashboardData(
    @SerialName("active_vendors") val activeVendors: Int = 0,
    @SerialName("inactive_vendors") val inactiveVendors: Int = 0,
    @SerialName("total_vendors") val totalVendors: Int = 0,
    @SerialName("new_inquiries") val newInquiries: Int = 0,
    @SerialName("total_inquiries") val totalInquiries: Int = 0,
    @SerialName("total_invoices") val totalInvoices: Int = 0,
    @SerialName("total_products") val totalProducts: Int = 0,
    @SerialName("active_requirements") val activeRequirements: Int = 0,
    @SerialName("total_requirements") val totalRequirements: Int = 0
)

@Serializable
data class AdminDashboardResponse(
    val success: Boolean = false,
    val message: String? = null,
    val data: AdminDashboardData? = null
)

@Serializable
data class AdminVendorData(
    val id: Int = 0,
    val username: String = "",
    @SerialName("shop_name") val shopName: String? = null,
    val email: String? = null,
    val mobile: String? = null,
    val location: String? = null,
    val status: Int = 0,
    @SerialName("subscription_start") val subscriptionStart: String? = null,
    @SerialName("subscription_end") val subscriptionEnd: String? = null,
    @SerialName("password_plain") val passwordPlain: String? = null,
    val gstin: String? = null,
    val state: String? = null,
    @SerialName("state_code") val stateCode: String? = null,
    @SerialName("billing_address") val billingAddress: String? = null,
    @SerialName("contact_person") val contactPerson: String? = null,
    @SerialName("logo_url") val logoUrl: String? = null,
    @SerialName("admin_warning") val adminWarning: String? = null
)

@Serializable
data class AdminVendorsResponse(
    val success: Boolean = false,
    val message: String? = null,
    val data: List<AdminVendorData> = emptyList()
)

@Serializable
data class AdminVendorResponse(
    val success: Boolean = false,
    val message: String? = null,
    val data: AdminVendorData? = null
)

@Serializable
data class AdminMessageResponse(
    val success: Boolean = false,
    val message: String? = null
)

@Serializable
data class AdminWarnRequest(val message: String)

@Serializable
data class AnnouncementData(val text: String = "")

@Serializable
data class AnnouncementResponse(
    val success: Boolean = false,
    val message: String? = null,
    val data: AnnouncementData? = null
)

@Serializable
data class AdminInquiryData(
    val id: Int = 0,
    val name: String = "",
    val email: String = "",
    val subject: String = "",
    val message: String = "",
    val status: String = "read",
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class AdminInquiriesResponse(
    val success: Boolean = false,
    val message: String? = null,
    @SerialName("new_count") val newCount: Int = 0,
    val data: List<AdminInquiryData> = emptyList()
)

@Serializable
data class AdminInquiryResponse(
    val success: Boolean = false,
    val message: String? = null,
    val data: AdminInquiryData? = null
)

@Serializable
data class AdminChatThreadData(
    @SerialName("left_id") val leftId: Int = 0,
    @SerialName("right_id") val rightId: Int = 0,
    @SerialName("left_name") val leftName: String = "",
    @SerialName("right_name") val rightName: String = "",
    val stamp: String = "",
    val preview: String = "",
    val count: Int = 0
)

@Serializable
data class AdminChatThreadsResponse(
    val success: Boolean = false,
    val message: String? = null,
    val data: List<AdminChatThreadData> = emptyList()
)

@Serializable
data class AdminChatMessageData(
    @SerialName("sender_id") val senderId: Int = 0,
    @SerialName("sender_name") val senderName: String = "",
    val message: String = "",
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class AdminChatMessagesResponse(
    val success: Boolean = false,
    val message: String? = null,
    val data: List<AdminChatMessageData> = emptyList()
)

@Serializable
data class AdminInvoiceData(
    val id: Int = 0,
    @SerialName("invoice_number") val invoiceNumber: String? = null,
    @SerialName("vendor_id") val vendorId: Int? = null,
    @SerialName("vendor_name") val vendorName: String? = null,
    @SerialName("vendor_mobile") val vendorMobile: String? = null,
    @SerialName("vendor_gstin") val vendorGstin: String? = null,
    val amount: Double = 0.0,
    val subtotal: Double? = null,
    val cgst: Double? = null,
    val sgst: Double? = null,
    val igst: Double? = null,
    @SerialName("razorpay_payment_id") val razorpayPaymentId: String? = null,
    val status: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class AdminInvoiceResponse(
    val success: Boolean = false,
    val message: String? = null,
    val data: AdminInvoiceData? = null
)

@Serializable
data class AdminInvoicesResponse(
    val success: Boolean = false,
    val message: String? = null,
    val data: List<AdminInvoiceData> = emptyList()
)

@Serializable
data class StockDateRequest(
    @SerialName("stock_date") val stockDate: String
)

@Serializable
data class AdminProductData(
    val id: Int = 0,
    @SerialName("product_name") val productName: String = "",
    val category: String? = null,
    val price: Double = 0.0,
    @SerialName("original_price") val originalPrice: Double = 0.0,
    @SerialName("stock_date") val stockDate: String = "",
    @SerialName("is_new") val isNew: Boolean = false,
    val stock: Int = 0,
    val status: Int = 0,
    @SerialName("vendor_id") val vendorId: Int? = null,
    @SerialName("vendor_name") val vendorName: String? = null,
    @SerialName("main_image") val mainImage: String? = null,
    @SerialName("moderation_status") val moderationStatus: String? = null
)

@Serializable
data class AdminProductDetail(
    val id: Int = 0,
    @SerialName("vendor_id") val vendorId: Int = 0,
    @SerialName("vendor_name") val vendorName: String? = null,
    @SerialName("product_name") val productName: String = "",
    val description: String? = null,
    val category: String? = null,
    val brand: String? = null,
    val processor: String? = null,
    val generation: String? = null,
    val ram: String? = null,
    val ssd: String? = null,
    val condition: String? = null,
    val stock: Int = 0,
    @SerialName("min_order") val minOrder: Int = 0,
    @SerialName("original_price") val originalPrice: String? = null,
    val price: String? = null,
    @SerialName("price_type") val priceType: String? = null,
    val status: Int = 0,
    val images: List<String> = emptyList()
)

@Serializable
data class AdminProductDetailResponse(
    val success: Boolean = false,
    val message: String? = null,
    val data: AdminProductDetail? = null
)

@Serializable
data class AdminProductUpdateRequest(
    @SerialName("product_name") val productName: String,
    val description: String,
    val category: String,
    val brand: String = "",
    val processor: String = "",
    val generation: String = "",
    val ram: String = "",
    val ssd: String = "",
    val condition: String = "",
    val stock: String,
    @SerialName("min_order") val minOrder: String = "0",
    @SerialName("original_price") val originalPrice: String = "",
    val price: String,
    @SerialName("price_type") val priceType: String = "unit",
    val status: String = "1",
    val notify: Boolean = false
)

@Serializable
data class OfficialConversationData(
    @SerialName("contact_id") val contactId: Int = 0,
    @SerialName("contact_name") val contactName: String = "",
    @SerialName("last_message") val lastMessage: String = "",
    @SerialName("unread_count") val unreadCount: Int = 0,
    @SerialName("last_message_time") val lastMessageTime: String = "",
    @SerialName("contact_logo_url") val contactLogoUrl: String? = null,
    @SerialName("gst_verified") val gstVerified: Int = 0,
    @SerialName("thread_status") val threadStatus: String = "open",
)

@Serializable
data class OfficialInboxResponse(
    val success: Boolean = false,
    val data: List<OfficialConversationData> = emptyList()
)

@Serializable
data class OfficialCampaignData(
    val id: String = "",
    val title: String? = null,
    @SerialName("body_en") val bodyEn: String? = null,
    val audience: String? = null,
    val status: String? = null,
    @SerialName("recipient_count") val recipientCount: Int = 0,
    val sent: Int = 0,
    val read: Int = 0
)

@Serializable
data class OfficialCampaignsResponse(
    val success: Boolean = false,
    val data: List<OfficialCampaignData> = emptyList()
)

@Serializable
data class AdminProductsResponse(
    val success: Boolean = false,
    val message: String? = null,
    val data: List<AdminProductData> = emptyList()
)

@Serializable
data class AdminRequirementData(
    val id: Int = 0,
    @SerialName("vendor_id") val vendorId: Int = 0,
    @SerialName("vendor_name") val vendorName: String = "",
    @SerialName("vendor_username") val vendorUsername: String? = null,
    @SerialName("vendor_mobile") val vendorMobile: String? = null,
    @SerialName("vendor_logo_url") val vendorLogoUrl: String? = null,
    val title: String = "",
    @SerialName("canonical_title") val canonicalTitle: String? = null,
    val category: String? = null,
    val quantity: Int? = null,
    val description: String? = null,
    val status: String = "active",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class AdminRequirementVendorData(
    val id: Int = 0,
    @SerialName("shop_name") val shopName: String = "",
    val username: String? = null,
    val mobile: String? = null,
    @SerialName("logo_url") val logoUrl: String? = null,
    @SerialName("requirement_id") val requirementId: Int? = null,
    val title: String? = null,
    @SerialName("canonical_title") val canonicalTitle: String? = null,
    val quantity: Int? = null,
    val description: String? = null,
    val status: String = "active",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class AdminRequirementGroupData(
    @SerialName("title_key") val titleKey: String? = null,
    @SerialName("cluster_key") val clusterKey: String? = null,
    val title: String = "",
    @SerialName("canonical_title") val canonicalTitle: String? = null,
    val category: String? = null,
    val quantity: Int? = null,
    val description: String? = null,
    val count: Int = 0,
    @SerialName("active_count") val activeCount: Int = 0,
    @SerialName("latest_at") val latestAt: String? = null,
    val vendors: List<AdminRequirementVendorData> = emptyList()
)

@Serializable
data class AdminRequirementsResponse(
    val success: Boolean = false,
    val message: String? = null,
    val data: List<AdminRequirementGroupData> = emptyList()
)

@Serializable
data class AdminRequirementResponse(
    val success: Boolean = false,
    val message: String? = null,
    val data: AdminRequirementData? = null
)

@Serializable
data class AdminVendorWriteRequest(
    val shop_name: String,
    val username: String,
    val mobile: String,
    val password: String? = null,
    val location: String? = null,
    val gstin: String? = null,
    val state: String? = null,
    val state_code: String? = null,
    val billing_address: String? = null,
    val contact_person: String? = null
)

@Serializable
data class AdminPushTokenRequest(
    val token: String,
    val platform: String = "ios",
    val environment: String = "sandbox",
    @SerialName("bundle_id") val bundleId: String = "",
    @SerialName("app_version") val appVersion: String = "",
)

class ApiAdminRepository {
    private val client = KtorClient.httpClient
    private val baseUrl = "${KtorClient.getAdminBaseUrl()}api/admin"

    suspend fun login(username: String, password: String): Result<AdminSession> {
        return try {
            val payload = com.mylaptopmarket.network.AppJson.encodeToString(
                LoginRequest(username, password)
            )
            val httpResponse = client.post("$baseUrl/login") {
                contentType(ContentType.Application.Json)
                setBody(payload)
            }
            val text = httpResponse.bodyAsText()
            if (httpResponse.status.value !in 200..299) {
                return Result.failure(
                    Exception(
                        "Login failed (${httpResponse.status.value}). " +
                            "Agar ye error bar-bar aaye to server par /api/admin/login check karein."
                    )
                )
            }
            val response = com.mylaptopmarket.network.AppJson.decodeFromString(
                AdminLoginResponse.serializer(),
                text
            )
            if (response.success && !response.token.isNullOrBlank() && response.admin != null) {
                Result.success(
                    AdminSession(
                        id = response.admin.id,
                        username = response.admin.username,
                        token = response.token
                    )
                )
            } else {
                Result.failure(Exception(response.message ?: "Invalid username or password"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(com.mylaptopmarket.network.friendlyNetworkError(e)))
        }
    }

    suspend fun registerPushToken(token: String, environment: String): Result<Unit> {
        return try {
            val response: AdminMessageResponse = client.post("$baseUrl/push-token") {
                applyAdminAuth(requireToken())
                contentType(ContentType.Application.Json)
                setBody(
                    AdminPushTokenRequest(
                        token = token,
                        platform = if (com.mylaptopmarket.ui.adaptive.isIosPlatform()) "ios" else "android",
                        environment = environment,
                        bundleId = com.mylaptopmarket.util.currentAppBundleId(),
                    )
                )
            }.body()
            if (response.success) Result.success(Unit)
            else Result.failure(Exception(response.message ?: "Could not save push token"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not save push token"))
        }
    }

    suspend fun unregisterPushToken(token: String): Result<Unit> {
        return try {
            val response: AdminMessageResponse = client.post("$baseUrl/push-token/delete") {
                applyAdminAuth(requireToken())
                contentType(ContentType.Application.Json)
                setBody(AdminPushTokenRequest(token = token))
            }.body()
            if (response.success) Result.success(Unit)
            else Result.failure(Exception(response.message ?: "Could not remove push token"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not remove push token"))
        }
    }

    suspend fun dashboard(): Result<AdminDashboardData> {
        return try {
            val response: AdminDashboardResponse = authedGet("dashboard").body()
            if (response.success && response.data != null) Result.success(response.data)
            else Result.failure(Exception(response.message ?: "Could not load dashboard"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load dashboard"))
        }
    }

    suspend fun vendors(filter: String = "all"): Result<List<AdminVendorData>> {
        return try {
            val response: AdminVendorsResponse = authedGet(
                "vendors",
                extraParams = if (filter == "all") emptyMap() else mapOf("filter" to filter)
            ).body()
            if (response.success) Result.success(response.data)
            else Result.failure(Exception(response.message ?: "Could not load vendors"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load vendors"))
        }
    }

    suspend fun products(): Result<List<AdminProductData>> {
        return try {
            val response: AdminProductsResponse = authedGet("products").body()
            if (response.success) Result.success(response.data)
            else Result.failure(Exception(response.message ?: "Could not load products"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load products"))
        }
    }

    suspend fun setStockDate(id: Int, stockDate: String): Result<String> {
        return try {
            val token = requireToken()
            val response: AdminMessageResponse = client.post("$baseUrl/products/$id/stock-date") {
                applyAdminAuth(token)
                contentType(ContentType.Application.Json)
                setBody(StockDateRequest(stockDate))
            }.body()
            if (response.success) Result.success(response.message ?: "Stock date updated")
            else Result.failure(Exception(response.message ?: "Could not update the date"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not update the date"))
        }
    }

    suspend fun deleteProduct(id: Int, reason: String = "", notify: Boolean = false): Result<String> {
        return productAction("products/$id/delete", """{"reason":${jsonString(reason)},"notify":$notify}""", "Could not delete product")
    }

    suspend fun hideProduct(id: Int, reason: String = "", notify: Boolean = false): Result<String> {
        return productAction("products/$id/hide", """{"reason":${jsonString(reason)},"notify":$notify}""", "Could not hide product")
    }

    suspend fun restoreProduct(id: Int, notify: Boolean = false): Result<String> {
        return productAction("products/$id/restore", """{"notify":$notify}""", "Could not restore product")
    }

    suspend fun productDetail(id: Int): Result<AdminProductDetail> {
        return try {
            val response: AdminProductDetailResponse = authedGet("products/$id").body()
            val data = response.data
            if (response.success && data != null) Result.success(data)
            else Result.failure(Exception(response.message ?: "Could not load listing"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load listing"))
        }
    }

    suspend fun updateProduct(id: Int, request: AdminProductUpdateRequest): Result<String> {
        return try {
            val token = requireToken()
            val response: AdminMessageResponse = client.post("$baseUrl/products/$id") {
                applyAdminAuth(token)
                contentType(ContentType.Application.Json)
                setBody(request)
            }.body()
            if (response.success) Result.success(response.message ?: "Listing updated")
            else Result.failure(Exception(response.message ?: "Could not update listing"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not update listing"))
        }
    }

    suspend fun officialDealers(query: String = ""): Result<List<AdminVendorData>> {
        return try {
            val response: AdminVendorsResponse = authedGet(
                "official/dealers",
                extraParams = if (query.isBlank()) emptyMap() else mapOf("q" to query)
            ).body()
            if (response.success) Result.success(response.data)
            else Result.failure(Exception(response.message ?: "Could not search dealers"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not search dealers"))
        }
    }

    suspend fun sendOfficialMessage(
        audience: String,
        dealerIds: List<Int>,
        title: String,
        body: String,
        bodyHi: String,
        confirmBroadcast: Boolean,
        sendPush: Boolean,
        allowReplies: Boolean,
        action: String = "send",
        imageUrl: String = "",
        pdfUrl: String = ""
    ): Result<String> {
        val payload = """{"action":"$action","audience":"$audience","dealer_ids":[${dealerIds.joinToString(",")}],"title":${jsonString(title)},"body_en":${jsonString(body)},"body_hi":${jsonString(bodyHi)},"confirm_broadcast":$confirmBroadcast,"send_push":$sendPush,"allow_replies":$allowReplies,"image_url":${jsonString(imageUrl)},"pdf_url":${jsonString(pdfUrl)}}"""
        return productAction("official/send", payload, "Could not send official message")
    }

    suspend fun officialTemplates(): Result<List<OfficialTemplateData>> {
        return try {
            val response: OfficialTemplatesResponse = authedGet("official/templates").body()
            if (response.success) Result.success(response.data)
            else Result.failure(Exception("Could not load templates"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load templates"))
        }
    }

    suspend fun shorts(): Result<List<AdminShortData>> {
        return try {
            val response: AdminShortsResponse = authedGet("shorts").body()
            if (response.success) Result.success(response.data)
            else Result.failure(Exception("Could not load Shorts"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load Shorts"))
        }
    }

    suspend fun hideShort(id: String, reason: String = ""): Result<String> {
        return productAction("shorts/$id/hide", """{"notify":false,"reason":${jsonString(reason)}}""", "Could not hide Short")
    }

    suspend fun restoreShort(id: String): Result<String> {
        return productAction("shorts/$id/restore", """{"notify":false}""", "Could not restore Short")
    }

    suspend fun dailySummaryConfig(): Result<AdminDailySummaryConfig> {
        return try {
            val response: AdminDailySummaryResponse = authedGet("daily-summary").body()
            Result.success(response.config)
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load daily summary schedule"))
        }
    }

    suspend fun saveDailySummaryConfig(config: AdminDailySummaryConfig): Result<AdminDailySummaryConfig> {
        return try {
            val payload = """{"enabled":${config.enabled},"hour_ist":${config.hourIst}}"""
            val response: AdminDailySummaryResponse = authedPostBody("daily-summary", payload).body()
            if (response.success) Result.success(response.config)
            else Result.failure(Exception(response.message ?: "Could not save daily summary schedule"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not save daily summary schedule"))
        }
    }

    suspend fun officialInbox(): Result<List<OfficialConversationData>> {
        return try {
            val response: OfficialInboxResponse = authedGet("official/inbox").body()
            if (response.success) Result.success(response.data)
            else Result.failure(Exception("Could not load official inbox"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load official inbox"))
        }
    }

    suspend fun officialThread(dealerId: Int): Result<List<AdminChatMessageData>> {
        return try {
            val response: OfficialThreadResponse = authedGet("official/inbox/$dealerId").body()
            if (response.success) Result.success(response.data)
            else Result.failure(Exception("Could not load conversation"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load conversation"))
        }
    }

    suspend fun officialReply(dealerId: Int, message: String, clientMessageId: String): Result<String> {
        return productAction(
            "official/inbox/$dealerId",
            """{"message":${jsonString(message)},"client_message_id":${jsonString(clientMessageId)}}""",
            "Could not send message",
        )
    }

    suspend fun engagementConfig(): Result<AdminEngagementConfig> {
        return try {
            val response: AdminEngagementResponse = authedGet("engagement").body()
            if (response.success) Result.success(response.config)
            else Result.failure(Exception(response.message ?: "Could not load engagement settings"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load engagement settings"))
        }
    }

    suspend fun saveEngagementConfig(config: AdminEngagementConfig): Result<AdminEngagementConfig> {
        return try {
            val payload = com.mylaptopmarket.network.AppJson.encodeToString(AdminEngagementConfig.serializer(), config)
            val response: AdminEngagementResponse = authedPostBody("engagement", payload).body()
            if (response.success) Result.success(response.config)
            else Result.failure(Exception(response.message ?: "Could not save engagement settings"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not save engagement settings"))
        }
    }

    suspend fun officialCampaigns(status: String = ""): Result<List<OfficialCampaignData>> {
        return try {
            val response: OfficialCampaignsResponse = authedGet(
                "official/campaigns",
                extraParams = if (status.isBlank()) emptyMap() else mapOf("status" to status)
            ).body()
            if (response.success) Result.success(response.data)
            else Result.failure(Exception("Could not load official messages"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load official messages"))
        }
    }

    suspend fun hideRequirement(id: Int, notify: Boolean = false): Result<String> {
        return productAction("requirements/$id/hide", """{"notify":$notify}""", "Could not hide requirement")
    }

    suspend fun restoreRequirement(id: Int, notify: Boolean = false): Result<String> {
        return productAction("requirements/$id/restore", """{"notify":$notify}""", "Could not restore requirement")
    }

    suspend fun deleteRequirement(id: Int, reason: String = "", notify: Boolean = false): Result<String> {
        return productAction("requirements/$id/delete", """{"reason":${jsonString(reason)},"notify":$notify}""", "Could not delete requirement")
    }

    private fun jsonString(value: String): String {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    }

    private suspend fun productAction(path: String, payload: String, fallback: String): Result<String> {
        return try {
            val response: AdminMessageResponse = authedPostBody(path, payload).body()
            if (response.success) Result.success(response.message ?: "Done")
            else Result.failure(Exception(response.message ?: fallback))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, fallback))
        }
    }

    suspend fun currentAnnouncement(forVendorApp: Boolean = false): Result<String> {
        return try {
            val root = if (forVendorApp) KtorClient.getBaseUrl() else KtorClient.getAdminBaseUrl()
            val response: AnnouncementResponse = client.get("${root}api/announcement").body()
            if (response.success) Result.success(response.data?.text.orEmpty())
            else Result.failure(Exception(response.message ?: "Could not load notification"))
        } catch (e: Exception) {
            Result.failure(Exception(com.mylaptopmarket.network.friendlyNetworkError(e)))
        }
    }

    suspend fun saveAnnouncement(message: String): Result<String> {
        return try {
            val token = requireToken()
            val response: AnnouncementResponse = client.post("$baseUrl/announcement") {
                applyAdminAuth(token)
                contentType(ContentType.Application.Json)
                setBody(AdminWarnRequest(message))
            }.body()
            if (response.success) Result.success(response.message ?: "Notification sent")
            else Result.failure(Exception(response.message ?: "Could not send notification"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not send notification"))
        }
    }

    suspend fun warnVendor(id: Int, message: String): Result<String> {
        return try {
            val token = requireToken()
            val response: AdminMessageResponse = client.post("$baseUrl/vendors/$id/warn") {
                applyAdminAuth(token)
                contentType(ContentType.Application.Json)
                setBody(AdminWarnRequest(message))
            }.body()
            if (response.success) Result.success(response.message ?: "Warning sent")
            else Result.failure(Exception(response.message ?: "Could not send warning"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not send warning"))
        }
    }

    suspend fun requirements(filter: String = "all"): Result<List<AdminRequirementGroupData>> {
        return try {
            val response: AdminRequirementsResponse = authedGet(
                "requirements",
                extraParams = if (filter == "all") emptyMap() else mapOf("filter" to filter)
            ).body()
            if (response.success) Result.success(response.data)
            else Result.failure(Exception(response.message ?: "Could not load requirements"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load requirements"))
        }
    }

    suspend fun requirement(id: Int): Result<AdminRequirementData> {
        return try {
            val response: AdminRequirementResponse = authedGet("requirements/$id").body()
            if (response.success && response.data != null) Result.success(response.data)
            else Result.failure(Exception(response.message ?: "Requirement not found"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load requirement"))
        }
    }

    suspend fun closeRequirement(id: Int): Result<String> {
        return try {
            val response: AdminMessageResponse = authedPost("requirements/$id/close").body()
            if (response.success) Result.success(response.message ?: "Requirement closed")
            else Result.failure(Exception(response.message ?: "Could not close requirement"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not close requirement"))
        }
    }

    suspend fun vendor(id: Int): Result<AdminVendorData> {
        return try {
            val response: AdminVendorResponse = authedGet("vendors/$id").body()
            if (response.success && response.data != null) Result.success(response.data)
            else Result.failure(Exception(response.message ?: "Vendor not found"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load vendor"))
        }
    }

    suspend fun saveVendor(id: Int?, request: AdminVendorWriteRequest): Result<AdminVendorData> {
        return try {
            val path = if (id == null) "vendors" else "vendors/$id"
            val token = requireToken()
            val response: AdminVendorResponse = client.post("$baseUrl/$path") {
                applyAdminAuth(token)
                contentType(ContentType.Application.Json)
                setBody(request)
            }.body()
            if (response.success && response.data != null) Result.success(response.data)
            else Result.failure(Exception(response.message ?: "Could not save vendor"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not save vendor"))
        }
    }

    suspend fun activateVendor(id: Int): Result<String> = vendorAction("vendors/$id/activate")
    suspend fun deactivateVendor(id: Int): Result<String> = vendorAction("vendors/$id/deactivate")
    suspend fun deleteVendor(id: Int): Result<String> = vendorAction("vendors/$id/delete")

    suspend fun chats(): Result<List<AdminChatThreadData>> {
        return try {
            val response: AdminChatThreadsResponse = authedGet("chats").body()
            if (response.success) Result.success(response.data)
            else Result.failure(Exception(response.message ?: "Could not load chats"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load chats"))
        }
    }

    suspend fun chat(leftId: Int, rightId: Int): Result<List<AdminChatMessageData>> {
        return try {
            val response: AdminChatMessagesResponse = authedGet("chats/$leftId/$rightId").body()
            if (response.success) Result.success(response.data)
            else Result.failure(Exception(response.message ?: "Could not load chat"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load chat"))
        }
    }

    suspend fun inquiries(): Result<Pair<List<AdminInquiryData>, Int>> {
        return try {
            val response: AdminInquiriesResponse = authedGet("inquiries").body()
            if (response.success) Result.success(response.data to response.newCount)
            else Result.failure(Exception(response.message ?: "Could not load inquiries"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load inquiries"))
        }
    }

    suspend fun inquiry(id: Int): Result<AdminInquiryData> {
        return try {
            val response: AdminInquiryResponse = authedGet("inquiries/$id").body()
            if (response.success && response.data != null) Result.success(response.data)
            else Result.failure(Exception(response.message ?: "Inquiry not found"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load inquiry"))
        }
    }

    suspend fun deleteInquiry(id: Int): Result<String> {
        return try {
            val response: AdminMessageResponse = authedPost("inquiries/$id/delete").body()
            if (response.success) Result.success(response.message ?: "Inquiry deleted")
            else Result.failure(Exception(response.message ?: "Could not delete inquiry"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not delete inquiry"))
        }
    }

    suspend fun invoices(): Result<List<AdminInvoiceData>> {
        return try {
            val response: AdminInvoicesResponse = authedGet("invoices").body()
            if (response.success) Result.success(response.data)
            else Result.failure(Exception(response.message ?: "Could not load invoices"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load invoices"))
        }
    }

    suspend fun invoice(id: Int): Result<AdminInvoiceData> {
        return try {
            val response: AdminInvoiceResponse = authedGet("invoices/$id").body()
            if (response.success && response.data != null) Result.success(response.data)
            else Result.failure(Exception(response.message ?: "Invoice not found"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load invoice"))
        }
    }

    suspend fun appUpdateConfig(): Result<com.mylaptopmarket.repository.AppUpdateConfigDto> {
        return try {
            val response: AppUpdateConfigResponse = authedGet("app-update").body()
            val data = response.data
            if (response.success && data != null) Result.success(data)
            else Result.failure(Exception(response.message ?: "Could not load app update settings"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load app update settings"))
        }
    }

    suspend fun saveAppUpdateConfig(config: AppUpdateConfigDto): Result<AppUpdateConfigDto> {
        return try {
            val response: AppUpdateConfigResponse = authedPostBody(
                "app-update",
                com.mylaptopmarket.network.AppJson.encodeToString(AppUpdateConfigDto.serializer(), config),
            ).body()
            val data = response.data
            if (response.success && data != null) Result.success(data)
            else Result.failure(Exception(response.message ?: "Could not save app update settings"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not save app update settings"))
        }
    }

    suspend fun notifyAppUpdate(dryRun: Boolean, confirmSend: Boolean, allowProduction: Boolean): Result<String> {
        return try {
            val payload = """{"dry_run":$dryRun,"confirm_send":$confirmSend,"allow_production":$allowProduction}"""
            val http = authedPostBody("app-update/notify", payload)
            val text = http.bodyAsText()
            val response = com.mylaptopmarket.network.AppJson.decodeFromString(AdminMessageResponse.serializer(), text)
            if (response.success) Result.success(response.message ?: "Done")
            else Result.failure(Exception(response.message ?: "Could not send update notification"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not send update notification"))
        }
    }

    fun invoiceHtmlUrl(id: Int): String {
        val token = AdminSessionManager.currentSession.value?.token.orEmpty()
        return "$baseUrl/invoices/$id/html?token=$token"
    }

    private suspend fun vendorAction(path: String): Result<String> {
        return try {
            val response: AdminMessageResponse = authedPost(path).body()
            if (response.success) Result.success(response.message ?: "Done")
            else Result.failure(Exception(response.message ?: "Action failed"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Action failed"))
        }
    }

    private suspend fun authedGet(
        path: String,
        extraParams: Map<String, String> = emptyMap()
    ): HttpResponse {
        val token = requireToken()
        return client.get("$baseUrl/$path") {
            applyAdminAuth(token)
            extraParams.forEach { (key, value) -> parameter(key, value) }
        }
    }

    private suspend fun authedPost(path: String): HttpResponse {
        val token = requireToken()
        return client.post("$baseUrl/$path") {
            applyAdminAuth(token)
        }
    }

    private suspend fun authedPostBody(path: String, payload: String): HttpResponse {
        val token = requireToken()
        return client.post("$baseUrl/$path") {
            applyAdminAuth(token)
            contentType(ContentType.Application.Json)
            setBody(payload)
        }
    }

    private fun HttpRequestBuilder.applyAdminAuth(token: String) {
        // CWP/Apache often strips Authorization; send the token three ways.
        header(HttpHeaders.Authorization, "Bearer $token")
        header("X-Admin-Token", token)
        parameter("token", token)
    }

    private fun requireToken(): String {
        return AdminSessionManager.currentSession.value?.token
            ?: throw UnauthorizedAdminException()
    }

    private fun authOrNetworkError(e: Exception, fallback: String): Exception {
        if (e is UnauthorizedAdminException) {
            AdminSessionManager.logout()
            return Exception("Please login again")
        }
        return Exception(e.message ?: fallback)
    }

    suspend fun analytics(range: String, start: String = "", end: String = ""): Result<AdminAnalyticsResponse> {
        return try {
            val response: AdminAnalyticsResponse = authedGet(
                "analytics",
                mapOf("range" to range, "start" to start, "end" to end),
            ).body()
            if (response.success) Result.success(response)
            else Result.failure(Exception(response.message ?: "Could not load analytics"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load analytics"))
        }
    }

    suspend fun suggestDealers(query: String): Result<AdminDealerSuggestResponse> {
        return try {
            val response: AdminDealerSuggestResponse = authedGet("dealers/suggest", mapOf("q" to query, "limit" to "600")).body()
            if (response.success) Result.success(response)
            else Result.failure(Exception("Could not search dealers"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not search dealers"))
        }
    }

    suspend fun dealerPlaces(): Result<AdminDealerPlacesResponse> {
        return try {
            val response: AdminDealerPlacesResponse = authedGet("dealers/places").body()
            if (response.success) Result.success(response)
            else Result.failure(Exception("Could not load cities and states"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load cities and states"))
        }
    }

    suspend fun dealers(
        tab: String,
        query: String = "",
        page: Int = 1,
        size: Int = 50,
        city: String = "",
        state: String = "",
        sort: String = "newest",
        start: String = "",
        end: String = "",
    ): Result<AdminDealersResponse> {
        return try {
            val response: AdminDealersResponse = authedGet(
                "dealers",
                mapOf(
                    "tab" to tab,
                    "q" to query,
                    "page" to page.toString(),
                    "size" to size.toString(),
                    "city" to city,
                    "state" to state,
                    "sort" to sort,
                    "range" to if (start.isNotBlank() || end.isNotBlank()) "custom" else "",
                    "start" to start,
                    "end" to end,
                    "date_field" to "created_at",
                ),
            ).body()
            if (response.success) Result.success(response)
            else Result.failure(Exception("Could not load dealers"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load dealers"))
        }
    }

    suspend fun dealerProfile(id: Int): Result<AdminDealerProfileResponse> {
        return try {
            val response: AdminDealerProfileResponse = authedGet("dealers/$id").body()
            if (response.success) Result.success(response)
            else Result.failure(Exception(response.message ?: "Dealer not found"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load dealer"))
        }
    }

    suspend fun updateDealerProfile(
        id: Int,
        fields: Map<String, String>,
        confirm: Boolean,
        adminPassword: String = "",
        reason: String = "",
        preview: Boolean = false,
    ): Result<AdminDealerProfileResponse> {
        return try {
            val parts = fields.entries.joinToString(",") { "${jsonString(it.key)}:${jsonString(it.value)}" }
            val payload = "{$parts,\"confirm\":$confirm,\"preview\":$preview,\"admin_password\":${jsonString(adminPassword)},\"reason\":${jsonString(reason)}}"
            val response: AdminDealerProfileResponse = authedPostBody("dealers/$id", payload).body()
            if (response.success || preview) Result.success(response)
            else Result.failure(Exception(response.message ?: "Could not update dealer"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not update dealer"))
        }
    }

    suspend fun setDealerPassword(id: Int, password: String, adminPassword: String, reason: String = ""): Result<String> {
        return dealerJsonAction(
            "dealers/$id/password",
            """{"password":${jsonString(password)},"admin_password":${jsonString(adminPassword)},"reason":${jsonString(reason)},"confirm":true}""",
            "Could not update password",
        )
    }

    suspend fun sendDealerPasswordReset(id: Int): Result<String> =
        dealerJsonAction("dealers/$id/password-reset", "{}", "Could not send password reset")

    suspend fun dealerGstAction(id: Int, action: String, gstin: String = "", reason: String = ""): Result<String> =
        dealerJsonAction(
            "dealers/$id/gst",
            """{"action":${jsonString(action)},"gstin":${jsonString(gstin)},"reason":${jsonString(reason)}}""",
            "Could not update GST",
        )

    suspend fun dealerAccountAction(
        id: Int,
        action: String,
        reason: String = "",
        adminPassword: String = "",
        confirmText: String = "",
    ): Result<String> = dealerJsonAction(
        "dealers/$id/account",
        """{"action":${jsonString(action)},"reason":${jsonString(reason)},"admin_password":${jsonString(adminPassword)},"confirm":true,"confirm_text":${jsonString(confirmText)}}""",
        "Could not update account",
    )

    suspend fun saveDealerNote(id: Int, note: String): Result<String> =
        dealerJsonAction("dealers/$id/notes", """{"note":${jsonString(note)}}""", "Could not save note")

    private suspend fun dealerJsonAction(path: String, payload: String, fallback: String): Result<String> {
        return try {
            val response: AdminMessageResponse = authedPostBody(path, payload).body()
            if (response.success) Result.success(response.message ?: "Done")
            else Result.failure(Exception(response.message ?: fallback))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, fallback))
        }
    }

    suspend fun approveDealer(id: Int): Result<String> = vendorAction("dealers/$id/approve")

    suspend fun rejectDealer(id: Int, reason: String): Result<String> {
        return try {
            val response: AdminMessageResponse = authedPostBody("dealers/$id/reject", """{"reason":${jsonString(reason)}}""").body()
            if (response.success) Result.success(response.message ?: "Rejected")
            else Result.failure(Exception(response.message ?: "Could not reject"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not reject"))
        }
    }

    suspend fun requestDealerInfo(id: Int, instructions: String): Result<String> {
        return try {
            val response: AdminMessageResponse = authedPostBody("dealers/$id/request-info", """{"instructions":${jsonString(instructions)}}""").body()
            if (response.success) Result.success(response.message ?: "Requested")
            else Result.failure(Exception(response.message ?: "Could not request information"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not request information"))
        }
    }

    suspend fun searchAdmin(query: String): Result<String> {
        return try {
            authedGet("search", mapOf("q" to query)).bodyAsText().let { Result.success(it) }
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Search failed"))
        }
    }

    suspend fun notificationPrefs(): Result<AdminNotifyPrefs> {
        return try {
            val response: AdminNotifyPrefsResponse = authedGet("notification-prefs").body()
            Result.success(response.prefs)
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load notification settings"))
        }
    }

    suspend fun saveNotificationPrefs(prefs: AdminNotifyPrefs): Result<AdminNotifyPrefs> {
        return try {
            val payload = com.mylaptopmarket.network.AppJson.encodeToString(AdminNotifyPrefs.serializer(), prefs)
            val response: AdminNotifyPrefsResponse = authedPostBody("notification-prefs", payload).body()
            Result.success(response.prefs)
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not save notification settings"))
        }
    }

    suspend fun auditLog(): Result<List<AdminAuditEvent>> {
        return try {
            val response: AdminAuditResponse = authedGet("audit").body()
            Result.success(response.events)
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load audit log"))
        }
    }

    suspend fun gstQueue(): Result<AdminGstQueueResponse> {
        return try {
            Result.success(authedGet("gst").body())
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load GST queue"))
        }
    }

    suspend fun campaignList(status: String = ""): Result<List<OfficialCampaignData>> {
        return try {
            val response: OfficialCampaignsResponse = authedGet(
                "campaigns",
                extraParams = if (status.isBlank()) emptyMap() else mapOf("status" to status),
            ).body()
            if (response.success) Result.success(response.data)
            else Result.failure(Exception("Could not load campaigns"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not load campaigns"))
        }
    }

    suspend fun previewCampaign(payload: String): Result<AdminCampaignPreview> {
        return try {
            val response: AdminCampaignPreview = authedPostBody("campaigns/preview", payload).body()
            if (response.success) Result.success(response)
            else Result.failure(Exception(response.message ?: "Could not preview campaign"))
        } catch (e: Exception) {
            Result.failure(authOrNetworkError(e, "Could not preview campaign"))
        }
    }

    suspend fun saveCampaign(payload: String): Result<String> {
        return productAction("campaigns/save", payload, "Could not save campaign")
    }

    suspend fun cancelCampaign(id: String): Result<String> {
        return productAction("campaigns/$id/cancel", "{}", "Could not cancel campaign")
    }

    suspend fun duplicateCampaign(id: String): Result<String> {
        return productAction("campaigns/$id/duplicate", "{}", "Could not duplicate campaign")
    }

}

@Serializable
data class AdminAnalyticsCards(
    @SerialName("total_dealers") val totalDealers: Int = 0,
    @SerialName("active_accounts") val activeAccounts: Int = 0,
    @SerialName("inactive_accounts") val inactiveAccounts: Int = 0,
    @SerialName("pending_approvals") val pendingApprovals: Int = 0,
    @SerialName("gst_verified") val gstVerified: Int = 0,
    @SerialName("pending_verifications") val pendingVerifications: Int = 0,
    @SerialName("total_stock") val totalStock: Int = 0,
    @SerialName("active_requirements") val activeRequirements: Int = 0,
    @SerialName("total_shorts") val totalShorts: Int = 0,
    @SerialName("unread_support") val unreadSupport: Int = 0,
    @SerialName("reported_listings") val reportedListings: Int? = 0,
    @SerialName("total_invoices") val totalInvoices: Int = 0,
    @SerialName("recently_active_7d") val recentlyActive: Int? = 0,
    @SerialName("new_registrations_today") val newRegistrationsToday: Int? = 0,
    @SerialName("pending_corrections") val pendingCorrections: Int = 0,
    @SerialName("active_stock") val activeStock: Int = 0,
)

@Serializable
data class AdminOverallStats(
    @SerialName("total_dealers") val totalDealers: Int? = null,
    @SerialName("enabled_accounts") val enabledAccounts: Int? = null,
    @SerialName("disabled_accounts") val disabledAccounts: Int? = null,
    @SerialName("pending_approvals") val pendingApprovals: Int? = null,
    @SerialName("gst_verified") val gstVerified: Int? = null,
    @SerialName("active_stock") val activeStock: Int? = null,
)

@Serializable
data class AdminPeriodStats(
    @SerialName("new_registrations") val newRegistrations: Int? = null,
    @SerialName("unique_active_users") val uniqueActiveUsers: Int? = null,
    @SerialName("users_logged_in") val usersLoggedIn: Int? = null,
    @SerialName("dealers_approved") val dealersApproved: Int? = null,
    @SerialName("dealers_rejected") val dealersRejected: Int? = null,
    @SerialName("gst_submissions") val gstSubmissions: Int? = null,
    @SerialName("gst_approvals") val gstApprovals: Int? = null,
    @SerialName("new_stock") val newStock: Int? = null,
    @SerialName("stock_changed") val stockChanged: Int? = null,
    @SerialName("new_requirements") val newRequirements: Int? = null,
    @SerialName("shorts_uploaded") val shortsUploaded: Int? = null,
    @SerialName("messages_sent") val messagesSent: Int? = null,
    @SerialName("support_started") val supportStarted: Int? = null,
    @SerialName("warnings_issued") val warningsIssued: Int? = null,
    @SerialName("campaigns_sent") val campaignsSent: Int? = null,
    val preset: String = "",
)

@Serializable
data class AdminDelta(
    val previous: Int? = null,
    val change: Int? = null,
    val percent: Double? = null,
)

@Serializable
data class AdminComparisons(
    @SerialName("new_registrations") val newRegistrations: AdminDelta? = null,
    @SerialName("new_stock") val newStock: AdminDelta? = null,
    @SerialName("new_requirements") val newRequirements: AdminDelta? = null,
    @SerialName("messages_sent") val messagesSent: AdminDelta? = null,
)

@Serializable
data class AdminChartPoint(
    val date: String = "",
    val count: Int = 0,
)

@Serializable
data class AdminChartSeries(
    val available: Boolean = false,
    val points: List<AdminChartPoint> = emptyList(),
)

@Serializable
data class AdminCharts(
    val registrations: AdminChartSeries = AdminChartSeries(),
    val stock: AdminChartSeries = AdminChartSeries(),
    val requirements: AdminChartSeries = AdminChartSeries(),
)

@Serializable
data class AdminDealerCard(
    val id: Int = 0,
    @SerialName("shop_name") val shopName: String = "",
    val username: String = "",
    @SerialName("contact_person") val contactPerson: String = "",
    val mobile: String = "",
    val email: String = "",
    val location: String = "",
    val state: String = "",
    val gstin: String = "",
    @SerialName("gst_verified") val gstVerified: Boolean = false,
    @SerialName("logo_url") val logoUrl: String = "",
    @SerialName("shop_photo_url") val shopPhotoUrl: String = "",
    @SerialName("billing_address") val billingAddress: String = "",
    val status: Int = 0,
    @SerialName("application_status") val applicationStatus: String = "",
    @SerialName("created_label") val createdLabel: String = "",
    @SerialName("alt_mobile") val altMobile: String = "",
    val whatsapp: String = "",
    @SerialName("app_language") val appLanguage: String = "",
    val description: String = "",
    @SerialName("business_type") val businessType: String = "",
    @SerialName("pin_code") val pinCode: String = "",
    val website: String = "",
    val categories: String = "",
    @SerialName("social_links") val socialLinks: String = "",
    @SerialName("shop_photo") val shopPhoto: String = "",
    @SerialName("gst_legal_name") val gstLegalName: String = "",
    @SerialName("gst_status") val gstStatus: String = "",
    @SerialName("gst_verified_at") val gstVerifiedAt: String = "",
    @SerialName("gst_rejection_reason") val gstRejectionReason: String = "",
    @SerialName("gst_pending") val gstPending: Boolean = false,
    @SerialName("gst_verification_state") val gstVerificationState: String = "",
    @SerialName("last_login_label") val lastLoginLabel: String = "",
    @SerialName("last_active_label") val lastActiveLabel: String = "",
    @SerialName("display_name") val displayName: String = "",
    @SerialName("subscription_status") val subscriptionStatus: String = "",
    @SerialName("subscription_end") val subscriptionEnd: String = "",
    @SerialName("account_status") val accountStatus: String = "",
    @SerialName("suspension_status") val suspensionStatus: String = "",
    @SerialName("app_version") val appVersion: String = "",
    @SerialName("operating_system") val operatingSystem: String = "",
    @SerialName("notification_registered") val notificationRegistered: Boolean = false,
    @SerialName("state_code") val stateCode: String = "",
    @SerialName("password_plain") val passwordPlain: String = "",
    @SerialName("password_available") val passwordAvailable: Boolean = false,
    val raw: Map<String, String> = emptyMap(),
)

@Serializable
data class AdminDealerSuggestItem(
    val id: Int = 0,
    @SerialName("shop_name") val shopName: String = "",
    val username: String = "",
    @SerialName("contact_person") val contactPerson: String = "",
    val mobile: String = "",
    val email: String = "",
    val location: String = "",
    val state: String = "",
    val gstin: String = "",
    @SerialName("gst_verified") val gstVerified: Int = 0,
    val status: Int = 0,
    @SerialName("application_status") val applicationStatus: String = "",
    val logo: String = "",
)

@Serializable
data class AdminDealerSuggestResponse(
    val success: Boolean = false,
    val dealers: List<AdminDealerSuggestItem> = emptyList(),
    val total: Int = 0,
)

@Serializable
data class AdminDealerPlaceState(
    val state: String = "",
    val cities: List<String> = emptyList(),
)

@Serializable
data class AdminDealerPlacesResponse(
    val success: Boolean = false,
    val states: List<AdminDealerPlaceState> = emptyList(),
)

@Serializable
data class AdminDealerRecordItem(
    val id: String = "",
    val title: String = "",
    val status: String = "",
    val extra: String = "",
    val label: String = "",
    val at: String = "",
    val body: String = "",
    @SerialName("admin_username") val adminUsername: String = "",
    val action: String = "",
    @SerialName("created_label") val createdLabel: String = "",
)

@Serializable
data class AdminDealerRecords(
    val products: List<AdminDealerRecordItem> = emptyList(),
    val requirements: List<AdminDealerRecordItem> = emptyList(),
    val shorts: List<AdminDealerRecordItem> = emptyList(),
    val invoices: List<AdminDealerRecordItem> = emptyList(),
    val warnings: List<AdminDealerRecordItem> = emptyList(),
    val corrections: List<AdminDealerRecordItem> = emptyList(),
    val timeline: List<AdminDealerRecordItem> = emptyList(),
    val official: List<AdminDealerRecordItem> = emptyList(),
    val notes: List<AdminDealerRecordItem> = emptyList(),
    val history: List<AdminDealerRecordItem> = emptyList(),
)

@Serializable
data class AdminAnalyticsResponse(
    val success: Boolean = false,
    val message: String? = null,
    val cards: AdminAnalyticsCards = AdminAnalyticsCards(),
    val overall: AdminOverallStats = AdminOverallStats(),
    val period: AdminPeriodStats = AdminPeriodStats(),
    val comparisons: AdminComparisons = AdminComparisons(),
    val charts: AdminCharts = AdminCharts(),
    @SerialName("updated_at") val updatedAt: String = "",
    @SerialName("pending_dealers") val pendingDealers: List<AdminDealerCard> = emptyList(),
    @SerialName("recently_active_dealers") val recentlyActiveDealers: List<AdminDealerCard> = emptyList(),
)

@Serializable
data class AdminDealerFilterCounts(
    val all: Int = 0,
    val pending: Int = 0,
    val approved: Int = 0,
    val rejected: Int = 0,
    val suspended: Int = 0,
    @SerialName("gst_verified") val gstVerified: Int = 0,
    @SerialName("gst_unverified") val gstUnverified: Int = 0,
    @SerialName("recently_active") val recentlyActive: Int = 0,
    val inactive: Int = 0,
    val android: Int = 0,
    val ios: Int = 0,
)

@Serializable
data class AdminDealersResponse(
    val success: Boolean = false,
    val dealers: List<AdminDealerCard> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val size: Int = 50,
    val pages: Int = 1,
    val counts: AdminDealerFilterCounts = AdminDealerFilterCounts(),
)

@Serializable
data class AdminDealerProfileResponse(
    val success: Boolean = false,
    val message: String? = null,
    val dealer: AdminDealerCard? = null,
    val records: AdminDealerRecords = AdminDealerRecords(),
    val notes: List<AdminDealerRecordItem> = emptyList(),
)

@Serializable
data class AdminNotifyPrefs(
    @SerialName("new_registration") val newRegistration: Boolean = true,
    @SerialName("pending_approval_reminders") val pendingApprovalReminders: Boolean = true,
    @SerialName("gst_verification") val gstVerification: Boolean = true,
    @SerialName("support_messages") val supportMessages: Boolean = true,
    @SerialName("reported_products") val reportedProducts: Boolean = true,
    @SerialName("correction_submissions") val correctionSubmissions: Boolean = true,
    @SerialName("new_stock") val newStock: Boolean = false,
    @SerialName("new_requirements") val newRequirements: Boolean = false,
    @SerialName("new_shorts") val newShorts: Boolean = false,
    @SerialName("daily_summary") val dailySummary: Boolean = true,
    @SerialName("security_alerts") val securityAlerts: Boolean = true,
    @SerialName("quiet_hours_enabled") val quietHoursEnabled: Boolean = false,
)

@Serializable
data class AdminNotifyPrefsResponse(val success: Boolean = false, val prefs: AdminNotifyPrefs = AdminNotifyPrefs())

@Serializable
data class AdminAuditEvent(
    val id: String = "",
    val action: String = "",
    val target: String = "",
    @SerialName("target_id") val targetId: String = "",
    val admin: String = "",
    @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class AdminAuditResponse(val success: Boolean = false, val events: List<AdminAuditEvent> = emptyList())

@Serializable
data class AdminGstQueueResponse(
    val success: Boolean = false,
    val pending: List<AdminDealerCard> = emptyList(),
    val verified: List<AdminDealerCard> = emptyList(),
    @SerialName("needs_review") val needsReview: List<AdminDealerCard> = emptyList(),
    val invalid: List<AdminDealerCard> = emptyList(),
    val unavailable: List<AdminDealerCard> = emptyList(),
    val unresolved: List<AdminDealerCard> = emptyList(),
)

@Serializable
data class OfficialTemplateData(
    val id: String = "",
    val title: String = "",
    @SerialName("body_en") val bodyEn: String = "",
    @SerialName("body_hi") val bodyHi: String = "",
)

@Serializable
data class OfficialTemplatesResponse(val success: Boolean = false, val data: List<OfficialTemplateData> = emptyList())

@Serializable
data class OfficialThreadResponse(
    val success: Boolean = false,
    val data: List<AdminChatMessageData> = emptyList(),
    @SerialName("dealer_id") val dealerId: Int = 0,
)

@Serializable
data class AdminEngagementConfig(
    val enabled: Boolean = true,
    @SerialName("hour_ist") val hourIst: Int = 19,
    val timezone: String = "Asia/Kolkata",
    @SerialName("missing_stock") val missingStock: Boolean = true,
    @SerialName("missing_requirement") val missingRequirement: Boolean = true,
    @SerialName("inactive_users") val inactiveUsers: Boolean = true,
    @SerialName("daily_limit") val dailyLimit: Int = 1,
    @SerialName("title_en") val titleEn: String = "My Laptop Market",
    @SerialName("body_en") val bodyEn: String = "",
    @SerialName("body_hi") val bodyHi: String = "",
    @SerialName("production_enabled") val productionEnabled: Boolean = false,
)

@Serializable
data class AdminEngagementResponse(
    val success: Boolean = false,
    val message: String? = null,
    val config: AdminEngagementConfig = AdminEngagementConfig(),
)

@Serializable
data class AdminCampaignPreviewRow(
    val id: Int = 0,
    @SerialName("shop_name") val shopName: String? = null,
    val username: String? = null,
    val location: String? = null,
)

@Serializable
data class AdminCampaignPreview(
    val success: Boolean = false,
    val message: String? = null,
    val count: Int = 0,
    val data: List<AdminCampaignPreviewRow> = emptyList(),
)

@Serializable
data class AdminShortData(
    val id: String = "",
    @SerialName("vendor_id") val vendorId: Int = 0,
    @SerialName("vendor_name") val vendorName: String = "",
    val caption: String = "",
    @SerialName("product_name") val productName: String = "",
    val url: String = "",
    val status: String = "active",
)

@Serializable
data class AdminShortsResponse(val success: Boolean = false, val data: List<AdminShortData> = emptyList())

@Serializable
data class AdminDailySummaryConfig(
    val enabled: Boolean = false,
    @SerialName("hour_ist") val hourIst: Int = 21,
    val timezone: String = "Asia/Kolkata",
)

@Serializable
data class AdminDailySummaryResponse(
    val success: Boolean = false,
    val message: String? = null,
    val config: AdminDailySummaryConfig = AdminDailySummaryConfig(),
)

class UnauthorizedAdminException : Exception("Admin login required")
