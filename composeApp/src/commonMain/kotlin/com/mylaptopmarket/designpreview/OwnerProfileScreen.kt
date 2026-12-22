package com.mylaptopmarket.designpreview

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mylaptopmarket.model.MyRequirement
import com.mylaptopmarket.network.SessionManager
import com.mylaptopmarket.network.VendorSession
import com.mylaptopmarket.network.showsAsVerified
import com.mylaptopmarket.repository.ApiAuthRepository
import com.mylaptopmarket.repository.ApiProductRepository
import com.mylaptopmarket.repository.ApiRequirementRepository
import com.mylaptopmarket.ui.components.GstBlueTick
import com.mylaptopmarket.util.isUploadedShort
import com.mylaptopmarket.util.unitCountLabel
import com.mylaptopmarket.viewmodel.ProfileViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun OwnerProfileScreen(store: PreviewStore, session: VendorSession) {
    var tab by remember { mutableStateOf("Stock") }
    var profile by remember(session.id) { mutableStateOf(session) }
    var lots by remember { mutableStateOf<List<Lot>>(emptyList()) }
    var asks by remember { mutableStateOf<List<MyRequirement>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var reload by remember { mutableStateOf(0) }
    var confirmLot by remember { mutableStateOf<Lot?>(null) }
    var confirmAsk by remember { mutableStateOf<MyRequirement?>(null) }
    val auth = remember { ApiAuthRepository() }
    val products = remember { ApiProductRepository() }
    val requirements = remember { ApiRequirementRepository() }
    val scope = rememberCoroutineScope()
    LaunchedEffect(session.id, reload, store.reload) {
        loading = true
        auth.getVendorStatus(session.id).onSuccess { profile = it }
        runCatching { products.getMyListings(session.id.toString()).first() }
            .onSuccess { rows ->
                val mapped = productsToCatalog(rows).first
                store.mergeLots(mapped)
                lots = mapped
            }
        runCatching { requirements.getMine(session.id) }.onSuccess { asks = it }
        loading = false
    }
    val shorts = (store.shorts.filter { it.dealerId == session.id.toString() } + lots.filter { isUploadedShort(it.videoUrl) }).distinctBy { it.videoUrl }
    val activeLots = lots.count { it.units > 0 }
    Column(Modifier.fillMaxSize().background(PreviewColor.Page)) {
        AppHeader(store)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(148.dp).background(Color(0xFFD6E6FB))) {
                val banner = profile.shopPhotoUrl
                if (!banner.isNullOrBlank()) {
                    AsyncImage(banner, "Shop cover", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
            }
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val logo = profile.logoUrl
                    Box(Modifier.size(72.dp).clip(CircleShape).background(PreviewColor.BlueSoft), contentAlignment = Alignment.Center) {
                        if (!logo.isNullOrBlank()) {
                            AsyncImage(logo, profile.shopName, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        } else {
                            Text(profile.shopName.take(1).ifBlank { "S" }.uppercase(), fontWeight = FontWeight.Bold, color = PreviewColor.BlueDeep)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(profile.shopName.ifBlank { "Your shop" }, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = PreviewColor.Ink)
                            if (profile.showsAsVerified()) {
                                Spacer(Modifier.width(6.dp))
                                GstBlueTick()
                            }
                        }
                        if (profile.username.isNotBlank()) Text("@${profile.username}", color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold)
                        Text(listOf(profile.location, profile.state).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "India" }, color = PreviewColor.Muted, fontSize = 13.sp)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stat("${activeLots}", "Active Lots")
                    Stat("${shorts.size}", "Shorts")
                    Stat("${asks.count { it.status != "closed" && it.status != "fulfilled" }}", "Requirements")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip("Edit Profile", false) { store.open(PreviewRoute.EditProfile) }
                    ChoiceChip("Share Profile", false) {
                        com.mylaptopmarket.util.sharePlainText("${profile.shopName} on My Laptop Market")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip("Saved Items", false) { store.open(PreviewRoute.Saved) }
                    ChoiceChip("Settings", false) { store.open(PreviewRoute.Settings) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip("Contact Support", false) { store.openOfficialSupport() }
                }
                if (store.adminEligible) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChoiceChip("Switch to Admin Mode", store.adminMode) { store.adminMode = true }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Stock", "Shorts", "Requirements").forEach { name ->
                        ChoiceChip(name, tab == name) { tab = name }
                    }
                }
                if (loading && lots.isEmpty()) {
                    Text("Loading your listings", color = PreviewColor.Muted)
                }
                when (tab) {
                    "Stock" -> {
                        PrimaryButton("Upload new lot") { store.open(PreviewRoute.Sell) }
                        if (lots.isEmpty() && !loading) {
                            EmptyState("No lots yet", "Upload stock so other dealers can see it.", "Upload new lot") {
                                store.open(PreviewRoute.Sell)
                            }
                        }
                        lots.forEach { lot ->
                            OwnerLotCard(
                                lot = lot,
                                onView = { store.open(PreviewRoute.LotDetail(lot.id)) },
                                onEdit = { store.open(PreviewRoute.EditLot(lot.id)) },
                                onSold = {
                                    scope.launch {
                                        products.updateProduct(
                                            vendorId = session.id,
                                            productId = lot.id,
                                            productName = lot.name,
                                            category = lot.category.ifBlank { "Laptop" },
                                            description = lot.description.ifBlank { lot.name },
                                            price = lot.price.toDouble(),
                                            originalPrice = lot.originalPrice.takeIf { it > 0 }?.toDouble(),
                                            stock = 0,
                                            youtubeVideo = lot.videoForSave().ifBlank { null },
                                            status = 0,
                                            images = emptyList(),
                                            keepImageNames = null,
                                            frontImage = null,
                                            removeFrontImage = false,
                                            stockSheetName = null,
                                            stockSheetBytes = null,
                                            removeStockSheet = false,
                                        ).onSuccess {
                                            store.show("Marked as sold")
                                            reload += 1
                                            store.retry()
                                        }.onFailure { store.show(dealerSafeError(it.message)) }
                                    }
                                },
                                onDelete = { confirmLot = lot },
                            )
                        }
                    }
                    "Shorts" -> {
                        PrimaryButton("Upload Short") { store.tab(PreviewRoute.Videos()) }
                        if (shorts.isEmpty() && !loading) {
                            EmptyState("No shorts yet", "Be the first to showcase your stock with a video.", "Upload Short") {
                                store.tab(PreviewRoute.Videos())
                            }
                        }
                        shorts.forEach { lot ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PreviewColor.White)
                                    .border(1.dp, PreviewColor.Line, RoundedCornerShape(14.dp)).padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                LotPhoto(lot, Modifier.size(72.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(lot.name, fontWeight = FontWeight.Bold, maxLines = 2)
                                    Text("Play short", color = PreviewColor.Blue, modifier = Modifier.clickable {
                                        store.open(PreviewRoute.Videos(lot.id))
                                    })
                                }
                                Text("Delete", color = PreviewColor.Danger, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable {
                                    scope.launch {
                                        products.deleteShort(session.id, lot.id).onSuccess {
                                            store.mergeLots(listOf(lot.copy(videoUrl = "", linkedVideoUrl = "")))
                                            reload += 1
                                            store.show("Short removed")
                                        }.onFailure { store.show(dealerSafeError(it.message)) }
                                    }
                                })
                            }
                        }
                    }
                    else -> {
                        PrimaryButton("Post new requirement") { store.open(PreviewRoute.PostRequirement) }
                        if (asks.isEmpty() && !loading) {
                            EmptyState("No requirements", "Post what you need to buy.", "Post new requirement") {
                                store.open(PreviewRoute.PostRequirement)
                            }
                        }
                        asks.forEach { item ->
                            Column(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PreviewColor.White)
                                    .border(1.dp, PreviewColor.Line, RoundedCornerShape(14.dp)).padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(item.title, fontWeight = FontWeight.Bold)
                                Text(item.quantity?.let { unitCountLabel(it) } ?: "Quantity open", color = PreviewColor.Blue, fontSize = 13.sp)
                                if (!item.description.isNullOrBlank()) Text(item.description.orEmpty(), color = PreviewColor.Muted, fontSize = 13.sp)
                                Text(item.status, color = PreviewColor.Muted, fontSize = 12.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("Mark fulfilled", color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable {
                                        scope.launch {
                                            requirements.close(session.id, item.id).onSuccess {
                                                store.show("Requirement marked fulfilled")
                                                reload += 1
                                            }.onFailure { store.show(dealerSafeError(it.message)) }
                                        }
                                    })
                                    Text("Delete", color = PreviewColor.Danger, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable {
                                        confirmAsk = item
                                    })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    confirmLot?.let { lot ->
        AlertDialog(
            onDismissRequest = { confirmLot = null },
            title = { Text("Delete this lot?") },
            text = { Text("This removes the listing from the market.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        products.deleteProduct(session.id, lot.id).onSuccess {
                            confirmLot = null
                            reload += 1
                            store.retry()
                            store.show("Lot deleted")
                        }.onFailure { store.show(dealerSafeError(it.message)) }
                    }
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmLot = null }) { Text("Cancel") } },
        )
    }
    confirmAsk?.let { item ->
        AlertDialog(
            onDismissRequest = { confirmAsk = null },
            title = { Text("Delete this requirement?") },
            text = { Text("This removes the requirement from the market.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        requirements.delete(session.id, item.id).onSuccess {
                            confirmAsk = null
                            reload += 1
                            store.show("Requirement deleted")
                        }.onFailure { store.show(dealerSafeError(it.message)) }
                    }
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmAsk = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = PreviewColor.Ink)
        Text(label, fontSize = 12.sp, color = PreviewColor.Muted)
    }
}

@Composable
private fun OwnerLotCard(lot: Lot, onView: () -> Unit, onEdit: () -> Unit, onSold: () -> Unit, onDelete: () -> Unit) {
    val status = when {
        lot.units <= 0 -> "Sold"
        else -> "Active"
    }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PreviewColor.White)
            .border(1.dp, PreviewColor.Line, RoundedCornerShape(14.dp)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                LotPhoto(lot, Modifier.size(72.dp))
                ConditionBadge(lot.condition, Modifier.align(Alignment.TopStart).padding(4.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(lot.name, fontWeight = FontWeight.Bold, maxLines = 2)
                Text("${rupee(lot.price)} · ${unitCountLabel(lot.units)}", color = PreviewColor.Ink, fontSize = 13.sp)
                Text(status, color = if (status == "Active") PreviewColor.Blue else PreviewColor.Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("View lot", color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onView))
            Text("Edit lot", color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onEdit))
            if (lot.units > 0) Text("Mark as sold", color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onSold))
            Text("Delete", color = PreviewColor.Danger, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onDelete))
        }
    }
}

