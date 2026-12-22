package com.mylaptopmarket.util

import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSDate
import platform.Foundation.NSURL
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIApplication

actual fun makeCall(phoneNumber: String) {
    val cleanNumber = phoneNumber.filter { it.isDigit() || it == '+' }
    val url = NSURL(string = "tel:$cleanNumber") ?: return
    val app = UIApplication.sharedApplication
    if (app.canOpenURL(url)) {
        app.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
    }
}

actual fun openUrl(url: String) {
    val nsUrl = NSURL(string = url) ?: return
    val app = UIApplication.sharedApplication
    if (app.canOpenURL(nsUrl)) {
        app.openURL(nsUrl, options = emptyMap<Any?, Any>(), completionHandler = null)
    }
}

actual fun sharePlainText(text: String) {
    val controller = platform.UIKit.UIActivityViewController(
        activityItems = listOf(text),
        applicationActivities = null,
    )
    val root = topViewController() ?: return
    root.presentViewController(controller, animated = true, completion = null)
}

private fun topViewController(): platform.UIKit.UIViewController? {
    val app = UIApplication.sharedApplication
    val windows = mutableListOf<platform.UIKit.UIWindow>()
    app.connectedScenes.forEach { scene ->
        val windowScene = scene as? platform.UIKit.UIWindowScene ?: return@forEach
        windowScene.windows.forEach { window ->
            (window as? platform.UIKit.UIWindow)?.let { windows.add(it) }
        }
    }
    if (windows.isEmpty()) app.keyWindow?.let { windows.add(it) }
    val window = windows.firstOrNull { it.isKeyWindow() } ?: windows.firstOrNull()
    var controller = window?.rootViewController
    while (controller?.presentedViewController != null) {
        controller = controller?.presentedViewController
    }
    return controller
}

actual fun currentTimeMillis(): Long =
    (NSDate().timeIntervalSince1970 * 1000.0).toLong()

actual fun currentHourOfDay(): Int =
    NSCalendar.currentCalendar.component(NSCalendarUnitHour, fromDate = NSDate()).toInt()

actual fun currentAppBundleId(): String =
    platform.Foundation.NSBundle.mainBundle.bundleIdentifier ?: "com.mylaptopmarket.app"

@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
actual suspend fun confirmAdminBiometric(): Boolean {
    val context = platform.LocalAuthentication.LAContext()
    val policy = platform.LocalAuthentication.LAPolicyDeviceOwnerAuthenticationWithBiometrics
    if (!context.canEvaluatePolicy(policy, error = null)) return true
    return kotlinx.coroutines.suspendCancellableCoroutine { continuation ->
        context.evaluatePolicy(policy, localizedReason = "Unlock Admin Mode") { success, _ ->
            if (continuation.isActive) continuation.resume(success) {}
        }
    }
}
