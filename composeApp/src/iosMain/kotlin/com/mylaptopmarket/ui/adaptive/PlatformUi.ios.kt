package com.mylaptopmarket.ui.adaptive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import platform.Foundation.NSNotificationCenter
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIAccessibilityIsReduceTransparencyEnabled
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle

actual fun isIosPlatform(): Boolean = true

actual fun hapticSelect() {
    UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleLight).impactOccurred()
}

actual fun prefersReducedMotion(): Boolean = UIAccessibilityIsReduceMotionEnabled()

actual fun prefersReducedTransparency(): Boolean = UIAccessibilityIsReduceTransparencyEnabled()

@Composable
actual fun rememberIsAppForeground(): Boolean {
    var foreground by remember { mutableStateOf(true) }
    DisposableEffect(Unit) {
        val center = NSNotificationCenter.defaultCenter
        val background = center.addObserverForName(
            UIApplicationDidEnterBackgroundNotification,
            null,
            null,
        ) { foreground = false }
        val active = center.addObserverForName(
            UIApplicationDidBecomeActiveNotification,
            null,
            null,
        ) { foreground = true }
        onDispose {
            center.removeObserver(background)
            center.removeObserver(active)
        }
    }
    return foreground
}
