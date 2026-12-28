package com.mylaptopmarket.repository

import com.mylaptopmarket.model.*
import com.mylaptopmarket.network.*
import com.mylaptopmarket.util.HomeCatalogStore
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.request.forms.*
import io.ktor.client.statement.bodyAsText
import io.ktor.client.plugins.onUpload
import io.ktor.client.plugins.timeout
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import io.ktor.http.Parameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString

@kotlinx.serialization.Serializable
private data class CreatedProduct(val id: Int? = null)

@kotlinx.serialization.Serializable
private data class AddProductResponse(
    val status: Boolean,
    val message: String? = null,
    val data: CreatedProduct? = null
)

@kotlinx.serialization.Serializable
private data class ShortUploadData(val id: Int? = null, val url: String? = null)

@kotlinx.serialization.Serializable
private data class ShortUploadResponse(
    val status: Boolean,
    val message: String? = null,
    val data: ShortUploadData? = null
)

@kotlinx.serialization.Serializable
private data class VideoSessionData(
    val upload_url: String? = null,
    val object_name: String? = null,
    val content_type: String? = null,
)

@kotlinx.serialization.Serializable
private data class ProductImageUploadData(val url: String? = null)

@kotlinx.serialization.Serializable
private data class ProductImageUploadResponse(
    val status: Boolean = false,
    val message: String? = null,
    val data: ProductImageUploadData? = null,
)

@kotlinx.serialization.Serializable
private data class VideoSessionResponse(
    val status: Boolean = false,
    val message: String? = null,
    val data: VideoSessionData? = null,
)

@kotlinx.serialization.Serializable
private data class MarketListResponse(
    val status: Boolean = false,
    val data: List<com.mylaptopmarket.model.MarketListing> = emptyList()
)

@kotlinx.serialization.Serializable
private data class MarketOneResponse(
    val status: Boolean = false,
    val data: com.mylaptopmarket.model.MarketListing? = null
)

class ApiProductRepository : ProductRepository {

    private val baseImageUrl = "${KtorClient.getMediaBaseUrl()}assets/uploads/products/"
    private val baseVendorLogoUrl = "${KtorClient.getMediaBaseUrl()}assets/uploads/vendors/"
    private val json = Json { ignoreUnknownKeys = true }
    private val vendorLogoCache = mutableMapOf<String, String?>()

