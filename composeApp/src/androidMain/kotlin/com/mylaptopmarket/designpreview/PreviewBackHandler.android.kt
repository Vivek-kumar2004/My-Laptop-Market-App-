package com.mylaptopmarket.designpreview

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable

@Composable
actual fun PreviewBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}
