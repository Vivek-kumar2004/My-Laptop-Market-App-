package com.mylaptopmarket.designpreview

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Monitor
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.PasswordVisualTransformation
import coil3.compose.AsyncImage
import com.mylaptopmarket.network.SessionManager
import com.mylaptopmarket.network.VendorSession
import com.mylaptopmarket.network.showsAsVerified
import com.mylaptopmarket.repository.ApiAuthRepository
import com.mylaptopmarket.repository.ApiProductRepository
import com.mylaptopmarket.repository.ApiMessageRepository
import com.mylaptopmarket.repository.ApiRequirementRepository
import com.mylaptopmarket.repository.ChatMessage
import com.mylaptopmarket.repository.Conversation
import com.mylaptopmarket.repository.SendMessageRequest
import com.mylaptopmarket.ui.screens.AddRequirementScreen
import com.mylaptopmarket.ui.screens.ForgotPasswordScreen
import com.mylaptopmarket.model.Product
import com.mylaptopmarket.model.StockStatus
import com.mylaptopmarket.ui.screens.GstDetailsCard
import com.mylaptopmarket.ui.screens.shareProductOnWhatsApp
import com.mylaptopmarket.ui.screens.LoginScreen
import com.mylaptopmarket.ui.screens.RegisterScreen
import com.mylaptopmarket.ui.screens.ShopVerifiedStamp
import com.mylaptopmarket.util.GalleryShortPlayer
import com.mylaptopmarket.util.VideoPicker
import com.mylaptopmarket.util.YoutubeVideoPlayer
import com.mylaptopmarket.util.extractYoutubeVideoId
import com.mylaptopmarket.util.makeCall
import com.mylaptopmarket.viewmodel.AddRequirementViewModel
import com.mylaptopmarket.viewmodel.AuthViewModel
import com.mylaptopmarket.viewmodel.ProfileViewModel
import com.mylaptopmarket.util.ExcelPicker
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val fieldColors
    @Composable get() = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = PreviewColor.Blue,
        unfocusedBorderColor = Color(0xFFCBD5E1),
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White,
        cursorColor = PreviewColor.Blue,
    )

@Composable
private fun Page(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        content()
    }
}

@Composable
fun MarketScreen(store: PreviewStore, savedOnly: Boolean) {
    val lots = store.lots()
    val requirements = store.requirements()
    val showingRequirements = !savedOnly && store.marketPane == "requirements"
    Column(Modifier.fillMaxSize()) {
        AppHeader(store, savedAction = true)
        Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) {
                    SearchField(store.query, store.t("Search stock", "स्टॉक खोजें")) { store.query = it }
                }
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.dp, PreviewColor.Line, RoundedCornerShape(12.dp))
                        .clickable { store.open(PreviewRoute.Filters) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Tune, contentDescription = "Filters", tint = PreviewColor.Ink)
                    val count = store.activeFilterCount()
                    if (count > 0) {
                        Text(
                            count.toString(),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .clip(CircleShape)
                                .background(PreviewColor.Blue)
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            if (!savedOnly) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip(store.t("Available Stock", "उपलब्ध स्टॉक"), store.marketPane == "stock") { store.marketPane = "stock" }
                    ChoiceChip(store.t("Buyer Requirements", "खरीदार ज़रूरतें"), store.marketPane == "requirements") { store.marketPane = "requirements" }
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                store.categoryOptions().forEach { category ->
                    ChoiceChip(category, store.category == category) { store.category = category }
                }
                store.brandOptions().forEach { brand ->
                    ChoiceChip(brand, store.brand == brand) { store.brand = brand }
                }
            }
        }
        if (showingRequirements) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (requirements.isEmpty()) {
                    item {
                        EmptyState("No buyer requirements", "Posted requirements will appear here.", "Post requirement") {
                            store.open(PreviewRoute.PostRequirement)
                        }
                    }
                } else {
                    items(requirements, key = { it.id }) { item -> RequirementCard(store, item) }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when {
                    !store.ready -> item(span = { GridItemSpan(2) }) { SkeletonCards() }
                    store.failed -> item(span = { GridItemSpan(2) }) { ErrorState(store.loadError) { store.retry() } }
                    lots.isEmpty() -> item(span = { GridItemSpan(2) }) {
                        EmptyState(
                            title = if (savedOnly) "Your shortlist starts here" else "No matching stock",
                            body = if (savedOnly) "Tap the heart on any product to save it." else "Try another brand, city, or search.",
                            action = "Clear filters",
                        ) {
                            store.clearFilters()
                            store.tab(PreviewRoute.Market)
                        }
                    }
                    else -> items(lots, key = { it.id }) { lot ->
                        LotCard(store, lot, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun RequirementCard(store: PreviewStore, item: Requirement) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, PreviewColor.Line, RoundedCornerShape(16.dp))
            .clickable { store.open(PreviewRoute.RequirementDetail(item.id)) }
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("BUY REQUIREMENT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PreviewColor.Muted, modifier = Modifier.weight(1f))
            StatusChip(if (item.urgent) "Urgent" else "Open", amber = item.urgent, filled = !item.urgent)
        }
        Spacer(Modifier.height(6.dp))
        Text(item.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(item.spec, color = PreviewColor.Muted, fontSize = 13.sp)
        if (item.description.isNotBlank()) {
            Text(item.description, color = PreviewColor.Ink, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (item.quantityLabel.isNotBlank()) {
            Text("${item.quantityLabel} units required", color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
        if (item.budget.isNotBlank() && !item.budget.contains("units asked")) {
            Text(item.budget, color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
        if (item.location.isNotBlank()) {
            Text(item.location, color = PreviewColor.Muted, fontSize = 12.sp)
        } else if (item.place.isNotBlank()) {
            Text(item.place, color = PreviewColor.Muted, fontSize = 12.sp)
        }
        Text(item.whenLabel, color = PreviewColor.Muted, fontSize = 12.sp)
        if (item.dealerName.isNotBlank() || item.vendors.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.dealerName.ifBlank { item.vendors.lineSequence().first() },
                    color = PreviewColor.Ink,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (item.dealerVerified) {
                    Spacer(Modifier.width(4.dp))
                    Text("Verified", color = PreviewColor.Blue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Message buyer →",
            color = PreviewColor.Blue,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable {
                val contactId = item.dealerId.toIntOrNull()
                if (contactId == null) store.open(PreviewRoute.RequirementDetail(item.id))
                else {
                    store.messageNames = store.messageNames + (item.dealerId to item.dealerName.ifBlank { "Buyer" })
                    store.open(PreviewRoute.Messages(item.dealerId))
                }
            },
        )
    }
}

private val SellBlue = Color(0xFF0B57D0)
private val SellInk = Color(0xFF191B23)
private val SellMuted = Color(0xFF5C5E67)
private val SellLine = Color(0xFFE2E8F0)
private val SellPill = Color(0xFFEEF0FF)
private val SellSoft = Color(0xFFF3F3FD)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SellScreen(store: PreviewStore) {
    val form = store.sell
    val condition = form.condition
    val quantity = form.quantity.toIntOrNull() ?: 0
    val selling = form.sellingPrice.toIntOrNull() ?: 0
    val session by SessionManager.currentSession.collectAsState()
    val scope = rememberCoroutineScope()
    val products = remember { ApiProductRepository() }
    var saving by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Color(0xFFF4F7FB))) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).clickable { store.back() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = SellInk)
            }
            Spacer(Modifier.width(8.dp))
            Text("Sell stock", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = SellInk)
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Tell buyers what you have in stock. Fill in your lot details below.",
                color = SellMuted,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
            SellSection("Stock details") {
                SellLabel("Product name")
                SellField(form.name, { form.name = it }, "e.g. HP EliteBook 840 G7")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SellLabel("Stock quantity")
                        SellField(
                            form.quantity,
                            { form.quantity = it.filter(Char::isDigit) },
                            "e.g. 50",
                            number = true,
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SellLabel("Category")
                        SellCategoryPicker(form.category) { form.category = it }
                    }
                }
                SellLabel("Description")
                SellField(
                    form.description,
                    { form.description = it },
                    "CPU, RAM, SSD, battery health, and adapter details...",
                    singleLine = false,
                )
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .border(1.dp, SellLine, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Condition", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SellInk)
                    Text(
                        "Optional",
                        color = SellMuted,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(SellSoft)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sellConditions.forEach { option ->
                        val on = option == condition
                        Text(
                            option,
                            color = if (on) Color.White else SellInk,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (on) SellBlue else Color.White)
                                .border(1.dp, if (on) SellBlue else SellLine, RoundedCornerShape(999.dp))
                                .clickable { form.condition = option }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(SellLine))
                Text("Price", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SellInk)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Original price (₹)", color = SellMuted, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        SellField(
                            form.originalPrice,
                            { form.originalPrice = it.filter(Char::isDigit) },
                            "28500",
                            number = true,
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Selling price (₹)", color = SellInk, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        SellField(
                            form.sellingPrice,
                            { form.sellingPrice = it.filter(Char::isDigit) },
                            "24500",
                            number = true,
                        )
                    }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SellSoft)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Estimated lot value", modifier = Modifier.weight(1f), color = SellMuted, fontSize = 12.sp)
                    Text("${rupee(quantity * selling)} total", color = SellBlue, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }
            SellSection("Photos & Video") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        com.mylaptopmarket.util.ImagePicker(selectionLimit = 1, onImagesSelected = { bytes ->
                            form.frontBytes = bytes.firstOrNull()
                            form.frontPhoto = form.frontBytes != null
                        }) { openPicker ->
                            SellMediaTile(
                                icon = if (form.frontPhoto) Icons.Outlined.Check else Icons.Outlined.AddAPhoto,
                                title = "Front photo",
                                status = if (form.frontPhoto) "Front photo added" else "Optional",
                                added = form.frontPhoto,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = openPicker,
                            )
                        }
                    }
                    Box(Modifier.weight(1f)) {
                        com.mylaptopmarket.util.ImagePicker(selectionLimit = 6, onImagesSelected = { bytes ->
                            form.imageBytes = bytes
                            form.images = bytes.size
                        }) { openPicker ->
                            SellMediaTile(
                                icon = if (form.images > 0) Icons.Outlined.Check else Icons.Outlined.AddPhotoAlternate,
                                title = "Product images",
                                status = if (form.images > 0) "${form.images} image(s) selected" else "Ports, screen, lot",
                                added = form.images > 0,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = openPicker,
                            )
                        }
                    }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (form.video) Color(0xFFE8F0FE) else SellSoft)
                        .dashedBorder(if (form.video) SellBlue else SellLine, 12.dp)
                        .clickable { form.video = !form.video }
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        if (form.video) Icons.Outlined.Check else Icons.Outlined.Videocam,
                        contentDescription = null,
                        tint = SellBlue,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (form.video) "Video added" else "Video (optional)",
                        color = SellInk,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                    )
                }
            }
            SellSection("Excel stock sheet") {
                Text(
                    "Optional. The sheet stays inside the app. Dealers can read the rows, but the file cannot be downloaded.",
                    color = SellMuted,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
                ExcelPicker(
                    onFileSelected = { name, bytes ->
                        form.sheetName = name
                        form.sheetBytes = bytes
                    },
                ) { openPicker ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (form.sheetName != null) Color(0xFFE8F0FE) else SellSoft)
                            .dashedBorder(if (form.sheetName != null) SellBlue else SellLine, 12.dp)
                            .clickable { openPicker() }
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (form.sheetName != null) Icons.Outlined.Check else Icons.Outlined.Inventory2,
                            contentDescription = null,
                            tint = SellBlue,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            form.sheetName ?: "Choose Excel",
                            color = SellInk,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (saving) SellMuted else SellBlue)
                    .clickable(enabled = !saving) {
                        val vendorId = session?.id
                        if (vendorId == null) {
                            store.show("Log in to list this stock")
                            store.open(PreviewRoute.Profile)
                            return@clickable
                        }
                        val problem = sellProblem(form)
                        if (problem != null) {
                            store.show(problem)
                            return@clickable
                        }
                        saving = true
                        scope.launch {
                            val listed = products.addProduct(
                                vendorId = vendorId,
                                productName = form.name.trim(),
                                category = form.category,
                                description = form.description.trim(),
                                price = form.sellingPrice.toDoubleOrNull() ?: 0.0,
                                originalPrice = form.originalPrice.toDoubleOrNull()?.takeIf { it > 0 },
                                stock = form.quantity.toIntOrNull() ?: 0,
                                youtubeVideo = null,
                                status = 1,
                                images = form.imageBytes,
                                frontImage = form.frontBytes,
                                stockSheetName = form.sheetName,
                                stockSheetBytes = form.sheetBytes,
                            )
                            saving = false
                            listed.onSuccess {
                                val hadSheet = !form.sheetName.isNullOrBlank()
                                form.reset()
                                store.retry()
                                store.show(if (hadSheet) "Stock listed with the Excel sheet" else "Stock listed")
                                store.back()
                            }.onFailure { error ->
                                store.show(error.message ?: "Could not list this stock")
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (saving) "Listing stock..." else "List stock",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                )
            }
        }
    }
}

