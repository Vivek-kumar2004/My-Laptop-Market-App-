package com.mylaptopmarket.update

import com.mylaptopmarket.repository.ApiAppUpdateRepository
import com.mylaptopmarket.util.openUrl
import platform.Foundation.NSBundle

actual fun installedAppVersion(): String =
    (NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String).orEmpty()

actual fun installedAppBuild(): String =
    (NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleVersion") as? String).orEmpty()

actual fun appUpdatePlatformName(): String = "ios"

actual suspend fun checkStoreAvailability(storeUrl: String): StoreAvailability {
    val bundleId = NSBundle.mainBundle.bundleIdentifier.orEmpty()
    if (bundleId.contains("admin") || bundleId.contains("designpreview")) {
        return StoreAvailability(available = false, checked = true)
    }
    val storeVersion = ApiAppUpdateRepository().fetchItunesVersion(bundleId.ifBlank { "com.mylaptopmarket.app" })
        .getOrNull()
        .orEmpty()
    if (storeVersion.isBlank()) {
        return StoreAvailability(available = false, checked = false)
    }
    val installed = installedAppVersion()
    val available = validAppVersion(storeVersion) && validAppVersion(installed) &&
        compareAppVersions(storeVersion, installed) > 0
    return StoreAvailability(available = available, storeVersion = storeVersion, checked = true)
}

actual fun startPlatformUpdate(mandatory: Boolean, storeUrl: String) {
    val target = storeUrl.ifBlank { "https://apps.apple.com/in/app/my-laptop-market/id6811815946" }
    openUrl(target)
}

actual fun completeFlexiblePlatformUpdate() = Unit

actual fun platformUpdateProgress(): PlatformUpdateProgress = PlatformUpdateProgress()

private var nativePromptVisible = false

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
) {
    if (nativePromptVisible) return
    val root = topViewController() ?: return
    nativePromptVisible = true
    val alert = platform.UIKit.UIAlertController.alertControllerWithTitle(
        title,
        message,
        platform.UIKit.UIAlertControllerStyleAlert,
    )
    alert.addAction(
        platform.UIKit.UIAlertAction.actionWithTitle(updateLabel, platform.UIKit.UIAlertActionStyleDefault) {
            nativePromptVisible = false
            onUpdate()
        }
    )
    if (mandatory) {
        alert.addAction(
            platform.UIKit.UIAlertAction.actionWithTitle(retryLabel, platform.UIKit.UIAlertActionStyleDefault) {
                nativePromptVisible = false
                onRetry()
            }
        )
    } else {
        alert.addAction(
            platform.UIKit.UIAlertAction.actionWithTitle(laterLabel, platform.UIKit.UIAlertActionStyleCancel) {
                nativePromptVisible = false
                onLater()
            }
        )
    }
    root.presentViewController(alert, animated = true, completion = null)
}

private fun topViewController(): platform.UIKit.UIViewController? {
    val app = platform.UIKit.UIApplication.sharedApplication
    val windows = mutableListOf<platform.UIKit.UIWindow>()
    app.connectedScenes.forEach { scene ->
        val windowScene = scene as? platform.UIKit.UIWindowScene ?: return@forEach
        windowScene.windows.forEach { window ->
            (window as? platform.UIKit.UIWindow)?.let { windows.add(it) }
        }
    }
    val window = windows.firstOrNull { it.isKeyWindow() } ?: windows.firstOrNull()
    var controller = window?.rootViewController
    while (controller?.presentedViewController != null) {
        controller = controller?.presentedViewController
    }
    return controller
}
