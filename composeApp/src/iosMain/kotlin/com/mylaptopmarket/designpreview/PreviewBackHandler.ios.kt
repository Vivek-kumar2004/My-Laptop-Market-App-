package com.mylaptopmarket.designpreview

import androidx.compose.runtime.Composable

@Composable
@Suppress("UNUSED_PARAMETER")
actual fun PreviewBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // iPhone has no system back key. Each screen keeps its own back arrow.
}