private fun sellProblem(form: SellWizard): String? {
    val quantity = form.quantity.toIntOrNull()
    val price = form.sellingPrice.toIntOrNull()
    return when {
        form.name.isBlank() -> "Add the product name"
        quantity == null || quantity < 1 -> "Enter the number of units"
        form.category.isBlank() -> "Choose a category"
        form.description.isBlank() -> "Add a description"
        form.sellingPrice.isBlank() || price == null -> "Enter the selling price"
        else -> null
    }
}

@Composable
private fun SellSection(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, SellLine, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SellInk)
        content()
    }
}

@Composable
private fun SellLabel(text: String) {
    Text(text, color = SellInk, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
}

@Composable
private fun SellField(
    value: String,
    onValue: (String) -> Unit,
    placeholder: String,
    number: Boolean = false,
    singleLine: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, color = SellMuted, fontSize = 13.sp) },
        shape = RoundedCornerShape(12.dp),
        colors = fieldColors,
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = SellInk),
    )
}

@Composable
private fun SellCategoryPicker(selected: String, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .border(1.dp, if (open) SellBlue else SellLine, RoundedCornerShape(12.dp))
                .clickable { open = !open }
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                selected.ifBlank { "Select" },
                modifier = Modifier.weight(1f),
                color = if (selected.isBlank()) SellMuted else SellInk,
                fontSize = 14.sp,
                maxLines = 1,
            )
            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = SellMuted, modifier = Modifier.size(18.dp))
        }
        if (open) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, SellLine, RoundedCornerShape(12.dp))
                    .background(Color.White),
            ) {
                sellCategories.forEach { option ->
                    Text(
                        option,
                        color = if (option == selected) SellBlue else SellInk,
                        fontSize = 13.sp,
                        fontWeight = if (option == selected) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelect(option)
                                open = false
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SellMediaTile(
    icon: ImageVector,
    title: String,
    status: String,
    added: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .height(118.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (added) Color(0xFFE8F0FE) else SellSoft)
            .dashedBorder(if (added) SellBlue else SellLine, 12.dp)
            .clickable(onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = SellBlue)
        Spacer(Modifier.height(4.dp))
        Text(title, color = SellInk, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        Text(status, color = SellMuted, fontSize = 11.sp, maxLines = 2)
    }
}

private fun Modifier.dashedBorder(color: Color, radius: androidx.compose.ui.unit.Dp): Modifier = drawBehind {
    val stroke = 2.dp.toPx()
    drawRoundRect(
        color = color,
        style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)),
        cornerRadius = CornerRadius(radius.toPx(), radius.toPx()),
    )
}

private fun dealerLine(seller: Dealer): String = buildString {
    append(seller.city)
    if (seller.verified) append(" · Verified")
}

private fun sellDraftSummary(draft: SellDraft): String {
    val grade = draft.condition.ifBlank { "Condition skipped" }
    val media = buildList {
        if (draft.frontPhoto) add("front photo")
        if (draft.imageCount > 0) add("${draft.imageCount} photos")
        if (draft.video) add("video")
    }.joinToString(", ").ifBlank { "no media" }
    val category = draft.category.ifBlank { "Uncategorised" }
    return "$category · ${draft.quantity} units\n${rupee(draft.price)} selling · $grade\n$media · Draft only"
}

@Composable
fun OrdersScreen(store: PreviewStore) {
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Orders") { store.back() }
        Page {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Buying", store.orderSide == "Buying") { store.orderSide = "Buying" }
                ChoiceChip("Selling", store.orderSide == "Selling") { store.orderSide = "Selling" }
            }
            if (store.orderSide == "Buying") {
                if (store.orders.isEmpty()) {
                    EmptyState(
                        "No buying orders yet",
                        "This preview does not process purchases, payments or escrow.",
                        "Browse market",
                    ) { store.tab(PreviewRoute.Market) }
                } else {
                    store.orders.forEach { order ->
                        val item = store.lot(order.lotId)
                        InfoCard(
                            title = item.name,
                            body = "${order.quantity} units · ${rupee(order.price)} / unit\n${shipmentSteps[order.step]}",
                            action = "Track order",
                        ) { store.open(PreviewRoute.Tracking(order.id)) }
                    }
                }
            } else if (store.drafts.isEmpty()) {
                EmptyState(
                    "No selling orders yet",
                    "This preview does not process purchases, payments or escrow.",
                    "Create a draft",
                ) { store.open(PreviewRoute.Sell) }
            } else {
                store.drafts.forEach { draft ->
                    InfoCard(
                        title = draft.name,
                        body = sellDraftSummary(draft),
                        action = "Edit is session-only",
                    ) { store.show("Drafts stay on this phone until you close the preview") }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(store: PreviewStore) {
    val session = SessionManager.currentSession.collectAsState().value
    Column(Modifier.fillMaxSize()) {
    if (session == null) {
        LiveLogin(store)
    } else {
        val model = remember(session.id) { ProfileViewModel(ApiAuthRepository()) }
        com.mylaptopmarket.ui.screens.ProfileScreen(
            viewModel = model,
            onBackClick = { store.back() },
            onAccountDeleted = {
                SessionManager.logout()
                store.tab(PreviewRoute.Market)
            },
        )
    }
    }
}

@Composable
fun LiveLogin(store: PreviewStore) {
    val auth = remember { AuthViewModel(ApiAuthRepository()) }
    var page by remember { mutableStateOf("login") }
    when (page) {
        "register" -> RegisterScreen(
            viewModel = auth,
            onRegistered = {
                page = "login"
                store.show("Account created. Log in to continue.")
            },
            onLoginClick = { page = "login" },
            onBackClick = { page = "login" },
        )
        "forgot" -> ForgotPasswordScreen(
            viewModel = auth,
            onResetDone = { page = "login" },
            onBackClick = { page = "login" },
        )
        else -> LoginScreen(
            viewModel = auth,
            onLoginSuccess = {},
            onRegisterClick = { page = "register" },
            onForgotPasswordClick = { page = "forgot" },
            onPendingVerification = { store.show("Check your email to finish verification") },
            onNeedsProfile = { vendorId, email, signupToken ->
                store.finishProfile = FinishProfile(vendorId, email, signupToken)
            },
            onBackClick = { store.back() },
        )
    }
}

@Composable
fun VideosScreen(store: PreviewStore) {
    val lots = store.catalog
    var adding by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        if (lots.isEmpty()) {
            Column(Modifier.fillMaxSize()) {
                if (!store.ready) {
                    Page { SkeletonCards() }
                } else if (store.failed) {
                    Page {
                        ShortsAddRow { adding = true }
                        ErrorState(store.loadError) { store.retry() }
                    }
                } else {
                    Page {
                        ShortsAddRow { adding = true }
                        EmptyState("No live stock yet", "The server returned an empty catalogue.", "Reload") { store.retry() }
                    }
                }
            }
        } else {
            VideoFeed(store, lots, onAdd = { adding = true }, hold = adding)
        }
        if (adding) {
            AddShortSheet(store, onClose = { adding = false })
        }
    }
}

@Composable
private fun VideoFeed(store: PreviewStore, lots: List<Lot>, onAdd: () -> Unit, hold: Boolean) {
    val startId = (store.route as? PreviewRoute.Videos)?.startId
    val initial = lots.indexOfFirst { it.id == startId }.let { if (it < 0) 0 else it }
    val pagerState = rememberPagerState(initialPage = initial, pageCount = { lots.size })
    val progress = remember { Animatable(0f) }
    var paused by remember { mutableStateOf(false) }
    val rooted = store.stack.size == 1
    val playingVideo = lots.getOrNull(pagerState.currentPage)?.videoUrl?.isNotBlank() == true
    // Do not restart this when currentPage changes. That used to cancel the
    // scroll halfway, at the moment the next short became the current page.
    LaunchedEffect(startId) {
        val index = lots.indexOfFirst { it.id == startId }
        if (startId != null && index >= 0 && index != pagerState.currentPage) {
            pagerState.scrollToPage(index)
        }
    }
    LaunchedEffect(paused, hold, playingVideo) {
        if (paused || hold || playingVideo) return@LaunchedEffect
        while (true) {
            val pageAtStart = pagerState.currentPage
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 7000, easing = LinearEasing))
            if (lots.size <= 1) continue
            if (pagerState.isScrollInProgress || pagerState.currentPage != pageAtStart) continue
            val next = (pageAtStart + 1) % lots.size
            pagerState.animateScrollToPage(next)
        }
    }
    Box(Modifier.fillMaxSize().background(Color(0xFF0B1220))) {
        VerticalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            ShortPage(
                store = store,
                item = lots[page],
                page = page,
                pageCount = lots.size,
                progress = if (page == pagerState.currentPage) progress.value else if (page < pagerState.currentPage) 1f else 0f,
                paused = paused,
                rooted = rooted,
                onTogglePause = { paused = !paused },
                onAdd = onAdd,
            )
        }
    }
}

