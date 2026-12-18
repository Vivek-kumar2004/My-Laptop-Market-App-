package com.mylaptopmarket.ui.adaptive

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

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

@Composable
actual fun rememberIsAppForeground(): Boolean {
    val activity = com.mylaptopmarket.util.hostActivityOrNull() as? ComponentActivity
    var foreground by remember { mutableStateOf(true) }
    DisposableEffect(activity) {
        val owner = activity ?: return@DisposableEffect onDispose { }
        val observer = LifecycleEventObserver { _, event ->
            foreground = event != Lifecycle.Event.ON_STOP &&
                owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return foreground
}
