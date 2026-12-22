package com.mylaptopmarket.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mylaptopmarket.repository.ApiAdminRepository
import com.mylaptopmarket.repository.OfficialCampaignData
import com.mylaptopmarket.repository.OfficialConversationData
import com.mylaptopmarket.repository.OfficialTemplateData
import com.mylaptopmarket.ui.theme.PrimaryBlue
import com.mylaptopmarket.ui.theme.SurfaceWhite
import com.mylaptopmarket.ui.theme.TextMuted
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOfficialMessagesScreen(
    repository: ApiAdminRepository,
    onBackClick: () -> Unit,
    bottomBar: @Composable () -> Unit
) {
    var section by remember { mutableStateOf("compose") }
    var query by remember { mutableStateOf("") }
    var dealerId by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var bodyHi by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf("individual") }
    var confirmBroadcast by remember { mutableStateOf(false) }
    var sendPush by remember { mutableStateOf(true) }
    var allowReplies by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf<String?>(null) }
    var inbox by remember { mutableStateOf<List<OfficialConversationData>>(emptyList()) }
    var campaigns by remember { mutableStateOf<List<OfficialCampaignData>>(emptyList()) }
    var templates by remember { mutableStateOf<List<OfficialTemplateData>>(emptyList()) }
    var imageUrl by remember { mutableStateOf("") }
    var pdfUrl by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun refreshLists() {
        scope.launch {
            repository.officialInbox().onSuccess { inbox = it }
            repository.officialCampaigns().onSuccess { campaigns = it }
            repository.officialTemplates().onSuccess { templates = it }
        }
    }

    LaunchedEffect(Unit) { refreshLists() }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("Official Messages", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        },
        bottomBar = bottomBar
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Text("My Laptop Market · @mylaptopmarket · Official Account", color = PrimaryBlue, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("compose", "inbox", "sent").forEach { key ->
                    FilterChip(selected = section == key, onClick = { section = key }, label = { Text(key.replaceFirstChar { it.uppercase() }) })
                }
            }
            Spacer(Modifier.height(12.dp))
            status?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            when (section) {
                "inbox" -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(inbox, key = { it.contactId }) { row ->
                        Card(colors = CardDefaults.cardColors(containerColor = SurfaceWhite), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)) {
                                Text(row.contactName.ifBlank { "Dealer #${row.contactId}" }, fontWeight = FontWeight.Bold)
                                Text(row.lastMessage, color = TextMuted, maxLines = 2)
                                if (row.unreadCount > 0) Text("${row.unreadCount} unread", color = PrimaryBlue)
                            }
                        }
                    }
                }
                "sent" -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(campaigns, key = { it.id }) { row ->
                        Card(colors = CardDefaults.cardColors(containerColor = SurfaceWhite), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)) {
                                Text(row.title ?: row.bodyEn.orEmpty(), fontWeight = FontWeight.Bold, maxLines = 2)
                                Text("${row.audience} · ${row.status} · ${row.recipientCount} recipients · ${row.read} read", color = TextMuted)
                            }
                        }
                    }
                }
                else -> Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(query, { query = it }, label = { Text("Search dealers") }, modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = {
                        scope.launch {
                            repository.officialDealers(query)
                                .onSuccess { rows ->
                                    status = rows.joinToString { "${it.shopName ?: it.username} #${it.id}" }.ifBlank { "No dealers found" }
                                    rows.firstOrNull()?.let { dealerId = it.id.toString() }
                                }
                                .onFailure { status = it.message }
                        }
                    }) { Text("Search") }
                    OutlinedTextField(dealerId, { dealerId = it.filter(Char::isDigit) }, label = { Text("Dealer ID") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(audience, { audience = it }, label = { Text("Audience") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(title, { title = it }, label = { Text("Title (optional)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(body, { body = it }, label = { Text("Message body") }, modifier = Modifier.fillMaxWidth(), minLines = 4)
                    OutlinedTextField(bodyHi, { bodyHi = it }, label = { Text("Hindi variant") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    OutlinedTextField(imageUrl, { imageUrl = it }, label = { Text("Image attachment URL") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(pdfUrl, { pdfUrl = it }, label = { Text("PDF attachment URL") }, modifier = Modifier.fillMaxWidth())
                    if (templates.isNotEmpty()) {
                        Text("Templates", fontWeight = FontWeight.SemiBold)
                        templates.take(8).forEach { template ->
                            TextButton(onClick = {
                                title = template.title
                                body = template.bodyEn
                                bodyHi = template.bodyHi
                            }) { Text(template.title.ifBlank { template.id }) }
                        }
                    }
                    TextButton(onClick = { sendPush = !sendPush }) { Text(if (sendPush) "Push notification on" else "Push notification off") }
                    TextButton(onClick = { allowReplies = !allowReplies }) { Text(if (allowReplies) "Dealer replies allowed" else "Read-only announcement") }
                    TextButton(onClick = { confirmBroadcast = !confirmBroadcast }) { Text(if (confirmBroadcast) "Broadcast confirmed" else "Confirm broadcast") }
                    Button(
                        onClick = {
                            val id = dealerId.toIntOrNull()
                            scope.launch {
                                repository.sendOfficialMessage(
                                    audience = audience,
                                    dealerIds = listOfNotNull(id),
                                    title = title,
                                    body = body,
                                    bodyHi = bodyHi,
                                    confirmBroadcast = confirmBroadcast,
                                    sendPush = sendPush,
                                    allowReplies = allowReplies,
                                    imageUrl = imageUrl,
                                    pdfUrl = pdfUrl
                                ).onSuccess {
                                    status = it
                                    refreshLists()
                                }.onFailure { status = it.message }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Send official message") }
                    Text("Choose a template or attach an image or PDF URL. Broadcasts still need confirmation.", color = TextMuted)
                }
            }
        }
    }
}