    override suspend fun getAllProducts(): List<Product> {
        return try {
            val url = "${KtorClient.getBaseUrl()}api/view_products"
            println("Fetching products from: $url")
            val httpResponse = KtorClient.httpClient.get(url)
            val text = httpResponse.bodyAsText()
            if (httpResponse.status.value !in 200..299) {
                throw IllegalStateException(
                    "Products load nahi ho sake (HTTP ${httpResponse.status.value}). Internet check karke Retry dabayein."
                )
            }
            val response = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                AppJson.decodeFromString(ApiResponse.serializer(), text)
            }
            println("API Response - Status: ${response.status}, Data count: ${response.data.size}")
            if (!response.status) {
                throw IllegalStateException(response.message.ifBlank { "No products found." })
            }
            enrichMissingVendorLogos(response.data.map { it.toDomain() })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            println("ERROR fetching products: ${e.message}")
            e.printStackTrace()
            throw IllegalStateException(friendlyNetworkError(e), e)
        }
    }

    override fun getTopProducts(): Flow<List<Product>> = flow {
        emit(getAllProducts())
    }

    override fun getMarketListings(): Flow<List<com.mylaptopmarket.model.MarketListing>> = flow {
        emit(fetchMarketListings())
    }

    override suspend fun getMarketListing(id: String): com.mylaptopmarket.model.MarketListing? {
        return try {
            val response = KtorClient.httpClient.get("${KtorClient.getBaseUrl()}api/market-listings/$id")
            val payload = AppJson.decodeFromString(MarketOneResponse.serializer(), response.bodyAsText())
            if (!payload.status) null else payload.data
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            HomeCatalogStore.read()?.listings?.find { it.id.toString() == id }
        }
    }

    private suspend fun fetchMarketListings(): List<com.mylaptopmarket.model.MarketListing> {
        return try {
            val response = KtorClient.httpClient.get("${KtorClient.getBaseUrl()}api/market-listings")
            val payload = AppJson.decodeFromString(MarketListResponse.serializer(), response.bodyAsText())
            if (!payload.status) emptyList() else payload.data
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    override fun getFeaturedProducts(): Flow<List<Product>> = flow {
        val all = getAllProducts()
        emit(all.take(5))
    }

    override fun getTopProviders(): Flow<List<Provider>> = flow {
        val all = getAllProducts()
        val providers = all.groupBy { it.providerId }.map { (id, products) -> 
            val first = products.first()
            Provider(
                id = id,
                name = first.providerName,
                contactPhone = first.providerNumber,
                productCount = products.size,
                logoUrl = first.providerLogoUrl
            )
        }
        emit(providers)
    }

    override fun getProductById(id: String): Flow<Product?> = flow {
        try {
            emit(getAllProducts().find { it.id == id })
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emit(HomeCatalogStore.product(id))
        }
    }

    override fun getProviderById(id: String): Flow<Provider?> = flow {
        val products = try {
            getAllProducts().filter { it.providerId == id }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            HomeCatalogStore.productsForVendor(id)
        }
        val product = products.firstOrNull()
        if (product != null) {
            val logo = product.providerLogoUrl
                ?: resolveVendorLogo(product.providerId, product.providerName, null)
            emit(
                Provider(
                    id = product.providerId,
                    name = product.providerName,
                    contactPhone = product.providerNumber,
                    productCount = products.size,
                    logoUrl = logo
                )
            )
        } else {
            emit(null)
        }
    }

    override fun searchProducts(query: String): Flow<List<Product>> = flow {
        emit(searchCatalog(query))
    }

    suspend fun searchCatalog(query: String): List<Product> {
        return try {
            val response: ApiResponse = KtorClient.httpClient.get("${KtorClient.getBaseUrl()}api/searchProducts") {
                parameter("search", query)
            }.body()
            if (response.status) {
                enrichMissingVendorLogos(response.data.map { it.toDomain() })
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            e.printStackTrace()
            val saved = HomeCatalogStore.read()?.products.orEmpty()
            val tokens = query.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
            saved.filter { product ->
                val haystack = listOf(
                    product.name,
                    product.providerName,
                    product.brand,
                    product.category.orEmpty(),
                    product.description,
                    product.processor,
                    product.ram,
                    product.ssd,
                    product.vendorCity,
                    product.vendorState,
                    product.vendorUsername,
                ).joinToString(" ").lowercase()
                tokens.all { token -> haystack.contains(token) }
            }
        }
    }

    override fun getMyListings(vendorId: String): Flow<List<Product>> = flow {
        try {
            val response: ApiResponse = KtorClient.httpClient.get("${KtorClient.getBaseUrl()}api/vendor_products/$vendorId").body()
            if (response.status) {
                emit(enrichMissingVendorLogos(response.data.map { it.toDomain() }))
            } else {
                emit(emptyList())
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            e.printStackTrace()
            emit(HomeCatalogStore.productsForVendor(vendorId))
        }
    }

    override fun searchProviders(query: String): Flow<List<Provider>> = flow {
        val all = getAllProducts()
        val providers = all.filter { it.providerName.contains(query, ignoreCase = true) }
            .groupBy { it.providerId }.map { (id, products) ->
                val first = products.first()
                Provider(
                    id = id,
                    name = first.providerName,
                    contactPhone = first.providerNumber,
                    productCount = products.size,
                    logoUrl = first.providerLogoUrl
                )
            }
        emit(providers)
    }

    override suspend fun addProduct(
        vendorId: Int,
        productName: String,
        category: String,
        description: String,
        price: Double,
        originalPrice: Double?,
        stock: Int,
        youtubeVideo: String?,
        status: Int,
        images: List<ByteArray>,
        frontImage: ByteArray?,
        stockSheetName: String?,
        stockSheetBytes: ByteArray?,
        ssd: String?,
        condition: String?,
        priceType: String?,
        processor: String?,
        generation: String?,
        ram: String?,
        minOrder: Int?,
        clientRequestId: String?,
        uploadProgress: ((sent: Long, total: Long?) -> Unit)?,
        imageUrls: List<String>,
        frontImageUrl: String?,
    ): Result<String> {
        return try {
            com.mylaptopmarket.util.UploadTrace.mark("add_product_start images=${images.size} front=${frontImage != null}")
            val response: AddProductResponse = KtorClient.httpClient.post("${KtorClient.getBaseUrl()}api/products/add") {
                timeout {
                    connectTimeoutMillis = 15_000
                    requestTimeoutMillis = 90_000
                    socketTimeoutMillis = 90_000
                }
                if (uploadProgress != null) {
                    onUpload { sent, total -> uploadProgress(sent, total) }
                }
                if (!clientRequestId.isNullOrBlank()) {
                    header("Idempotency-Key", clientRequestId)
                }
                setBody(
                    MultiPartFormDataContent(
                        formData {
                            append("vendor_id", vendorId.toString())
                            append("product_name", productName)
                            append("category", category)
                            append("description", description)
                            append("price", price.toString())
                            append("original_price", if (originalPrice != null && originalPrice > 0) originalPrice.toString() else "")
                            append("stock", stock.toString())
                            if (!youtubeVideo.isNullOrBlank()) {
                                append("youtube_video", youtubeVideo)
                            }
                            append("status", status.toString())
                            if (!ssd.isNullOrBlank()) append("ssd", ssd)
                            if (!condition.isNullOrBlank()) append("condition", condition)
                            if (!priceType.isNullOrBlank()) append("price_type", priceType)
                            if (!processor.isNullOrBlank()) append("processor", processor)
                            if (!generation.isNullOrBlank()) append("generation", generation)
                            if (!ram.isNullOrBlank()) append("ram", ram)
                            if (minOrder != null && minOrder > 0) append("min_order", minOrder.toString())
                            if (!clientRequestId.isNullOrBlank()) append("client_request_id", clientRequestId)
                            if (imageUrls.isNotEmpty()) {
                                append("image_urls", json.encodeToString(imageUrls))
                            }
                            if (!frontImageUrl.isNullOrBlank()) {
                                append("front_image_url", frontImageUrl)
                            }
                            images.forEachIndexed { index, bytes ->
                                append(
                                    "images[]",
                                    bytes,
                                    Headers.build {
                                        append(HttpHeaders.ContentType, "image/jpeg")
                                        append(HttpHeaders.ContentDisposition, "filename=\"image_$index.jpg\"")
                                    }
                                )
                            }
                            if (frontImageUrl.isNullOrBlank() && frontImage != null && frontImage.isNotEmpty()) {
                                append(
                                    "front_image",
                                    frontImage,
                                    Headers.build {
                                        append(HttpHeaders.ContentType, "image/jpeg")
                                        append(HttpHeaders.ContentDisposition, "filename=\"front.jpg\"")
                                    }
                                )
                            }
                        }
                    )
                )
            }.body()
            com.mylaptopmarket.util.UploadTrace.mark("add_product_response status=${response.status} id=${response.data?.id}")
            if (!response.status) {
                return Result.failure(Exception(response.message ?: "Failed"))
            }
            val productId = response.data?.id
            if (stockSheetBytes != null && stockSheetBytes.isNotEmpty()) {
                if (productId == null) {
                    return Result.failure(Exception("Product saved, but the Excel sheet could not be attached"))
                }
                val sheet = uploadStockSheet(vendorId, productId.toString(), stockSheetName ?: "stock.xlsx", stockSheetBytes)
                if (sheet.isFailure) return Result.failure(sheet.exceptionOrNull() ?: Exception("Excel sheet could not be attached"))
            }
            Result.success(productId?.toString().orEmpty())
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            e.printStackTrace()
            val recovered = if (!clientRequestId.isNullOrBlank()) listingByRequest(vendorId, clientRequestId) else null
            if (!recovered.isNullOrBlank()) {
                com.mylaptopmarket.util.UploadTrace.mark("add_product_recovered_$recovered")
                return Result.success(recovered)
            }
            Result.failure(e)
        }
    }

    override suspend fun updateProduct(
        vendorId: Int,
        productId: String,
        productName: String,
        category: String,
        description: String,
        price: Double,
        originalPrice: Double?,
        stock: Int,
        youtubeVideo: String?,
        status: Int,
        images: List<ByteArray>,
        keepImageNames: List<String>?,
        frontImage: ByteArray?,
        removeFrontImage: Boolean,
        stockSheetName: String?,
        stockSheetBytes: ByteArray?,
        removeStockSheet: Boolean,
        ssd: String?,
        condition: String?,
        priceType: String?,
        processor: String?,
        generation: String?,
        ram: String?,
        minOrder: Int?,
    ): Result<Boolean> {
        return try {
            val response: AddProductResponse = KtorClient.httpClient.post(
                "${KtorClient.getBaseUrl()}api/products/update/$productId"
            ) {
                setBody(
                    MultiPartFormDataContent(
                        formData {
                            append("vendor_id", vendorId.toString())
                            append("product_name", productName)
                            append("category", category)
                            append("description", description)
                            append("price", price.toString())
                            append("original_price", if (originalPrice != null && originalPrice > 0) originalPrice.toString() else "")
                            append("stock", stock.toString())
                            if (!youtubeVideo.isNullOrBlank()) {
                                append("youtube_video", youtubeVideo)
                            }
                            append("status", status.toString())
                            if (!ssd.isNullOrBlank()) append("ssd", ssd)
                            if (!condition.isNullOrBlank()) append("condition", condition)
                            if (!priceType.isNullOrBlank()) append("price_type", priceType)
                            if (!processor.isNullOrBlank()) append("processor", processor)
                            if (!generation.isNullOrBlank()) append("generation", generation)
                            if (!ram.isNullOrBlank()) append("ram", ram)
                            if (minOrder != null && minOrder > 0) append("min_order", minOrder.toString())
                            if (keepImageNames != null) {
                                append("keep_images", json.encodeToString(keepImageNames))
                            }
                            images.forEachIndexed { index, bytes ->
                                append(
                                    "images[]",
                                    bytes,
                                    Headers.build {
                                        append(HttpHeaders.ContentType, "image/jpeg")
                                        append(
                                            HttpHeaders.ContentDisposition,
                                            "filename=\"image_$index.jpg\""
                                        )
                                    }
                                )
                            }
                            if (frontImage != null && frontImage.isNotEmpty()) {
                                append(
                                    "front_image",
                                    frontImage,
                                    Headers.build {
                                        append(HttpHeaders.ContentType, "image/jpeg")
                                        append(HttpHeaders.ContentDisposition, "filename=\"front.jpg\"")
                                    }
                                )
                            }
                            if (removeFrontImage) {
                                append("remove_front_image", "1")
                            }
                        }
                    )
                )
            }.body()
            if (!response.status) {
                return Result.failure(Exception(response.message ?: "Failed to update product"))
            }
            if (stockSheetBytes != null && stockSheetBytes.isNotEmpty()) {
                return uploadStockSheet(vendorId, productId, stockSheetName ?: "stock.xlsx", stockSheetBytes)
            }
            if (removeStockSheet) {
                return deleteStockSheet(vendorId, productId)
            }
            Result.success(true)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    suspend fun productImageUploadReady(): Boolean {
        if (!sharedProductImageUploadGate.shouldAttempt()) return false
        return try {
            com.mylaptopmarket.util.UploadTrace.mark("probe_product_image_start")
            val response = KtorClient.httpClient.post("${KtorClient.getBaseUrl()}api/media/product-image") {
                timeout {
                    connectTimeoutMillis = 3_000
                    requestTimeoutMillis = 3_000
                    socketTimeoutMillis = 3_000
                }
            }
            com.mylaptopmarket.util.UploadTrace.mark("probe_product_image_status_${response.status.value}")
            if (response.status.value == 404 || response.status.value == 405) {
                sharedProductImageUploadGate.markUnavailable()
                false
            } else if (response.status.value in 200..299 || response.status.value in setOf(400, 401, 403, 422)) {
                sharedProductImageUploadGate.markAvailable()
                true
            } else {
                sharedProductImageUploadGate.markUnavailable()
                false
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            com.mylaptopmarket.util.UploadTrace.mark("probe_product_image_failed")
            sharedProductImageUploadGate.markUnavailable()
            false
        }
    }

    suspend fun listingByRequest(vendorId: Int, requestId: String): String? {
        if (requestId.isBlank()) return null
        return try {
            val response = KtorClient.httpClient.get("${KtorClient.getBaseUrl()}api/products/by-request") {
                timeout {
                    connectTimeoutMillis = 8_000
                    requestTimeoutMillis = 8_000
                    socketTimeoutMillis = 8_000
                }
                parameter("vendor_id", vendorId.toString())
                parameter("client_request_id", requestId)
            }
            if (response.status.value == 404 || response.status.value == 405) return null
            val payload: AddProductResponse = response.body()
            payload.data?.id?.toString()?.takeIf { payload.status && it.isNotBlank() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun uploadProductImage(
        vendorId: Int,
        bytes: ByteArray,
        uploadProgress: ((sent: Long, total: Long?) -> Unit)? = null,
    ): Result<String> {
        return try {
            if (!sharedProductImageUploadGate.shouldAttempt()) {
                return Result.failure(Exception("This photo could not be uploaded."))
            }
            if (bytes.isEmpty()) return Result.failure(Exception("This photo could not be uploaded."))
            if (bytes.size > com.mylaptopmarket.util.PRODUCT_IMAGE_UPLOAD_MAX_BYTES) {
                return Result.failure(Exception("Each photo must be 8 MB or smaller after compression."))
            }
            val http = KtorClient.httpClient.post(
                "${KtorClient.getBaseUrl()}api/media/product-image"
            ) {
                timeout {
                    connectTimeoutMillis = 20_000
                    requestTimeoutMillis = 120_000
                    socketTimeoutMillis = 120_000
                }
                if (uploadProgress != null) {
                    onUpload { sent, total -> uploadProgress(sent, total) }
                }
                setBody(
                    MultiPartFormDataContent(
                        formData {
                            append("vendor_id", vendorId.toString())
                            append(
                                "image",
                                bytes,
                                Headers.build {
                                    append(HttpHeaders.ContentType, "image/jpeg")
                                    append(HttpHeaders.ContentDisposition, "filename=\"image.jpg\"")
                                },
                            )
                        },
                    ),
                )
            }
            if (http.status.value == 404 || http.status.value == 405) {
                sharedProductImageUploadGate.markUnavailable()
                return Result.failure(Exception("This photo could not be uploaded."))
            }
            val response: ProductImageUploadResponse = http.body()
            val url = response.data?.url?.takeIf { it.isNotBlank() }
            if (!response.status || url == null) {
                Result.failure(Exception(response.message ?: "This photo could not be uploaded."))
            } else {
                sharedProductImageUploadGate.markAvailable()
                Result.success(url)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(friendlyNetworkError(e)))
        }
    }

    suspend fun uploadShort(vendorId: Int, productId: String, video: ByteArray, mime: String): Result<String> {
        return try {
            if (video.size > com.mylaptopmarket.util.SHORT_VIDEO_MAX_BYTES) {
                return Result.failure(Exception(com.mylaptopmarket.util.SHORT_VIDEO_OVER_LIMIT))
            }
            val ext = when {
                mime.contains("quicktime") -> "mov"
                mime.contains("webm") -> "webm"
                mime.contains("3gpp") -> "3gp"
                else -> "mp4"
            }
            val type = when (ext) {
                "mov" -> "video/quicktime"
                "webm" -> "video/webm"
                "3gp" -> "video/3gpp"
                else -> "video/mp4"
            }
            val objectName = uploadVideoObject(vendorId, video, type, "short.$ext")
            val response: ShortUploadResponse = KtorClient.httpClient.post(
                "${KtorClient.getBaseUrl()}api/products/$productId/short"
            ) {
                timeout {
                    connectTimeoutMillis = 20_000
                    requestTimeoutMillis = 180_000
                    socketTimeoutMillis = 180_000
                }
                setBody(
                    MultiPartFormDataContent(
                        formData {
                            append("vendor_id", vendorId.toString())
                            if (!objectName.isNullOrBlank()) {
                                append("video_object", objectName)
                            } else {
                                append(
                                    "short_video",
                                    video,
                                    Headers.build {
                                        append(HttpHeaders.ContentType, type)
                                        append(HttpHeaders.ContentDisposition, "filename=\"short.$ext\"")
                                    }
                                )
                            }
                        }
                    )
                )
            }.body()
            val url = response.data?.url?.takeIf { it.isNotBlank() }
            if (!response.status || url == null) {
                Result.failure(Exception(response.message ?: "Could not upload this short"))
            } else {
                Result.success(url)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(Exception(friendlyNetworkError(e)))
        }
    }

    private suspend fun uploadVideoObject(
        vendorId: Int,
        video: ByteArray,
        contentType: String,
        filename: String,
    ): String? {
        return try {
            val sessionText = KtorClient.httpClient.submitForm(
                url = "${KtorClient.getBaseUrl()}api/media/video-session",
                formParameters = Parameters.build {
                    append("vendor_id", vendorId.toString())
                    append("content_type", contentType)
                    append("filename", filename)
                    append("size", video.size.toString())
                },
            ).bodyAsText()
            val session = json.decodeFromString(VideoSessionResponse.serializer(), sessionText)
            val uploadUrl = session.data?.upload_url
            val objectName = session.data?.object_name
            if (!session.status || uploadUrl.isNullOrBlank() || objectName.isNullOrBlank()) {
                return null
            }
            val put = KtorClient.httpClient.put(uploadUrl) {
                timeout {
                    connectTimeoutMillis = 20_000
                    requestTimeoutMillis = 180_000
                    socketTimeoutMillis = 180_000
                }
                header(HttpHeaders.ContentType, contentType)
                setBody(video)
            }
            if (put.status.value !in 200..299) null else objectName
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun listShorts(): List<com.mylaptopmarket.model.ShortItem> {
        return try {
            val text = KtorClient.httpClient.get("${KtorClient.getBaseUrl()}api/shorts").bodyAsText()
            val response = json.decodeFromString(com.mylaptopmarket.model.ShortFeedResponse.serializer(), text)
            if (response.status) response.data else emptyList()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun publishShort(
        vendorId: Int,
        video: ByteArray,
        mime: String,
        productId: String? = null,
        caption: String = "",
        hashtags: String = "",
        productName: String = "",
        price: String = "",
        priceType: String = "",
        quantity: String = "",
        category: String = "",
        condition: String = "",
    ): Result<com.mylaptopmarket.model.ShortItem> {
        return try {
            if (video.size > com.mylaptopmarket.util.SHORT_VIDEO_MAX_BYTES) {
                return Result.failure(Exception(com.mylaptopmarket.util.SHORT_VIDEO_OVER_LIMIT))
            }
            val ext = when {
                mime.contains("quicktime") -> "mov"
                mime.contains("webm") -> "webm"
                mime.contains("3gpp") -> "3gp"
                else -> "mp4"
            }
            val type = when (ext) {
                "mov" -> "video/quicktime"
                "webm" -> "video/webm"
                "3gp" -> "video/3gpp"
                else -> "video/mp4"
            }
            val objectName = uploadVideoObject(vendorId, video, type, "short.$ext")
            val response: com.mylaptopmarket.model.ShortCreateResponse = KtorClient.httpClient.post(
                "${KtorClient.getBaseUrl()}api/shorts"
            ) {
                timeout {
                    connectTimeoutMillis = 20_000
                    requestTimeoutMillis = 180_000
                    socketTimeoutMillis = 180_000
                }
                setBody(
                    MultiPartFormDataContent(
                        formData {
                            append("vendor_id", vendorId.toString())
                            if (!productId.isNullOrBlank()) append("product_id", productId)
                            append("caption", caption)
                            append("hashtags", hashtags)
                            append("product_name", productName)
                            append("price", price)
                            append("price_type", priceType)
                            append("quantity", quantity)
                            append("category", category)
                            append("condition", condition)
                            if (!objectName.isNullOrBlank()) {
                                append("video_object", objectName)
                            } else {
                                append(
                                    "short_video",
                                    video,
                                    Headers.build {
                                        append(HttpHeaders.ContentType, type)
                                        append(HttpHeaders.ContentDisposition, "filename=\"short.$ext\"")
                                    }
                                )
                            }
                        }
                    )
                )
            }.body()
            val item = response.data
            if (!response.status || item == null || item.url.isBlank()) {
                Result.failure(Exception(response.message ?: "Could not publish this short"))
            } else {
                Result.success(item)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(Exception(friendlyNetworkError(e)))
        }
    }

    suspend fun deleteIndependentShort(vendorId: Int, shortId: String): Result<Boolean> {
        return try {
            val response: AddProductResponse = KtorClient.httpClient.submitForm(
                url = "${KtorClient.getBaseUrl()}api/shorts/$shortId/delete",
                formParameters = Parameters.build {
                    append("vendor_id", vendorId.toString())
                }
            ).body()
            if (response.status) Result.success(true)
            else Result.failure(Exception(response.message ?: "Could not remove this short"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(Exception(friendlyNetworkError(e)))
        }
    }

    suspend fun deleteShort(vendorId: Int, productId: String): Result<Boolean> {
        return try {
            val response: AddProductResponse = KtorClient.httpClient.submitForm(
                url = "${KtorClient.getBaseUrl()}api/products/$productId/short/delete",
                formParameters = Parameters.build {
                    append("vendor_id", vendorId.toString())
                }
            ).body()
            if (response.status) Result.success(true)
            else Result.failure(Exception(response.message ?: "Could not remove this short"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(Exception(friendlyNetworkError(e)))
        }
    }

    override suspend fun deleteProduct(vendorId: Int, productId: String): Result<Boolean> {
        return try {
            val response: AddProductResponse = KtorClient.httpClient.submitForm(
                url = "${KtorClient.getBaseUrl()}api/products/delete/$productId",
                formParameters = Parameters.build {
                    append("vendor_id", vendorId.toString())
                }
            ).body()
            if (response.status) Result.success(true)
            else Result.failure(Exception(response.message ?: "Failed to delete product"))
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    override suspend fun getStockSheet(vendorId: Int, productId: String): Result<StockSheet> {
        return try {
            val response: StockSheetResponse = KtorClient.httpClient.get(
                "${KtorClient.getBaseUrl()}api/products/$productId/stock-sheet"
            ) {
                parameter("vendor_id", vendorId)
            }.body()
            if (!response.status) {
                Result.failure(Exception(response.message ?: "Could not open stock sheet"))
            } else {
                val sheet = StockSheet(
                    originalName = response.originalName.orEmpty(),
                    viewerName = response.viewerName.orEmpty(),
                    viewedAt = response.viewedAt.orEmpty(),
                    headers = response.headers,
                    rows = response.rows,
                    truncated = response.truncated,
                    sheets = response.sheets.map { page ->
                        com.mylaptopmarket.model.StockSheetPage(
                            name = page.name.orEmpty(),
                            headers = page.headers,
                            rows = page.rows,
                            truncated = page.truncated
                        )
                    }
                )
                HomeCatalogStore.saveStockSheet(productId, sheet)
                Result.success(sheet)
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            HomeCatalogStore.stockSheet(productId)?.let { Result.success(it) }
                ?: Result.failure(e)
        }
    }

    private suspend fun uploadStockSheet(
        vendorId: Int,
        productId: String,
        fileName: String,
        bytes: ByteArray
    ): Result<Boolean> {
        if (bytes.size > 5 * 1024 * 1024) {
            return Result.failure(Exception("Excel file must be 5 MB or smaller"))
        }
        return try {
            val safeName = fileName.substringAfterLast('/').substringAfterLast('\\').ifBlank { "stock.xlsx" }
            val response: AddProductResponse = KtorClient.httpClient.post(
                "${KtorClient.getBaseUrl()}api/products/$productId/stock-sheet"
            ) {
                timeout {
                    requestTimeoutMillis = 120_000
                    socketTimeoutMillis = 120_000
                }
                setBody(
                    MultiPartFormDataContent(
                        formData {
                            append("vendor_id", vendorId.toString())
                            append(
                                "file",
                                bytes,
                                Headers.build {
                                    append(
                                        HttpHeaders.ContentType,
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                    )
                                    append(HttpHeaders.ContentDisposition, "filename=\"$safeName\"")
                                }
                            )
                        }
                    )
                )
            }.body()
            if (response.status) Result.success(true)
            else Result.failure(Exception(response.message ?: "Could not save the Excel sheet"))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(Exception(friendlyNetworkError(e)))
        }
    }

    private suspend fun deleteStockSheet(vendorId: Int, productId: String): Result<Boolean> {
        return try {
            val response: AddProductResponse = KtorClient.httpClient.submitForm(
                url = "${KtorClient.getBaseUrl()}api/products/$productId/stock-sheet/delete",
                formParameters = Parameters.build {
                    append("vendor_id", vendorId.toString())
                }
            ).body()
            if (response.status) Result.success(true)
            else Result.failure(Exception(response.message ?: "Could not remove the Excel sheet"))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }

    private fun ProductResponse.toDomain(): Product {
        val imageList: List<String> = when {
            !imageUrls.isNullOrEmpty() -> imageUrls.filter { it.isNotBlank() }
            !mainImage.isNullOrBlank() -> listOf(mainImage)
            !images.isNullOrBlank() -> try {
                json.decodeFromString<List<String>>(images)
            } catch (_: Exception) {
                emptyList()
            }
            else -> emptyList()
        }

        val front = frontImage?.takeIf {
            it.isNotBlank() &&
                !it.contains("no-product", ignoreCase = true) &&
                !it.contains("no-image", ignoreCase = true)
        }?.let { img ->
            if (img.startsWith("http://") || img.startsWith("https://")) img
            else "${baseImageUrl}${img.trimStart('/')}"
        }
        val mediaList = imageList.mapNotNull { img ->
            val url = when {
                img.startsWith("http://") || img.startsWith("https://") -> img
                img.isBlank() -> return@mapNotNull null
                else -> "${baseImageUrl}${img.trimStart('/')}"
            }
            if (url.contains("no-product", ignoreCase = true) || url.contains("no-image", ignoreCase = true)) {
                return@mapNotNull null
            }
            if (front != null && (url == front || url.substringAfterLast('/') == front.substringAfterLast('/'))) {
                return@mapNotNull null
            }
            Media(url, MediaType.IMAGE)
        }

        return Product(
            id = id?.toString() ?: "",
            name = productName ?: "Unknown Product",
            category = category,
            price = price,
            originalPrice = originalPrice,
            stockDate = stockDate.orEmpty(),
            isNewLot = isNew == true,
            description = description ?: "",
            stockStatus = if ((stock ?: 0) > 0)
                StockStatus.AVAILABLE else StockStatus.OUT_OF_STOCK,
            stockCount = stock ?: 0,
            providerId = vendorId?.toString() ?: "1",
            providerName = vendorName ?: "Unknown Vendor",
            providerNumber = vendorNumber ?: "Number Not Available",
            media = mediaList,
            frontImageUrl = front,
            videoUrl = if (youtubeVideo.isNullOrBlank()) null else youtubeVideo,
            isActive = (status ?: 1) == 1,
            providerLogoUrl = resolveLogoFromResponse(vendorLogoUrl, vendorLogo),
            hasStockSheet = hasStockSheet == true,
            shopTrusted = vendorShopTrusted == true,
            gstVerified = vendorGstVerified == 1,
            vendorState = vendorState.orEmpty(),
            vendorCity = vendorCity.orEmpty(),
            vendorUsername = vendorUsername.orEmpty(),
            brand = brand.orEmpty(),
            ssd = ssd.orEmpty(),
            condition = condition.orEmpty(),
            priceType = priceType.orEmpty().trim(),
            processor = processor.orEmpty(),
            generation = generation.orEmpty(),
            ram = ram.orEmpty(),
            minOrder = minOrder ?: 0,
        )
    }

    private fun resolveLogoFromResponse(logoUrl: String?, logoFile: String?): String? {
        val uploaded = logoUrl?.takeIf { com.mylaptopmarket.ui.adaptive.isUploadedDealerLogo(it) }
        if (!uploaded.isNullOrBlank()) return uploaded
        val file = logoFile?.substringAfterLast('/')?.trim().orEmpty()
        if (file.isBlank() || !com.mylaptopmarket.ui.adaptive.isUploadedDealerLogo(file)) return null
        return "$baseVendorLogoUrl$file"
    }

    private suspend fun enrichMissingVendorLogos(products: List<Product>): List<Product> {
        // Don't resolve/expose vendor logos unless a vendor is logged in
        if (SessionManager.currentSession.value == null) {
            return products.map { it.copy(providerLogoUrl = null) }
        }

        // Catalog payload already includes vendor_logo_url. Extra per-dealer web searches
        // re-download the marketplace and freeze the UI, so skip that N+1 path.
        products.filter { !it.providerLogoUrl.isNullOrBlank() }.forEach { product ->
            vendorLogoCache[product.providerId] = product.providerLogoUrl
        }

        return products.map { product ->
            val cached = vendorLogoCache[product.providerId]
            if (!product.providerLogoUrl.isNullOrBlank()) {
                vendorLogoCache[product.providerId] = product.providerLogoUrl
                product
            } else if (!cached.isNullOrBlank()) {
                product.copy(providerLogoUrl = cached)
            } else {
                product
            }
        }
    }

    private suspend fun resolveVendorLogo(
        vendorId: String,
        vendorName: String?,
        existing: String?
    ): String? {
        if (!existing.isNullOrBlank()) {
            vendorLogoCache[vendorId] = existing
            return existing
        }
        if (vendorLogoCache.containsKey(vendorId)) {
            return vendorLogoCache[vendorId]
        }
        val name = vendorName?.takeIf { it.isNotBlank() }
        if (name == null) {
            vendorLogoCache[vendorId] = null
            return null
        }
        val fetched = fetchVendorLogoFromWebApi(vendorId, name)
        vendorLogoCache[vendorId] = fetched
        return fetched
    }

    private suspend fun fetchVendorLogoFromWebApi(vendorId: String, vendorName: String): String? {
        return try {
            val response: WebProductsResponse = KtorClient.httpClient.get(
                "${KtorClient.getBaseUrl()}api/web/products"
            ) {
                parameter("search", vendorName)
            }.body()
            response.vendors.firstOrNull { it.vendorId?.toString() == vendorId }?.vendorLogoUrl
                ?: response.vendors.firstOrNull {
                    it.vendorName.equals(vendorName, ignoreCase = true)
                }?.vendorLogoUrl
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            e.printStackTrace()
            null
        }
    }
}