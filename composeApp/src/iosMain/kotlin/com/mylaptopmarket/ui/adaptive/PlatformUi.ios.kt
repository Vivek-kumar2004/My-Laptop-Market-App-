package com.mylaptopmarket.ui.adaptive

import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIAccessibilityIsReduceTransparencyEnabled
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle

actual fun isIosPlatform(): Boolean = true

actual fun hapticSelect() {
    UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleLight).impactOccurred()
}

actual fun prefersReducedMotion(): Boolean = UIAccessibilityIsReduceMotionEnabled()

actual fun prefersReducedTransparency(): Boolean = UIAccessibilityIsReduceTransparencyEnabled()
