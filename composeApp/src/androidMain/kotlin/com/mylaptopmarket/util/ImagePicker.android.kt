package com.mylaptopmarket.util

import android.net.Uri
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
actual fun ImagePicker(
    selectionLimit: Int,
    onImagesSelected: (List<ByteArray>) -> Unit,
    content: @Composable (onClick: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        scope.launch {
            val limit = if (selectionLimit > 0) selectionLimit else uris.size
            val byteArrays = withContext(Dispatchers.IO) {
                uris.take(limit).mapNotNull { uri ->
                    val original = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    original?.let { compressProductImage(it)?.bytes }
                }
            }
            onImagesSelected(byteArrays)
        }
    }

    content {
        launcher.launch("image/*")
    }
}

actual fun hideKeyboard() {
    val activity = hostActivityOrNull() ?: return
    val view = activity.currentFocus ?: activity.window?.decorView ?: return
    val imm = activity.getSystemService(InputMethodManager::class.java) ?: return
    imm.hideSoftInputFromWindow(view.windowToken, 0)
    view.clearFocus()
}
