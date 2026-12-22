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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mylaptopmarket.repository.AdminDealerPlaceState
import com.mylaptopmarket.repository.AdminDealerSuggestItem
import com.mylaptopmarket.repository.ApiAdminRepository
import com.mylaptopmarket.repository.OfficialCampaignData
import com.mylaptopmarket.ui.theme.PrimaryBlue
import kotlinx.coroutines.delay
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
    var searchStatus by remember { mutableStateOf("") }
    var showSelected by remember { mutableStateOf(false) }
    var places by remember { mutableStateOf<List<AdminDealerPlaceState>>(emptyList()) }
    var selectedStates by remember { mutableStateOf(listOf<String>()) }
    var selectedCities by remember { mutableStateOf(listOf<String>()) }
    var stateQuery by remember { mutableStateOf("") }
    var cityQuery by remember { mutableStateOf("") }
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
    val dismissKeyboard = rememberAdminKeyboardDismiss()

    fun payload(action: String): String {
        val ids = selectedDealers.joinToString(",") { it.id.toString() }
        val sendPush = delivery != "in_app"
        val resolvedAudience = if (selectedDealers.isNotEmpty()) "selected" else audience
        val city = selectedCities.joinToString(",")
        val state = selectedStates.joinToString(",")
        return """{"action":"$action","campaign_type":"$campaignType","delivery_method":"$delivery","audience":"$resolvedAudience","filters":["$resolvedAudience"],"dealer_ids":[$ids],"city":${json(city)},"state":${json(state)},"cities":${json(city)},"states":${json(state)},"internal_name":${json(internalName)},"title":${json(title)},"body_en":${json(bodyEn)},"body_hi":${json(bodyHi)},"banner_url":${json(banner)},"image_url":${json(imageUrl)},"pdf_url":${json(pdfUrl)},"website_link":${json(website)},"app_link":${json(appLink)},"cta":${json(cta)},"allow_replies":$allowReplies,"send_push":$sendPush,"schedule_at":${json(scheduleAt)},"confirm_broadcast":$confirmBroadcast}"""
    }

    fun refreshPreview() {
        scope.launch {
            repository.previewCampaign(payload("preview")).onSuccess {
                previewCount = it.count
                previewRows = it.data.joinToString("\n") { row -> "${row.shopName ?: row.username ?: "#${row.id}"} · ${row.location ?: ""}" }
            }.onFailure { status = it.message ?: "Preview failed" }
        }
    }

    LaunchedEffect(Unit) {
        repository.dealerPlaces().onSuccess { places = it.states }
    }
    LaunchedEffect(dealerQuery) {
        if (dealerQuery.isBlank()) {
            dealerSuggestions = emptyList()
            searchStatus = ""
        } else {
            delay(180)
            searchStatus = "Searching dealers…"
            repository.suggestDealers(dealerQuery.trim())
                .onSuccess {
                    dealerSuggestions = it.dealers
                    val matchCount = if (it.total > 0) it.total else it.dealers.size
                    searchStatus = if (it.dealers.isEmpty()) "No matching dealers" else "$matchCount matching dealers"
                }
                .onFailure { searchStatus = it.message ?: "Could not search dealers" }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Campaign") },
                navigationIcon = { TextButton(onClick = { dismissKeyboard(); onBack() }) { Text("Back") } },
            )
        },
        bottomBar = {
            Column(Modifier.imePadding().background(Color.White).padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { dismissKeyboard(); if (step > 1) step -= 1 }, enabled = step > 1) { Text("Previous") }
                    TextButton(onClick = {
                        dismissKeyboard()
                        if (step == 2) refreshPreview()
                        if (step < 5) step += 1
                    }, enabled = step < 5) { Text("Next") }
                }
                bottomBar()
            }
        },
        containerColor = Color.White,
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().imePadding().adminDismissKeyboardOnTap(dismissKeyboard).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Step $step of 5", color = PrimaryBlue, fontWeight = FontWeight.Bold)
            Text(
                when (step) {
                    1 -> "Campaign type"
                    2 -> "Select audience"
                    3 -> "Write message"
                    4 -> "Preview"
                    else -> "Send or schedule"
                },
                fontWeight = FontWeight.SemiBold,
            )
            when (step) {
                1 -> {
                    campaignTypes.forEach { (key, label) ->
                        Text(label, modifier = Modifier.fillMaxWidth().background(if (campaignType == key) Color(0xFFE8F1FC) else Color(0xFFF4F7FB), RoundedCornerShape(12.dp)).clickable { campaignType = key }.padding(14.dp), fontWeight = FontWeight.SemiBold)
                    }
                    listOf("push" to "Push Notification Only", "in_app" to "Official In-App Message Only", "both" to "Both Push and In-App Message").forEach { (key, label) ->
                        Text(label, modifier = Modifier.fillMaxWidth().background(if (delivery == key) Color(0xFFE8F1FC) else Color(0xFFF4F7FB), RoundedCornerShape(12.dp)).clickable { delivery = key }.padding(14.dp))
                    }
                    Text("My Laptop Market  ✓  Official Account", fontWeight = FontWeight.Bold, color = PrimaryBlue)
                }
                2 -> {
                    audiences.forEach { (key, label) ->
                        Text(label, modifier = Modifier.fillMaxWidth().background(if (audience == key) Color(0xFFE8F1FC) else Color(0xFFF4F7FB), RoundedCornerShape(12.dp)).clickable { audience = key }.padding(12.dp))
                    }
                    OutlinedTextField(
                        dealerQuery,
                        { dealerQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Search by dealer name, business, mobile, city or state") },
                        singleLine = true,
                        keyboardOptions = adminSearchKeyboardOptions(),
                        keyboardActions = adminKeyboardActions(dismissKeyboard),
                    )
                    if (searchStatus.isNotBlank()) Text(searchStatus, color = Color(0xFF5B6775), fontSize = 12.sp)
                    dealerSuggestions.forEach { row ->
                        val checked = selectedDealers.any { it.id == row.id }
                        Row(
                            Modifier.fillMaxWidth().background(Color(0xFFF4F7FB), RoundedCornerShape(12.dp)).clickable {
                                selectedDealers = if (checked) selectedDealers.filterNot { it.id == row.id } else selectedDealers + row
                                dismissKeyboard()
                            }.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Checkbox(checked, {
                                selectedDealers = if (checked) selectedDealers.filterNot { it.id == row.id } else selectedDealers + row
                                dismissKeyboard()
                            })
                            if (row.logo.isNotBlank()) {
                                AsyncImage(
                                    model = row.logo,
                                    contentDescription = row.shopName,
                                    modifier = Modifier.size(36.dp).clip(CircleShape),
                                    contentScale = ContentScale.Crop,
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(row.shopName.ifBlank { row.username }, fontWeight = FontWeight.SemiBold, color = Color(0xFF122033))
                                Text("${row.mobile} · ${row.location}${if (row.state.isNotBlank()) ", ${row.state}" else ""}", fontSize = 12.sp, color = Color(0xFF5B6775))
                                Text("${if (row.gstVerified == 1) "GST verified" else "GST unverified"} · ${if (row.status == 1) "Active" else "Inactive"}", fontSize = 12.sp, color = PrimaryBlue)
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = {
                            selectedDealers = (selectedDealers + dealerSuggestions).distinctBy { it.id }
                            dismissKeyboard()
                        }) { Text("Select All Matching Dealers") }
                        TextButton(onClick = { selectedDealers = emptyList() }) { Text("Clear Selection") }
                        TextButton(onClick = { showSelected = !showSelected }) { Text("View Selected Dealers") }
                    }
                    Text("${selectedDealers.size} selected recipients", fontWeight = FontWeight.SemiBold)
                    selectedDealers.forEach { row ->
                        Text(
                            "${row.shopName.ifBlank { row.username }} ×",
                            modifier = Modifier.background(Color(0xFFE8F1FC), RoundedCornerShape(16.dp)).clickable {
                                selectedDealers = selectedDealers.filterNot { it.id == row.id }
                            }.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                    if (showSelected) {
                        selectedDealers.forEach { row -> Text("${row.shopName} · ${row.mobile} · ${row.location}") }
                    }
                    OutlinedTextField(stateQuery, { stateQuery = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Search state") }, singleLine = true, keyboardOptions = adminSearchKeyboardOptions(), keyboardActions = adminKeyboardActions(dismissKeyboard))
                    places.filter { stateQuery.isBlank() || it.state.contains(stateQuery, ignoreCase = true) }.take(12).forEach { place ->
                        FilterChip(selected = selectedStates.contains(place.state), onClick = {
                            selectedStates = if (selectedStates.contains(place.state)) selectedStates - place.state else selectedStates + place.state
                            dismissKeyboard()
                        }, label = { Text(place.state) })
                    }
                    val cityChoices = places.filter { selectedStates.isEmpty() || selectedStates.contains(it.state) }.flatMap { it.cities }.distinct()
                    OutlinedTextField(cityQuery, { cityQuery = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Search city") }, singleLine = true, keyboardOptions = adminSearchKeyboardOptions(), keyboardActions = adminKeyboardActions(dismissKeyboard))
                    cityChoices.filter { cityQuery.isBlank() || it.contains(cityQuery, ignoreCase = true) }.take(16).forEach { cityName ->
                        FilterChip(selected = selectedCities.contains(cityName), onClick = {
                            selectedCities = if (selectedCities.contains(cityName)) selectedCities - cityName else selectedCities + cityName
                            dismissKeyboard()
                        }, label = { Text(cityName) })
                    }
                    Button(onClick = { dismissKeyboard(); refreshPreview() }) { Text("Refresh recipient count") }
                    Text(previewCount?.let { "$it eligible recipients" } ?: "Recipient count unavailable until previewed")
                }
                3 -> {
                    templates.forEach { item ->
                        Text(item.first, modifier = Modifier.fillMaxWidth().clickable {
                            title = item.first
                            bodyEn = item.second
                            cta = item.third
                            internalName = item.first
                        }.padding(8.dp), color = PrimaryBlue)
                    }
                    OutlinedTextField(internalName, { internalName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Internal campaign name") }, singleLine = true, keyboardOptions = adminDoneKeyboardOptions(), keyboardActions = adminKeyboardActions(dismissKeyboard))
                    OutlinedTextField(title, { title = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Notification title") }, singleLine = true, keyboardOptions = adminDoneKeyboardOptions(), keyboardActions = adminKeyboardActions(dismissKeyboard))
                    OutlinedTextField(bodyEn, { bodyEn = it }, modifier = Modifier.fillMaxWidth(), label = { Text("English message") })
                    Text("${bodyEn.length} characters", fontSize = 12.sp, color = Color(0xFF5B6775))
                    OutlinedTextField(bodyHi, { bodyHi = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Hindi message") })
                    OutlinedTextField(banner, { banner = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Banner image URL") }, singleLine = true, keyboardOptions = adminDoneKeyboardOptions(), keyboardActions = adminKeyboardActions(dismissKeyboard))
                    OutlinedTextField(imageUrl, { imageUrl = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Image attachment URL") }, singleLine = true, keyboardOptions = adminDoneKeyboardOptions(), keyboardActions = adminKeyboardActions(dismissKeyboard))
                    OutlinedTextField(pdfUrl, { pdfUrl = it }, modifier = Modifier.fillMaxWidth(), label = { Text("PDF attachment URL") }, singleLine = true, keyboardOptions = adminDoneKeyboardOptions(), keyboardActions = adminKeyboardActions(dismissKeyboard))
                    OutlinedTextField(website, { website = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Website link") }, singleLine = true, keyboardOptions = adminDoneKeyboardOptions(), keyboardActions = adminKeyboardActions(dismissKeyboard))
                    OutlinedTextField(appLink, { appLink = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Application deep link") }, singleLine = true, keyboardOptions = adminDoneKeyboardOptions(), keyboardActions = adminKeyboardActions(dismissKeyboard))
                    actions.forEach { label ->
                        Text(label, modifier = Modifier.fillMaxWidth().background(if (cta == label) Color(0xFFE8F1FC) else Color(0xFFF4F7FB), RoundedCornerShape(12.dp)).clickable { cta = label }.padding(12.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Allow dealer replies")
                        Switch(allowReplies, { allowReplies = it })
                    }
                }
                4 -> {
                    Text("Title: ${title.ifBlank { "Campaign title" }}", fontWeight = FontWeight.Bold)
                    Text("Audience: ${if (selectedDealers.isNotEmpty()) "selected" else audience}")
                    Text("Selected dealers: ${selectedDealers.size}")
                    Text("States: ${selectedStates.joinToString().ifBlank { "Any" }}")
                    Text("Cities: ${selectedCities.joinToString().ifBlank { "Any" }}")
                    Text("Eligible recipients: ${previewCount ?: "Preview first"}")
                    if (previewRows.isNotBlank()) Text(previewRows, fontSize = 12.sp, color = Color(0xFF5B6775))
                    Button(onClick = { refreshPreview() }) { Text("Refresh preview") }
                    Column(Modifier.fillMaxWidth().background(Color(0xFFE8F1FC), RoundedCornerShape(14.dp)).padding(12.dp)) {
                        Text("My Laptop Market  ✓ Official Account", fontWeight = FontWeight.Bold, color = PrimaryBlue)
                        Text(title.ifBlank { "Campaign title" })
                        Text(bodyEn.ifBlank { "Message body" }, fontSize = 13.sp)
                        if (cta.isNotBlank()) Text(cta, color = PrimaryBlue, fontWeight = FontWeight.Bold)
                    }
                }
                else -> {
                    OutlinedTextField(scheduleAt, { scheduleAt = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Schedule IST YYYY-MM-DD HH:MM") }, singleLine = true, keyboardOptions = adminDoneKeyboardOptions(), keyboardActions = adminKeyboardActions(dismissKeyboard))
                    Text("Eligible recipients: ${previewCount ?: "Preview first"}")
                    Text("Broadcasts stay blocked until both confirmations are on.")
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
                        if (!confirm || ((previewCount ?: 0) > 1 && !confirmBroadcast)) status = "Confirm the campaign and recipient count before sending."
                        else scope.launch { repository.saveCampaign(payload("send")).onSuccess { status = it }.onFailure { status = it.message ?: "Send failed" } }
                    }) { Text("Send Now") }
                    Button(onClick = {
                        if (!confirm) status = "Confirm the campaign before scheduling."
                        else scope.launch { repository.saveCampaign(payload("schedule")).onSuccess { status = it }.onFailure { status = it.message ?: "Could not schedule" } }
                    }) { Text("Schedule for Later") }
                }
            }
            if (status.isNotBlank()) Text(status, color = Color(0xFFB42318))
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun json(value: String): String = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
