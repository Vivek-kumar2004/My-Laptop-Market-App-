package com.mylaptopmarket.ui.adaptive

expect fun isIosPlatform(): Boolean

expect fun hapticSelect()

expect fun prefersReducedMotion(): Boolean

expect fun prefersReducedTransparency(): Boolean

@androidx.compose.runtime.Composable
expect fun rememberIsAppForeground(): Boolean
