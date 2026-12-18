package com.mylaptopmarket.ui.adaptive

import android.os.Build
import android.view.HapticFeedbackConstants

actual fun isIosPlatform(): Boolean = false

actual fun hapticSelect() {
    val view = com.mylaptopmarket.util.hostActivityOrNull()?.window?.decorView ?: return
    val type = if (Build.VERSION.SDK_INT >= 30) {
        HapticFeedbackConstants.CONFIRM
    } else {
        HapticFeedbackConstants.KEYBOARD_TAP
    }
    view.performHapticFeedback(type)
}

actual fun prefersReducedMotion(): Boolean {
    val context = com.mylaptopmarket.util.applicationContextOrNull() ?: return false
    return android.provider.Settings.Global.getFloat(
        context.contentResolver,
        android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    ) == 0f
}

actual fun prefersReducedTransparency(): Boolean = false
