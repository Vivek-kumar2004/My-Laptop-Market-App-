package com.mylaptopmarket.ui.screens

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

@Composable
fun rememberAdminKeyboardDismiss(): () -> Unit {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    return {
        focusManager.clearFocus(force = true)
        keyboard?.hide()
    }
}

fun Modifier.adminDismissKeyboardOnTap(onDismiss: () -> Unit): Modifier =
    pointerInput(onDismiss) {
        detectTapGestures(onTap = { onDismiss() })
    }

@Composable
fun AdminKeyboardDoneBar(visible: Boolean, onDone: () -> Unit) {
    if (!visible) return
    Row(
        Modifier.fillMaxWidth().imePadding().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onDone) { Text("Done") }
    }
}

fun adminSearchKeyboardOptions(): KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)

fun adminDoneKeyboardOptions(): KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)

fun adminKeyboardActions(onDone: () -> Unit): KeyboardActions =
    KeyboardActions(onSearch = { onDone() }, onDone = { onDone() }, onGo = { onDone() })
