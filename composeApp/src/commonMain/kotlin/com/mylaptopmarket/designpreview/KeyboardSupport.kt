package com.mylaptopmarket.designpreview

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylaptopmarket.util.hideKeyboard

@Composable
fun Modifier.dismissKeyboardOnTap(): Modifier {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    return pointerInput(focusManager, keyboard) {
        detectTapGestures {
            focusManager.clearFocus()
            keyboard?.hide()
            hideKeyboard()
        }
    }
}

fun dealerKeyboardOptions(
    number: Boolean = false,
    search: Boolean = false,
    send: Boolean = false,
    next: Boolean = false,
    multiline: Boolean = false,
): KeyboardOptions = KeyboardOptions(
    keyboardType = if (number) KeyboardType.Number else KeyboardType.Text,
    imeAction = when {
        send -> ImeAction.Send
        search -> ImeAction.Search
        next -> ImeAction.Next
        multiline -> ImeAction.Default
        else -> ImeAction.Done
    },
)

@Composable
fun dealerKeyboardActions(
    onSearch: (() -> Unit)? = null,
    onSend: (() -> Unit)? = null,
    onDone: (() -> Unit)? = null,
): KeyboardActions {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    fun dismiss() {
        focusManager.clearFocus()
        keyboard?.hide()
        hideKeyboard()
        onDone?.invoke()
    }
    return KeyboardActions(
        onSearch = {
            onSearch?.invoke()
            dismiss()
        },
        onSend = {
            onSend?.invoke()
            dismiss()
        },
        onDone = { dismiss() },
        onGo = { dismiss() },
        onNext = { focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Next) },
    )
}

@Composable
fun NumericKeyboardDoneBar(visible: Boolean) {
    if (!visible) return
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    Box(
        Modifier
            .fillMaxWidth()
            .imePadding()
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        TextButton(
            onClick = {
                focusManager.clearFocus()
                keyboard?.hide()
                hideKeyboard()
            },
        ) {
            Text("Done", color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }
    }
}
