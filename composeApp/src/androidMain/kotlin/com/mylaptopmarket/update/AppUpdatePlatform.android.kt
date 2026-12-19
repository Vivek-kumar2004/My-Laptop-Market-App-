package com.mylaptopmarket.update

import com.mylaptopmarket.util.applicationContextOrNull
import com.mylaptopmarket.util.openUrl
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

actual fun installedAppVersion(): String {
    val context = applicationContextOrNull() ?: return ""
    return runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }.getOrDefault("")
}

actual fun installedAppBuild(): String {
    val context = applicationContextOrNull() ?: return ""
    return runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        if (android.os.Build.VERSION.SDK_INT >= 28) info.longVersionCode.toString()
        else @Suppress("DEPRECATION") info.versionCode.toString()
    }.getOrDefault("")
}

actual fun appUpdatePlatformName(): String = "android"

actual suspend fun checkStoreAvailability(storeUrl: String): StoreAvailability {
    return suspendCancellableCoroutine { continuation ->
        AndroidPlayUpdateHost.checkAvailable { available ->
            if (!continuation.isActive) return@checkAvailable
            continuation.resume(
                StoreAvailability(
                    available = available == true,
                    storeVersion = "",
                    checked = available != null,
                )
            )
        }
    }
}

actual fun startPlatformUpdate(mandatory: Boolean, storeUrl: String) {
    AndroidPlayUpdateHost.startUpdate(mandatory, storeUrl) {
        openUrl(storeUrl)
    }
}

actual fun completeFlexiblePlatformUpdate() {
    AndroidPlayUpdateHost.completeFlexible()
}

actual fun platformUpdateProgress(): PlatformUpdateProgress = AndroidPlayUpdateHost.progress.value

actual fun presentNativeUpdatePrompt(
    mandatory: Boolean,
    title: String,
    message: String,
    updateLabel: String,
    laterLabel: String,
    retryLabel: String,
    onUpdate: () -> Unit,
    onLater: () -> Unit,
    onRetry: () -> Unit,
) = Unit