@Composable
private fun ShortPage(
    store: PreviewStore,
    item: Lot,
    page: Int,
    pageCount: Int,
    progress: Float,
    paused: Boolean,
    rooted: Boolean,
    onTogglePause: () -> Unit,
    onAdd: () -> Unit,
) {
    val seller = store.dealer(item.dealerId)
    val saved = item.id in store.saved
    val session by SessionManager.currentSession.collectAsState()
    val ownsVideo = session?.id?.toString() == item.dealerId && item.videoUrl.isNotBlank()
    var confirmDelete by remember(item.id) { mutableStateOf(false) }
    var removing by remember(item.id) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val products = remember { ApiProductRepository() }
    val backdrop = when (item.brand) {
        "HP" -> Color(0xFF102848)
        "Dell" -> Color(0xFF0E2E38)
        "Lenovo" -> Color(0xFF1C2436)
        else -> Color(0xFF0B1220)
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(backdrop),
    ) {
        Box(
            Modifier
                .align(Alignment.Center)
                .clickable(onClick = onTogglePause),
            contentAlignment = Alignment.Center,
        ) {
            val video = item.videoUrl
            val youtube = video.contains("youtu", ignoreCase = true) && extractYoutubeVideoId(video) != null
            when {
                youtube -> YoutubeVideoPlayer(video, Modifier.width(260.dp).height(420.dp).clip(RoundedCornerShape(16.dp)))
                video.isNotBlank() -> GalleryShortPlayer(video, Modifier.width(260.dp).height(420.dp).clip(RoundedCornerShape(16.dp)))
                else -> LotPhoto(item, Modifier.width(260.dp).height(180.dp))
            }
            if (paused) {
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.Icon(
                        Icons.Outlined.PlayArrow,
                        contentDescription = "Paused",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .height(220.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xE60B1220)),
                    ),
                ),
        )
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(pageCount) { index ->
                    val fraction = when {
                        index < page -> 1f
                        index > page -> 0f
                        else -> progress.coerceIn(0f, 1f)
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.28f)),
                    ) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .background(Color.White),
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (rooted) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { store.menuOpen = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.material3.Icon(Icons.Outlined.Menu, contentDescription = "Menu", tint = Color.White)
                    }
                } else {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { store.back() },
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.material3.Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Go back",
                            tint = Color.White,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text("Shorts", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Spacer(Modifier.weight(1f))
                if (ownsVideo) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable(enabled = !removing) { confirmDelete = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Remove short",
                            tint = PreviewColor.Danger,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
                AddShortButton(onDark = true, onClick = onAdd)
            }
        }
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 72.dp, bottom = 20.dp),
        ) {
            Text(seller.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(item.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 24.sp)
            Text("${rupee(item.price)} / unit · ${item.units} units", color = Color.White.copy(alpha = 0.86f), fontSize = 14.sp)
            Text(item.category.ifBlank { "Live stock" }, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
            if (page == 0) {
                Spacer(Modifier.height(8.dp))
                Text("Swipe up for the next short", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
            }
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .clickable { store.open(PreviewRoute.LotDetail(item.id)) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text("View lot", color = PreviewColor.Ink, fontWeight = FontWeight.SemiBold)
            }
        }
        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .clickable {
                        store.saved = if (saved) store.saved - item.id else store.saved + item.id
                    },
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.material3.Icon(
                    if (saved) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Save",
                    tint = if (saved) Color(0xFFFF8A80) else Color.White,
                )
            }
        }
        if (confirmDelete) {
            RemoveShortConfirm(
                removing = removing,
                onCancel = { if (!removing) confirmDelete = false },
                onRemove = {
                    val vendorId = session?.id ?: return@RemoveShortConfirm
                    if (removing) return@RemoveShortConfirm
                    removing = true
                    scope.launch {
                        val removed = products.deleteShort(vendorId, item.id)
                        removing = false
                        removed.onSuccess {
                            store.mergeLots(listOf(item.copy(videoUrl = "")))
                            store.show("Short removed")
                            confirmDelete = false
                        }.onFailure { error ->
                            store.show(error.message ?: "Could not remove this short")
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun RemoveShortConfirm(removing: Boolean, onCancel: () -> Unit, onRemove: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x990B1220))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !removing,
                onClick = onCancel,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(horizontal = 28.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Remove this video?", color = PreviewColor.Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(
                "The listing stays. Only the short video is removed.",
                color = PreviewColor.Muted,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
            PrimaryButton(if (removing) "Removing..." else "Remove video", compact = true, onClick = onRemove)
            OutlineButton("Cancel", compact = true, onClick = onCancel)
        }
    }
}

@Composable
private fun ShortsAddRow(onAdd: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        AddShortButton(onDark = false, onClick = onAdd)
    }
}

@Composable
private fun AddShortButton(onDark: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (onDark) Color.White else PreviewColor.Blue)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Filled.Add,
            contentDescription = "Add a short",
            tint = if (onDark) PreviewColor.Blue else Color.White,
        )
    }
}

