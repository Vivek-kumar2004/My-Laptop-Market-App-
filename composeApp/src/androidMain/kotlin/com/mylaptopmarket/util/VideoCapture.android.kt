package com.mylaptopmarket.util

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
actual fun VideoCapture(
    onVideoSelected: (bytes: ByteArray, mime: String) -> Unit,
    onRejected: (String) -> Unit,
    content: @Composable (openCamera: () -> Unit) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selected = rememberUpdatedState(onVideoSelected)
    val rejected = rememberUpdatedState(onRejected)
    val output = remember { mutableListOf<Uri>() }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { success ->
        val uri = output.firstOrNull()
        if (!success || uri == null) return@rememberLauncherForActivityResult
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
            else rejected.value("Could not read this video. Record it again.")
        }
    }
    content {
        val file = File(context.cacheDir, "short-capture.mp4")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        output.clear()
        output.add(uri)
        launcher.launch(uri)
    }
}
