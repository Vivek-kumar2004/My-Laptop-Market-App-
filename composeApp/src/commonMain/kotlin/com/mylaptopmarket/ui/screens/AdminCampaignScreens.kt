package com.mylaptopmarket.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylaptopmarket.repository.AdminDealerSuggestItem
import com.mylaptopmarket.repository.ApiAdminRepository
import com.mylaptopmarket.repository.OfficialCampaignData
import com.mylaptopmarket.ui.theme.PrimaryBlue
import kotlinx.coroutines.launch

private val campaignTypes = listOf(
    "general" to "General Announcement",
    "promotional" to "Promotional Offer",
    "new_feature" to "New Feature",
    "app_update" to "App Update",
    "stock_reminder" to "Stock Upload Reminder",
    "requirement_reminder" to "Requirement Reminder",
    "inactive_dealer" to "Inactive Dealer Reminder",
    "welcome" to "Welcome Message",
    "festival" to "Festival Greetings",
    "maintenance" to "Maintenance Notice",
    "custom" to "Custom Message",
)

private val audiences = listOf(
    "all" to "All eligible dealers",
    "individual" to "Individual dealer",
    "selected" to "Multiple selected dealers",
    "new" to "Newly registered dealers",
    "registered_today" to "Registered today",
    "registered_yesterday" to "Registered yesterday",
    "verified" to "Verified dealers",
    "unverified" to "Unverified dealers",
    "never_stock" to "Never uploaded stock",
    "never_requirements" to "Never posted requirements",
    "never_shorts" to "Never uploaded Shorts",
    "inactive_7" to "Inactive 7 days",
    "inactive_15" to "Inactive 15 days",
    "inactive_30" to "Inactive 30 days",
    "city" to "Specific city",
    "state" to "Specific state",
    "android" to "Android users",
    "ios" to "iOS users",
    "outdated" to "Outdated app versions",
)

private val actions = listOf(
    "Update Now", "Upload Stock", "Post Requirement", "Explore Market", "Watch Shorts",
    "Complete Profile", "Submit GST", "Contact Support", "View Product", "Learn More",
)

