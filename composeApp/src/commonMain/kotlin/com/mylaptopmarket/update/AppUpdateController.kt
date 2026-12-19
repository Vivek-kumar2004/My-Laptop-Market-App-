package com.mylaptopmarket.update

import com.mylaptopmarket.repository.ApiAppUpdateRepository
import com.mylaptopmarket.util.currentTimeMillis
import com.mylaptopmarket.util.readAppUpdateReminder
import com.mylaptopmarket.util.writeAppUpdateReminder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppUpdateUiState(
    val decision: AppUpdateDecision = AppUpdateDecision.None,
    val config: AppUpdateConfig = AppUpdateConfig(),
    val installedVersion: String = "",
    val installedBuild: String = "",
    val latestVersion: String = "",
    val storeUrl: String = "",
    val checking: Boolean = false,
    val manualMessage: String = "",
    val storeFailed: Boolean = false,
    val progress: PlatformUpdateProgress = PlatformUpdateProgress(),
)

object AppUpdateController {
    private val repository = ApiAppUpdateRepository()
    private val _state = MutableStateFlow(
        AppUpdateUiState(
            installedVersion = installedAppVersion(),
            installedBuild = installedAppBuild(),
        )
    )
    val state: StateFlow<AppUpdateUiState> = _state.asStateFlow()

    private var lastCheckAt = 0L
    private var lastConfig: AppUpdateConfig? = null
    private const val foregroundIntervalMs = 15 * 60 * 1000L

    suspend fun check(manual: Boolean = false, fromForeground: Boolean = false) {
        val now = currentTimeMillis()
        if (!manual && fromForeground && lastCheckAt > 0L && now - lastCheckAt < foregroundIntervalMs) {
            refreshProgress()
            return
        }
        _state.value = _state.value.copy(checking = true, manualMessage = if (manual) "" else _state.value.manualMessage)
        val installed = installedAppVersion().ifBlank { _state.value.installedVersion }
        val build = installedAppBuild().ifBlank { _state.value.installedBuild }
        val platform = appUpdatePlatformName()
        val configResult = repository.fetchConfig()
        val config = configResult.getOrNull() ?: lastConfig
        if (config == null) {
            lastCheckAt = now
            _state.value = _state.value.copy(
                checking = false,
                decision = AppUpdateDecision.None,
                installedVersion = installed,
                installedBuild = build,
                manualMessage = if (manual) "Could not check for updates. Try again when you are online." else "",
            )
            return
        }
        lastConfig = config
        val store = checkStoreAvailability(config.storeUrlFor(platform))
        val decision = decideAppUpdate(installed, config, platform, store)
        lastCheckAt = now
        val latest = store.storeVersion.ifBlank { config.latestFor(platform) }
        val visible = when {
            decision == AppUpdateDecision.None -> AppUpdateDecision.None
            decision == AppUpdateDecision.Mandatory -> AppUpdateDecision.Mandatory
            manual -> AppUpdateDecision.Optional
            reminderDue(
                dismissedVersion = reminderVersion(),
                dismissedAtMillis = reminderAt(),
                latest = latest,
                reminderHours = config.updateReminderHours,
                nowMillis = now,
            ) -> AppUpdateDecision.Optional
            else -> AppUpdateDecision.None
        }
        val manualMessage = when {
            !manual -> ""
            decision == AppUpdateDecision.None && compareAppVersions(installed, config.latestFor(platform)) >= 0 ->
                "You are on the latest version."
            decision == AppUpdateDecision.None && !store.available ->
                "No store update is available for this device right now."
            decision == AppUpdateDecision.None ->
                "You are on the latest version."
            else -> ""
        }
        _state.value = _state.value.copy(
            decision = visible,
            config = config,
            installedVersion = installed,
            installedBuild = build,
            latestVersion = latest,
            storeUrl = config.storeUrlFor(platform),
            checking = false,
            manualMessage = manualMessage,
            storeFailed = false,
            progress = platformUpdateProgress(),
        )
    }

    fun dismissOptional() {
        val current = _state.value
        if (current.decision != AppUpdateDecision.Optional) return
        writeAppUpdateReminder("${current.latestVersion}|${currentTimeMillis()}")
        _state.value = current.copy(decision = AppUpdateDecision.None, manualMessage = "")
    }

    fun startUpdate() {
        val current = _state.value
        if (current.decision == AppUpdateDecision.None) return
        startPlatformUpdate(current.decision == AppUpdateDecision.Mandatory, current.storeUrl)
        refreshProgress()
    }

    fun retryStore() {
        val current = _state.value
        startPlatformUpdate(current.decision == AppUpdateDecision.Mandatory, current.storeUrl)
        _state.value = current.copy(storeFailed = false)
    }

    fun markStoreFailed() {
        _state.value = _state.value.copy(storeFailed = true)
    }

    fun completeFlexible() {
        completeFlexiblePlatformUpdate()
    }

    fun refreshProgress() {
        _state.value = _state.value.copy(progress = platformUpdateProgress())
    }

    fun clearManualMessage() {
        _state.value = _state.value.copy(manualMessage = "")
    }

    private fun reminderVersion(): String = readAppUpdateReminder().orEmpty().substringBefore("|")

    private fun reminderAt(): Long = readAppUpdateReminder().orEmpty().substringAfter("|", "0").toLongOrNull() ?: 0L
}
