package com.mylaptopmarket.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylaptopmarket.model.StockSheet
import com.mylaptopmarket.model.StockSheetPage
import com.mylaptopmarket.network.SessionManager
import com.mylaptopmarket.repository.ProductRepository
import com.mylaptopmarket.ui.theme.PrimaryBlue
import com.mylaptopmarket.ui.theme.TextMuted
import com.mylaptopmarket.util.NetworkStatus
import com.mylaptopmarket.util.OfflineSync

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockSheetScreen(
    productId: String,
    repository: ProductRepository,
    onBackClick: () -> Unit,
    onLoginClick: () -> Unit
) {
    val session = SessionManager.currentSession.value
    val online by NetworkStatus.online.collectAsState()
    val catalogRevision by OfflineSync.revision.collectAsState()
    var sheet by remember { mutableStateOf<StockSheet?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(session != null) }
    var fullScreen by remember { mutableStateOf(false) }
    var selectedSheet by remember { mutableIntStateOf(0) }

    LaunchedEffect(productId, session?.id, catalogRevision) {
        val vendorId = session?.id
        if (vendorId == null) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        repository.getStockSheet(vendorId, productId)
            .onSuccess {
                sheet = it
                selectedSheet = 0
                error = null
            }
            .onFailure {
                error = it.message ?: "Could not open stock sheet"
            }
        loading = false
    }

    val data = sheet
    if (fullScreen && data != null && session != null && error == null && !loading) {
        FullScreenStockSheet(
            sheet = data,
            selectedSheet = selectedSheet,
            online = online,
            onSelectSheet = { selectedSheet = it },
            onExitFullScreen = { fullScreen = false },
            onBackClick = onBackClick
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Stock sheet", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (data != null) {
                        IconButton(
                            onClick = { fullScreen = true },
                            modifier = Modifier.semantics { contentDescription = "Open full screen" }
                        ) {
                            Icon(Icons.Filled.OpenInFull, contentDescription = "Open full screen")
                        }
                    }
                }
            )
        }
    ) { padding ->
        when {
            session == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = PrimaryBlue)
                    Spacer(Modifier.height(12.dp))
                    Text("Login required", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Stock sheet rows are visible only to logged-in vendors.",
                        color = TextMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onLoginClick) { Text("Login as Vendor") }
                }
            }
            loading -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimaryBlue)
                }
            }
            error != null -> {
                Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(error ?: "", color = TextMuted, textAlign = TextAlign.Center)
                }
            }
            data != null -> {
                StockSheetBody(
                    sheet = data,
                    selectedSheet = selectedSheet,
                    online = online,
                    onSelectSheet = { selectedSheet = it },
                    modifier = Modifier.fillMaxSize().padding(padding)
                )
            }
        }
    }
}

@Composable
private fun FullScreenStockSheet(
    sheet: StockSheet,
    selectedSheet: Int,
    online: Boolean,
    onSelectSheet: (Int) -> Unit,
    onExitFullScreen: () -> Unit,
    onBackClick: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                sheet.originalName.ifBlank { "Stock sheet" },
                modifier = Modifier.weight(1f),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            IconButton(
                onClick = onExitFullScreen,
                modifier = Modifier.semantics { contentDescription = "Exit full screen" }
            ) {
                Icon(Icons.Filled.CloseFullscreen, contentDescription = "Exit full screen")
            }
        }
        StockSheetBody(
            sheet = sheet,
            selectedSheet = selectedSheet,
            online = online,
            onSelectSheet = onSelectSheet,
            modifier = Modifier.fillMaxSize(),
            compactHeader = true
        )
    }
}

@Composable
private fun StockSheetBody(
    sheet: StockSheet,
    selectedSheet: Int,
    online: Boolean,
    onSelectSheet: (Int) -> Unit,
    modifier: Modifier = Modifier,
    compactHeader: Boolean = false
) {
    val pages = sheet.worksheets()
    val pageIndex = selectedSheet.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
    val page = pages.getOrNull(pageIndex) ?: StockSheetPage()
    Box(modifier) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)) {
            if (!compactHeader) {
                Text(
                    "My Laptop Market",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = PrimaryBlue
                )
                Spacer(Modifier.height(6.dp))
            }
            if (!online) {
                Text(
                    "Saved stock sheet. It updates when the internet is back.",
                    color = TextMuted,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
            }
            if (sheet.originalName.isNotBlank() && !compactHeader) {
                Text(sheet.originalName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
            }
            if (pages.size > 1) {
                WorksheetTabs(pages = pages, selected = pageIndex, onSelect = onSelectSheet)
                Spacer(Modifier.height(10.dp))
            }
            if (page.truncated) {
                Text(
                    "Showing the first rows and columns only.",
                    color = TextMuted,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
            }
            StockSheetTable(page)
            Spacer(Modifier.height(48.dp))
        }
        Text(
            "My Laptop Market",
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer { rotationZ = -28f; alpha = 0.22f },
            color = Color(0xFF0F172A),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 26.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WorksheetTabs(
    pages: List<StockSheetPage>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        pages.forEachIndexed { index, page ->
            val active = index == selected
            val label = page.name.ifBlank { "Sheet ${index + 1}" }
            Text(
                label,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (active) PrimaryBlue else Color(0xFFF1F5F9))
                    .clickable { onSelect(index) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .semantics { contentDescription = "Worksheet $label" },
                color = if (active) Color.White else Color(0xFF0F172A),
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StockSheetTable(sheet: StockSheetPage) {
    val hScroll = rememberScrollState()
    Column(Modifier.horizontalScroll(hScroll).border(1.dp, Color(0xFFE2E8F0))) {
        Row(Modifier.background(Color(0xFFF1F5F9))) {
            sheet.headers.forEach { header ->
                Text(
                    header,
                    modifier = Modifier.width(140.dp).padding(8.dp),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
        sheet.rows.forEachIndexed { index, row ->
            Row(Modifier.background(if (index % 2 == 0) Color.White else Color(0xFFF8FAFC))) {
                row.forEach { cell ->
                    Text(
                        cell,
                        modifier = Modifier.width(140.dp).padding(8.dp),
                        fontSize = 12.sp
                    )
                }
            }
        }
        if (sheet.rows.isEmpty()) {
            Text("This sheet has no data rows.", modifier = Modifier.padding(12.dp), color = TextMuted)
        }
    }
}
