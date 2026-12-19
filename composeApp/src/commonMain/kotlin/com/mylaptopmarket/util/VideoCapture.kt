package com.mylaptopmarket.util

import androidx.compose.runtime.Composable

@Composable
expect fun VideoCapture(
    onVideoSelected: (bytes: ByteArray, mime: String) -> Unit,
    content: @Composable (openCamera: () -> Unit) -> Unit,
)
