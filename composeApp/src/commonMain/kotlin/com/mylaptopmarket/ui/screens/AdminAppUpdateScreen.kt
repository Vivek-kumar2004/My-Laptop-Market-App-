package com.mylaptopmarket.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylaptopmarket.repository.ApiAdminRepository
import com.mylaptopmarket.repository.AppUpdateConfigDto
import com.mylaptopmarket.ui.theme.BackgroundLight
import com.mylaptopmarket.ui.theme.ErrorRed
import com.mylaptopmarket.ui.theme.SuccessGreen
import com.mylaptopmarket.ui.theme.TextMuted
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminAppUpdateScreen(
    onBackClick: () -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    val repo = remember { ApiAdminRepository() }
    val scope = rememberCoroutineScope()
    var config by remember { mutableStateOf(AppUpdateConfigDto()) }
    var status by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf(false) }
    var confirmSend by remember { mutableStateOf(false) }
    var allowProduction by remember { mutableStateOf(false) }

    fun load() {
        scope.launch {
            repo.appUpdateConfig()
                .onSuccess {
                    config = it
                    status = ""
                    error = false
                }
                .onFailure {
                    status = it.message ?: "Could not load settings"
                    error = true
                }
        }
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(
        containerColor = BackgroundLight,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("App Update Management", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        bottomBar = bottomBar,
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Force update stays off until you turn a switch on.", color = TextMuted, fontSize = 13.sp)
            Field("Latest Android version", config.androidLatestVersion) { config = config.copy(androidLatestVersion = it) }
            Field("Minimum Android version", config.androidMinimumVersion) { config = config.copy(androidMinimumVersion = it) }
            Field("Latest iOS version", config.iosLatestVersion) { config = config.copy(iosLatestVersion = it) }
            Field("Minimum iOS version", config.iosMinimumVersion) { config = config.copy(iosMinimumVersion = it) }
            Toggle("Android force update", config.androidForceUpdate) { config = config.copy(androidForceUpdate = it) }
            Toggle("iOS force update", config.iosForceUpdate) { config = config.copy(iosForceUpdate = it) }
            Toggle("Update popup enabled", config.updatePopupEnabled) { config = config.copy(updatePopupEnabled = it) }
            Toggle("Update notifications enabled", config.updateNotificationEnabled) {
                config = config.copy(updateNotificationEnabled = it)
            }
            Toggle("Emergency disable", config.updatesEmergencyDisabled) {
                config = config.copy(updatesEmergencyDisabled = it)
            }
            Field("Update title", config.updateTitle) { config = config.copy(updateTitle = it) }
            Field("Update message", config.updateMessage, minLines = 3) { config = config.copy(updateMessage = it) }
            Field("What's new", config.updateChangelog, minLines = 3) { config = config.copy(updateChangelog = it) }
            Field("Reminder hours", config.updateReminderHours.toString()) {
                config = config.copy(updateReminderHours = it.toIntOrNull() ?: config.updateReminderHours)
            }
            Field("Android store URL", config.androidStoreUrl) { config = config.copy(androidStoreUrl = it) }
            Field("iOS store URL", config.iosStoreUrl) { config = config.copy(iosStoreUrl = it) }
            if (status.isNotBlank()) {
                Text(status, color = if (error) ErrorRed else SuccessGreen)
            }
            Button(
                onClick = {
                    scope.launch {
                        repo.saveAppUpdateConfig(config)
                            .onSuccess {
                                config = it
                                status = "Settings saved."
                                error = false
                            }
                            .onFailure {
                                status = it.message ?: "Could not save"
                                error = true
                            }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save settings") }
            Button(onClick = { preview = true }, modifier = Modifier.fillMaxWidth()) { Text("Preview update popup") }
            Button(
                onClick = {
                    scope.launch {
                        repo.notifyAppUpdate(dryRun = true, confirmSend = false, allowProduction = false)
                            .onSuccess {
                                status = it
                                error = false
                            }
                            .onFailure {
                                status = it.message ?: "Preview failed"
                                error = true
                            }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Preview update notification") }
            Toggle("Include production devices", allowProduction) { allowProduction = it }
            Button(onClick = { confirmSend = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Send update notification")
            }
        }
    }

    if (preview) {
        AlertDialog(
            onDismissRequest = { preview = false },
            title = { Text(config.updateTitle.ifBlank { "A better experience is here!" }) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(config.updateMessage)
                    Text("Android ${config.androidLatestVersion} · iOS ${config.iosLatestVersion}", color = TextMuted)
                    if (config.updateChangelog.isNotBlank()) Text(config.updateChangelog)
                    Text("What's new and Update Now / Maybe Later appear on the vendor popup.", color = TextMuted, fontSize = 13.sp)
                }
            },
            confirmButton = { TextButton(onClick = { preview = false }) { Text("Close") } },
        )
    }
    if (confirmSend) {
        AlertDialog(
            onDismissRequest = { confirmSend = false },
            title = { Text("Send update notification?") },
            text = {
                Text(
                    if (allowProduction) {
                        "This sends to outdated eligible vendors, including production devices."
                    } else {
                        "Production devices stay excluded. Only sandbox or test tokens can receive this send."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmSend = false
                    scope.launch {
                        repo.notifyAppUpdate(dryRun = false, confirmSend = true, allowProduction = allowProduction)
                            .onSuccess {
                                status = it
                                error = false
                            }
                            .onFailure {
                                status = it.message ?: "Send failed"
                                error = true
                            }
                    }
                }) { Text("Send") }
            },
            dismissButton = { TextButton(onClick = { confirmSend = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Field(label: String, value: String, minLines: Int = 1, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        minLines = minLines,
    )
}

@Composable
private fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
