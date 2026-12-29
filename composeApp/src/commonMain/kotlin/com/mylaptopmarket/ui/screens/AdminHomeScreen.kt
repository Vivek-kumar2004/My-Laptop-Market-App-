package com.mylaptopmarket.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mylaptopmarket.network.AdminSessionManager
import com.mylaptopmarket.repository.AdminAnalyticsCards
import com.mylaptopmarket.repository.AdminChartSeries
import com.mylaptopmarket.repository.AdminComparisons
import com.mylaptopmarket.repository.AdminDealerCard
import com.mylaptopmarket.repository.AdminOverallStats
import com.mylaptopmarket.repository.AdminPeriodStats
import com.mylaptopmarket.repository.ApiAdminRepository
import com.mylaptopmarket.ui.theme.MlmTokens
import com.mylaptopmarket.ui.theme.PrimaryBlue
import kotlinx.coroutines.launch

private val homeRanges = listOf(
    "today" to "Today",
    "yesterday" to "Yesterday",
    "last_7" to "Last 7 Days",
    "last_30" to "Last 30 Days",
    "custom" to "Custom Range",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminHomeScreen(
    repository: ApiAdminRepository,
    onPendingClick: () -> Unit,
    onDealersClick: () -> Unit,
    onStockClick: () -> Unit,
    onSupportClick: () -> Unit,
    onCreateCampaign: () -> Unit,
    onAppUpdateClick: () -> Unit,
    onDealerClick: (Int) -> Unit,
    onLogout: () -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    var range by remember { mutableStateOf("today") }
    var customStart by remember { mutableStateOf("") }
    var customEnd by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var loaded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var cards by remember { mutableStateOf(AdminAnalyticsCards()) }
    var overall by remember { mutableStateOf(AdminOverallStats()) }
    var period by remember { mutableStateOf(AdminPeriodStats()) }
    var comparisons by remember { mutableStateOf(AdminComparisons()) }
    var charts by remember { mutableStateOf(com.mylaptopmarket.repository.AdminCharts()) }
    var updatedAt by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf(listOf<AdminDealerCard>()) }
    var recent by remember { mutableStateOf(listOf<AdminDealerCard>()) }
    val session = AdminSessionManager.currentSession.value
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var focusPeriod by remember { mutableStateOf(false) }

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
                    recent = it.recentlyActiveDealers
                    error = ""
                    loaded = true
                }
                .onFailure { error = it.message ?: "Could not load dashboard" }
            loading = false
        }
    }
    LaunchedEffect(range, customStart, customEnd) {
        if (range != "custom" || (customStart.length == 10 && customEnd.length == 10)) load()
    }
    LaunchedEffect(focusPeriod, loaded, pending.size) {
        if (focusPeriod && loaded) {
            val pendingBlock = if (pending.isEmpty()) 1 else pending.size
            listState.animateScrollToItem(5 + pendingBlock)
            focusPeriod = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Home", fontWeight = FontWeight.Bold)
                        Text(
                            "Hi, ${session?.username?.ifBlank { "Admin" } ?: "Admin"}",
                            color = MlmTokens.Muted,
                            fontSize = 12.sp,
                        )
                    }
                },
                actions = { TextButton(onClick = onLogout) { Text("Sign out") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
            )
        },
        bottomBar = bottomBar,
        containerColor = Color.White,
    ) { padding ->
        PullToRefreshBox(isRefreshing = loading && loaded, onRefresh = { load() }, modifier = Modifier.padding(padding)) {
            LazyColumn(
                Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (!loaded && loading) {
                    item { SkeletonBlock(88.dp) }
                    item { SkeletonBlock(120.dp) }
                    item { SkeletonBlock(180.dp) }
                } else {
                    item {
                        Text("Quick actions", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MlmTokens.Ink)
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                QuickAction("Approve dealers", Icons.Default.Verified, Modifier.weight(1f), onPendingClick)
                                QuickAction("Send notification", Icons.Default.Notifications, Modifier.weight(1f), onCreateCampaign)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                QuickAction("Message dealers", Icons.Default.Chat, Modifier.weight(1f), onSupportClick)
                                QuickAction("Manage stock", Icons.Default.Inventory2, Modifier.weight(1f), onStockClick)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                QuickAction("Manage app updates", Icons.Default.SystemUpdate, Modifier.weight(1f), onAppUpdateClick)
                                QuickAction("View analytics", Icons.Default.Insights, Modifier.weight(1f)) { focusPeriod = true }
                            }
                        }
                    }
                    item {
                        Text("Lifetime platform statistics", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("These totals do not change with the date filter.", color = MlmTokens.Muted, fontSize = 12.sp)
                    }
                    item {
                        MetricGrid(
                            listOf(
                                "Registered dealers" to shown(if (loaded) overall.totalDealers ?: cards.totalDealers else null),
                                "Active accounts" to shown(if (loaded) overall.enabledAccounts ?: cards.activeAccounts else null),
                                "Disabled accounts" to shown(if (loaded) overall.disabledAccounts ?: cards.inactiveAccounts else null),
                                "Pending approvals" to shown(if (loaded) overall.pendingApprovals ?: cards.pendingApprovals else null),
                                "GST-verified dealers" to shown(if (loaded) overall.gstVerified ?: cards.gstVerified else null),
                                "New registrations today" to shown(if (loaded) cards.newRegistrationsToday else null),
                                "Active stock" to shown(if (loaded) overall.activeStock ?: cards.activeStock else null),
                                "Buyer requirements" to shown(if (loaded) cards.activeRequirements else null),
                                "Published Shorts" to shown(if (loaded) cards.totalShorts else null),
                                "Unread official messages" to shown(if (loaded) cards.unreadSupport else null),
                                "Recently active dealers" to shown(if (loaded) cards.recentlyActive else null),
                            ),
                            onDealersClick,
                        )
                    }
                    item {
                        Text("Pending approvals", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            if (!loaded) "Loading pending dealers…" else "${cards.pendingApprovals} dealer${if (cards.pendingApprovals == 1) "" else "s"} waiting",
                            color = MlmTokens.Muted,
                            fontSize = 13.sp,
                        )
                        if (updatedAt.isNotBlank()) Text("Last updated $updatedAt", color = MlmTokens.Muted, fontSize = 12.sp)
                    }
                    if (loaded && pending.isEmpty()) {
                        item { Text("No dealers are waiting for approval.", color = MlmTokens.Muted) }
                    }
                    items(pending, key = { "pending-${it.id}" }) { dealer ->
                        PendingDealerCard(dealer) { onDealerClick(dealer.id) }
                    }
                    item { Text("Selected period", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(homeRanges) { (key, label) ->
                                FilterChip(
                                    selected = range == key,
                                    onClick = { range = key },
                                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                )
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
                    item {
                        Text("Asia/Kolkata day boundaries. Period numbers are counted only inside the selected dates.", color = MlmTokens.Muted, fontSize = 12.sp)
                    }
                    item {
                        PeriodMetrics(period, comparisons)
                    }
                    item { Text("Registrations", fontWeight = FontWeight.Bold) }
                    item { MiniBars(charts.registrations) }
                    item { Text("Stock uploads", fontWeight = FontWeight.Bold) }
                    item { MiniBars(charts.stock) }
                    item { Text("Recently active dealers", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                    if (loaded && recent.isEmpty()) {
                        item { Text("No recent dealer activity is recorded for this view.", color = MlmTokens.Muted) }
                    }
                    items(recent, key = { "recent-${it.id}" }) { dealer ->
                        PendingDealerCard(dealer) { onDealerClick(dealer.id) }
                    }
                    if (error.isNotBlank()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(error, color = MlmTokens.Danger)
                                Button(onClick = { load() }) { Text("Retry") }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun shown(value: Int?): String = value?.toString() ?: "—"

@Composable
private fun QuickAction(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MlmTokens.BrandSoft)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = label, tint = PrimaryBlue, modifier = Modifier.size(20.dp))
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 2, color = MlmTokens.Ink)
    }
}

@Composable
private fun MetricGrid(items: List<Pair<String, String>>, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { (label, value) ->
                    Column(
                        Modifier.weight(1f).background(Color(0xFFF4F7FB), RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(12.dp)
                    ) {
                        Text(value, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = PrimaryBlue, maxLines = 1)
                        Text(label, fontSize = 12.sp, color = MlmTokens.Muted, maxLines = 2)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PeriodMetrics(period: AdminPeriodStats, comparisons: AdminComparisons) {
    fun line(value: Int?, comparison: com.mylaptopmarket.repository.AdminDelta?): String {
        val base = shown(value)
        val percent = comparison?.percent ?: return base
        val sign = if (percent > 0) "+" else ""
        return "$base  $sign$percent%"
    }
    MetricGrid(
        listOf(
            "New registrations" to line(period.newRegistrations, comparisons.newRegistrations),
            "New stock uploaded" to line(period.newStock, comparisons.newStock),
            "New requirements" to line(period.newRequirements, comparisons.newRequirements),
            "Shorts uploaded" to shown(period.shortsUploaded),
            "Messages sent" to line(period.messagesSent, comparisons.messagesSent),
            "Dealers approved" to shown(period.dealersApproved),
            "Unique active users" to shown(period.uniqueActiveUsers),
            "Users who logged in" to shown(period.usersLoggedIn),
        ),
        onClick = {},
    )
}

@Composable
fun PendingDealerCard(dealer: AdminDealerCard, onClick: () -> Unit) {
    val name = dealer.shopName.ifBlank { dealer.displayName }.ifBlank { dealer.contactPerson }.ifBlank { dealer.username }.ifBlank { "Dealer #${dealer.id}" }
    Row(
        Modifier.fillMaxWidth().background(Color(0xFFF4F7FB), RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DealerAvatar(name, dealer.logoUrl)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOf(dealer.contactPerson, dealer.mobile, dealer.email).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Contact details not recorded" },
                color = MlmTokens.Muted,
                fontSize = 13.sp,
                maxLines = 2,
            )
            Text(
                listOf(dealer.location.ifBlank { dealer.location }, dealer.state).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "City not recorded" },
                color = MlmTokens.Muted,
                fontSize = 12.sp,
            )
            Text(dealer.createdLabel.ifBlank { "Registration time unavailable" }, color = MlmTokens.Muted, fontSize = 12.sp)
            Text(
                "${if (dealer.gstVerified) "GST verified" else "GST not verified"} · ${dealer.applicationStatus.ifBlank { if (dealer.status == 1) "approved" else "pending" }}",
                color = PrimaryBlue,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
fun DealerAvatar(name: String, logoUrl: String) {
    val initials = name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifBlank { "D" }
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(MlmTokens.BrandSoft),
        contentAlignment = Alignment.Center,
    ) {
        if (logoUrl.isNotBlank()) {
            AsyncImage(model = logoUrl, contentDescription = name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Text(initials, fontWeight = FontWeight.Bold, color = PrimaryBlue)
        }
    }
}

@Composable
private fun MiniBars(chart: AdminChartSeries) {
    if (!chart.available || chart.points.isEmpty()) {
        Text("No chart data for this period.", color = MlmTokens.Muted)
        return
    }
    val peak = (chart.points.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    Row(Modifier.fillMaxWidth().height(88.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
        chart.points.takeLast(14).forEach { point ->
            val fraction = point.count.toFloat() / peak.toFloat()
            Box(Modifier.weight(1f).height((8 + (72 * fraction)).dp).background(PrimaryBlue, RoundedCornerShape(4.dp)))
        }
    }
}

@Composable
private fun SkeletonBlock(height: androidx.compose.ui.unit.Dp) {
    Box(Modifier.fillMaxWidth().height(height).background(Color(0xFFE8EEF6), RoundedCornerShape(14.dp)))
}
