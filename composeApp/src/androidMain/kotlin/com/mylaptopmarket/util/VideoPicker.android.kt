package com.mylaptopmarket.util

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
actual fun VideoPicker(
    onVideoSelected: (bytes: ByteArray, mime: String) -> Unit,
    onRejected: (String) -> Unit,
    content: @Composable (openGallery: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selected = rememberUpdatedState(onVideoSelected)
    val rejected = rememberUpdatedState(onRejected)
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { readVideoBytes(context, uri) }
            }
            result.exceptionOrNull()?.let { error ->
                rejected.value(error.message ?: SHORT_VIDEO_OVER_LIMIT)
                return@launch
            }
            val picked = result.getOrNull()
            if (picked != null) selected.value(picked.first, picked.second)
            else rejected.value("Could not read this video. Choose another file.")
        }
    }
    content {
        launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
    }
}
