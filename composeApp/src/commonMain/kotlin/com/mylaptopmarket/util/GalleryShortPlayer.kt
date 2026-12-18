package com.mylaptopmarket.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
expect fun GalleryShortPlayer(
    url: String,
    modifier: Modifier,
    playing: Boolean = true,
    muted: Boolean = false,
)