@Composable
private fun AddShortSheet(store: PreviewStore, onClose: () -> Unit) {
    val session by SessionManager.currentSession.collectAsState()
    val vendorId = session?.id?.toString()
    val mine = store.catalog.filter { it.dealerId == vendorId }
    var selectedId by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<Pair<ByteArray, String>?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val products = remember { ApiProductRepository() }
    LaunchedEffect(vendorId, mine.firstOrNull()?.id) {
        if (selectedId.isBlank() || mine.none { it.id == selectedId }) {
            selectedId = mine.firstOrNull()?.id.orEmpty()
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x990B1220)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !saving,
                    onClick = onClose,
                ),
        )
        Column(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(Color.White)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Add a short", color = PreviewColor.Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            when {
                session == null -> {
                    Text(
                        "Log in, then upload a video from your gallery onto one of your listings.",
                        color = PreviewColor.Muted,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )
                    PrimaryButton("Log in") {
                        onClose()
                        store.open(PreviewRoute.Profile)
                    }
                }
                mine.isEmpty() -> {
                    Text(
                        "List a product first, then upload a gallery video as its short.",
                        color = PreviewColor.Muted,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )
                    PrimaryButton("List stock") {
                        onClose()
                        store.open(PreviewRoute.Sell)
                    }
                }
                else -> {
                    Text("Choose your listing", color = PreviewColor.Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    mine.forEach { lot ->
                        val selected = lot.id == selectedId
                        Text(
                            lot.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    1.dp,
                                    if (selected) PreviewColor.Blue else PreviewColor.Line,
                                    RoundedCornerShape(12.dp),
                                )
                                .background(if (selected) PreviewColor.BlueSoft else Color.White)
                                .clickable { selectedId = lot.id }
                                .padding(12.dp),
                            color = PreviewColor.Ink,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        "Upload a video from your gallery. Keep it under 18 MB.",
                        color = PreviewColor.Muted,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                    VideoPicker(onVideoSelected = { bytes, mime ->
                        if (bytes.size > 18 * 1024 * 1024) {
                            picked = null
                            store.show("Choose a video under 18 MB")
                        } else {
                            picked = bytes to mime
                        }
                    }) { openGallery ->
                        OutlineButton(if (picked == null) "Choose from gallery" else "Change video") {
                            openGallery()
                        }
                    }
                    if (picked != null) {
                        Text("Video ready to upload", color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    PrimaryButton(if (saving) "Uploading..." else "Upload short") {
                        if (saving) return@PrimaryButton
                        val vendor = session
                        val lot = mine.firstOrNull { it.id == selectedId }
                        val video = picked
                        when {
                            vendor == null -> store.show("Log in to add a short")
                            lot == null -> store.show("Choose one of your listings")
                            video == null -> store.show("Choose a video from your gallery")
                            else -> {
                                saving = true
                                scope.launch {
                                    val saved = products.uploadShort(vendor.id, lot.id, video.first, video.second)
                                    saving = false
                                    saved.onSuccess { url ->
                                        store.mergeLots(listOf(lot.copy(videoUrl = url)))
                                        store.show("Short added")
                                        onClose()
                                        store.tab(PreviewRoute.Videos(lot.id))
                                    }.onFailure { error ->
                                        store.show(error.message ?: "Could not add this short")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LotDetailScreen(store: PreviewStore, item: Lot) {
    val seller = store.dealer(item.dealerId)
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Stock details") { store.back() }
        Page {
            LotGallery(item, Modifier.fillMaxWidth().height(220.dp)) { store.open(PreviewRoute.Videos(item.id)) }
            WhatsAppButton("Share on WhatsApp", compact = true) {
                shareProductOnWhatsApp(
                    Product(
                        id = item.id,
                        name = item.name,
                        description = item.description,
                        stockStatus = if (item.units > 0) StockStatus.AVAILABLE else StockStatus.OUT_OF_STOCK,
                        stockCount = item.units,
                        providerId = seller.id,
                        providerName = seller.name,
                        providerNumber = seller.phone,
                        media = emptyList(),
                    )
                )
            }
            Text(item.category.ifBlank { "Live stock" }, color = PreviewColor.Muted, fontSize = 12.sp)
            Text("${item.units} units in stock", color = PreviewColor.Blue, fontWeight = FontWeight.Bold)
            Text(item.name, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            val specLine = listOf(item.cpu, item.generation, item.ram, item.storage).filter { it.isNotBlank() }
            if (specLine.isNotEmpty()) {
                Text(specLine.joinToString(" · "), color = PreviewColor.Muted)
            }
            if (item.originalPrice > item.price && item.price > 0) {
                Text("Original ${rupee(item.originalPrice)}", color = PreviewColor.Muted)
            }
            Text(
                if (item.price > 0) "${rupee(item.price)} / unit" else "Ask for price",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
            Text("About this stock", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Note(item.description.ifBlank { "The dealer has not added a written description for this lot." })
            if (item.hasStockSheet) {
                PrimaryButton("View stock sheet", compact = true) { store.open(PreviewRoute.StockSheet(item.id)) }
            }
            if (seller.phone.isNotBlank()) {
                PrimaryButton("Call dealer", compact = true) { makeCall(seller.phone) }
            }
            Text("Meet the dealer", fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .clickable { store.open(PreviewRoute.DealerProfile(seller.id)) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DealerLogo(seller, 48.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(seller.name, fontWeight = FontWeight.Bold)
                    Text(seller.city, color = PreviewColor.Muted, fontSize = 13.sp)
                    if (seller.verified) {
                        Text("Verified", color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
            }
            PrimaryButton("Make Offer", compact = true) { store.open(PreviewRoute.MakeOffer(item.id)) }
            OutlineButton("View dealer profile", compact = true) { store.open(PreviewRoute.DealerProfile(seller.id)) }
            OutlineButton("Contact dealer", compact = true) { store.open(PreviewRoute.Messages(seller.id)) }
        }
    }
}

@Composable
fun OfferScreen(store: PreviewStore, item: Lot) {
    var qty by remember { mutableStateOf("10") }
    var price by remember { mutableStateOf(item.price.toString()) }
    val quantity = qty.toIntOrNull() ?: 0
    val unit = price.toIntOrNull() ?: 0
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Make Offer") { store.back() }
        Page {
            Text(item.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Note("Your offer is sent to this dealer in Message.")
            FieldLabel("Quantity")
            OutlinedTextField(qty, { qty = it.filter(Char::isDigit) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = fieldColors, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            FieldLabel("Price per unit (₹)")
            OutlinedTextField(price, { price = it.filter(Char::isDigit) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = fieldColors, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Text("Offer total", color = PreviewColor.Muted, fontSize = 13.sp)
            Text(rupee(quantity * unit), fontWeight = FontWeight.Bold, fontSize = 24.sp)
            val session by SessionManager.currentSession.collectAsState()
            val messages = remember { ApiMessageRepository() }
            var sending by remember { mutableStateOf(false) }
            var offerText by remember { mutableStateOf("") }
            if (session == null) {
                LiveLogin(store)
            }
            PrimaryButton(if (sending) "Sending" else "Send your offer") {
                if (sending) return@PrimaryButton
                val vendor = session
                val contactId = item.dealerId.toIntOrNull()
                when {
                    quantity < 1 || unit < 1 -> store.show("Enter a quantity and a price")
                    vendor == null -> store.show("Log in to send your offer")
                    contactId == null -> store.show("This dealer has no live inbox")
                    else -> {
                        offerText = "Offer for ${item.name}: $quantity units at ${rupee(unit)} per unit. Total ${rupee(quantity * unit)}."
                        sending = true
                    }
                }
            }
            LaunchedEffect(sending) {
                if (!sending) return@LaunchedEffect
                val vendor = session
                val contactId = item.dealerId.toIntOrNull()
                if (vendor == null || contactId == null || offerText.isBlank()) {
                    sending = false
                    return@LaunchedEffect
                }
                val result = messages.sendMessage(SendMessageRequest(vendor.id, contactId, offerText))
                sending = false
                result.onSuccess {
                    store.offers = store.offers + OfferDraft(item.id, quantity, unit)
                    store.messageNames = store.messageNames + (item.dealerId to store.dealer(item.dealerId).name)
                    store.show("Offer sent in Message")
                    store.replace(PreviewRoute.Messages(item.dealerId))
                }.onFailure { error ->
                    store.show(error.message ?: "Offer was not sent")
                }
            }
        }
    }
}

@Composable
fun MyOffersScreen(store: PreviewStore) {
    Column(Modifier.fillMaxSize()) {
        SheetHeader("My Offers") { store.back() }
        Page {
            Note("Offers you send also appear in Message.")
            if (store.offers.isEmpty()) {
                EmptyState("No offers yet", "Make an offer from a lot to see it here.", "Back to market") {
                    store.tab(PreviewRoute.Market)
                }
            } else {
                store.offers.forEach { offer ->
                    val item = store.lot(offer.lotId)
                    InfoCard(
                        title = item.name,
                        body = "${offer.quantity} units · ${rupee(offer.price)} / unit\nTotal ${rupee(offer.quantity * offer.price)}",
                        action = "Review checkout",
                    ) { store.open(PreviewRoute.Checkout(item.id)) }
                }
            }
        }
    }
}

@Composable
fun FilterScreen(store: PreviewStore) {
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Filter stock") { store.back() }
        Page {
            Text("Category", fontWeight = FontWeight.SemiBold)
            store.categoryOptions().forEach { category -> ChoiceChip(category, store.category == category) { store.category = category } }
            Text("Dealer location", fontWeight = FontWeight.SemiBold)
            store.locationOptions().forEach { city -> ChoiceChip(city, store.city == city) { store.city = city } }
            Text("Sort by", fontWeight = FontWeight.SemiBold)
            sorts.forEach { sort -> ChoiceChip(sort, store.sort == sort) { store.sort = sort } }
            PrimaryButton("Show matching stock") { store.back() }
            OutlineButton("Clear filters") {
                store.clearFilters()
                store.back()
            }
        }
    }
}

@Composable
fun RequirementDetailScreen(store: PreviewStore, item: Requirement) {
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Requirement details") { store.back() }
        Page {
            Text(item.category.ifBlank { item.spec }, color = PreviewColor.Blue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(item.title, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = PreviewColor.Ink)
            Text(item.budget, color = PreviewColor.Blue, fontWeight = FontWeight.Bold)
            Text("${item.place} · ${item.whenLabel}", color = PreviewColor.Muted)
            if (item.quantityLabel.isNotBlank()) Spec("Quantity", item.quantityLabel)
            Text("What they need", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Note(item.description.ifBlank { item.spec.ifBlank { "No extra description was posted." } })
            if (item.vendors.isNotBlank()) {
                Text("Dealers asking", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Note(item.vendors)
            }
            PrimaryButton("Post your requirement") { store.open(PreviewRoute.PostRequirement) }
        }
    }
}

@Composable
fun PostRequirementScreen(store: PreviewStore) {
    val session by SessionManager.currentSession.collectAsState()
    if (session == null) {
        LiveLogin(store)
        return
    }
    val model = remember { AddRequirementViewModel(ApiRequirementRepository()) }
    AddRequirementScreen(viewModel = model, onBackClick = { store.back() })
}

@Composable
fun DealerScreen(store: PreviewStore, seller: Dealer) {
    var tab by remember { mutableStateOf("Stock") }
    var composing by remember { mutableStateOf(false) }
    var post by remember { mutableStateOf("") }
    var posts by remember { mutableStateOf(listOf("Fresh stock available from ${seller.name}.")) }
    var profile by remember(seller.id) { mutableStateOf<VendorSession?>(null) }
    val auth = remember { ApiAuthRepository() }
    val stock = store.catalog.filter { it.dealerId == seller.id }
    val following = seller.id in store.followed
    val mine = SessionManager.currentSession.collectAsState().value?.id?.toString() == seller.id
    LaunchedEffect(seller.id) {
        val id = seller.id.toIntOrNull() ?: return@LaunchedEffect
        auth.getVendorStatus(id).onSuccess { profile = it }
    }
    val live = profile
    val shopName = live?.shopName?.takeIf { it.isNotBlank() } ?: seller.name
    val banner = live?.shopPhotoUrl
    Column(Modifier.fillMaxSize().background(PreviewColor.Page)) {
        SheetHeader(shopName) { store.back() }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .background(Color(0xFFD6E6FB)),
            ) {
                if (!banner.isNullOrBlank()) {
                    AsyncImage(
                        model = banner,
                        contentDescription = "Dealer banner",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
            Column(
                Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val logo = live?.logoUrl
                Box(
                    Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(PreviewColor.BlueSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!logo.isNullOrBlank()) {
                        AsyncImage(
                            model = logo,
                            contentDescription = shopName,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Text(seller.initials, fontWeight = FontWeight.Bold, color = PreviewColor.BlueDeep)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(shopName, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = PreviewColor.Ink)
                    if (!live?.username.isNullOrBlank()) {
                        Text("@${live?.username}", color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold)
                    }
                    if (live?.showsAsVerified() == true || seller.verified) {
                        Spacer(Modifier.height(6.dp))
                        ShopVerifiedStamp()
                    }
                }
            }
            if (banner.isNullOrBlank() && mine) {
                Note("Add a banner from My Profile. Other dealers see it here.")
                OutlineButton("Add banner") { store.open(PreviewRoute.Profile) }
            }
            Text(live?.location?.ifBlank { seller.city } ?: seller.city, color = PreviewColor.Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column { Text("${stock.size}", fontWeight = FontWeight.Bold, fontSize = 18.sp); Text("Active listing", fontSize = 12.sp, color = PreviewColor.Muted) }
                Column { Text("${stock.sumOf { it.units }}", fontWeight = FontWeight.Bold, fontSize = 18.sp); Text("Units available", fontSize = 12.sp, color = PreviewColor.Muted) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip(if (following) "Saved dealer" else "Fav dealer", following) {
                    store.followed = if (following) store.followed - seller.id else store.followed + seller.id
                    store.show(if (following) "Removed from Fav dealer" else "Saved in Fav dealer")
                }
                ChoiceChip("Message", false) {
                    store.messageNames = store.messageNames + (seller.id to shopName)
                    store.open(PreviewRoute.Messages(seller.id))
                }
            }
            if (!live?.state.isNullOrBlank()) Spec("State", live?.state.orEmpty())
            if (!live?.mobile.isNullOrBlank()) Spec("Phone", live?.mobile.orEmpty())
            else if (seller.phone.isNotBlank()) Spec("Phone", seller.phone)
            if (!live?.email.isNullOrBlank()) Spec("Email", live?.email.orEmpty())
            if (!live?.gstin.isNullOrBlank()) Spec("GSTIN", live?.gstin.orEmpty())
            live?.gstProfile?.let { registry -> GstDetailsCard(registry) }
            Text("Stock", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Stock", "Posts", "Shorts").forEach { name ->
                    ChoiceChip(name, tab == name) { tab = name }
                }
            }
            when (tab) {
                "Stock" -> stock.forEach { item ->
                    InfoCard(item.name, "${item.units} units · ${rupee(item.price)}", "View lot") {
                        store.open(PreviewRoute.LotDetail(item.id))
                    }
                    if (item.hasStockSheet) {
                        Text(
                            "View stock sheet",
                            color = PreviewColor.Blue,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { store.open(PreviewRoute.StockSheet(item.id)) },
                        )
                    }
                }
                "Posts" -> {
                    Text("Dealer posts", fontWeight = FontWeight.Bold)
                    ChoiceChip(if (composing) "Cancel" else "Create post", composing) { composing = !composing }
                    Note("Sample business updates. Demo posts are local previews only and reset when you leave this profile.")
                    if (composing) {
                        OutlinedTextField(post, { post = it }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = fieldColors)
                        PrimaryButton("Publish preview") {
                            if (post.isBlank()) store.show("Write a short update")
                            else {
                                posts = listOf(post) + posts
                                post = ""
                                composing = false
                            }
                        }
                    }
                    posts.forEach { text ->
                        InfoCard(seller.name, text, "Sample update") { store.show("Posts are not published") }
                    }
                }
                else -> {
                    Text("Shorts", fontWeight = FontWeight.Bold)
                    Note("Shorts from ${seller.name}. No published shorts are attached yet.")
                    EmptyState("No shorts yet", "Nothing will be uploaded or published.", "Back to stock") { tab = "Stock" }
                }
            }
            }
        }
    }
}

@Composable
fun NetworkScreen(store: PreviewStore) {
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Dealer network") { store.back() }
        Page {
            Note("Dealers from live stock.")
            store.dealers.forEach { seller ->
                InfoCard(seller.name, dealerLine(seller), "View dealer profile") {
                    store.open(PreviewRoute.DealerProfile(seller.id))
                }
            }
        }
    }
}

@Composable
fun MyStockScreen(store: PreviewStore) {
    val session by SessionManager.currentSession.collectAsState()
    val products = remember { ApiProductRepository() }
    var mine by remember { mutableStateOf<List<Lot>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var stockReload by remember { mutableStateOf(0) }
    LaunchedEffect(session?.id, stockReload) {
        val id = session?.id?.toString() ?: return@LaunchedEffect
        loading = true
        failed = false
        runCatching { products.getMyListings(id).first() }
            .onSuccess { rows ->
                val lots = productsToCatalog(rows).first
                store.mergeLots(lots)
                mine = lots
            }
            .onFailure { failed = true }
        loading = false
    }
    Column(Modifier.fillMaxSize()) {
        SheetHeader("My stock") { store.back() }
        Page {
            if (session == null) {
                LiveLogin(store)
            } else if (loading && mine.isEmpty()) {
                Note("Loading your stock")
            } else if (failed && mine.isEmpty()) {
                ErrorState("Your listings could not be loaded.") {
                    stockReload += 1
                }
            } else if (mine.isEmpty() && store.drafts.isEmpty()) {
                EmptyState(
                    "No stock yet",
                    "Add a lot so other dealers can see what you have.",
                    "Add stock",
                ) { store.open(PreviewRoute.Sell) }
            } else {
                mine.forEach { lot ->
                    val title = lot.name.lineSequence().map { it.trim() }.firstOrNull { it.isNotBlank() } ?: "Stock"
                    InfoCard(
                        title = title,
                        body = "${lot.units} units · ${rupee(lot.price)}",
                        action = "View lot",
                    ) { store.open(PreviewRoute.LotDetail(lot.id)) }
                    if (lot.hasStockSheet) {
                        Text(
                            "View stock sheet",
                            color = PreviewColor.Blue,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { store.open(PreviewRoute.StockSheet(lot.id)) },
                        )
                    }
                }
                store.drafts.forEach { draft ->
                    InfoCard(
                        title = draft.name,
                        body = sellDraftSummary(draft),
                        action = "Draft only",
                    ) { store.show("This draft is not listed on the live market") }
                }
                PrimaryButton("Add stock") { store.open(PreviewRoute.Sell) }
            }
        }
    }
}

@Composable
fun RequirementsScreen(store: PreviewStore) {
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Requirement") { store.back() }
        Page {
            Note("Live buy requirements from dealers. Open one for the full description, quantity, and who is asking.")
            PrimaryButton("Post a requirement") { store.open(PreviewRoute.PostRequirement) }
            store.requirements().forEach { item -> RequirementCard(store, item) }
        }
    }
}

@Composable
fun PartnerVerificationScreen(store: PreviewStore) {
    val session by SessionManager.currentSession.collectAsState()
    val auth = remember { ApiAuthRepository() }
    var gstin by remember(session?.id) { mutableStateOf(session?.gstin.orEmpty()) }
    var statusNote by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(session?.id) {
        val id = session?.id ?: return@LaunchedEffect
        auth.getVendorStatus(id).onSuccess { fresh ->
            SessionManager.login(fresh)
            gstin = fresh.gstin
        }
    }
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Partner Verification") { store.back() }
        Page {
            val vendor = session
            if (vendor == null) {
                Text("Partner verification", fontWeight = FontWeight.Bold, fontSize = 24.sp, color = PreviewColor.Ink)
                LiveLogin(store)
            } else {
                val gstReady = vendor.gstVerified || vendor.gstProfile != null || vendor.gstin.isNotBlank()
                StatusChip(
                    if (gstReady) "Verified" else "Pending",
                    amber = !gstReady,
                    filled = gstReady,
                )
                Text(vendor.shopName, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = PreviewColor.Ink)
                Text("@${vendor.username}", color = PreviewColor.Muted)
                InfoCard(
                    "Active GSTIN",
                    if (vendor.gstVerified) "GSTIN ${vendor.gstin} is active." else "GSTIN is not verified yet.",
                    if (vendor.gstVerified) "Verified" else "Needed",
                ) {}
                InfoCard(
                    "Shop photo",
                    if (vendor.shopPhotoUrl.isNullOrBlank()) "A shop photo is not on the account yet." else "A shop photo is on the account.",
                    if (vendor.shopPhotoUrl.isNullOrBlank()) "Needed" else "On file",
                ) {}
                val profile = vendor.gstProfile
                if (profile != null && (profile.legalName.isNotBlank() || profile.tradeName.isNotBlank())) {
                    Text("GST record", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    if (profile.legalName.isNotBlank()) Spec("Legal name", profile.legalName)
                    if (profile.tradeName.isNotBlank()) Spec("Trade name", profile.tradeName)
                    if (profile.status.isNotBlank()) Spec("Status", profile.status)
                    if (profile.address.isNotBlank()) Note(profile.address)
                }
                FieldLabel("GSTIN")
                OutlinedTextField(
                    gstin,
                    { gstin = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(15) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                )
                if (statusNote.isNotBlank()) Note(statusNote)
                PrimaryButton(if (busy) "Checking" else "Check and save GSTIN") {
                    if (busy) return@PrimaryButton
                    if (gstin.length != 15) {
                        store.show("GSTIN must be 15 characters")
                        return@PrimaryButton
                    }
                    busy = true
                }
                LaunchedEffect(busy) {
                    if (!busy) return@LaunchedEffect
                    val check = auth.gstCheck(gstin)
                    val checked = check.getOrNull()
                    if (checked == null || !checked.ok || !checked.verified) {
                        statusNote = checked?.message?.ifBlank { null } ?: check.exceptionOrNull()?.message ?: "GSTIN was not verified"
                        store.show(statusNote)
                        busy = false
                        return@LaunchedEffect
                    }
                    val saved = auth.updateProfile(
                        vendorId = vendor.id,
                        shopName = vendor.shopName,
                        mobile = vendor.mobile,
                        location = vendor.location,
                        state = vendor.state,
                        email = vendor.email,
                        logo = null,
                        removeLogo = false,
                        gstin = gstin,
                    )
                    saved.onSuccess { fresh ->
                        SessionManager.login(fresh)
                        statusNote = checked.message.ifBlank { "GSTIN saved on the live account." }
                        store.show("GSTIN saved")
                    }.onFailure { error ->
                        statusNote = error.message ?: "Could not save GSTIN"
                        store.show(statusNote)
                    }
                    busy = false
                }
                Note("GST details give the verified stamp. A shop photo can still be updated from My Profile.")
            }
        }
    }
}

@Composable
fun FavDealersScreen(store: PreviewStore) {
    val favourites = store.dealers.filter { it.id in store.followed }
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Fav dealer") { store.back() }
        Page {
            if (favourites.isEmpty()) {
                EmptyState(
                    "No favourite dealers",
                    "Open a dealer and tap Fav dealer. They stay in this list.",
                    "Browse dealers",
                ) { store.open(PreviewRoute.DealerNetwork) }
            } else {
                favourites.forEach { seller ->
                    InfoCard(
                        title = seller.name,
                        body = dealerLine(seller),
                        action = "View profile",
                    ) { store.open(PreviewRoute.DealerProfile(seller.id)) }
                }
                OutlineButton("Browse more dealers") { store.open(PreviewRoute.DealerNetwork) }
            }
        }
    }
}

@Composable
fun MessagesScreen(store: PreviewStore, dealerId: String?) {
    val session by SessionManager.currentSession.collectAsState()
    val repo = remember { ApiMessageRepository() }
    var conversations by remember { mutableStateOf<List<Conversation>>(emptyList()) }
    var thread by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }
    var draft by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    val contactId = dealerId?.toIntOrNull()
    val title = when {
        dealerId == null -> "Message"
        contactId == null -> store.dealer(dealerId).name
        else -> store.dealers.firstOrNull { it.id == dealerId }?.name ?: "Message"
    }
    LaunchedEffect(session?.id, dealerId, reload) {
        val vendorId = session?.id ?: return@LaunchedEffect
        loading = true
        error = ""
        if (contactId == null) {
            repo.getConversations(vendorId)
                .onSuccess {
                    conversations = it
                    store.unreadMessages = it.sumOf { row -> row.unread_count.coerceAtLeast(0) }
                }
                .onFailure { error = it.message ?: "Could not load messages" }
        } else {
            repo.getChat(vendorId, contactId)
                .onSuccess { thread = it }
                .onFailure { error = it.message ?: "Could not open this chat" }
        }
        loading = false
    }
    val named = dealerId?.let { store.messageNames[it] }
    val header = named ?: title
    Column(Modifier.fillMaxSize().background(Color.White)) {
        if (store.stack.size == 1 && contactId == null) {
            AppHeader(store)
        } else {
            SheetHeader(if (contactId == null) "Messages" else header) { store.back() }
        }
        val vendor = session
        val notices = remember { com.mylaptopmarket.repository.ApiNotificationRepository() }
        val scope = rememberCoroutineScope()
        if (contactId != null && vendor != null) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Mute", false) {
                    scope.launch {
                        notices.mute(vendor.id, contactId, true)
                        store.show("Conversation muted")
                    }
                }
                ChoiceChip("Block", false) {
                    scope.launch {
                        notices.block(vendor.id, contactId, true)
                        store.show("Dealer blocked")
                    }
                }
            }
        }
        LaunchedEffect(contactId) {
            com.mylaptopmarket.network.VendorPushEvents.viewingContactId = contactId
        }
        when {
            vendor == null -> LiveLogin(store)
            contactId == null && dealerId != null -> Page {
                Note("This dealer is not linked to a live vendor id, so a live chat cannot be opened.")
            }
            contactId == null -> {
                if (loading && conversations.isEmpty()) {
                    Page { Note("Loading live messages") }
                } else if (conversations.isEmpty()) {
                    Page {
                        if (error.isNotBlank()) Note(error)
                        EmptyState("No messages yet", "Chats with other dealers will show here.", "Refresh") {
                            reload += 1
                        }
                    }
                } else {
                    LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                        items(conversations, key = { it.contact_id }) { conversation ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        store.messageNames = store.messageNames + (conversation.contact_id.toString() to conversation.contact_name)
                                        store.open(PreviewRoute.Messages(conversation.contact_id.toString()))
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(conversation.contact_name, fontWeight = FontWeight.Bold, color = PreviewColor.Ink)
                                    Text(
                                        conversation.last_message.ifBlank { "No message yet" },
                                        color = if (conversation.unread_count > 0) PreviewColor.Ink else PreviewColor.Muted,
                                        fontWeight = if (conversation.unread_count > 0) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (conversation.unread_count > 0) {
                                    Spacer(Modifier.width(8.dp))
                                    Box(
                                        Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(PreviewColor.Danger),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            if (conversation.unread_count > 9) "9+" else conversation.unread_count.toString(),
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                val listState = rememberLazyListState()
                LaunchedEffect(thread.size) {
                    if (thread.isNotEmpty()) listState.animateScrollToItem(thread.lastIndex)
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp),
                ) {
                    items(thread, key = { it.id }) { message ->
                        Bubble(message.message, mine = message.sender_id == vendor.id)
                    }
                }
                if (error.isNotBlank()) Text(error, color = PreviewColor.Danger, modifier = Modifier.padding(horizontal = 16.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        draft,
                        { draft = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Type a message...") },
                        shape = RoundedCornerShape(24.dp),
                        colors = fieldColors,
                        maxLines = 4,
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (sending || draft.isBlank()) return@IconButton
                            sending = true
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(PreviewColor.Blue),
                    ) {
                        Icon(Icons.Filled.Send, contentDescription = "Send", tint = Color.White)
                    }
                }
                LaunchedEffect(sending) {
                    if (!sending) return@LaunchedEffect
                    val text = draft.trim()
                    val result = repo.sendMessage(SendMessageRequest(vendor.id, contactId, text))
                    sending = false
                    result.onSuccess { sent ->
                        draft = ""
                        thread = thread + sent
                    }.onFailure { failure ->
                        store.show(failure.message ?: "Message was not sent")
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(store: PreviewStore) {
    val session by SessionManager.currentSession.collectAsState()
    val repo = remember { com.mylaptopmarket.repository.ApiNotificationRepository() }
    var kind by remember { mutableStateOf("all") }
    var rows by remember { mutableStateOf(listOf<com.mylaptopmarket.repository.InboxNotification>()) }
    var cursor by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    fun load(reset: Boolean) {
        val vendorId = session?.id ?: return
        scope.launch {
            loading = true
            repo.inbox(vendorId, kind, if (reset) "" else cursor)
                .onSuccess { payload ->
                    rows = if (reset) payload.notifications else rows + payload.notifications
                    cursor = payload.next_cursor
                    store.unreadNotifications = payload.unread
                    error = ""
                }
                .onFailure { error = it.message ?: "Could not load notifications" }
            loading = false
        }
    }
    LaunchedEffect(session?.id, kind) { load(true) }
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Notifications") { store.back() }
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("all" to "All", "messages" to "Messages", "lots" to "New Lots", "requirements" to "Requirements", "matches" to "Matches", "reminders" to "Reminders").forEach { (key, label) ->
                ChoiceChip(label, kind == key) { kind = key }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Mark all as read", color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable {
                val vendorId = session?.id ?: return@clickable
                scope.launch {
                    repo.markRead(vendorId, all = true)
                    load(true)
                }
            })
            Text("Refresh", color = PreviewColor.Blue, modifier = Modifier.clickable { load(true) })
        }
        when {
            session == null -> LiveLogin(store)
            loading && rows.isEmpty() -> Page { Note("Loading notifications") }
            error.isNotBlank() && rows.isEmpty() -> Page { Note(error) }
            rows.isEmpty() -> Page {
                EmptyState("No notifications yet", "Marketplace alerts and reminders will appear here.", "Open market") {
                    store.tab(PreviewRoute.Market)
                }
            }
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rows, key = { it.id }) { item ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (item.read) Color.White else PreviewColor.BlueSoft)
                            .border(1.dp, PreviewColor.Line, RoundedCornerShape(14.dp))
                            .clickable {
                                val vendorId = session?.id ?: return@clickable
                                scope.launch { repo.markRead(vendorId, item.id) }
                                openNotification(store, item.kind, item.target_id, item.target_name)
                            }
                            .padding(12.dp),
                    ) {
                        Text(item.title, fontWeight = if (item.read) FontWeight.SemiBold else FontWeight.Bold, color = PreviewColor.Ink)
                        Text(item.body, color = PreviewColor.Muted, fontSize = 13.sp)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                com.mylaptopmarket.util.relativeTimestamp(item.created_at, com.mylaptopmarket.util.currentTimeMillis()),
                                color = PreviewColor.Muted,
                                fontSize = 11.sp,
                            )
                            Text("Dismiss", color = PreviewColor.Danger, fontSize = 12.sp, modifier = Modifier.clickable {
                                val vendorId = session?.id ?: return@clickable
                                scope.launch {
                                    repo.dismiss(vendorId, item.id)
                                    rows = rows.filterNot { it.id == item.id }
                                }
                            })
                        }
                    }
                }
                if (cursor.isNotBlank()) {
                    item { OutlineButton("Load more") { load(false) } }
                }
            }
        }
    }
}

@Composable
fun NotificationSettingsScreen(store: PreviewStore) {
    val session by SessionManager.currentSession.collectAsState()
    val repo = remember { com.mylaptopmarket.repository.ApiNotificationRepository() }
    var prefs by remember { mutableStateOf(com.mylaptopmarket.repository.NotificationPrefs()) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(session?.id) {
        val vendorId = session?.id ?: return@LaunchedEffect
        repo.prefs(vendorId).onSuccess { prefs = it.prefs }
    }
    fun save(next: com.mylaptopmarket.repository.NotificationPrefs) {
        prefs = next
        val vendorId = session?.id ?: return
        scope.launch { repo.savePrefs(vendorId, next, if (store.hindi) "hi" else "en") }
    }
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Notification settings") { store.back() }
        Page {
            if (session == null) {
                LiveLogin(store)
            } else {
                PrefToggle("All notifications", prefs.all) { save(prefs.copy(all = it)) }
                PrefToggle("Chat messages", prefs.chat) { save(prefs.copy(chat = it)) }
                PrefToggle("New lots", prefs.new_lots) { save(prefs.copy(new_lots = it)) }
                PrefToggle("New requirements", prefs.new_requirements) { save(prefs.copy(new_requirements = it)) }
                PrefToggle("Matching stock", prefs.match_stock) { save(prefs.copy(match_stock = it)) }
                PrefToggle("Matching buyers", prefs.match_buyers) { save(prefs.copy(match_buyers = it)) }
                PrefToggle("Upload lot reminders", prefs.upload_reminders) { save(prefs.copy(upload_reminders = it)) }
                PrefToggle("Post requirement reminders", prefs.requirement_reminders) { save(prefs.copy(requirement_reminders = it)) }
                PrefToggle("Unread message reminders", prefs.unread_reminders) { save(prefs.copy(unread_reminders = it)) }
                PrefToggle("Daily market summary", prefs.daily_summary) { save(prefs.copy(daily_summary = it)) }
                PrefToggle("Message previews", prefs.message_previews) { save(prefs.copy(message_previews = it)) }
            }
        }
    }
}

@Composable
private fun PrefToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), color = PreviewColor.Ink, fontWeight = FontWeight.SemiBold)
        androidx.compose.material3.Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun openNotification(store: PreviewStore, kind: String, targetId: String, targetName: String) {
    when (kind) {
        "chat", "message", "unread_reminder", "messages" -> {
            val contactId = targetId.toIntOrNull()
            if (contactId != null) store.open(PreviewRoute.Messages(contactId.toString()))
            else store.tab(PreviewRoute.Messages(null))
        }
        "new_lot", "match_stock", "product" -> if (targetId.isNotBlank()) store.open(PreviewRoute.LotDetail(targetId)) else store.tab(PreviewRoute.Market)
        "new_requirement", "match_buyer", "requirement" -> if (targetId.isNotBlank()) store.open(PreviewRoute.RequirementDetail(targetId)) else store.open(PreviewRoute.Requirements)
        "first_lot", "upload_lot" -> store.open(PreviewRoute.Sell)
        "first_requirement", "post_requirement" -> store.open(PreviewRoute.PostRequirement)
        else -> store.tab(PreviewRoute.Market)
    }
}

@Composable
fun CheckoutScreen(store: PreviewStore, item: Lot) {
    val offer = store.offers.lastOrNull { it.lotId == item.id }
    val quantity = offer?.quantity ?: 10
    val price = offer?.price ?: item.price
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Checkout") { store.back() }
        Page {
            PreviewBanner("This checkout screen is not in the Figma file. No payment is taken.")
            Text(item.name, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text(store.dealer(item.dealerId).name, color = PreviewColor.Muted)
            Spec("Quantity", quantity.toString())
            Spec("Price / unit", rupee(price))
            Spec("Order total", rupee(quantity * price))
            Spec("Protection", "Escrow preview")
            Note("In the live app this step would hold payment until inspection. Here the button only creates a sample order on this phone.")
            PrimaryButton("Place demo order") {
                val order = PreviewOrder(
                    id = "MLM-${2400 + store.orders.size + 1}",
                    lotId = item.id,
                    quantity = quantity,
                    price = price,
                    step = 0,
                )
                store.orders = listOf(order) + store.orders
                store.show("Demo order ${order.id} created")
                store.replace(PreviewRoute.Tracking(order.id))
            }
        }
    }
}

@Composable
fun TrackingScreen(store: PreviewStore, order: PreviewOrder) {
    val item = store.lot(order.lotId)
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Order ${order.id}") { store.back() }
        Page {
            PreviewBanner("Tracking and the inspection timer are not in the Figma file yet.")
            Text(item.name, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text("${order.quantity} units · ${rupee(order.price)} / unit", color = PreviewColor.Muted)
            shipmentSteps.forEachIndexed { index, label ->
                val done = index <= order.step
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (done) PreviewColor.Blue else PreviewColor.Line),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(if (done) "✓" else "${index + 1}", color = if (done) Color.White else PreviewColor.Muted, fontSize = 11.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(label, fontWeight = if (index == order.step) FontWeight.Bold else FontWeight.Normal)
                }
            }
            if (order.step >= shipmentSteps.lastIndex) {
                InfoCard("Inspection window", "48 hours after delivery. 47h 12m left in this demo.", "Timer is sample data") {}
            }
            PrimaryButton("Demo: move shipment forward") {
                store.orders = store.orders.map {
                    if (it.id == order.id) it.copy(step = (it.step + 1).coerceAtMost(shipmentSteps.lastIndex)) else it
                }
            }
            OutlineButton("Raise issue") { store.open(PreviewRoute.RaiseIssue(order.id)) }
        }
    }
}

@Composable
fun RaiseIssueScreen(store: PreviewStore, order: PreviewOrder) {
    var reason by remember { mutableStateOf("Item not as described") }
    var note by remember { mutableStateOf("") }
    var video by remember { mutableStateOf(false) }
    val reasons = listOf("Item not as described", "Grade mismatch", "Damaged in transit", "Short quantity")
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Raise issue") { store.back() }
        Page {
            PreviewBanner("The dispute screen is not in the Figma file. No video is uploaded.")
            Text("Order ${order.id}", fontWeight = FontWeight.Bold)
            reasons.forEach { option -> ChoiceChip(option, reason == option) { reason = option } }
            FieldLabel("What happened")
            OutlinedTextField(note, { note = it }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = fieldColors, minLines = 3)
            OutlineButton(if (video) "Sample video attached" else "Attach unboxing video") { video = !video }
            Note("The button only marks a sample clip. Nothing leaves this phone.")
            PrimaryButton("Submit demo issue") {
                if (note.isBlank()) {
                    store.show("Add a short note")
                } else {
                    store.disputes = store.disputes + order.id
                    store.show(if (video) "Issue saved with a sample video" else "Issue saved without a video")
                    store.back()
                }
            }
            if (order.id in store.disputes) {
                Note("This order already has a demo issue.")
            }
        }
    }
}

@Composable
private fun SkeletonCards() {
    repeat(2) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFE6EDF5))
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = PreviewColor.Ink)
}

@Composable
private fun Spec(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = PreviewColor.Muted, fontSize = 14.sp)
        Text(value, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
private fun InfoCard(title: String, body: String, action: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, PreviewColor.Line, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Text(title, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(body, color = PreviewColor.Muted, fontSize = 13.sp, lineHeight = 18.sp)
        Spacer(Modifier.height(6.dp))
        Text(action, color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

@Composable
private fun Bubble(text: String, mine: Boolean) {
    Box(Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
        Text(
            text,
            color = if (mine) Color.White else PreviewColor.Ink,
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (mine) 16.dp else 4.dp,
                        bottomEnd = if (mine) 4.dp else 16.dp,
                    ),
                )
                .background(if (mine) Color(0xFF1A73E8) else Color(0xFFF1F3F4))
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

@Composable
fun MissingScreen(store: PreviewStore) {
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Not found") { store.back() }
        Page {
            EmptyState("That screen is no longer available", "Go back to the market to continue.", "Back to market") {
                store.tab(PreviewRoute.Market)
            }
        }
    }
}

@Composable
private fun PreviewBanner(text: String) {
    Text(
        text,
        color = PreviewColor.Amber,
        fontSize = 13.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(PreviewColor.AmberBg)
            .padding(12.dp),
    )
}