@Composable
fun SavedItemsScreen(store: PreviewStore) {
    val lots = store.catalog.filter { it.id in store.saved }
    val stock = lots
    val shorts = lots.filter { isUploadedShort(it.videoUrl) }
    val dealers = store.dealers.filter { it.id in store.followed }
    Column(Modifier.fillMaxSize().background(PreviewColor.Page)) {
        SheetHeader("Saved items") { store.back() }
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Saved Stock", store.savedPane == "stock") { store.savedPane = "stock" }
                ChoiceChip("Saved Shorts", store.savedPane == "shorts") { store.savedPane = "shorts" }
                ChoiceChip("Favourite Dealers", store.savedPane == "dealers") { store.savedPane = "dealers" }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (store.savedPane) {
                "shorts" -> if (shorts.isEmpty()) {
                    EmptyState("No saved shorts", "Save a short to find it here.", "Browse shorts") { store.tab(PreviewRoute.Videos()) }
                } else shorts.forEach { lot ->
                    LotCard(store, lot, Modifier.fillMaxWidth())
                }
                "dealers" -> if (dealers.isEmpty()) {
                    EmptyState("No favourite dealers", "Open a dealer and tap Fav dealer.", "Browse dealers") { store.open(PreviewRoute.DealerNetwork) }
                } else dealers.forEach { seller ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PreviewColor.White)
                            .border(1.dp, PreviewColor.Line, RoundedCornerShape(14.dp)).clickable {
                                store.open(PreviewRoute.DealerProfile(seller.id))
                            }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DealerLogo(seller, 40.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(seller.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        if (seller.verified) GstBlueTick()
                    }
                }
                else -> if (stock.isEmpty()) {
                    EmptyState("No saved stock", "Tap the heart on any product to save it.", "Browse market") { store.tab(PreviewRoute.Market) }
                } else stock.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { lot -> LotCard(store, lot, Modifier.weight(1f)) }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(store: PreviewStore) {
    val session by SessionManager.currentSession.collectAsState()
    val model = remember { ProfileViewModel(ApiAuthRepository()) }
    val notices = remember { com.mylaptopmarket.repository.ApiNotificationRepository() }
    val scope = rememberCoroutineScope()
    var showDelete by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    val deleted by model.accountDeleted.collectAsState()
    LaunchedEffect(deleted) {
        if (deleted) {
            SessionManager.logout()
            store.tab(PreviewRoute.Market)
        }
    }
    Column(Modifier.fillMaxSize().background(PreviewColor.Page)) {
        SheetHeader("Settings") { store.back() }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val updateState by com.mylaptopmarket.update.AppUpdateController.state.collectAsState()
            Text(
                "Version ${updateState.installedVersion.ifBlank { com.mylaptopmarket.update.installedAppVersion() }} (${updateState.installedBuild.ifBlank { com.mylaptopmarket.update.installedAppBuild() }})",
                color = PreviewColor.Muted,
                fontSize = 13.sp,
            )
            OutlineButton(if (updateState.checking) "Checking for updates…" else "Check for Updates") {
                scope.launch { com.mylaptopmarket.update.AppUpdateController.check(manual = true) }
            }
            if (updateState.manualMessage.isNotBlank()) {
                Text(updateState.manualMessage, color = PreviewColor.Muted, fontSize = 13.sp)
            }
            OutlineButton("Contact Support") { store.openOfficialSupport() }
            OutlineButton("Notification preferences") { store.open(PreviewRoute.NotificationSettings) }
            OutlineButton(if (store.hindi) "Language: हिंदी" else "Language: English") {
                store.hindi = !store.hindi
            }
            Text(
                if (com.mylaptopmarket.ui.adaptive.isIosPlatform()) {
                    "This app always uses the light appearance."
                } else {
                    "Appearance follows the phone light or dark setting."
                },
                color = PreviewColor.Muted,
                fontSize = 13.sp,
            )
            OutlineButton("Privacy policy") {
                com.mylaptopmarket.util.openUrl("https://mylaptopmarket.com/privacy-policy.html")
            }
            if (session != null) {
                OutlineButton("Log out") {
                    scope.launch {
                        notices.logoutCleanup(session!!.id)
                        SessionManager.logout()
                        store.tab(PreviewRoute.Market)
                        store.show("Logged out")
                    }
                }
                Text(
                    "Delete account",
                    color = PreviewColor.Danger,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { showDelete = true }.padding(vertical = 8.dp),
                )
            }
        }
    }
    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete account permanently?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Your shop profile, products, requirements, and messages will be permanently deleted. This cannot be undone.")
                    OutlinedTextField(password, { password = it }, label = { Text("Confirm with password") }, visualTransformation = PasswordVisualTransformation())
                }
            },
            confirmButton = {
                TextButton(onClick = { model.deleteAccount(password) }, enabled = password.isNotBlank()) { Text("Delete permanently") }
            },
            dismissButton = { TextButton(onClick = { showDelete = false; password = "" }) { Text("Cancel") } },
        )
    }
}
