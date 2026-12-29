package com.mylaptopmarket.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylaptopmarket.repository.AdminDailySummaryConfig
import com.mylaptopmarket.repository.AdminDealerCard
import com.mylaptopmarket.repository.AdminDealerFilterCounts
import com.mylaptopmarket.repository.AdminNotifyPrefs
import com.mylaptopmarket.repository.AdminShortData
import com.mylaptopmarket.repository.ApiAdminRepository
import com.mylaptopmarket.ui.theme.PrimaryBlue
import com.mylaptopmarket.util.makeCall
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private val ranges = listOf(
    "today" to "Today",
    "yesterday" to "Yesterday",
    "last_7" to "Last 7 Days",
    "last_15" to "Last 15 Days",
    "last_30" to "Last 30 Days",
    "this_week" to "This Week",
    "last_week" to "Last Week",
    "this_month" to "This Month",
    "last_month" to "Last Month",
    "this_year" to "This Year",
    "all_time" to "All Time",
    "custom" to "Custom Date Range",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminAnalyticsDashboardScreen(
    repository: ApiAdminRepository,
    onPendingClick: () -> Unit,
    onDealersClick: () -> Unit,
    onStockClick: () -> Unit,
    onSupportClick: () -> Unit,
    onCreateCampaign: () -> Unit,
    onPeriodClick: () -> Unit,
    onLogout: () -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    var range by remember { mutableStateOf("last_30") }
    var customStart by remember { mutableStateOf("") }
    var customEnd by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var cards by remember { mutableStateOf(com.mylaptopmarket.repository.AdminAnalyticsCards()) }
    var overall by remember { mutableStateOf(com.mylaptopmarket.repository.AdminOverallStats()) }
    var period by remember { mutableStateOf(com.mylaptopmarket.repository.AdminPeriodStats()) }
    var comparisons by remember { mutableStateOf(com.mylaptopmarket.repository.AdminComparisons()) }
    var charts by remember { mutableStateOf(com.mylaptopmarket.repository.AdminCharts()) }
    var updatedAt by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf(listOf<AdminDealerCard>()) }
    val scope = rememberCoroutineScope()
    fun load() {
        scope.launch {
            loading = true
            repository.analytics(range, customStart, customEnd)
                .onSuccess {
                    cards = it.cards
                    overall = it.overall
                    period = it.period
                    comparisons = it.comparisons
                    charts = it.charts
                    updatedAt = it.updatedAt
                    pending = it.pendingDealers
                    error = ""
                }
                .onFailure { error = it.message ?: "Could not load dashboard" }
            loading = false
        }
    }
    LaunchedEffect(range, customStart, customEnd) { load() }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dashboard") },
                actions = {
                    TextButton(onClick = onCreateCampaign) { Text("Create Campaign") }
                    TextButton(onClick = onLogout) { Text("Sign out") }
                },
            )
        },
        bottomBar = bottomBar,
        containerColor = Color.White,
    ) { padding ->
        PullToRefreshBox(isRefreshing = loading, onRefresh = { load() }, modifier = Modifier.padding(padding)) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Text("Pending approvals", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("${cards.pendingApprovals} dealers waiting", color = Color(0xFF5B6775), fontSize = 13.sp)
                    if (updatedAt.isNotBlank()) Text("Last updated $updatedAt", color = Color(0xFF5B6775), fontSize = 12.sp)
                }
                items(pending, key = { it.id }) { dealer ->
                    DealerCard(dealer, onClick = onPendingClick)
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ranges) { (key, label) ->
                            FilterChip(selected = range == key, onClick = { range = key }, label = { Text(label, maxLines = 1) })
                        }
                    }
                }
                if (range == "custom") {
                    item {
                        OutlinedTextField(customStart, { customStart = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Start date YYYY-MM-DD") }, singleLine = true)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(customEnd, { customEnd = it }, modifier = Modifier.fillMaxWidth(), label = { Text("End date YYYY-MM-DD") }, singleLine = true)
                    }
                }
                item { Text("Overall platform statistics", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                item { OverallGrid(overall, cards, onDealersClick, onStockClick, onPendingClick) }
                item { Text("Selected period performance", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                item { Text("Asia/Kolkata. Push token refreshes are not counted as activity.", color = Color(0xFF5B6775), fontSize = 12.sp) }
                item { PeriodGrid(period, comparisons, onPeriodClick, onStockClick, onSupportClick) }
                item { Text("Registrations", fontWeight = FontWeight.Bold) }
                item { MiniChart(charts.registrations) }
                item { Text("Stock uploads", fontWeight = FontWeight.Bold) }
                item { MiniChart(charts.stock) }
                if (error.isNotBlank()) item { Text(error, color = Color(0xFFB42318)) }
            }
        }
    }
}

private fun shown(value: Int?): String = value?.toString() ?: "Data unavailable"

@Composable
private fun OverallGrid(
    overall: com.mylaptopmarket.repository.AdminOverallStats,
    cards: com.mylaptopmarket.repository.AdminAnalyticsCards,
    onDealersClick: () -> Unit,
    onStockClick: () -> Unit,
    onPendingClick: () -> Unit,
) {
    val items = listOf(
        "Registered dealers" to shown(overall.totalDealers ?: cards.totalDealers) to onDealersClick,
        "Enabled accounts" to shown(overall.enabledAccounts ?: cards.activeAccounts) to onDealersClick,
        "Disabled accounts" to shown(overall.disabledAccounts ?: cards.inactiveAccounts) to onDealersClick,
        "Pending approvals" to shown(overall.pendingApprovals ?: cards.pendingApprovals) to onPendingClick,
        "GST verified" to shown(overall.gstVerified ?: cards.gstVerified) to onDealersClick,
        "Active stock" to shown(overall.activeStock ?: cards.activeStock) to onStockClick,
    )
    MetricGrid(items)
}

@Composable
private fun PeriodGrid(
    period: com.mylaptopmarket.repository.AdminPeriodStats,
    comparisons: com.mylaptopmarket.repository.AdminComparisons,
    onDealersClick: () -> Unit,
    onStockClick: () -> Unit,
    onSupportClick: () -> Unit,
) {
    fun line(value: Int?, comparison: com.mylaptopmarket.repository.AdminDelta?): String {
        val base = shown(value)
        val percent = comparison?.percent ?: return base
        val sign = if (percent > 0) "+" else ""
        return "$base  $sign$percent%"
    }
    val items = listOf(
        "New registrations" to line(period.newRegistrations, comparisons.newRegistrations) to onDealersClick,
        "Unique active users" to shown(period.uniqueActiveUsers) to onDealersClick,
        "Users who logged in" to shown(period.usersLoggedIn) to onDealersClick,
        "Dealers approved" to shown(period.dealersApproved) to onDealersClick,
        "Dealers rejected" to shown(period.dealersRejected) to onDealersClick,
        "GST submissions" to shown(period.gstSubmissions) to onDealersClick,
        "GST approvals" to shown(period.gstApprovals) to onDealersClick,
        "New stock uploaded" to line(period.newStock, comparisons.newStock) to onStockClick,
        "Stock updated or deleted" to shown(period.stockChanged) to onStockClick,
        "New requirements" to line(period.newRequirements, comparisons.newRequirements) to onStockClick,
        "Shorts uploaded" to shown(period.shortsUploaded) to onStockClick,
        "Messages sent" to line(period.messagesSent, comparisons.messagesSent) to onSupportClick,
        "Support started" to shown(period.supportStarted) to onSupportClick,
        "Warnings issued" to shown(period.warningsIssued) to onDealersClick,
        "Campaigns sent" to shown(period.campaignsSent) to onSupportClick,
    )
    MetricGrid(items)
}

@Composable
private fun MetricGrid(items: List<Pair<Pair<String, String>, () -> Unit>>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { (pair, click) ->
                    Column(
                        Modifier.weight(1f).background(Color(0xFFF4F7FB), RoundedCornerShape(14.dp)).clickable(onClick = click).padding(12.dp)
                    ) {
                        Text(pair.second, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = PrimaryBlue, maxLines = 2)
                        Text(pair.first, fontSize = 12.sp, color = Color(0xFF5B6775), maxLines = 2)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MiniChart(chart: com.mylaptopmarket.repository.AdminChartSeries) {
    if (!chart.available || chart.points.isEmpty()) {
        Text("Data unavailable", color = Color(0xFF5B6775))
        return
    }
    val peak = (chart.points.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    Row(Modifier.fillMaxWidth().height(88.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
        chart.points.takeLast(14).forEach { point ->
            val fraction = point.count.toFloat() / peak.toFloat()
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().height((8 + (72 * fraction)).dp).background(PrimaryBlue, RoundedCornerShape(4.dp)))
            }
        }
    }
}

@Composable
private fun StatGrid(
    cards: com.mylaptopmarket.repository.AdminAnalyticsCards,
    onDealersClick: () -> Unit,
    onStockClick: () -> Unit,
    onSupportClick: () -> Unit,
    onPendingClick: () -> Unit,
) {
    val items = listOf(
        "Registered dealers" to "${cards.totalDealers}" to onDealersClick,
        "New today" to "${cards.newRegistrationsToday ?: 0}" to onPendingClick,
        "Pending approvals" to "${cards.pendingApprovals}" to onPendingClick,
        "Enabled" to "${cards.activeAccounts}" to onDealersClick,
        "Disabled" to "${cards.inactiveAccounts}" to onDealersClick,
        "Recently active" to "${cards.recentlyActive ?: 0}" to onDealersClick,
        "GST verified" to "${cards.gstVerified}" to onDealersClick,
        "Pending GST" to "${cards.pendingVerifications}" to onDealersClick,
        "Stock listings" to "${cards.totalStock}" to onStockClick,
        "Requirements" to "${cards.activeRequirements}" to onStockClick,
        "Shorts" to "${cards.totalShorts}" to onStockClick,
        "Unread support" to "${cards.unreadSupport}" to onSupportClick,
        "Corrections" to "${cards.pendingCorrections}" to onStockClick,
        "Reported listings" to "${cards.reportedListings ?: 0}" to onStockClick,
        "Invoices" to "${cards.totalInvoices}" to onDealersClick,
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { (pair, click) ->
                    Column(
                        Modifier.weight(1f).background(Color(0xFFF4F7FB), RoundedCornerShape(14.dp)).clickable(onClick = click).padding(12.dp)
                    ) {
                        Text(pair.second, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = PrimaryBlue)
                        Text(pair.first, fontSize = 12.sp, color = Color(0xFF5B6775))
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDealersInboxScreen(
    repository: ApiAdminRepository,
    onDealerClick: (Int) -> Unit,
    onBackToDealerMode: () -> Unit,
    bottomBar: @Composable () -> Unit,
    initialTab: String = "all",
    onMessage: (Int) -> Unit = onDealerClick,
    onEdit: (Int) -> Unit = onDealerClick,
) {
    val tabs = listOf(
        "all" to "All Dealers",
        "pending" to "Pending Approval",
        "approved" to "Approved",
        "rejected" to "Rejected",
        "suspended" to "Suspended",
        "gst_verified" to "GST Verified",
        "gst_unverified" to "GST Unverified",
        "recently_active" to "Recently Active",
        "inactive" to "Inactive",
        "android" to "Android Users",
        "ios" to "iOS Users",
    )
    var tab by remember { mutableStateOf(initialTab) }
    var query by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var start by remember { mutableStateOf("") }
    var end by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf("newest") }
    var rows by remember { mutableStateOf(listOf<AdminDealerCard>()) }
    var total by remember { mutableStateOf(0) }
    var page by remember { mutableStateOf(1) }
    var pages by remember { mutableStateOf(1) }
    var counts by remember { mutableStateOf(AdminDealerFilterCounts()) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var generation by remember { mutableStateOf(0) }
    var manage by remember { mutableStateOf<AdminDealerCard?>(null) }
    var manageAction by remember { mutableStateOf("") }
    var manageReason by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val dismissKeyboard = rememberAdminKeyboardDismiss()
    fun load(reset: Boolean) {
        val token = generation + 1
        generation = token
        scope.launch {
            if (reset) {
                loading = true
                page = 1
            } else {
                loadingMore = true
            }
            error = ""
            val nextPage = if (reset) 1 else page + 1
            repository.dealers(tab, query.trim(), nextPage, 50, city.trim(), state.trim(), sort, start.trim(), end.trim())
                .onSuccess { payload ->
                    if (token != generation) return@onSuccess
                    rows = if (reset) payload.dealers else (rows + payload.dealers).distinctBy { it.id }
                    total = payload.total
                    page = payload.page
                    pages = payload.pages
                    counts = payload.counts
                    loaded = true
                }
                .onFailure {
                    if (token == generation) error = it.message ?: "Could not load dealers"
                }
            if (token == generation) {
                loading = false
                loadingMore = false
            }
        }
    }
    LaunchedEffect(tab, query, city, state, start, end, sort) {
        delay(180)
        load(true)
    }
    LaunchedEffect(listState, rows.size, page, pages) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .distinctUntilChanged()
            .collect { last ->
                if (!loading && !loadingMore && page < pages && last >= rows.size - 4) load(false)
            }
    }
    Scaffold(topBar = { TopAppBar(title = { Text("Dealers") }) }, bottomBar = bottomBar, containerColor = Color.White) { padding ->
        PullToRefreshBox(isRefreshing = loading, onRefresh = { load(true) }, modifier = Modifier.padding(padding).fillMaxSize().imePadding()) {
            Column(Modifier.fillMaxSize().adminDismissKeyboardOnTap(dismissKeyboard)) {
                OutlinedTextField(
                    query,
                    { query = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    placeholder = { Text("Search name, username, mobile, email, GSTIN, city or state") },
                    singleLine = true,
                    keyboardOptions = adminSearchKeyboardOptions(),
                    keyboardActions = adminKeyboardActions(dismissKeyboard),
                )
                LazyRow(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tabs) { (key, label) ->
                        val count = when (key) {
                            "all" -> counts.all
                            "pending" -> counts.pending
                            "approved" -> counts.approved
                            "rejected" -> counts.rejected
                            "suspended" -> counts.suspended
                            "gst_verified" -> counts.gstVerified
                            "gst_unverified" -> counts.gstUnverified
                            "recently_active" -> counts.recentlyActive
                            "inactive" -> counts.inactive
                            "android" -> counts.android
                            "ios" -> counts.ios
                            else -> null
                        }
                        FilterChip(selected = tab == key, onClick = { tab = key }, label = { Text(if (loaded && count != null) "$label ($count)" else label) })
                    }
                }
                Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(city, { city = it }, modifier = Modifier.weight(1f), label = { Text("City") }, singleLine = true, keyboardOptions = adminDoneKeyboardOptions(), keyboardActions = adminKeyboardActions(dismissKeyboard))
                    OutlinedTextField(state, { state = it }, modifier = Modifier.weight(1f), label = { Text("State") }, singleLine = true, keyboardOptions = adminDoneKeyboardOptions(), keyboardActions = adminKeyboardActions(dismissKeyboard))
                }
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(start, { start = it }, modifier = Modifier.weight(1f), label = { Text("Registered from") }, singleLine = true, keyboardOptions = adminDoneKeyboardOptions(), keyboardActions = adminKeyboardActions(dismissKeyboard))
                    OutlinedTextField(end, { end = it }, modifier = Modifier.weight(1f), label = { Text("Registered to") }, singleLine = true, keyboardOptions = adminDoneKeyboardOptions(), keyboardActions = adminKeyboardActions(dismissKeyboard))
                }
                Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(selected = sort == "newest", onClick = { sort = "newest" }, label = { Text("Newest") })
                    FilterChip(selected = sort == "oldest", onClick = { sort = "oldest" }, label = { Text("Oldest") })
                    TextButton(onClick = {
                        tab = "all"; query = ""; city = ""; state = ""; start = ""; end = ""; sort = "newest"; dismissKeyboard()
                    }) { Text("Reset Filters") }
                }
                val shownFrom = if (rows.isEmpty()) 0 else 1
                Text(
                    if (!loaded && loading) "Loading dealers…" else "Showing $shownFrom–${rows.size} of $total",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = Color(0xFF5B6775),
                )
                if (notice.isNotBlank()) Text(notice, color = PrimaryBlue, modifier = Modifier.padding(horizontal = 16.dp))
                if (error.isNotBlank()) {
                    Text(error, color = Color(0xFFB42318), modifier = Modifier.padding(horizontal = 16.dp))
                    TextButton(onClick = { load(true) }) { Text("Retry") }
                }
                LazyColumn(state = listState, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (loading && !loaded) item { Text("Loading dealer records…") }
                    if (!loading && loaded && rows.isEmpty() && error.isBlank()) item { Text("No dealers match this search.") }
                    items(rows, key = { it.id }) { dealer ->
                        AdminDealerListCard(
                            dealer = dealer,
                            onView = { dismissKeyboard(); onDealerClick(dealer.id) },
                            onCall = { if (dealer.mobile.isNotBlank()) makeCall(dealer.mobile) },
                            onMessage = { dismissKeyboard(); onMessage(dealer.id) },
                            onEdit = { dismissKeyboard(); onEdit(dealer.id) },
                            onManage = { dismissKeyboard(); manage = dealer },
                        )
                    }
                    if (loadingMore) item { Text("Loading more dealers…") }
                    if (!loading && page < pages) item { Button(onClick = { load(false) }) { Text("Load More") } }
                }
            }
        }
    }
    manage?.let { dealer ->
        AlertDialog(
            onDismissRequest = { manage = null; manageAction = ""; manageReason = "" },
            title = { Text("Account management") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(dealer.shopName.ifBlank { dealer.displayName })
                    if (manageAction.isBlank()) {
                        TextButton(onClick = { manageAction = "deactivate" }) { Text("Deactivate account") }
                        TextButton(onClick = { manageAction = "suspend" }) { Text("Suspend account") }
                        TextButton(onClick = { manageAction = "restore" }) { Text("Restore account") }
                    } else {
                        Text("Confirm ${manageAction} for this dealer. Listings stay stored.")
                        OutlinedTextField(manageReason, { manageReason = it }, label = { Text("Reason") }, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (manageAction.isBlank()) {
                        manage = null
                    } else {
                        scope.launch {
                            repository.dealerAccountAction(dealer.id, manageAction, manageReason)
                                .onSuccess { notice = it; load(true) }
                                .onFailure { error = it.message ?: "Could not update account" }
                            manage = null
                            manageAction = ""
                            manageReason = ""
                        }
                    }
                }) { Text(if (manageAction.isBlank()) "Close" else "Confirm") }
            },
            dismissButton = { TextButton(onClick = { manage = null; manageAction = ""; manageReason = "" }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun DealerCard(dealer: AdminDealerCard, onClick: () -> Unit) {
    PendingDealerCard(dealer, onClick)
}

@Composable
private fun AdminDealerListCard(
    dealer: AdminDealerCard,
    onView: () -> Unit,
    onCall: () -> Unit,
    onMessage: () -> Unit,
    onEdit: () -> Unit,
    onManage: () -> Unit,
) {
    val name = dealer.shopName.ifBlank { dealer.displayName }.ifBlank { dealer.username }.ifBlank { "Dealer #${dealer.id}" }
    Column(
        Modifier.fillMaxWidth().background(Color(0xFFF4F7FB), RoundedCornerShape(14.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            DealerAvatar(name, dealer.logoUrl)
            Column(Modifier.weight(1f)) {
                Text(name, fontWeight = FontWeight.Bold)
                Text("@${dealer.username.ifBlank { "username not recorded" }}", color = Color(0xFF5B6775), fontSize = 13.sp)
                Text(dealer.mobile.ifBlank { "Mobile not recorded" }, color = Color(0xFF5B6775), fontSize = 13.sp)
                Text(listOf(dealer.location, dealer.state).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "City not recorded" }, color = Color(0xFF5B6775), fontSize = 12.sp)
            }
        }
        Text(
            "${dealer.accountStatus.ifBlank { if (dealer.status == 1) "Enabled" else "Disabled" }} · ${if (dealer.gstVerified) "GST verified" else "GST not verified"}" +
                if (dealer.subscriptionEnd.isNotBlank()) " · Subscription ${dealer.subscriptionEnd}" else "",
            color = PrimaryBlue,
            fontSize = 12.sp,
        )
        Text("Registered ${dealer.createdLabel.ifBlank { "date unavailable" }}", color = Color(0xFF5B6775), fontSize = 12.sp)
        if (dealer.lastActiveLabel.isNotBlank()) Text("Last activity ${dealer.lastActiveLabel}", color = Color(0xFF5B6775), fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onView) { Text("View Profile") }
            TextButton(onClick = onCall) { Text("Call") }
            TextButton(onClick = onMessage) { Text("Message") }
            TextButton(onClick = onEdit) { Text("Edit") }
        }
        TextButton(onClick = onManage) { Text("Account management") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDealerCrmScreen(
    dealerId: Int,
    repository: ApiAdminRepository,
    onBack: () -> Unit,
    onMessage: (Int) -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    var dealer by remember { mutableStateOf<AdminDealerCard?>(null) }
    var error by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    fun load() {
        scope.launch {
            repository.dealerProfile(dealerId).onSuccess { dealer = it.dealer }.onFailure { error = it.message ?: "Could not load dealer" }
        }
    }
    LaunchedEffect(dealerId) { load() }
    Scaffold(topBar = { TopAppBar(title = { Text(dealer?.shopName ?: "Dealer") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }) }, bottomBar = bottomBar, containerColor = Color.White) { padding ->
        val row = dealer
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (row == null) item { Text(error.ifBlank { "Loading dealer" }) }
            else {
                item { Text(row.contactPerson.ifBlank { row.username }, fontWeight = FontWeight.Bold, fontSize = 20.sp) }
                item { Text("${row.mobile} · ${row.email}") }
                item { Text(row.billingAddress.ifBlank { "${row.location}, ${row.state}" }) }
                item { Text("GSTIN ${row.gstin.ifBlank { "—" }} · ${if (row.gstVerified) "Verified" else "Not verified"}") }
                item { Text("Status ${row.applicationStatus.ifBlank { if (row.status == 1) "approved" else "pending" }}") }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { confirm = "approve" }) { Text("Approve") }
                        Button(onClick = { confirm = "reject" }) { Text("Reject") }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onMessage(row.id) }) { Text("Message") }
                        Button(onClick = { if (row.mobile.isNotBlank()) makeCall(row.mobile) }) { Text("Call") }
                    }
                }
                item { Button(onClick = { confirm = "info" }) { Text("Request more information") } }
            }
        }
    }
    if (confirm.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { confirm = "" },
            title = { Text(if (confirm == "approve") "Approve dealer?" else if (confirm == "reject") "Reject application?" else "Request information") },
            text = {
                if (confirm == "approve") Text("This enables the dealer account.")
                else OutlinedTextField(reason, { reason = it }, label = { Text(if (confirm == "reject") "Rejection reason" else "Instructions") })
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        when (confirm) {
                            "approve" -> repository.approveDealer(dealerId)
                            "reject" -> repository.rejectDealer(dealerId, reason)
                            else -> repository.requestDealerInfo(dealerId, reason)
                        }
                        confirm = ""
                        reason = ""
                        load()
                    }
                }) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { confirm = "" }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminManageHubScreen(
    onStock: () -> Unit,
    onRequirements: () -> Unit,
    onShorts: () -> Unit,
    onWarnings: () -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    Scaffold(topBar = { TopAppBar(title = { Text("Market") }) }, bottomBar = bottomBar, containerColor = Color.White) { padding ->
        Column(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            HubRow("Stock listings", onStock)
            HubRow("Buyer requirements", onRequirements)
            HubRow("Published Shorts", onShorts)
            HubRow("Correction requests", onStock)
            HubRow("Moderation and reports", onWarnings)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminMoreHubScreen(
    onInvoices: () -> Unit,
    onInquiries: () -> Unit,
    onGst: () -> Unit,
    onAudit: () -> Unit,
    onNotify: () -> Unit,
    onDailySummary: () -> Unit,
    onBroadcast: () -> Unit,
    onCampaigns: () -> Unit,
    onAppUpdate: () -> Unit,
    onDealerMode: () -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    Scaffold(topBar = { TopAppBar(title = { Text("More") }) }, bottomBar = bottomBar, containerColor = Color.White) { padding ->
        Column(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Business records", fontWeight = FontWeight.Bold)
            HubRow("Invoices", onInvoices)
            HubRow("GST management", onGst)
            HubRow("Business inquiries", onInquiries)
            Text("Communication", fontWeight = FontWeight.Bold)
            HubRow("Send notification", onCampaigns)
            HubRow("Campaign history", onCampaigns)
            HubRow("Daily engagement reminders", onDailySummary)
            Text("App and security", fontWeight = FontWeight.Bold)
            HubRow("App updates", onAppUpdate)
            HubRow("Administrator notifications", onNotify)
            HubRow("Audit logs", onAudit)
            HubRow("Sign out", onDealerMode)
        }
    }
}

@Composable
private fun HubRow(label: String, onClick: () -> Unit) {
    Text(label, modifier = Modifier.fillMaxWidth().background(Color(0xFFF4F7FB), RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(16.dp), fontWeight = FontWeight.SemiBold)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminNotifySettingsScreen(repository: ApiAdminRepository, onBack: () -> Unit, bottomBar: @Composable () -> Unit) {
    var prefs by remember { mutableStateOf(AdminNotifyPrefs()) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { repository.notificationPrefs().onSuccess { prefs = it } }
    Scaffold(topBar = { TopAppBar(title = { Text("Admin notifications") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }) }, bottomBar = bottomBar, containerColor = Color.White) { padding ->
        LazyColumn(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Pref("New dealer registration", prefs.newRegistration) { prefs = prefs.copy(newRegistration = it) } }
            item { Pref("Pending approval reminders", prefs.pendingApprovalReminders) { prefs = prefs.copy(pendingApprovalReminders = it) } }
            item { Pref("GST verification requests", prefs.gstVerification) { prefs = prefs.copy(gstVerification = it) } }
            item { Pref("Support messages", prefs.supportMessages) { prefs = prefs.copy(supportMessages = it) } }
            item { Pref("Reported products", prefs.reportedProducts) { prefs = prefs.copy(reportedProducts = it) } }
            item { Pref("Correction submissions", prefs.correctionSubmissions) { prefs = prefs.copy(correctionSubmissions = it) } }
            item { Pref("New stock uploads", prefs.newStock) { prefs = prefs.copy(newStock = it) } }
            item { Pref("New requirements", prefs.newRequirements) { prefs = prefs.copy(newRequirements = it) } }
            item { Pref("New Shorts", prefs.newShorts) { prefs = prefs.copy(newShorts = it) } }
            item { Pref("Daily marketplace summary", prefs.dailySummary) { prefs = prefs.copy(dailySummary = it) } }
            item { Pref("Security alerts", prefs.securityAlerts) { prefs = prefs.copy(securityAlerts = it) } }
            item { Pref("Quiet hours", prefs.quietHoursEnabled) { prefs = prefs.copy(quietHoursEnabled = it) } }
            item { Button(onClick = { scope.launch { repository.saveNotificationPrefs(prefs).onSuccess { prefs = it } } }) { Text("Save") } }
        }
    }
}

@Composable
private fun Pref(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked, onChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminShortsScreen(repository: ApiAdminRepository, onBack: () -> Unit, bottomBar: @Composable () -> Unit) {
    var rows by remember { mutableStateOf<List<AdminShortData>>(emptyList()) }
    var status by remember { mutableStateOf("Loading Shorts") }
    var pendingHide by remember { mutableStateOf<AdminShortData?>(null) }
    var hideReason by remember { mutableStateOf("Policy violation") }
    val scope = rememberCoroutineScope()
    fun load() {
        scope.launch {
            repository.shorts()
                .onSuccess {
                    rows = it
                    status = if (it.isEmpty()) "No Shorts" else ""
                }
                .onFailure { status = it.message ?: "Could not load Shorts" }
        }
    }
    LaunchedEffect(Unit) { load() }
    Scaffold(topBar = { TopAppBar(title = { Text("Shorts") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }) }, bottomBar = bottomBar, containerColor = Color.White) { padding ->
        LazyColumn(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (status.isNotBlank()) item { Text(status) }
            items(rows, key = { it.id }) { row ->
                Column(Modifier.fillMaxWidth().background(Color(0xFFF4F7FB), RoundedCornerShape(12.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(row.vendorName.ifBlank { "Dealer #${row.vendorId}" }, fontWeight = FontWeight.Bold)
                    Text(row.caption.ifBlank { row.productName.ifBlank { "Short ${row.id}" } })
                    Text(row.status, color = PrimaryBlue)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (row.status == "hidden" || row.status == "deleted") {
                            TextButton(onClick = { scope.launch { repository.restoreShort(row.id).onSuccess { load() }.onFailure { status = it.message ?: "Could not restore" } } }) { Text("Restore") }
                        } else {
                            TextButton(onClick = { pendingHide = row }) { Text("Hide") }
                        }
                    }
                }
            }
        }
    }
    pendingHide?.let { short ->
        AlertDialog(
            onDismissRequest = { pendingHide = null },
            title = { Text("Hide Short?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Short ${short.id} stays stored and can be restored.")
                    OutlinedTextField(hideReason, { hideReason = it }, label = { Text("Moderation reason") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        repository.hideShort(short.id, hideReason).onSuccess { load() }.onFailure { status = it.message ?: "Could not hide" }
                    }
                    pendingHide = null
                }) { Text("Hide") }
            },
            dismissButton = { TextButton(onClick = { pendingHide = null }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDailySummaryScreen(repository: ApiAdminRepository, onBack: () -> Unit, bottomBar: @Composable () -> Unit) {
    var engagement by remember { mutableStateOf(com.mylaptopmarket.repository.AdminEngagementConfig()) }
    var summary by remember { mutableStateOf(AdminDailySummaryConfig()) }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        repository.engagementConfig().onSuccess { engagement = it }.onFailure { status = it.message }
        repository.dailySummaryConfig().onSuccess { summary = it }
    }
    Scaffold(topBar = { TopAppBar(title = { Text("Daily engagement") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }) }, bottomBar = bottomBar, containerColor = Color.White) { padding ->
        Column(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Dealer reminders stay on the existing 7 PM IST schedule unless you change the hour. Production sends stay limited to authorised test accounts until production is enabled on the server.")
            Pref("Enable reminders", engagement.enabled) { engagement = engagement.copy(enabled = it) }
            Pref("Missing-stock reminders", engagement.missingStock) { engagement = engagement.copy(missingStock = it) }
            Pref("Missing-requirement reminders", engagement.missingRequirement) { engagement = engagement.copy(missingRequirement = it) }
            Pref("Inactive-user reminders", engagement.inactiveUsers) { engagement = engagement.copy(inactiveUsers = it) }
            OutlinedTextField(
                value = engagement.hourIst.toString(),
                onValueChange = { value -> engagement = engagement.copy(hourIst = value.filter(Char::isDigit).toIntOrNull()?.coerceIn(0, 23) ?: 19) },
                label = { Text("Sending hour in IST (0-23)") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(engagement.dailyLimit.toString(), { engagement = engagement.copy(dailyLimit = it.filter(Char::isDigit).toIntOrNull()?.coerceIn(1, 3) ?: 1) }, label = { Text("Daily frequency limit") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(engagement.titleEn, { engagement = engagement.copy(titleEn = it) }, label = { Text("Notification title") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(engagement.bodyEn, { engagement = engagement.copy(bodyEn = it) }, label = { Text("English template") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
            OutlinedTextField(engagement.bodyHi, { engagement = engagement.copy(bodyHi = it) }, label = { Text("Hindi template") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
            Text("Preview: ${engagement.titleEn.ifBlank { "My Laptop Market" }} — ${engagement.bodyEn.ifBlank { "Personalised reminder using the dealer shop name." }}", color = Color(0xFF5B6775), fontSize = 13.sp)
            Button(onClick = {
                scope.launch {
                    repository.saveEngagementConfig(engagement)
                        .onSuccess {
                            engagement = it
                            status = "Engagement settings saved"
                        }
                        .onFailure { status = it.message }
                }
            }) { Text("Save engagement settings") }
            Text("Administrator daily summary", fontWeight = FontWeight.Bold)
            Pref("Enable admin daily summary", summary.enabled) { summary = summary.copy(enabled = it) }
            Button(onClick = {
                scope.launch {
                    repository.saveDailySummaryConfig(summary).onSuccess { summary = it; status = "Summary schedule saved" }.onFailure { status = it.message }
                }
            }) { Text("Save summary schedule") }
            status?.let { Text(it) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminSimpleListScreen(title: String, lines: List<String>, onBack: () -> Unit, bottomBar: @Composable () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text(title) }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }) }, bottomBar = bottomBar, containerColor = Color.White) { padding ->
        LazyColumn(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(lines) { Text(it) }
        }
    }
}
