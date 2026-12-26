package com.mylaptopmarket.util

import androidx.compose.runtime.Composable

@Composable
expect fun VideoPicker(
    onVideoSelected: (bytes: ByteArray, mime: String) -> Unit,
    onRejected: (String) -> Unit = {},
    content: @Composable (openGallery: () -> Unit) -> Unit
)
