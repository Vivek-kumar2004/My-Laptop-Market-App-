package com.mylaptopmarket.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylaptopmarket.repository.AdminDealerCard
import com.mylaptopmarket.repository.AdminDealerRecordItem
import com.mylaptopmarket.repository.AdminDealerRecords
import com.mylaptopmarket.repository.ApiAdminRepository
import com.mylaptopmarket.ui.theme.PrimaryBlue
import com.mylaptopmarket.util.makeCall
import kotlinx.coroutines.launch

private val profileTabs = listOf(
    "overview" to "Overview",
    "personal" to "Personal",
    "business" to "Business",
    "gst" to "GST",
    "stock" to "Stock",
    "requirements" to "Requirements",
    "shorts" to "Shorts",
    "official" to "Messages",
    "invoices" to "Invoices",
    "warnings" to "Warnings",
    "corrections" to "Corrections",
    "activity" to "Activity",
    "notes" to "Notes",
    "history" to "History",
)

private val editableFields = listOf(
    "contact_person" to "Owner name",
    "username" to "Username",
    "mobile" to "Registered mobile",
    "alt_mobile" to "Alternate mobile",
    "whatsapp" to "WhatsApp",
    "email" to "Email",
    "app_language" to "Language",
    "shop_name" to "Business name",
    "description" to "Description",
    "business_type" to "Business type",
    "billing_address" to "Address",
    "location" to "City",
    "state" to "State",
    "state_code" to "State code",
    "pin_code" to "PIN code",
    "website" to "Website",
    "categories" to "Categories",
    "social_links" to "Social links",
    "logo_url" to "Logo URL",
    "shop_photo" to "Shop photo URL",
    "gstin" to "GSTIN",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDealerProfileScreen(
    dealerId: Int,
    repository: ApiAdminRepository,
    onBack: () -> Unit,
    onMessage: (Int) -> Unit,
    bottomBar: @Composable () -> Unit,
    startEditing: Boolean = false,
) {
    var dealer by remember { mutableStateOf<AdminDealerCard?>(null) }
    var records by remember { mutableStateOf(AdminDealerRecords()) }
    var error by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("overview") }
    var editing by remember { mutableStateOf(startEditing) }
    var fields by remember { mutableStateOf(mapOf<String, String>()) }
    var original by remember { mutableStateOf(mapOf<String, String>()) }
    var confirmSave by remember { mutableStateOf(false) }
    var discard by remember { mutableStateOf(false) }
    var adminPassword by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var more by remember { mutableStateOf(false) }
    var action by remember { mutableStateOf("") }
    var actionText by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var showSecurity by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            repository.dealerProfile(dealerId).onSuccess {
                dealer = it.dealer
                records = it.records
                val raw = it.dealer?.raw.orEmpty()
                original = raw
                if (!editing || fields.isEmpty()) fields = raw
                error = ""
            }.onFailure { error = it.message ?: "Could not load dealer" }
        }
    }
    LaunchedEffect(dealerId) { load() }

    val dirty = editing && fields != original
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val current = dealer
                    Text(if (editing) "Edit profile" else current?.shopName?.ifBlank { current.displayName }?.ifBlank { "Dealer" } ?: "Dealer")
                },
                navigationIcon = {
                    TextButton(onClick = {
                        if (dirty) discard = true else if (editing) editing = false else onBack()
                    }) { Text("Back") }
                },
                actions = {
                    if (!editing) TextButton(onClick = {
                        fields = original
                        editing = true
                    }) { Text("Edit Profile") }
                },
            )
        },
        bottomBar = {
            if (editing) {
                Button(
                    onClick = { confirmSave = true },
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                ) { Text("Save Changes") }
            } else bottomBar()
        },
        containerColor = Color.White,
    ) { padding ->
        val row = dealer
        LazyColumn(
            Modifier.padding(padding).imePadding().fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (row == null) item { Text(error.ifBlank { "Loading dealer" }) }
            else if (editing) {
                item { Text("Update authorised dealer information. Unchanged fields stay as they are.", color = Color(0xFF5B6B7C)) }
                items(editableFields) { (key, label) ->
                    OutlinedTextField(
                        value = fields[key].orEmpty(),
                        onValueChange = { fields = fields + (key to it) },
                        label = { Text(label) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    OutlinedTextField(newPassword, { newPassword = it }, label = { Text("Set new password") }, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(adminPassword, { adminPassword = it }, label = { Text("Administrator password for sensitive changes") }, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(reason, { reason = it }, label = { Text("Reason for change") }, modifier = Modifier.fillMaxWidth())
                }
            } else {
                item { Text(row.shopName.ifBlank { row.displayName }.ifBlank { "Dealer #${row.id}" }, fontWeight = FontWeight.Bold, fontSize = 22.sp) }
                item { Text("Dealer #${row.id} · @${row.username} · ${row.accountStatus.ifBlank { if (row.status == 1) "Enabled" else "Disabled" }}") }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { fields = original; editing = true }) { Text("Edit Profile") }
                        Button(onClick = { more = true }) { Text("More Actions") }
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(profileTabs) { (key, label) ->
                            FilterChip(selected = tab == key, onClick = { tab = key }, label = { Text(label) })
                        }
                    }
                }
                if (notice.isNotBlank()) item { Text(notice, color = PrimaryBlue) }
                if (error.isNotBlank()) item { Text(error, color = Color(0xFFB42318)) }
                when (tab) {
                    "personal" -> {
                        item { Info("Dealer ID", row.id.toString()) }
                        item { Info("Owner name", row.contactPerson) }
                        item { Info("Username", row.username) }
                        item { Info("Registered mobile", row.mobile) }
                        item { Info("Alternate mobile", row.altMobile) }
                        item { Info("WhatsApp", row.whatsapp) }
                        item { Info("Email", row.email) }
                        item { Info("Preferred language", row.appLanguage) }
                    }
                    "business" -> {
                        item { Info("Business name", row.shopName) }
                        item { Info("Description", row.description) }
                        item { Info("Business type", row.businessType) }
                        item { Info("Address", row.billingAddress) }
                        item { Info("City", row.location) }
                        item { Info("State", row.state) }
                        item { Info("PIN code", row.pinCode) }
                        item { Info("Website", row.website) }
                        item { Info("Categories", row.categories) }
                        item { Info("Social links", row.socialLinks) }
                        item { Info("Logo", row.logoUrl.ifBlank { "Not recorded" }) }
                        item { Info("Shop photograph", row.shopPhoto.ifBlank { row.shopPhotoUrl }.ifBlank { "Not recorded" }) }
                    }
                    "gst" -> {
                        item { Info("GSTIN", row.gstin) }
                        item { Info("Legal business name", row.gstLegalName) }
                        item { Info("GST status", row.gstStatus) }
                        item { Info("Verification", if (row.gstVerified) "GST verified" else row.gstVerificationState.ifBlank { "GST unverified" }) }
                        item { Info("Verification date", row.gstVerifiedAt) }
                        item { Info("Rejection reason", row.gstRejectionReason) }
                        item { Info("Pending verification", if (row.gstPending) "Pending" else "Not pending") }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { scope.launch { repository.dealerGstAction(dealerId, "recheck", row.raw["gstin"].orEmpty()).onSuccess { notice = it; load() }.onFailure { error = it.message ?: "" } } }) { Text("Recheck GST") }
                                if (!row.gstVerified && row.gstVerificationState == "needs_review") {
                                    Button(onClick = { scope.launch { repository.dealerGstAction(dealerId, "approve", row.raw["gstin"].orEmpty()).onSuccess { notice = it; load() }.onFailure { error = it.message ?: "" } } }) { Text("Review exception and approve") }
                                }
                                Button(onClick = { action = "gst_reject" }) { Text("Reject GST verification") }
                                Button(onClick = { scope.launch { repository.dealerGstAction(dealerId, "revoke").onSuccess { notice = it; load() }.onFailure { error = it.message ?: "" } } }) { Text("Revoke GST verification") }
                                Button(onClick = { action = "gst_docs" }) { Text("Request updated documents") }
                            }
                        }
                    }
                    "stock" -> items(records.products) { RecordRow(it) }
                    "requirements" -> items(records.requirements) { RecordRow(it) }
                    "shorts" -> items(records.shorts) { RecordRow(it) }
                    "official" -> items(records.official) { RecordRow(it) }
                    "invoices" -> items(records.invoices) { RecordRow(it) }
                    "warnings" -> items(records.warnings) { RecordRow(it) }
                    "corrections" -> items(records.corrections) { RecordRow(it) }
                    "activity" -> items(records.timeline) { RecordRow(it.copy(title = it.label.ifBlank { it.title }, extra = it.at.ifBlank { it.extra })) }
                    "notes" -> {
                        items(records.notes) { RecordRow(it.copy(title = it.body.ifBlank { it.title }, extra = it.adminUsername)) }
                        item { OutlinedTextField(note, { note = it }, label = { Text("Internal note") }, modifier = Modifier.fillMaxWidth()) }
                        item { Button(onClick = { scope.launch { repository.saveDealerNote(dealerId, note).onSuccess { notice = it; note = ""; load() }.onFailure { error = it.message ?: "" } } }) { Text("Save note") } }
                    }
                    "history" -> items(records.history) { RecordRow(it.copy(title = it.action.ifBlank { it.title }, extra = "${it.adminUsername} · ${it.createdLabel}")) }
                    else -> {
                        item { Info("Owner", row.contactPerson) }
                        item { Info("Mobile", row.mobile) }
                        item { Info("Email", row.email) }
                        item { Info("Address", row.billingAddress.ifBlank { "${row.location}, ${row.state}" }) }
                        item { Info("GSTIN", "${row.gstin} · ${if (row.gstVerified) "Verified" else "Not verified"}") }
                        item { Info("Registered", row.createdLabel) }
                        item { Info("Last login", row.lastLoginLabel) }
                        item { Info("Last activity", row.lastActiveLabel) }
                        item { Info("Approval", row.applicationStatus) }
                        item { Info("Suspension", row.suspensionStatus) }
                        item { Info("App version", row.appVersion) }
                        item { Info("Operating system", row.operatingSystem) }
                        item { Info("Notifications", if (row.notificationRegistered) "Registered" else "Not recorded") }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Account Security", fontWeight = FontWeight.Bold)
                                Text("Existing passwords are never shown. Reset, change, or revoke sessions after administrator confirmation.", color = Color(0xFF5B6B7C), fontSize = 12.sp)
                                Button(onClick = { action = "password_reset" }) { Text("Send password reset") }
                                Button(onClick = { showSecurity = true }) { Text("Set a new password") }
                                Button(onClick = { action = "revoke_sessions" }) { Text("Revoke active sessions") }
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onMessage(row.id) }) { Text("Message") }
                                Button(onClick = { if (row.mobile.isNotBlank() && row.mobile != "Not recorded") makeCall(row.mobile) }) { Text("Call") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmSave) {
        val changes = editableFields.mapNotNull { (key, label) ->
            val before = original[key].orEmpty()
            val after = fields[key].orEmpty()
            if (before != after) "$label: $before → $after" else null
        }
        AlertDialog(
            onDismissRequest = { confirmSave = false },
            title = { Text("Confirm profile changes") },
            text = { Text((changes.ifEmpty { listOf("No field changes.") } + if (newPassword.isNotBlank()) listOf("Password: set a new password") else emptyList()).joinToString("\n")) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        if (changes.isNotEmpty()) {
                            repository.updateDealerProfile(dealerId, fields, confirm = true, adminPassword = adminPassword, reason = reason)
                                .onSuccess { notice = it.message ?: "Dealer profile updated."; editing = false }
                                .onFailure { error = it.message ?: "Could not save" }
                        }
                        if (newPassword.isNotBlank()) {
                            repository.setDealerPassword(dealerId, newPassword, adminPassword, reason)
                                .onSuccess { notice = it; newPassword = "" }
                                .onFailure { error = it.message ?: "Could not update password" }
                        }
                        confirmSave = false
                        load()
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { confirmSave = false }) { Text("Cancel") } },
        )
    }
    if (discard) {
        AlertDialog(
            onDismissRequest = { discard = false },
            title = { Text("Discard unsaved changes?") },
            text = { Text("Your edits have not been saved.") },
            confirmButton = { TextButton(onClick = { discard = false; editing = false; fields = original }) { Text("Discard") } },
            dismissButton = { TextButton(onClick = { discard = false }) { Text("Keep editing") } },
        )
    }
    if (more) {
        AlertDialog(
            onDismissRequest = { more = false },
            title = { Text("More Actions") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "approve" to "Approve Account",
                        "reject" to "Reject Application",
                        "request_info" to "Request Information",
                        "activate" to "Activate Account",
                        "deactivate" to "Deactivate Account",
                        "suspend" to "Suspend Account",
                        "restore" to "Restore Account",
                        "password_reset" to "Send Password Reset",
                        "revoke_sessions" to "Revoke Active Sessions",
                        "delete" to "Delete Account",
                    ).forEach { (key, label) ->
                        TextButton(onClick = { more = false; action = key }) { Text(label) }
                    }
                    TextButton(onClick = { more = false; onMessage(dealerId) }) { Text("Send Official Message") }
                    TextButton(onClick = { more = false; tab = "activity" }) { Text("View Activity History") }
                    TextButton(onClick = { more = false; tab = "notes" }) { Text("Add Internal Note") }
                }
            },
            confirmButton = { TextButton(onClick = { more = false }) { Text("Close") } },
        )
    }
    if (showSecurity) {
        AlertDialog(
            onDismissRequest = { showSecurity = false },
            title = { Text("Set a new password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("The current password cannot be viewed. Enter a new password and your administrator password.")
                    OutlinedTextField(newPassword, { newPassword = it }, label = { Text("New dealer password") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(adminPassword, { adminPassword = it }, label = { Text("Administrator password") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(reason, { reason = it }, label = { Text("Reason") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        repository.setDealerPassword(dealerId, newPassword, adminPassword, reason)
                            .onSuccess { notice = it; newPassword = ""; showSecurity = false }
                            .onFailure { error = it.message ?: "Could not update password" }
                    }
                }) { Text("Save password") }
            },
            dismissButton = { TextButton(onClick = { showSecurity = false }) { Text("Cancel") } },
        )
    }
    if (action.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { action = "" },
            title = { Text("Confirm action") },
            text = {
                Column {
                    Text(
                        when (action) {
                            "delete" -> "Permanent deletion removes this dealer account. Type DELETE to confirm."
                            "suspend", "deactivate" -> "The account can be restored later. Listings stay stored."
                            else -> "Confirm this administrator action."
                        }
                    )
                    if (action in setOf("reject", "request_info", "gst_reject", "gst_docs", "delete", "revoke_sessions")) {
                        OutlinedTextField(actionText, { actionText = it }, label = { Text(if (action == "delete") "Type DELETE" else "Reason or confirmation") })
                    }
                    if (action in setOf("delete", "revoke_sessions")) {
                        OutlinedTextField(adminPassword, { adminPassword = it }, label = { Text("Administrator password") })
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        when (action) {
                            "password_reset" -> repository.sendDealerPasswordReset(dealerId)
                            "gst_reject" -> repository.dealerGstAction(dealerId, "reject", reason = actionText)
                            "gst_docs" -> repository.dealerGstAction(dealerId, "request_docs", reason = actionText)
                            "reject" -> repository.rejectDealer(dealerId, actionText).map { it }
                            "request_info" -> repository.requestDealerInfo(dealerId, actionText).map { it }
                            else -> repository.dealerAccountAction(dealerId, action, actionText, adminPassword, actionText)
                        }.onSuccess { notice = it; load() }.onFailure { error = it.message ?: "Action failed" }
                        action = ""
                        actionText = ""
                    }
                }) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { action = "" }) { Text("Cancel") } },
        )
    }
}


@Composable
private fun Info(label: String, value: String) {
    Column(Modifier.fillMaxWidth().background(Color(0xFFF4F7FB), RoundedCornerShape(12.dp)).padding(12.dp)) {
        Text(label, color = Color(0xFF5B6B7C), fontSize = 12.sp)
        Text(value.ifBlank { "Not recorded" }, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun RecordRow(row: AdminDealerRecordItem) {
    Column(Modifier.fillMaxWidth().background(Color(0xFFF4F7FB), RoundedCornerShape(12.dp)).padding(12.dp)) {
        Text(row.title.ifBlank { row.body }.ifBlank { "Record" }, fontWeight = FontWeight.SemiBold)
        Text(listOf(row.status, row.extra, row.createdLabel).filter { it.isNotBlank() }.joinToString(" · "), color = Color(0xFF5B6B7C), fontSize = 12.sp)
    }
}
