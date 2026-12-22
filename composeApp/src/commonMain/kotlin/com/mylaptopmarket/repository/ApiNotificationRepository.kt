package com.mylaptopmarket.repository

import com.mylaptopmarket.network.KtorClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

@Serializable
data class InboxNotification(
    val id: String = "",
    val kind: String = "",
    val title: String = "",
    val body: String = "",
    val target_id: String = "",
    val target_name: String = "",
    val read: Boolean = false,
    val created_at: String = "",
)

@Serializable
data class InboxResponse(
    val success: Boolean = false,
    val notifications: List<InboxNotification> = emptyList(),
    val unread: Int = 0,
    val next_cursor: String = "",
)

@Serializable
data class NotificationPrefs(
    val all: Boolean = true,
    val chat: Boolean = true,
    val new_lots: Boolean = true,
    val new_requirements: Boolean = true,
    val match_stock: Boolean = true,
    val match_buyers: Boolean = true,
    val upload_reminders: Boolean = true,
    val requirement_reminders: Boolean = true,
    val unread_reminders: Boolean = true,
    val daily_summary: Boolean = true,
    val message_previews: Boolean = true,
    val app_updates: Boolean = true,
    val promotional: Boolean = true,
)

@Serializable
data class PrefsResponse(
    val success: Boolean = false,
    val prefs: NotificationPrefs = NotificationPrefs(),
    val language: String = "en",
)

@Serializable
private data class VendorIdBody(val vendor_id: Int)

@Serializable
private data class LanguageBody(val vendor_id: Int, val language: String)

@Serializable
private data class PrefsBody(
    val vendor_id: Int,
    val prefs: NotificationPrefs,
    val language: String = "",
)

@Serializable
private data class ReadBody(val vendor_id: Int, val id: String = "", val all: Boolean = false)

@Serializable
private data class DismissBody(val vendor_id: Int, val id: String)

@Serializable
private data class MuteBody(val vendor_id: Int, val contact_id: Int, val muted: Boolean)

@Serializable
private data class BlockBody(val vendor_id: Int, val contact_id: Int, val blocked: Boolean)

class ApiNotificationRepository {
    private val client = KtorClient.httpClient
    private val baseUrl = "${KtorClient.getBaseUrl()}api"

    suspend fun inbox(vendorId: Int, kind: String = "all", cursor: String = ""): Result<InboxResponse> = runCatching {
        client.get("$baseUrl/vendor/notifications") {
            parameter("vendor_id", vendorId)
            parameter("kind", kind)
            parameter("cursor", cursor)
            parameter("limit", 20)
        }.body()
    }

    suspend fun markRead(vendorId: Int, id: String = "", all: Boolean = false): Result<Unit> = runCatching {
        client.post("$baseUrl/vendor/notifications/read") {
            contentType(ContentType.Application.Json)
            setBody(ReadBody(vendorId, id, all))
        }
    }

    suspend fun dismiss(vendorId: Int, id: String): Result<Unit> = runCatching {
        client.post("$baseUrl/vendor/notifications/dismiss") {
            contentType(ContentType.Application.Json)
            setBody(DismissBody(vendorId, id))
        }
    }

    suspend fun prefs(vendorId: Int): Result<PrefsResponse> = runCatching {
        client.get("$baseUrl/vendor/notification-prefs") {
            parameter("vendor_id", vendorId)
        }.body()
    }

    suspend fun savePrefs(vendorId: Int, prefs: NotificationPrefs, language: String): Result<Unit> = runCatching {
        client.post("$baseUrl/vendor/notification-prefs") {
            contentType(ContentType.Application.Json)
            setBody(PrefsBody(vendorId, prefs, language))
        }
    }

    suspend fun saveLanguage(vendorId: Int, language: String): Result<Unit> = runCatching {
        client.post("$baseUrl/vendor/language") {
            contentType(ContentType.Application.Json)
            setBody(LanguageBody(vendorId, language))
        }
    }

    suspend fun mute(vendorId: Int, contactId: Int, muted: Boolean): Result<Unit> = runCatching {
        client.post("$baseUrl/vendor/chat-mute") {
            contentType(ContentType.Application.Json)
            setBody(MuteBody(vendorId, contactId, muted))
        }
    }

    suspend fun block(vendorId: Int, contactId: Int, blocked: Boolean): Result<Unit> = runCatching {
        client.post("$baseUrl/vendor/chat-block") {
            contentType(ContentType.Application.Json)
            setBody(BlockBody(vendorId, contactId, blocked))
        }
    }

    suspend fun logoutCleanup(vendorId: Int): Result<Unit> = runCatching {
        client.post("$baseUrl/vendor/notifications/logout") {
            contentType(ContentType.Application.Json)
            setBody(VendorIdBody(vendorId))
        }
    }
}
