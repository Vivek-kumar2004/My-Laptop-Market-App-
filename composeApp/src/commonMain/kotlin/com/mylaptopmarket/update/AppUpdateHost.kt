package com.mylaptopmarket.update

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylaptopmarket.ui.adaptive.rememberIsAppForeground
import mylaptopmarket.composeapp.generated.resources.Res
import mylaptopmarket.composeapp.generated.resources.app_icon
import org.jetbrains.compose.resources.painterResource

@Composable
fun AppUpdateHost(hindi: Boolean) {
    val state by AppUpdateController.state.collectAsState()
    val foreground = rememberIsAppForeground()
    LaunchedEffect(Unit) {
        AppUpdateController.check(manual = false, fromForeground = false)
    }
    LaunchedEffect(foreground) {
        if (foreground) {
            AppUpdateController.check(manual = false, fromForeground = true)
        }
    }
    LaunchedEffect(state.progress.downloaded) {
        if (state.progress.downloaded && state.decision != AppUpdateDecision.Mandatory) {
            AppUpdateController.completeFlexible()
        }
    }
    if (state.decision == AppUpdateDecision.None) return
    val mandatory = state.decision == AppUpdateDecision.Mandatory
    val ios = com.mylaptopmarket.ui.adaptive.isIosPlatform()
    val title = if (mandatory) {
        if (hindi) "अपडेट ज़रूरी है" else "Update Required"
    } else {
        state.config.updateTitle.ifBlank {
            if (hindi) "एक बेहतर अनुभव यहाँ है!" else "A better experience is here!"
        }
    }
    val message = if (mandatory) {
        if (hindi) {
            "ऐप इस्तेमाल जारी रखने के लिए My Laptop Market को नवीनतम संस्करण पर अपडेट करें।"
        } else {
            "Please update My Laptop Market to the latest version to continue using the application."
        }
    } else {
        state.config.updateMessage.ifBlank {
            if (hindi) {
                "My Laptop Market का नया संस्करण उपलब्ध है। नई सुविधाओं, सुधारों और बग फ़िक्स के लिए अभी अपडेट करें।"
            } else {
                "A new version of My Laptop Market is available. Update now to enjoy the latest features, improvements and bug fixes."
            }
        }
    }
    if (ios) {
        LaunchedEffect(state.decision, state.latestVersion, state.storeFailed, foreground) {
            if (!foreground) return@LaunchedEffect
            presentNativeUpdatePrompt(
                mandatory = mandatory,
                title = title,
                message = buildString {
                    append(message)
                    append("\n\n")
                    append(if (hindi) "वर्तमान संस्करण ${state.installedVersion}" else "Current version ${state.installedVersion}")
                    append("\n")
                    append(if (hindi) "नवीनतम संस्करण ${state.latestVersion}" else "Latest version ${state.latestVersion}")
                    if (!mandatory && state.config.updateChangelog.isNotBlank()) {
                        append("\n\n")
                        append(state.config.updateChangelog)
                    }
                },
                updateLabel = if (hindi) "अभी अपडेट करें" else "Update Now",
                laterLabel = if (hindi) "बाद में" else "Maybe Later",
                retryLabel = if (hindi) "फिर कोशिश करें" else "Retry",
                onUpdate = { AppUpdateController.startUpdate() },
                onLater = { AppUpdateController.dismissOptional() },
                onRetry = { AppUpdateController.retryStore() },
            )
        }
        return
    }
    AlertDialog(
        onDismissRequest = {
            if (!mandatory) AppUpdateController.dismissOptional()
        },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(
                        painter = painterResource(Res.drawable.app_icon),
                        contentDescription = "My Laptop Market",
                        modifier = Modifier.size(48.dp),
                        contentScale = ContentScale.Fit,
                    )
                    Column {
                        Text(
                            if (hindi) "वर्तमान संस्करण ${state.installedVersion}" else "Current version ${state.installedVersion}",
                            fontSize = 13.sp,
                        )
                        Text(
                            if (hindi) "नवीनतम संस्करण ${state.latestVersion}" else "Latest version ${state.latestVersion}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Text(message)
                if (!mandatory && state.config.updateChangelog.isNotBlank()) {
                    Text(if (hindi) "नया क्या है" else "What's new", fontWeight = FontWeight.SemiBold)
                    Text(state.config.updateChangelog, fontSize = 13.sp)
                }
                if (state.progress.downloading) {
                    LinearProgressIndicator(
                        progress = { (state.progress.percent.coerceIn(0, 100) / 100f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        if (hindi) "अपडेट डाउनलोड हो रहा है ${state.progress.percent}%" else "Downloading update ${state.progress.percent}%",
                        fontSize = 12.sp,
                    )
                }
                if (state.progress.downloaded) {
                    Text(if (hindi) "अपडेट इंस्टॉल करने के लिए तैयार है।" else "The update is ready to install.")
                }
                if (state.storeFailed || state.progress.failed || state.progress.cancelled) {
                    Text(
                        if (hindi) "स्टोर नहीं खुल सका। फिर कोशिश करें।" else "The store could not be opened. Try again.",
                        fontSize = 13.sp,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (state.progress.downloaded) AppUpdateController.completeFlexible()
                else AppUpdateController.startUpdate()
            }) {
                Text(
                    when {
                        state.progress.downloaded -> if (hindi) "इंस्टॉल करें" else "Install"
                        state.storeFailed || state.progress.failed || state.progress.cancelled ->
                            if (hindi) "फिर कोशिश करें" else "Retry"
                        else -> if (hindi) "अभी अपडेट करें" else "Update Now"
                    }
                )
            }
        },
        dismissButton = {
            if (!mandatory) {
                TextButton(onClick = { AppUpdateController.dismissOptional() }) {
                    Text(if (hindi) "बाद में" else "Maybe Later")
                }
            } else if (state.storeFailed || state.progress.failed || state.progress.cancelled) {
                TextButton(onClick = { AppUpdateController.retryStore() }) {
                    Text(if (hindi) "फिर कोशिश करें" else "Retry")
                }
            }
        },
    )
}
