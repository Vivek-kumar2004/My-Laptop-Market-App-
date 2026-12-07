package com.mylaptopmarket.designpreview

import androidx.compose.runtime.Composable

@Composable
expect fun PreviewBackHandler(enabled: Boolean, onBack: () -> Unit)
