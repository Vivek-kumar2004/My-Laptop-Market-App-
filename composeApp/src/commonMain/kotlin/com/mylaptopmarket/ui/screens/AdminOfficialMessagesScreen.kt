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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylaptopmarket.repository.AdminChatMessageData
import com.mylaptopmarket.repository.AdminDealerSuggestItem
import com.mylaptopmarket.repository.ApiAdminRepository
import com.mylaptopmarket.repository.OfficialConversationData
import com.mylaptopmarket.ui.theme.PrimaryBlue
import com.mylaptopmarket.ui.theme.SurfaceWhite
import com.mylaptopmarket.ui.theme.TextMuted
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOfficialMessagesScreen(
    repository: ApiAdminRepository,
    onBackClick: () -> Unit,
    onOpenThread: (Int) -> Unit,
    bottomBar: @Composable () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("open") }
    var inbox by remember { mutableStateOf<List<OfficialConversationData>>(emptyList()) }
    var suggestions by remember { mutableStateOf<List<AdminDealerSuggestItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val dismissKeyboard = rememberAdminKeyboardDismiss()

    fun refresh() {
        scope.launch {
            loading = true
            repository.officialInbox()
                .onSuccess {
                    inbox = it
                    error = ""
                }
                .onFailure { error = it.message ?: "Could not load conversations" }
            loading = false
        }
    }

    LaunchedEffect(Unit) { refresh() }
    LaunchedEffect(query) {
        if (query.isBlank()) {
            suggestions = emptyList()
        } else {
            delay(180)
            repository.suggestDealers(query.trim()).onSuccess { suggestions = it.dealers }
        }
    }

    val visible = inbox.filter { row ->
        val matchesQuery = query.isBlank() || row.contactName.contains(query, ignoreCase = true) || row.lastMessage.contains(query, ignoreCase = true)
        val unread = row.unreadCount > 0
        val matchesFilter = when (filter) {
            "unread" -> unread
            "resolved" -> row.threadStatus == "resolved"
            else -> row.threadStatus != "resolved"
        }
        matchesQuery && matchesFilter
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Messages", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
            )
        },
        bottomBar = bottomBar,
        containerColor = Color.White,
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding().adminDismissKeyboardOnTap(dismissKeyboard)) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DealerAvatar("My Laptop Market", "")
                Column {
                    Text("My Laptop Market", fontWeight = FontWeight.Bold, color = PrimaryBlue)
                    Text("Official account · verified", color = TextMuted, fontSize = 12.sp)
                }
            }
            OutlinedTextField(
                query,
                { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                placeholder = { Text("Search dealers or conversations") },
                singleLine = true,
                keyboardOptions = adminSearchKeyboardOptions(),
                keyboardActions = adminKeyboardActions(dismissKeyboard),
            )
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filter == "open", onClick = { filter = "open" }, label = { Text("Open") })
                FilterChip(selected = filter == "unread", onClick = { filter = "unread" }, label = { Text("Unread") })
                FilterChip(selected = filter == "resolved", onClick = { filter = "resolved" }, label = { Text("Resolved") })
            }
            if (loading) Text("Loading conversations…", modifier = Modifier.padding(horizontal = 16.dp), color = TextMuted)
            if (error.isNotBlank()) {
                Text(error, color = Color(0xFFB42318), modifier = Modifier.padding(horizontal = 16.dp))
                TextButton(onClick = { refresh() }) { Text("Retry") }
            }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (suggestions.isNotEmpty()) {
                    item { Text("Start a conversation", fontWeight = FontWeight.SemiBold) }
                    items(suggestions, key = { "s-${it.id}" }) { dealer ->
                        Row(
                            Modifier.fillMaxWidth().background(Color(0xFFF4F7FB), RoundedCornerShape(14.dp)).clickable {
                                dismissKeyboard()
                                onOpenThread(dealer.id)
                            }.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DealerAvatar(dealer.shopName.ifBlank { dealer.username }, dealer.logo)
                            Column {
                                Text(dealer.shopName.ifBlank { dealer.username }, fontWeight = FontWeight.Bold)
                                Text(listOf(dealer.location, dealer.state).filter { it.isNotBlank() }.joinToString(", "), color = TextMuted, fontSize = 12.sp)
                            }
                        }
                    }
                }
                items(visible, key = { it.contactId }) { row ->
                    Row(
                        Modifier.fillMaxWidth().background(Color(0xFFF4F7FB), RoundedCornerShape(14.dp)).clickable { onOpenThread(row.contactId) }.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DealerAvatar(row.contactName.ifBlank { "Dealer" }, row.contactLogoUrl.orEmpty())
                        Column(Modifier.weight(1f)) {
                            Text(row.contactName.ifBlank { "Dealer #${row.contactId}" }, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(row.lastMessage.ifBlank { "No messages yet" }, color = TextMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                listOf(row.lastMessageTime, if (row.gstVerified == 1) "GST verified" else null).filterNotNull().filter { it.isNotBlank() }.joinToString(" · "),
                                color = TextMuted,
                                fontSize = 12.sp,
                            )
                        }
                        if (row.unreadCount > 0) {
                            Text("${row.unreadCount}", color = Color.White, modifier = Modifier.background(PrimaryBlue, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 2.dp), fontSize = 12.sp)
                        }
                    }
                }
                if (!loading && visible.isEmpty() && suggestions.isEmpty()) {
                    item { Text("No conversations in this filter.", color = TextMuted) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOfficialThreadScreen(
    dealerId: Int,
    repository: ApiAdminRepository,
    onBack: () -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    var messages by remember { mutableStateOf(listOf<AdminChatMessageData>()) }
    var draft by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var dealerName by remember { mutableStateOf("Dealer") }
    val scope = rememberCoroutineScope()
    val dismissKeyboard = rememberAdminKeyboardDismiss()

    fun load() {
        scope.launch {
            repository.dealerProfile(dealerId).onSuccess { dealerName = it.dealer?.shopName?.ifBlank { it.dealer.displayName } ?: "Dealer" }
            repository.officialThread(dealerId)
                .onSuccess { messages = it; status = "" }
                .onFailure { status = it.message ?: "Could not load conversation" }
        }
    }
    LaunchedEffect(dealerId) { load() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(dealerName, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("My Laptop Market official chat", color = TextMuted, fontSize = 12.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
        bottomBar = bottomBar,
        containerColor = Color.White,
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding()) {
            LazyColumn(Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(messages, key = { "${it.senderId}-${it.createdAt}-${it.message}" }) { row ->
                    val mine = row.senderId != dealerId
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
                    ) {
                        Text(if (mine) "My Laptop Market" else dealerName, color = TextMuted, fontSize = 11.sp)
                        Text(
                            row.message,
                            modifier = Modifier.background(if (mine) Color(0xFFE8F1FC) else Color(0xFFF4F7FB), RoundedCornerShape(12.dp)).padding(10.dp),
                        )
                        Text(row.createdAt, color = TextMuted, fontSize = 11.sp)
                    }
                }
            }
            if (status.isNotBlank()) Text(status, color = Color(0xFFB42318), modifier = Modifier.padding(horizontal = 16.dp))
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    draft,
                    { draft = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Message") },
                    keyboardActions = adminKeyboardActions(dismissKeyboard),
                )
                Button(
                    enabled = draft.isNotBlank() && !sending,
                    onClick = {
                        val text = draft.trim()
                        sending = true
                        scope.launch {
                            val clientId = "admin-$dealerId-${Random.nextInt(100000, 999999)}"
                            repository.officialReply(dealerId, text, clientId)
                                .onSuccess {
                                    draft = ""
                                    status = "Sent"
                                    load()
                                }
                                .onFailure { status = it.message ?: "Could not send" }
                            sending = false
                        }
                    },
                ) { Text(if (sending) "Sending" else "Send") }
            }
        }
    }
}
