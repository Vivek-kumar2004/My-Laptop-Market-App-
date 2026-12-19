package com.mylaptopmarket.update

expect fun installedAppVersion(): String

expect fun installedAppBuild(): String

expect fun appUpdatePlatformName(): String

expect suspend fun checkStoreAvailability(storeUrl: String): StoreAvailability

expect fun startPlatformUpdate(mandatory: Boolean, storeUrl: String)

expect fun completeFlexiblePlatformUpdate()

expect fun platformUpdateProgress(): PlatformUpdateProgress

expect fun presentNativeUpdatePrompt(
    mandatory: Boolean,
    title: String,
    message: String,
    updateLabel: String,
    laterLabel: String,
    retryLabel: String,
    onUpdate: () -> Unit,
    onLater: () -> Unit,
    onRetry: () -> Unit,
)

data class PlatformUpdateProgress(
    val downloading: Boolean = false,
    val downloaded: Boolean = false,
    val cancelled: Boolean = false,
    val failed: Boolean = false,
    val percent: Int = 0,
    val message: String = "",
)
