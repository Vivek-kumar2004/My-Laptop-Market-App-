package com.mylaptopmarket.update

enum class AppUpdateDecision {
    None,
    Optional,
    Mandatory,
}

data class AppUpdateConfig(
    val androidLatestVersion: String = "1.1.21",
    val androidMinimumVersion: String = "1.0.0",
    val iosLatestVersion: String = "1.1.21",
    val iosMinimumVersion: String = "1.0.0",
    val androidForceUpdate: Boolean = false,
    val iosForceUpdate: Boolean = false,
    val updatePopupEnabled: Boolean = true,
    val updateNotificationEnabled: Boolean = false,
    val updatesEmergencyDisabled: Boolean = false,
    val updateTitle: String = "A better experience is here!",
    val updateMessage: String = "A new version of My Laptop Market is available. Update now to enjoy the latest features, improvements and bug fixes.",
    val updateChangelog: String = "",
    val updateReminderHours: Int = 24,
    val androidStoreUrl: String = "https://play.google.com/store/apps/details?id=com.mylaptopmarket",
    val iosStoreUrl: String = "https://apps.apple.com/in/app/my-laptop-market/id6811815946",
) {
    fun latestFor(platform: String): String =
        if (platform.equals("android", ignoreCase = true)) androidLatestVersion else iosLatestVersion

    fun minimumFor(platform: String): String =
        if (platform.equals("android", ignoreCase = true)) androidMinimumVersion else iosMinimumVersion

    fun forceFor(platform: String): Boolean =
        if (platform.equals("android", ignoreCase = true)) androidForceUpdate else iosForceUpdate

    fun storeUrlFor(platform: String): String =
        if (platform.equals("android", ignoreCase = true)) androidStoreUrl else iosStoreUrl
}

data class StoreAvailability(
    val available: Boolean = false,
    val storeVersion: String = "",
    val checked: Boolean = false,
)

private val versionPattern = Regex("""^\d+(?:\.\d+){0,3}$""")

fun validAppVersion(value: String): Boolean = versionPattern.matches(value.trim())

fun compareAppVersions(left: String, right: String): Int {
    if (!validAppVersion(left) || !validAppVersion(right)) return 0
    val leftParts = left.trim().split('.').map { it.toInt() }
    val rightParts = right.trim().split('.').map { it.toInt() }
    val size = maxOf(leftParts.size, rightParts.size)
    for (index in 0 until size) {
        val leftValue = leftParts.getOrElse(index) { 0 }
        val rightValue = rightParts.getOrElse(index) { 0 }
        if (leftValue != rightValue) return if (leftValue > rightValue) 1 else -1
    }
    return 0
}

fun decideAppUpdate(
    installed: String,
    config: AppUpdateConfig,
    platform: String,
    store: StoreAvailability,
): AppUpdateDecision {
    if (config.updatesEmergencyDisabled || !config.updatePopupEnabled) return AppUpdateDecision.None
    val latest = config.latestFor(platform)
    val minimum = config.minimumFor(platform)
    if (!validAppVersion(installed) || !validAppVersion(latest) || !validAppVersion(minimum)) {
        return AppUpdateDecision.None
    }
    if (compareAppVersions(installed, latest) >= 0) return AppUpdateDecision.None
    if (!store.checked || !store.available) return AppUpdateDecision.None
    if (store.storeVersion.isNotBlank() && validAppVersion(store.storeVersion) &&
        compareAppVersions(store.storeVersion, installed) <= 0
    ) {
        return AppUpdateDecision.None
    }
    val belowMinimum = compareAppVersions(installed, minimum) < 0
    val storeMeetsMinimum = store.storeVersion.isBlank() ||
        (validAppVersion(store.storeVersion) && compareAppVersions(store.storeVersion, minimum) >= 0)
    return if (belowMinimum && config.forceFor(platform) && storeMeetsMinimum) {
        AppUpdateDecision.Mandatory
    } else {
        AppUpdateDecision.Optional
    }
}

fun reminderDue(
    dismissedVersion: String,
    dismissedAtMillis: Long,
    latest: String,
    reminderHours: Int,
    nowMillis: Long,
): Boolean {
    if (dismissedVersion != latest) return true
    if (dismissedAtMillis <= 0L) return true
    val wait = reminderHours.coerceIn(1, 168) * 60L * 60L * 1000L
    return nowMillis - dismissedAtMillis >= wait
}