private val templates = listOf(
    Triple("Discover our latest features!", "Explore new ways to showcase your stock and connect with buyers on My Laptop Market.", "Explore Market"),
    Triple("Your marketplace just got better!", "Update My Laptop Market to enjoy the latest features, performance improvements and bug fixes.", "Update Now"),
    Triple("Have stock ready to sell?", "Upload your latest inventory and connect with dealers across India.", "Upload Stock"),
    Triple("Showcase your stock with Shorts!", "Upload a short video of your products and give buyers a closer look at your inventory.", "Watch Shorts"),
    Triple("We've missed you!", "Discover the latest stock and buying requirements on My Laptop Market.", "Explore Market"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCampaignHubScreen(
    repository: ApiAdminRepository,
    onCreate: () -> Unit,
    onBack: () -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    var section by remember { mutableStateOf("all") }
    var rows by remember { mutableStateOf(listOf<OfficialCampaignData>()) }
    var status by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    fun load() {
        scope.launch {
            val filter = when (section) {
                "drafts" -> "draft"
                "scheduled" -> "scheduled"
                "sent", "history" -> "sent"
                else -> ""
            }
            repository.campaignList(filter).onSuccess { rows = it }.onFailure { status = it.message ?: "Could not load campaigns" }
        }
    }
    LaunchedEffect(section) { load() }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Marketing & Campaigns") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
                actions = { TextButton(onClick = onCreate) { Text("Create") } },
            )
        },
        bottomBar = bottomBar,
        containerColor = Color.White,
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            LazyRow(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("all" to "All", "drafts" to "Drafts", "scheduled" to "Scheduled", "sent" to "Sent", "templates" to "Templates", "analytics" to "Analytics", "history" to "History")) { (key, label) ->
                    FilterChip(selected = section == key, onClick = { section = key }, label = { Text(label, maxLines = 1) })
                }
            }
            if (section == "templates") {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(templates) { item ->
                        Column(Modifier.fillMaxWidth().background(Color(0xFFF4F7FB), RoundedCornerShape(14.dp)).clickable(onClick = onCreate).padding(14.dp)) {
                            Text(item.first, fontWeight = FontWeight.Bold)
                            Text(item.second, color = Color(0xFF5B6775), fontSize = 13.sp)
                            Text(item.third, color = PrimaryBlue, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (section == "analytics") {
                        item { Text("Push accepted by the provider is not confirmed device delivery. Opens and clicks stay unavailable until tracked.", color = Color(0xFF5B6775), fontSize = 12.sp) }
                    }
                    items(rows, key = { it.id }) { row ->
                        Column(Modifier.fillMaxWidth().background(Color(0xFFF4F7FB), RoundedCornerShape(14.dp)).padding(14.dp)) {
                            Text(row.title ?: row.id, fontWeight = FontWeight.Bold)
                            Text("${row.status ?: "draft"} · ${row.recipientCount} eligible · ${row.sent} sent · ${row.read} read", color = Color(0xFF5B6775), fontSize = 12.sp)
                            Row {
                                TextButton(onClick = { scope.launch { repository.duplicateCampaign(row.id).onSuccess { load() } } }) { Text("Duplicate") }
                                if (row.status in listOf("draft", "scheduled", "queued")) {
                                    TextButton(onClick = { scope.launch { repository.cancelCampaign(row.id).onSuccess { load() } } }) { Text("Cancel") }
                                }
                            }
                        }
                    }
                    if (status.isNotBlank()) item { Text(status, color = Color(0xFFB42318)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCampaignComposerScreen(
    repository: ApiAdminRepository,
    onBack: () -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    var step by remember { mutableStateOf(1) }
    var campaignType by remember { mutableStateOf("general") }
    var delivery by remember { mutableStateOf("both") }
    var audience by remember { mutableStateOf("all") }
    var dealerQuery by remember { mutableStateOf("") }
    var dealerSuggestions by remember { mutableStateOf<List<AdminDealerSuggestItem>>(emptyList()) }
    var selectedDealers by remember { mutableStateOf<List<AdminDealerSuggestItem>>(emptyList()) }
    var city by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var internalName by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var bodyEn by remember { mutableStateOf("") }
    var bodyHi by remember { mutableStateOf("") }
    var banner by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var pdfUrl by remember { mutableStateOf("") }
    var website by remember { mutableStateOf("") }
    var appLink by remember { mutableStateOf("") }
    var cta by remember { mutableStateOf("Explore Market") }
    var allowReplies by remember { mutableStateOf(true) }
    var scheduleAt by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    var confirmBroadcast by remember { mutableStateOf(false) }
    var previewCount by remember { mutableStateOf<Int?>(null) }
    var previewRows by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun payload(action: String): String {
        val ids = selectedDealers.joinToString(",") { it.id.toString() }
        val sendPush = delivery != "in_app"
        return """{"action":"$action","campaign_type":"$campaignType","delivery_method":"$delivery","audience":"$audience","filters":["$audience"],"dealer_ids":[$ids],"city":${json(city)},"state":${json(state)},"internal_name":${json(internalName)},"title":${json(title)},"body_en":${json(bodyEn)},"body_hi":${json(bodyHi)},"banner_url":${json(banner)},"image_url":${json(imageUrl)},"pdf_url":${json(pdfUrl)},"website_link":${json(website)},"app_link":${json(appLink)},"cta":${json(cta)},"allow_replies":$allowReplies,"send_push":$sendPush,"schedule_at":${json(scheduleAt)},"confirm_broadcast":$confirmBroadcast}"""
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Campaign") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
        bottomBar = bottomBar,
        containerColor = Color.White,
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Step $step of 6", color = PrimaryBlue, fontWeight = FontWeight.Bold)
            when (step) {
                1 -> campaignTypes.forEach { (key, label) ->
                    Text(label, modifier = Modifier.fillMaxWidth().background(if (campaignType == key) Color(0xFFE8F1FC) else Color(0xFFF4F7FB), RoundedCornerShape(12.dp)).clickable { campaignType = key }.padding(14.dp), fontWeight = FontWeight.SemiBold)
                }
                2 -> {
                    listOf("push" to "Push Notification Only", "in_app" to "Official In-App Message Only", "both" to "Both Push and In-App Message").forEach { (key, label) ->
                        Text(label, modifier = Modifier.fillMaxWidth().background(if (delivery == key) Color(0xFFE8F1FC) else Color(0xFFF4F7FB), RoundedCornerShape(12.dp)).clickable { delivery = key }.padding(14.dp))
                    }
                    Text("My Laptop Market  ✓  Official Account", fontWeight = FontWeight.Bold, color = PrimaryBlue)
                }
                3 -> {
                    audiences.forEach { (key, label) ->
                        Text(label, modifier = Modifier.fillMaxWidth().background(if (audience == key) Color(0xFFE8F1FC) else Color(0xFFF4F7FB), RoundedCornerShape(12.dp)).clickable { audience = key }.padding(12.dp))
                    }
                    OutlinedTextField(
                        dealerQuery,
                        { dealerQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Search dealer name, number or city") },
                    )
                    LaunchedEffect(dealerQuery) {
                        if (dealerQuery.isBlank()) {
                            dealerSuggestions = emptyList()
                        } else {
                            repository.suggestDealers(dealerQuery).onSuccess { dealerSuggestions = it }
                        }
                    }
                    dealerSuggestions.forEach { row ->
                        Text(
                            "${row.shopName.ifBlank { row.username }} · ${row.mobile} · ${row.location}",
                            modifier = Modifier.fillMaxWidth().background(Color(0xFFF4F7FB), RoundedCornerShape(12.dp)).clickable {
                                if (selectedDealers.none { it.id == row.id }) selectedDealers = selectedDealers + row
                                dealerQuery = ""
                                dealerSuggestions = emptyList()
                            }.padding(12.dp),
                        )
                    }
                    selectedDealers.forEach { row ->
                        Text(
                            "${row.shopName.ifBlank { row.username }} ×",
                            modifier = Modifier.fillMaxWidth().background(Color(0xFFE8F1FC), RoundedCornerShape(12.dp)).clickable {
                                selectedDealers = selectedDealers.filterNot { it.id == row.id }
                            }.padding(12.dp),
                        )
                    }
                    OutlinedTextField(city, { city = it }, modifier = Modifier.fillMaxWidth(), label = { Text("City") })
                    OutlinedTextField(state, { state = it }, modifier = Modifier.fillMaxWidth(), label = { Text("State") })
                    Button(onClick = {
                        scope.launch {
                            repository.previewCampaign(payload("preview")).onSuccess {
                                previewCount = it.count
                                previewRows = it.data.joinToString { row -> row.shopName ?: row.username ?: "#${row.id}" }
                            }.onFailure { status = it.message ?: "Preview failed" }
                        }
                    }) { Text("Refresh recipient count") }
                    Text(previewCount?.let { "$it eligible recipients" } ?: "Recipient count unavailable until previewed")
                    if (previewRows.isNotBlank()) Text(previewRows, fontSize = 12.sp, color = Color(0xFF5B6775))
                }
                4 -> {
                    templates.forEach { item ->
                        Text(item.first, modifier = Modifier.fillMaxWidth().clickable {
                            title = item.first
                            bodyEn = item.second
                            cta = item.third
                            internalName = item.first
                        }.padding(8.dp), color = PrimaryBlue)
                    }
                    OutlinedTextField(internalName, { internalName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Internal campaign name") })
                    OutlinedTextField(title, { title = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Notification title") })
                    OutlinedTextField(bodyEn, { bodyEn = it }, modifier = Modifier.fillMaxWidth(), label = { Text("English message") })
                    Text("${bodyEn.length} characters", fontSize = 12.sp, color = Color(0xFF5B6775))
                    OutlinedTextField(bodyHi, { bodyHi = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Hindi message") })
                    Text("${bodyHi.length} characters", fontSize = 12.sp, color = Color(0xFF5B6775))
                    OutlinedTextField(banner, { banner = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Banner image URL") })
                    OutlinedTextField(imageUrl, { imageUrl = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Image attachment URL") })
                    OutlinedTextField(pdfUrl, { pdfUrl = it }, modifier = Modifier.fillMaxWidth(), label = { Text("PDF attachment URL") })
                    OutlinedTextField(website, { website = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Website link") })
                    OutlinedTextField(appLink, { appLink = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Application deep link") })
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Allow dealer replies")
                        Switch(allowReplies, { allowReplies = it })
                    }
                    Text("Variables: {dealerName} {businessName} {city} {appVersion}", fontSize = 12.sp, color = Color(0xFF5B6775))
                    Column(Modifier.fillMaxWidth().background(Color(0xFFF4F7FB), RoundedCornerShape(14.dp)).padding(12.dp)) {
                        Text("Notification preview", fontWeight = FontWeight.Bold)
                        Text(title.ifBlank { "Campaign title" }, fontWeight = FontWeight.SemiBold)
                        Text(bodyEn.ifBlank { "Message body" }, fontSize = 13.sp)
                    }
                    Column(Modifier.fillMaxWidth().background(Color(0xFFE8F1FC), RoundedCornerShape(14.dp)).padding(12.dp)) {
                        Text("My Laptop Market  ✓ Official Account", fontWeight = FontWeight.Bold, color = PrimaryBlue)
                        Text(title.ifBlank { "Campaign title" })
                        Text(bodyEn.ifBlank { "Message body" }, fontSize = 13.sp)
                        if (cta.isNotBlank()) Text(cta, color = PrimaryBlue, fontWeight = FontWeight.Bold)
                    }
                }
                5 -> actions.forEach { label ->
                    Text(label, modifier = Modifier.fillMaxWidth().background(if (cta == label) Color(0xFFE8F1FC) else Color(0xFFF4F7FB), RoundedCornerShape(12.dp)).clickable { cta = label }.padding(12.dp))
                }
                else -> {
                    OutlinedTextField(scheduleAt, { scheduleAt = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Schedule IST YYYY-MM-DD HH:MM") })
                    Text("Title: $title")
                    Text("Audience: $audience")
                    Text("Eligible recipients: ${previewCount ?: "Preview first"}")
                    Text("Delivery: $delivery")
                    Text("Scheduled: ${scheduleAt.ifBlank { "Send after confirmation" }}")
                    Text(bodyEn)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(confirm, { confirm = it })
                        Text("I confirm this campaign")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(confirmBroadcast, { confirmBroadcast = it })
                        Text("Additional broadcast confirmation")
                    }
                    Button(onClick = { scope.launch { repository.saveCampaign(payload("draft")).onSuccess { status = it }.onFailure { status = it.message ?: "Could not save draft" } } }) { Text("Save Draft") }
                    Button(onClick = {
                        if (!confirm) status = "Confirm the campaign before sending."
                        else scope.launch { repository.saveCampaign(payload("test")).onSuccess { status = it }.onFailure { status = it.message ?: "Test send failed" } }
                    }) { Text("Send Test Message") }
                    Button(onClick = {
                        if (!confirm) status = "Confirm the campaign before sending."
                        else scope.launch { repository.saveCampaign(payload("send")).onSuccess { status = it }.onFailure { status = it.message ?: "Send failed" } }
                    }) { Text("Send Now") }
                    Button(onClick = {
                        if (!confirm) status = "Confirm the campaign before scheduling."
                        else scope.launch { repository.saveCampaign(payload("schedule")).onSuccess { status = it }.onFailure { status = it.message ?: "Could not schedule" } }
                    }) { Text("Schedule for Later") }
                }
            }
            if (status.isNotBlank()) Text(status, color = Color(0xFFB42318))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { if (step > 1) step -= 1 }, enabled = step > 1) { Text("Previous") }
                TextButton(onClick = { if (step < 6) step += 1 }, enabled = step < 6) { Text("Next") }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun json(value: String): String = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
