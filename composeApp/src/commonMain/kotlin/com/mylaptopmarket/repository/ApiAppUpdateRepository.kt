package com.mylaptopmarket.repository

import com.mylaptopmarket.network.KtorClient
import com.mylaptopmarket.update.AppUpdateConfig
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AppUpdateConfigDto(
    @SerialName("android_latest_version") val androidLatestVersion: String = "1.1.21",
    @SerialName("android_minimum_version") val androidMinimumVersion: String = "1.0.0",
    @SerialName("ios_latest_version") val iosLatestVersion: String = "1.1.21",
    @SerialName("ios_minimum_version") val iosMinimumVersion: String = "1.0.0",
    @SerialName("android_force_update") val androidForceUpdate: Boolean = false,
    @SerialName("ios_force_update") val iosForceUpdate: Boolean = false,
    @SerialName("update_popup_enabled") val updatePopupEnabled: Boolean = true,
    @SerialName("update_notification_enabled") val updateNotificationEnabled: Boolean = false,
    @SerialName("updates_emergency_disabled") val updatesEmergencyDisabled: Boolean = false,
    @SerialName("update_title") val updateTitle: String = "A better experience is here!",
    @SerialName("update_message") val updateMessage: String = "A new version of My Laptop Market is available. Update now to enjoy the latest features, improvements and bug fixes.",
    @SerialName("update_changelog") val updateChangelog: String = "",
    @SerialName("update_reminder_hours") val updateReminderHours: Int = 24,
    @SerialName("android_store_url") val androidStoreUrl: String = "https://play.google.com/store/apps/details?id=com.mylaptopmarket",
    @SerialName("ios_store_url") val iosStoreUrl: String = "https://apps.apple.com/in/app/my-laptop-market/id6811815946",
) {
    fun toConfig() = AppUpdateConfig(
        androidLatestVersion = androidLatestVersion,
        androidMinimumVersion = androidMinimumVersion,
        iosLatestVersion = iosLatestVersion,
        iosMinimumVersion = iosMinimumVersion,
        androidForceUpdate = androidForceUpdate,
        iosForceUpdate = iosForceUpdate,
        updatePopupEnabled = updatePopupEnabled,
        updateNotificationEnabled = updateNotificationEnabled,
        updatesEmergencyDisabled = updatesEmergencyDisabled,
        updateTitle = updateTitle,
        updateMessage = updateMessage,
        updateChangelog = updateChangelog,
        updateReminderHours = updateReminderHours,
        androidStoreUrl = androidStoreUrl,
        iosStoreUrl = iosStoreUrl,
    )
}

@Serializable
data class AppUpdateConfigResponse(
    val success: Boolean = false,
    val data: AppUpdateConfigDto? = null,
    val message: String? = null,
)

class ApiAppUpdateRepository {
    private val client = KtorClient.httpClient
    private val baseUrl = KtorClient.getBaseUrl()

    suspend fun fetchConfig(): Result<AppUpdateConfig> {
        return try {
            val response = client.get("${baseUrl}app-update")
            if (response.status.value !in 200..299) {
                return Result.failure(Exception("Update settings are unavailable."))
            }
            val payload = response.body<AppUpdateConfigResponse>()
            val data = payload.data
            if (!payload.success || data == null) {
                Result.failure(Exception(payload.message ?: "Update settings are unavailable."))
            } else {
                Result.success(data.toConfig())
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Update settings are unavailable."))
        }
    }

    suspend fun fetchItunesVersion(bundleId: String = "com.mylaptopmarket.app"): Result<String> {
        return try {
            val text = client.get("https://itunes.apple.com/lookup?bundleId=$bundleId&country=in").bodyAsText()
            val version = Regex(""""version"\s*:\s*"([^"]+)"""").find(text)?.groupValues?.getOrNull(1).orEmpty()
            if (version.isBlank()) Result.failure(Exception("App Store version unavailable."))
            else Result.success(version)
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "App Store version unavailable."))
        }
    }
}
