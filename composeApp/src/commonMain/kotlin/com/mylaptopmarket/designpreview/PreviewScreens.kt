package com.mylaptopmarket.designpreview

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ChatBubbleOutline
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
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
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
import mylaptopmarket.composeapp.generated.resources.Res
import mylaptopmarket.composeapp.generated.resources.mylaptoplogo
import org.jetbrains.compose.resources.painterResource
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
import com.mylaptopmarket.ui.components.GstBlueTick
import com.mylaptopmarket.ui.components.OfficialBlueTick
import com.mylaptopmarket.util.conversationPreview
import com.mylaptopmarket.util.isOfficialConversation
import com.mylaptopmarket.util.officialLogoUrl
import com.mylaptopmarket.util.GalleryShortPlayer
import com.mylaptopmarket.util.isUploadedShort
import com.mylaptopmarket.util.VideoPicker
import com.mylaptopmarket.util.YoutubeVideoPlayer
import com.mylaptopmarket.util.extractYoutubeVideoId
import com.mylaptopmarket.util.makeCall
import com.mylaptopmarket.viewmodel.AddRequirementViewModel
import com.mylaptopmarket.viewmodel.AuthViewModel
import com.mylaptopmarket.viewmodel.ProfileViewModel
import com.mylaptopmarket.util.ExcelPicker
import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketScreen(store: PreviewStore, savedOnly: Boolean) {
    val lots = store.lots()
    val requirements = store.requirements()
    val showingRequirements = !savedOnly && store.marketPane == "requirements"
    var typed by remember { mutableStateOf(store.query) }
    val searchFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState(
        initialFirstVisibleItemIndex = store.marketIndex,
        initialFirstVisibleItemScrollOffset = store.marketOffset,
    )
    val requirementState = rememberLazyListState(
        initialFirstVisibleItemIndex = store.requirementIndex,
        initialFirstVisibleItemScrollOffset = store.requirementOffset,
    )
    val shown = lots.take(store.marketVisible.coerceAtLeast(24))
    var headerCollapsed by remember { mutableStateOf(false) }
    var lastStock by remember { mutableStateOf(store.marketIndex to store.marketOffset) }
    var lastRequirements by remember { mutableStateOf(store.requirementIndex to store.requirementOffset) }
    val searchRepo = remember { ApiProductRepository() }
    LaunchedEffect(typed) {
        kotlinx.coroutines.delay(300)
        store.query = typed
        store.rememberSearch(typed)
        val needle = typed.trim()
        if (needle.isBlank() || savedOnly) return@LaunchedEffect
        val generation = store.searchGeneration + 1
        store.searchGeneration = generation
        val remote = try {
            searchRepo.searchCatalog(needle)
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            emptyList()
        }
        if (generation != store.searchGeneration) return@LaunchedEffect
        if (remote.isNotEmpty()) {
            val (lotsFound, shopsFound) = productsToCatalog(remote)
            store.mergeLots(lotsFound)
            if (shopsFound.isNotEmpty()) {
                store.dealers = (store.dealers + shopsFound).distinctBy { it.id }
            }
        }
    }
    LaunchedEffect(store.highlightLotId) {
        val id = store.highlightLotId ?: return@LaunchedEffect
        kotlinx.coroutines.delay(2400)
        if (store.highlightLotId == id) store.highlightLotId = null
    }
    LaunchedEffect(store.searchOpen) {
        if (store.searchOpen) {
            headerCollapsed = false
            runCatching { searchFocus.requestFocus() }
        }
    }
    val filterKey = listOf(store.query, store.brand, store.city, store.category, store.sort, store.marketPane)
    var lastFilterKey by remember { mutableStateOf(filterKey) }
    LaunchedEffect(filterKey) {
        if (filterKey != lastFilterKey) {
            store.marketVisible = 24
            store.marketIndex = 0
            store.marketOffset = 0
            store.requirementIndex = 0
            store.requirementOffset = 0
            lastFilterKey = filterKey
        }
    }
    androidx.compose.runtime.DisposableEffect(gridState, requirementState) {
        onDispose {
            store.marketIndex = gridState.firstVisibleItemIndex
            store.marketOffset = gridState.firstVisibleItemScrollOffset
            store.requirementIndex = requirementState.firstVisibleItemIndex
            store.requirementOffset = requirementState.firstVisibleItemScrollOffset
        }
    }
    LaunchedEffect(gridState, lots.size, store.marketVisible) {
        androidx.compose.runtime.snapshotFlow {
            gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
        }.collect { index ->
            if (index >= store.marketVisible - 4 && store.marketVisible < lots.size) {
                store.marketVisible += 24
            }
        }
    }
    LaunchedEffect(gridState, requirementState, showingRequirements, store.searchOpen) {
        androidx.compose.runtime.snapshotFlow {
            if (showingRequirements) {
                requirementState.firstVisibleItemIndex to requirementState.firstVisibleItemScrollOffset
            } else {
                gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset
            }
        }.collect { (index, offset) ->
            if (store.searchOpen) {
                headerCollapsed = false
                return@collect
            }
            val previous = if (showingRequirements) lastRequirements else lastStock
            val goingDown = index > previous.first || (index == previous.first && offset > previous.second + 10)
            val goingUp = index < previous.first || (index == previous.first && offset < previous.second - 8)
            if (goingDown && (index > 0 || offset > 24)) headerCollapsed = true
            if (goingUp) headerCollapsed = false
            if (showingRequirements) lastRequirements = index to offset else lastStock = index to offset
        }
    }
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
    val columns = when {
        maxWidth >= 840.dp -> 4
        maxWidth >= 600.dp -> 3
        else -> 2
    }
    Column(Modifier.fillMaxSize()) {
        androidx.compose.animation.AnimatedVisibility(visible = !headerCollapsed || store.searchOpen) {
            AppHeader(store, savedAction = true)
        }
        Column(Modifier.padding(horizontal = 12.dp, vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (store.searchOpen) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).clickable {
                        store.searchOpen = false
                        typed = ""
                        store.query = ""
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Close search", tint = PreviewColor.Ink)
                }
                Box(Modifier.weight(1f)) {
                    SearchField(typed, store.t("Search stock", "स्टॉक खोजें"), searchFocus) { typed = it }
                }
                FilterButton(store)
            }
            }
            if (store.searchOpen && store.recentSearches.isNotEmpty() && typed.isBlank()) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    store.recentSearches.forEach { recent ->
                        ChoiceChip(recent, false) {
                            typed = recent
                            store.query = recent
                        }
                    }
                }
            }
            androidx.compose.animation.AnimatedVisibility(visible = !headerCollapsed && !savedOnly) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChoiceChip(store.t("Available Stock", "उपलब्ध स्टॉक"), store.marketPane == "stock") { store.marketPane = "stock" }
                    ChoiceChip(store.t("Buyer Requirements", "खरीदार ज़रूरतें"), store.marketPane == "requirements") { store.marketPane = "requirements" }
                    Spacer(Modifier.weight(1f))
                    if (!store.searchOpen) FilterButton(store)
                }
            }
            androidx.compose.animation.AnimatedVisibility(visible = !headerCollapsed) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(end = 20.dp),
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
            if (store.activeFilterCount() > 0) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (store.state != "All states") ChoiceChip(store.state, true) { store.state = "All states"; store.city = "All locations" }
                    if (store.city != "All locations") ChoiceChip(store.city, true) { store.city = "All locations" }
                    if (store.brand != "All stock") ChoiceChip(store.brand, true) { store.brand = "All stock" }
                    if (store.category != "All categories") ChoiceChip(store.category, true) { store.category = "All categories" }
                    if (store.condition.isNotBlank()) ChoiceChip(store.condition, true) { store.condition = "" }
                    if (store.ssd.isNotBlank()) ChoiceChip(store.ssd, true) { store.ssd = "" }
                    if (store.ram.isNotBlank()) ChoiceChip(store.ram, true) { store.ram = "" }
                    if (store.processor.isNotBlank()) ChoiceChip(store.processor, true) { store.processor = "" }
                    if (store.generation.isNotBlank()) ChoiceChip(store.generation, true) { store.generation = "" }
                    if (store.dealerQuery.isNotBlank()) ChoiceChip(store.dealerQuery, true) { store.dealerQuery = "" }
                    if (store.verifiedOnly) ChoiceChip("Verified dealers", true) { store.verifiedOnly = false }
                    if (store.minPrice.isNotBlank() || store.maxPrice.isNotBlank()) {
                        ChoiceChip("Price ${store.minPrice.ifBlank { "0" }}-${store.maxPrice.ifBlank { "any" }}", true) {
                            store.minPrice = ""
                            store.maxPrice = ""
                        }
                    }
                    if (store.minQuantity.isNotBlank()) ChoiceChip("${store.minQuantity}+ units", true) { store.minQuantity = "" }
                    Text(
                        "Clear All",
                        color = PreviewColor.Blue,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable {
                            store.clearFilters()
                            typed = ""
                        }.padding(horizontal = 8.dp, vertical = 8.dp),
                    )
                }
            }
        }
        if (showingRequirements) {
            LazyColumn(
                state = requirementState,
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
            androidx.compose.material3.pulltorefresh.PullToRefreshBox(
                isRefreshing = !store.ready && store.catalog.isNotEmpty(),
                onRefresh = { store.retry() },
                modifier = Modifier.fillMaxSize(),
            ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when {
                    !store.ready && store.catalog.isEmpty() -> item(span = { GridItemSpan(columns) }) { SkeletonCards() }
                    store.failed -> item(span = { GridItemSpan(columns) }) { ErrorState(dealerSafeError(store.loadError)) { store.retry() } }
                    lots.isEmpty() -> item(span = { GridItemSpan(columns) }) {
                        EmptyState(
                            title = if (savedOnly) "Your shortlist starts here" else "No matching stock",
                            body = when {
                                savedOnly -> "Tap the heart on any product to save it."
                                store.query.isNotBlank() || store.activeFilterCount() > 0 ->
                                    "No listings match this search. Try another brand, city, dealer, or specification."
                                else -> "Try another brand, city, or search."
                            },
                            action = "Clear filters",
                        ) {
                            store.clearFilters()
                            typed = ""
                            store.tab(PreviewRoute.Market)
                        }
                    }
                    else -> items(shown, key = { it.id }) { lot ->
                        LotCard(store, lot, Modifier.fillMaxWidth())
                    }
                }
            }
            }
        }
    }
    }
}

@Composable
private fun FilterButton(store: PreviewStore) {
    Box(
        Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(PreviewColor.White)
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
                    GstBlueTick()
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

@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SellScreen(store: PreviewStore) {
    val form = store.sell
    val condition = form.condition
    val quantity = form.quantity.toIntOrNull() ?: 0
    val selling = form.sellingPrice.toIntOrNull() ?: 0
    val session by SessionManager.currentSession.collectAsState()
    val scope = rememberCoroutineScope()
    val products = remember { ApiProductRepository() }
    val saving = store.sellSaving
    var uploadProgress by remember { mutableStateOf(0f) }
    var imageProgress by remember { mutableStateOf(listOf<Float>()) }
    var imageErrors by remember { mutableStateOf(listOf<String>()) }
    var uploadedImageUrls by remember { mutableStateOf(listOf<String>()) }
    var uploadStatus by remember { mutableStateOf("") }
    var numberPadOpen by remember { mutableStateOf(false) }
    val submitGuard = remember { com.mylaptopmarket.util.ListingSubmitGuard() }
    var attempted by remember { mutableStateOf(false) }
    val problem = sellProblem(form, store.hindi)
    val sellScroll = rememberScrollState()
    val imageSection = remember { BringIntoViewRequester() }
    LaunchedEffect(sellScroll.isScrollInProgress) {
        if (sellScroll.isScrollInProgress) {
            com.mylaptopmarket.util.hideKeyboard()
        }
    }
    Column(Modifier.fillMaxSize().background(PreviewColor.Page)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).clickable {
                    if (store.stack.size > 1) store.back() else store.tab(PreviewRoute.Market)
                },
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
                .verticalScroll(sellScroll)
                .dismissKeyboardOnTap()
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
                Text(
                    com.mylaptopmarket.util.listingTitleCounter(form.name),
                    color = if (com.mylaptopmarket.util.listingWordCount(form.name) > com.mylaptopmarket.util.LISTING_TITLE_MAX_WORDS) PreviewColor.Danger else SellMuted,
                    fontSize = 12.sp,
                )
                val titleProblem = com.mylaptopmarket.util.listingTitleProblem(form.name, store.hindi)
                if (attempted && titleProblem != null) Text(titleProblem, color = PreviewColor.Danger, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SellLabel("Stock quantity")
                        SellField(
                            form.quantity,
                            { form.quantity = it.filter(Char::isDigit) },
                            "e.g. 50",
                            number = true,
                            onNumberFocus = { numberPadOpen = it },
                        )
                        if (attempted && (form.quantity.toIntOrNull() ?: 0) < 1) {
                            Text("Enter the number of units", color = PreviewColor.Danger, fontSize = 12.sp)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SellLabel("Category")
                        SellCategoryPicker(form.category) {
                            com.mylaptopmarket.util.hideKeyboard()
                            form.category = it
                        }
                    }
                }
                SellLabel("Processor")
                SellField(form.processor, { form.processor = it }, "e.g. Intel Core i5")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SellLabel("Generation")
                        SellField(form.generation, { form.generation = it }, "e.g. 11th Gen")
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SellLabel("RAM")
                        SellField(form.ram, { form.ram = it }, "e.g. 8 GB")
                    }
                }
                SellLabel("SSD")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ssdOptions.forEach { option ->
                        ChoiceChip(option, form.ssd == option) {
                            com.mylaptopmarket.util.hideKeyboard()
                            form.ssd = option
                        }
                    }
                }
                if (form.ssd == "Other / Custom") {
                    SellField(form.customSsd, { form.customSsd = it }, "Enter custom capacity")
                }
                SellLabel("Minimum order quantity (optional)")
                SellField(form.minOrder, { form.minOrder = it.filter(Char::isDigit) }, "e.g. 5", number = true, onNumberFocus = { numberPadOpen = it })
                SellLabel("Description")
                SellField(
                    form.description,
                    { form.description = it },
                    "CPU, RAM, SSD, battery health, and adapter details...",
                    singleLine = false,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text(
                        "Done",
                        color = SellBlue,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .clickable { com.mylaptopmarket.util.hideKeyboard() }
                            .padding(vertical = 4.dp),
                    )
                }
                if (attempted && form.description.isBlank()) Text("Add a description", color = PreviewColor.Danger, fontSize = 12.sp)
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
                        val tone = conditionColor(option)
                        Text(
                            option,
                            color = if (on) Color.White else tone,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (on) tone else Color.White)
                                .border(1.dp, tone, RoundedCornerShape(999.dp))
                                .clickable {
                                com.mylaptopmarket.util.hideKeyboard()
                                form.condition = option
                            }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(SellLine))
                Text("Price", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SellInk)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip("Price per Unit", form.priceType != "lot") { form.priceType = "unit" }
                    ChoiceChip("Total Lot Price", form.priceType == "lot") { form.priceType = "lot" }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Original price (₹)", color = SellMuted, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        SellField(
                            form.originalPrice,
                            { form.originalPrice = it.filter(Char::isDigit) },
                            "28500",
                            number = true,
                            onNumberFocus = { numberPadOpen = it },
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Selling price (₹)", color = SellInk, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        SellField(
                            form.sellingPrice,
                            { form.sellingPrice = it.filter(Char::isDigit) },
                            "24500",
                            number = true,
                            onNumberFocus = { numberPadOpen = it },
                        )
                        if (attempted && form.sellingPrice.toIntOrNull() == null) {
                            Text("Enter the selling price", color = PreviewColor.Danger, fontSize = 12.sp)
                        }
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
                    Text(if (form.priceType == "lot") "Listed as total lot price" else "Estimated lot value", modifier = Modifier.weight(1f), color = SellMuted, fontSize = 12.sp)
                    Text(
                        if (form.priceType == "lot") "${rupee(selling)} / lot" else "${rupee(quantity * selling)} total",
                        color = SellBlue,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                    )
                }
            }
            Column(
                Modifier.bringIntoViewRequester(imageSection),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
            SellSection("Photos & Video") {
                SellLabel(stockPhotoSummary(form.imageBytes.size, form.frontBytes != null))
                Text(
                    if (form.imageBytes.isNotEmpty() || form.frontBytes != null) {
                        "One photo is enough. Extra photos are optional."
                    } else {
                        store.t("At least one product image is required.", "कम से कम एक प्रोडक्ट फोटो ज़रूरी है।")
                    },
                    color = SellMuted,
                    fontSize = 12.sp,
                )
                if (attempted && stockImageProblem(form.imageBytes.size, form.frontBytes != null, store.hindi) != null) {
                    Text(
                        stockImageProblem(0, false, store.hindi).orEmpty(),
                        color = PreviewColor.Danger,
                        fontSize = 12.sp,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        com.mylaptopmarket.util.ImagePicker(selectionLimit = 1, onImagesSelected = { bytes ->
                            form.frontBytes = bytes.firstOrNull()
                            form.frontPhoto = form.frontBytes != null
                        }) { openPicker ->
                            SellMediaTile(
                                icon = if (form.frontPhoto) Icons.Outlined.Check else Icons.Outlined.AddAPhoto,
                                title = "Front photo",
                                status = if (form.frontPhoto) "✓ Primary photo added" else "Optional",
                                added = form.frontPhoto,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    com.mylaptopmarket.util.hideKeyboard()
                                    openPicker()
                                },
                            )
                        }
                    }
                    Box(Modifier.weight(1f)) {
                        com.mylaptopmarket.util.ImagePicker(selectionLimit = 6, onImagesSelected = { bytes ->
                            val selected = (form.imageBytes + bytes.filter { it.isNotEmpty() }).take(6)
                            form.imageBytes = selected
                            form.images = selected.size
                            imageProgress = List(selected.size) { index -> imageProgress.getOrNull(index) ?: 0f }
                            imageErrors = List(selected.size) { index -> imageErrors.getOrNull(index).orEmpty() }
                            uploadedImageUrls = List(selected.size) { index -> uploadedImageUrls.getOrNull(index).orEmpty() }
                        }) { openPicker ->
                            SellMediaTile(
                                icon = if (form.images > 0) Icons.Outlined.Check else Icons.Outlined.AddPhotoAlternate,
                                title = "More photos",
                                status = if (form.images > 0) {
                                    "${form.images} extra photo(s)"
                                } else {
                                    stockPhotoAction(form.imageBytes.size, form.frontBytes != null)
                                },
                                added = form.images > 0 || form.frontBytes != null,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    com.mylaptopmarket.util.hideKeyboard()
                                    openPicker()
                                },
                            )
                        }
                    }
                }
                form.frontBytes?.let { bytes ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AsyncImage(model = bytes, contentDescription = "Front photo preview", modifier = Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                        Text("Remove front photo", color = PreviewColor.Danger, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable {
                            form.frontBytes = null
                            form.frontPhoto = false
                        })
                    }
                }
                if (form.imageBytes.isNotEmpty()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        form.imageBytes.forEachIndexed { index, bytes ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                AsyncImage(model = bytes, contentDescription = "Product image ${index + 1}", modifier = Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (index > 0) {
                                        Text("Left", color = SellBlue, fontSize = 12.sp, modifier = Modifier.clickable {
                                            val next = form.imageBytes.toMutableList()
                                            val swap = next[index - 1]
                                            next[index - 1] = next[index]
                                            next[index] = swap
                                            form.imageBytes = next
                                            imageProgress = swapIndexed(imageProgress, index, index - 1, 0f)
                                            imageErrors = swapIndexed(imageErrors, index, index - 1, "")
                                            uploadedImageUrls = swapIndexed(uploadedImageUrls, index, index - 1, "")
                                        })
                                    }
                                    if (index < form.imageBytes.lastIndex) {
                                        Text("Right", color = SellBlue, fontSize = 12.sp, modifier = Modifier.clickable {
                                            val next = form.imageBytes.toMutableList()
                                            val swap = next[index + 1]
                                            next[index + 1] = next[index]
                                            next[index] = swap
                                            form.imageBytes = next
                                            imageProgress = swapIndexed(imageProgress, index, index + 1, 0f)
                                            imageErrors = swapIndexed(imageErrors, index, index + 1, "")
                                            uploadedImageUrls = swapIndexed(uploadedImageUrls, index, index + 1, "")
                                        })
                                    }
                                }
                                val photoProgress = imageProgress.getOrNull(index) ?: 0f
                                val photoError = imageErrors.getOrNull(index).orEmpty()
                                if (photoProgress > 0f && photoError.isBlank()) {
                                    Text("${(photoProgress * 100).toInt()}%", color = SellMuted, fontSize = 11.sp)
                                }
                                if (photoError.isNotBlank()) {
                                    Text(photoError, color = PreviewColor.Danger, fontSize = 11.sp)
                                    Text("Retry", color = SellBlue, fontSize = 12.sp, modifier = Modifier.clickable {
                                        val vendorId = session?.id ?: return@clickable
                                        scope.launch {
                                            imageErrors = imageErrors.toMutableList().also { if (index in it.indices) it[index] = "" }
                                            if (!products.productImageUploadReady()) {
                                                imageErrors = imageErrors.toMutableList().also {
                                                    if (index in it.indices) it[index] = ""
                                                }
                                                store.show("This photo will upload when you publish the listing.")
                                                return@launch
                                            }
                                            val uploaded = products.uploadProductImage(vendorId, bytes) { sent, total ->
                                                val fraction = if (total != null && total > 0L) sent.toFloat() / total.toFloat() else 0.1f
                                                imageProgress = imageProgress.toMutableList().also {
                                                    if (index in it.indices) it[index] = fraction.coerceIn(0.05f, 0.99f)
                                                }
                                            }
                                            uploaded.onSuccess { url ->
                                                uploadedImageUrls = uploadedImageUrls.toMutableList().also {
                                                    while (it.size <= index) it += ""
                                                    it[index] = url
                                                }
                                                imageProgress = imageProgress.toMutableList().also {
                                                    if (index in it.indices) it[index] = 1f
                                                }
                                            }.onFailure { error ->
                                                imageErrors = imageErrors.toMutableList().also {
                                                    if (index in it.indices) it[index] = error.message ?: "Upload failed"
                                                }
                                            }
                                        }
                                    })
                                }
                                Text("Remove", color = PreviewColor.Danger, fontSize = 12.sp, modifier = Modifier.clickable {
                                    form.imageBytes = form.imageBytes.filterIndexed { i, _ -> i != index }
                                    form.images = form.imageBytes.size
                                    imageProgress = imageProgress.filterIndexed { i, _ -> i != index }
                                    imageErrors = imageErrors.filterIndexed { i, _ -> i != index }
                                    uploadedImageUrls = uploadedImageUrls.filterIndexed { i, _ -> i != index }
                                })
                            }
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
            }
            if (saving) {
                LinearProgressIndicator(
                    progress = { uploadProgress.coerceIn(0.05f, 0.98f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = SellBlue,
                )
                Text(uploadStatus.ifBlank { "Publishing stock..." }, color = SellMuted, fontSize = 12.sp)
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (saving) SellMuted else SellBlue)
                    .clickable(enabled = !saving) {
                        attempted = true
                        val vendorId = session?.id
                        if (vendorId == null) {
                            store.show("Log in to list this stock")
                            store.open(PreviewRoute.Profile)
                            return@clickable
                        }
                        if (problem != null) {
                            store.show(problem)
                            if (stockImageProblem(form.imageBytes.size, form.frontBytes != null, store.hindi) != null) {
                                scope.launch { imageSection.bringIntoView() }
                            }
                            return@clickable
                        }
                        if (!submitGuard.tryStart()) return@clickable
                        store.sellSaving = true
                        uploadProgress = 0.08f
                        com.mylaptopmarket.util.hideKeyboard()
                        com.mylaptopmarket.util.UploadTrace.start("publish_pressed")
                        store.listingScope.launch {
                            val images = form.imageBytes.filter { it.isNotEmpty() }
                            val front = form.frontBytes?.takeIf { it.isNotEmpty() }
                            if (stockImageProblem(images.size, front != null, store.hindi) != null) {
                                store.sellSaving = false
                                submitGuard.finish()
                                store.show(stockImageProblem(0, false, store.hindi).orEmpty())
                                return@launch
                            }
                            val oversized = images.firstOrNull { it.size > com.mylaptopmarket.util.PRODUCT_IMAGE_UPLOAD_MAX_BYTES }
                                ?: front?.takeIf { it.size > com.mylaptopmarket.util.PRODUCT_IMAGE_UPLOAD_MAX_BYTES }
                            if (oversized != null) {
                                store.sellSaving = false
                                submitGuard.finish()
                                store.show("Each photo must be 8 MB or smaller after compression.")
                                return@launch
                            }
                            uploadStatus = "Preparing photos..."
                            imageProgress = List(images.size) { index -> if (uploadedImageUrls.getOrNull(index).orEmpty().isNotBlank()) 1f else 0f }
                            imageErrors = List(images.size) { "" }
                            val uploadedUrls = MutableList(images.size) { index -> uploadedImageUrls.getOrNull(index).orEmpty() }
                            var directUploadOk = products.productImageUploadReady()
                            var frontUrl = ""
                            if (directUploadOk && front != null) {
                                val uploadedFront = products.uploadProductImage(vendorId, front)
                                uploadedFront.onSuccess { frontUrl = it }.onFailure { directUploadOk = false }
                            }
                            if (directUploadOk) {
                                val uploadLock = Mutex()
                                val limiter = Semaphore(3)
                                var finished = uploadedUrls.count { it.isNotBlank() }
                                coroutineScope {
                                    images.mapIndexed { index, bytes ->
                                        async {
                                            if (uploadedUrls[index].isNotBlank()) return@async
                                            limiter.withPermit {
                                                uploadLock.withLock {
                                                    uploadStatus = "Uploading ${finished + 1} of ${images.size}..."
                                                }
                                                val uploaded = products.uploadProductImage(vendorId, bytes) { sent, total ->
                                                    val fraction = if (total != null && total > 0L) sent.toFloat() / total.toFloat() else 0.1f
                                                    imageProgress = imageProgress.toMutableList().also {
                                                        if (index in it.indices) it[index] = fraction.coerceIn(0.05f, 0.99f)
                                                    }
                                                }
                                                uploaded.onSuccess { url ->
                                                    uploadedUrls[index] = url
                                                    imageProgress = imageProgress.toMutableList().also {
                                                        if (index in it.indices) it[index] = 1f
                                                    }
                                                    uploadLock.withLock {
                                                        finished += 1
                                                        uploadStatus = "Uploading $finished of ${images.size}..."
                                                        uploadProgress = (finished.toFloat() / images.size.coerceAtLeast(1)).coerceIn(0.08f, 0.9f)
                                                    }
                                                }.onFailure { error ->
                                                    directUploadOk = false
                                                    imageErrors = imageErrors.toMutableList().also {
                                                        if (index in it.indices) it[index] = error.message ?: "Upload failed"
                                                    }
                                                }
                                            }
                                        }
                                    }.awaitAll()
                                }
                            }
                            uploadedImageUrls = uploadedUrls
                            val readyUrls = uploadedUrls.filter { it.isNotBlank() }
                            if (!directUploadOk && readyUrls.isEmpty()) {
                                directUploadOk = false
                            } else if (!directUploadOk || readyUrls.size != images.size) {
                                store.sellSaving = false
                                uploadStatus = ""
                                submitGuard.finish()
                                store.show("A photo failed to upload. Your details are still here. Tap Retry on that photo.")
                                return@launch
                            }
                            uploadStatus = "Publishing stock..."
                            val submittedId = form.requestId
                            val submittedName = form.name.trim()
                            val submittedPrice = form.sellingPrice.toIntOrNull() ?: 0
                            val submittedStock = form.quantity.toIntOrNull() ?: 0
                            val beforeIds = runCatching {
                                products.getMyListings(vendorId.toString()).first().map { it.id }.toSet()
                            }.getOrDefault(emptySet())
                            com.mylaptopmarket.util.UploadTrace.mark("snapshot_my_listings_${beforeIds.size}")
                            val listed = run {
                                val pending = store.listingScope.async {
                                    products.addProduct(
                                        vendorId = vendorId,
                                        productName = submittedName,
                                        category = form.category,
                                        description = form.description.trim(),
                                        price = form.sellingPrice.toDoubleOrNull() ?: 0.0,
                                        originalPrice = form.originalPrice.toDoubleOrNull()?.takeIf { it > 0 },
                                        stock = submittedStock,
                                        youtubeVideo = null,
                                        status = 1,
                                        images = if (directUploadOk && readyUrls.size == images.size) emptyList() else images,
                                        imageUrls = if (directUploadOk && readyUrls.size == images.size) readyUrls else emptyList(),
                                        frontImage = if (frontUrl.isNotBlank()) null else front,
                                        frontImageUrl = frontUrl.ifBlank { null },
                                        stockSheetName = form.sheetName,
                                        stockSheetBytes = form.sheetBytes,
                                        ssd = if (form.ssd == "Other / Custom") form.customSsd.trim() else form.ssd,
                                        condition = form.condition,
                                        priceType = form.priceType,
                                        processor = form.processor.trim(),
                                        generation = form.generation.trim(),
                                        ram = form.ram.trim(),
                                        minOrder = form.minOrder.toIntOrNull(),
                                        clientRequestId = submittedId,
                                        uploadProgress = { sent, total ->
                                            if (total != null && total > 0L) {
                                                uploadProgress = (sent.toFloat() / total.toFloat()).coerceIn(0.08f, 0.98f)
                                            }
                                        },
                                    )
                                }
                                var confirmed: String? = null
                                var lastError: String? = null
                                var failedRecoveries = 0
                                val deadline = com.mylaptopmarket.util.currentTimeMillis() + 180_000
                                while (confirmed.isNullOrBlank() && com.mylaptopmarket.util.currentTimeMillis() < deadline) {
                                    if (pending.isCompleted) {
                                        val result = pending.await()
                                        result.onSuccess { confirmed = it.takeIf { id -> id.isNotBlank() } }
                                        result.onFailure { lastError = it.message }
                                        if (!confirmed.isNullOrBlank()) break
                                    }
                                    val recovered = products.listingByRequest(vendorId, submittedId)
                                        ?: runCatching {
                                            products.getMyListings(vendorId.toString()).first().firstOrNull { row ->
                                                row.id !in beforeIds &&
                                                    row.name == submittedName &&
                                                    row.stockCount == submittedStock &&
                                                    row.price?.toDoubleOrNull()?.toInt() == submittedPrice
                                            }?.id
                                        }.getOrNull()
                                    if (!recovered.isNullOrBlank()) {
                                        com.mylaptopmarket.util.UploadTrace.mark("recovered_listing_$recovered")
                                        confirmed = recovered
                                        break
                                    }
                                    if (pending.isCompleted) {
                                        failedRecoveries += 1
                                        if (failedRecoveries >= 3) break
                                    }
                                    delay(1_500)
                                }
                                if (!confirmed.isNullOrBlank()) Result.success(confirmed) else {
                                    pending.takeIf { it.isCompleted }?.await()
                                        ?: Result.failure(Exception(lastError ?: "Could not confirm this listing. Your details are still here. Tap List stock to retry."))
                                }
                            }
                            store.sellSaving = false
                            uploadProgress = 0f
                            uploadStatus = ""
                            submitGuard.finish()
                            listed.onSuccess { productId ->
                                imageProgress = emptyList()
                                imageErrors = emptyList()
                                uploadedImageUrls = emptyList()
                                store.clearFilters()
                                com.mylaptopmarket.util.UploadTrace.mark("publish_confirmed_$productId")
                                store.completeListing(
                                    productId,
                                    updated = false,
                                    submittedRequestId = submittedId,
                                    saved = Lot(
                                        id = productId,
                                        brand = form.processor.ifBlank { submittedName },
                                        name = submittedName,
                                        cpu = form.processor,
                                        generation = form.generation,
                                        ram = form.ram,
                                        storage = form.ssd,
                                        gradeA = 0,
                                        gradeB = 0,
                                        units = submittedStock,
                                        price = submittedPrice,
                                        city = session?.location.orEmpty(),
                                        dealerId = vendorId.toString(),
                                        description = form.description.trim(),
                                        category = form.category,
                                        originalPrice = form.originalPrice.toIntOrNull() ?: 0,
                                        ssd = form.ssd,
                                        condition = form.condition,
                                        priceType = form.priceType,
                                        minOrder = form.minOrder.toIntOrNull() ?: 0,
                                    ),
                                )
                            }.onFailure { error ->
                                store.show(dealerSafeError(error.message).ifBlank { "Could not list this stock. Your details are still here. Tap List stock to retry." })
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (saving) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    Text(
                        "List stock",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                    )
                }
            }
            NumericKeyboardDoneBar(numberPadOpen)
        }
    }
}

private fun <T> swapIndexed(values: List<T>, from: Int, to: Int, fill: T): List<T> {
    val next = values.toMutableList()
    val size = maxOf(from, to) + 1
    while (next.size < size) next += fill
    val swap = next[from]
    next[from] = next[to]
    next[to] = swap
    return next
}

private fun sellProblem(form: SellWizard, hindi: Boolean = false): String? {
    val quantity = form.quantity.toIntOrNull()
    val price = form.sellingPrice.toIntOrNull()
    return when {
        com.mylaptopmarket.util.listingTitleProblem(form.name, hindi) != null ->
            com.mylaptopmarket.util.listingTitleProblem(form.name, hindi)
        quantity == null || quantity < 1 -> "Enter the number of units"
        form.category.isBlank() -> "Choose a category"
        form.description.isBlank() -> "Add a description"
        form.sellingPrice.isBlank() || price == null -> "Enter the selling price"
        form.originalPrice.toIntOrNull()?.let { original -> price != null && original <= price } == true ->
            "Original price must be higher than the selling price."
        else -> stockImageProblem(form.imageBytes.size, form.frontBytes != null, hindi)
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

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SellField(
    value: String,
    onValue: (String) -> Unit,
    placeholder: String,
    number: Boolean = false,
    singleLine: Boolean = true,
    onNumberFocus: ((Boolean) -> Unit)? = null,
) {
    val requester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(requester)
            .onFocusEvent { state ->
                if (state.isFocused) {
                    scope.launch { requester.bringIntoView() }
                    if (number) onNumberFocus?.invoke(true)
                } else if (number) {
                    onNumberFocus?.invoke(false)
                }
            },
        placeholder = { Text(placeholder, color = SellMuted, fontSize = 13.sp) },
        shape = RoundedCornerShape(12.dp),
        colors = fieldColors,
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        keyboardOptions = dealerKeyboardOptions(number = number, multiline = !singleLine),
        keyboardActions = dealerKeyboardActions(),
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
        OwnerProfileScreen(store, session)
    }
    }
}

@Composable
fun EditProfileScreen(store: PreviewStore) {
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
                showAccountActions = false,
                onSaved = {
                    store.show("Profile updated successfully")
                    store.retry()
                    store.back()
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
            onBackClick = { if (store.stack.size > 1) store.back() else store.tab(PreviewRoute.Market) },
        )
    }
}

@Composable
fun VideosScreen(store: PreviewStore) {
    val lots = store.shorts.ifEmpty { catalogShorts(store.catalog) }
    var adding by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        if (lots.isEmpty()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout)),
            ) {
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
                        EmptyState("No shorts yet", "Be the first to showcase your stock with a video.", "Upload Short") { adding = true }
                    }
                }
            }
        } else {
            VideoFeed(store, lots, onAdd = { adding = true }, hold = adding)
        }
        if (adding) {
            ShortsCreateFlow(store, onClose = { adding = false })
        }
    }
}

@Composable
private fun VideoFeed(store: PreviewStore, lots: List<Lot>, onAdd: () -> Unit, hold: Boolean) {
    val startId = (store.route as? PreviewRoute.Videos)?.startId
    val initial = lots.indexOfFirst { it.id == startId }.let { if (it < 0) 0 else it }
    val pagerState = rememberPagerState(initialPage = initial, pageCount = { lots.size })
    var paused by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(false) }
    val foreground = com.mylaptopmarket.ui.adaptive.rememberIsAppForeground()
    LaunchedEffect(foreground) {
        if (!foreground) paused = true
    }
    val rooted = store.stack.size == 1
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { paused = true }
    }
    LaunchedEffect(startId) {
        val index = lots.indexOfFirst { it.id == startId }
        if (startId != null && index >= 0 && index != pagerState.currentPage) {
            pagerState.scrollToPage(index)
        }
    }
    Box(Modifier.fillMaxSize().background(Color(0xFF0B1220))) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().clip(androidx.compose.ui.graphics.RectangleShape),
            beyondViewportPageCount = 1,
        ) { page ->
            ShortPage(
                store = store,
                item = lots[page],
                page = page,
                paused = paused,
                muted = muted,
                active = page == pagerState.currentPage && !hold,
                foreground = foreground,
                rooted = rooted,
                onTogglePause = { paused = !paused },
                onToggleMute = { muted = !muted },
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
    paused: Boolean,
    muted: Boolean,
    active: Boolean,
    foreground: Boolean,
    rooted: Boolean,
    onTogglePause: () -> Unit,
    onToggleMute: () -> Unit,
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
                .fillMaxSize()
                .clickable(onClick = onTogglePause),
            contentAlignment = Alignment.Center,
        ) {
            val video = item.videoUrl
            if (isUploadedShort(video)) {
                GalleryShortPlayer(
                    video,
                    Modifier.fillMaxSize(),
                    playing = active && !paused && foreground,
                    muted = muted,
                )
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
        Column(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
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
                .then(
                    if (rooted) Modifier else Modifier.windowInsetsPadding(
                        WindowInsets.navigationBars.union(WindowInsets.displayCutout),
                    ),
                )
                .padding(start = 16.dp, end = 72.dp, bottom = if (rooted) 28.dp else 20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { store.open(PreviewRoute.DealerProfile(seller.id)) },
            ) {
                DealerLogo(seller, 28.dp)
                Spacer(Modifier.width(8.dp))
                Text(seller.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (seller.verified) {
                    Spacer(Modifier.width(6.dp))
                    GstBlueTick()
                }
            }
            val caption = item.caption.ifBlank { item.description }
            if (caption.isNotBlank()) {
                Text(caption, color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (item.hashtags.isNotBlank()) {
                Text(item.hashtags, color = Color.White.copy(alpha = 0.86f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!item.independentShort && item.name.isNotBlank() && item.name != "Short") {
                Text(item.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 24.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (!item.independentShort && item.price > 0) {
                Text("${priceLabel(item.price, item.priceType)} · ${com.mylaptopmarket.util.unitCountLabel(item.units)}", color = Color.White.copy(alpha = 0.86f), fontSize = 14.sp)
            } else if (item.independentShort && item.price > 0) {
                Text(priceLabel(item.price, item.priceType), color = Color.White.copy(alpha = 0.86f), fontSize = 14.sp)
            }
            if (item.condition.isNotBlank()) {
                Text(item.condition, color = Color.White.copy(alpha = 0.86f), fontSize = 13.sp)
            }
            if (page == 0) {
                Spacer(Modifier.height(8.dp))
                Text("Swipe up for the next short", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
            }
            val lotId = item.linkedLotId.ifBlank { item.id.takeUnless { item.independentShort }.orEmpty() }
            if (lotId.isNotBlank() && store.catalog.any { it.id == lotId }) {
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .clickable { store.open(PreviewRoute.LotDetail(lotId)) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text("View Lot", color = PreviewColor.Ink, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = if (rooted) 108.dp else 88.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ShortAction(if (muted) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp, if (muted) "Unmute" else "Mute", onToggleMute)
            ShortAction(Icons.Outlined.ChatBubbleOutline, "Message dealer") {
                val context = "Enquiry about this short: ${item.name}"
                if (store.messageDrafts[seller.id].isNullOrBlank()) {
                    store.messageDrafts = store.messageDrafts + (seller.id to context)
                }
                store.messageNames = store.messageNames + (seller.id to seller.name)
                store.open(PreviewRoute.Messages(seller.id))
            }
            ShortAction(if (saved) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder, if (saved) "Unsave" else "Save") {
                store.saved = if (saved) store.saved - item.id else store.saved + item.id
                store.show(if (saved) "Removed from saved" else "Saved for later")
            }
            ShortAction(WhatsAppShareIcon, "WhatsApp") {
                val lotId = item.linkedLotId.ifBlank { item.id }
                val link = if (item.independentShort) {
                    "mylaptopmarket://shorts?id=${item.id}"
                } else {
                    "https://mylaptopmarket.com/product.html?id=$lotId"
                }
                val text = "Check out this Short on My Laptop Market!\n\n${item.caption.ifBlank { item.name }}\nFrom ${seller.name}\n\nWatch here:\n$link"
                val opened = runCatching {
                    com.mylaptopmarket.util.openUrl("https://wa.me/?text=${text.encodeURLParameter()}")
                }.isSuccess
                if (!opened) com.mylaptopmarket.util.sharePlainText(text)
            }
            ShortAction(Icons.Outlined.Share, "Share") {
                val lotId = item.linkedLotId.ifBlank { item.id }
                val link = if (item.independentShort) {
                    "mylaptopmarket://shorts?id=${item.id}"
                } else {
                    "https://mylaptopmarket.com/product.html?id=$lotId"
                }
                com.mylaptopmarket.util.sharePlainText("Check out this Short on My Laptop Market!\n\n${item.caption.ifBlank { item.name }}\nFrom ${seller.name}\n\nWatch here:\n$link")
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
                        val removed = if (item.independentShort) {
                            products.deleteIndependentShort(vendorId, item.id.removePrefix("short-"))
                        } else {
                            products.deleteShort(vendorId, item.linkedLotId.ifBlank { item.id })
                        }
                        removing = false
                        removed.onSuccess {
                            store.shorts = store.shorts.filterNot { it.videoUrl == item.videoUrl }
                            if (!item.independentShort) {
                                store.mergeLots(listOf(item.copy(videoUrl = "", linkedVideoUrl = "")))
                            }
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

private val WhatsAppShareIcon: ImageVector = ImageVector.Builder(
    name = "WhatsApp",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    addPath(
        pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
            "M12.04 2C6.58 2 2.15 6.4 2.15 11.83c0 1.74.46 3.44 1.33 4.94L2 22l5.39-1.41a10.1 10.1 0 0 0 4.65 1.18h.01c5.46 0 9.89-4.4 9.89-9.84C21.94 6.4 17.5 2 12.04 2zm5.76 13.98c-.24.68-1.4 1.3-1.94 1.38-.5.07-1.13.1-1.82-.11-.42-.13-.96-.31-1.65-.61-2.9-1.26-4.79-4.2-4.93-4.39-.14-.19-1.15-1.53-1.15-2.92 0-1.39.73-2.07.99-2.35.26-.28.57-.35.76-.35h.55c.17 0 .41-.07.64.49.24.58.81 2 .88 2.14.07.14.12.31.02.5-.1.19-.14.31-.28.48-.14.17-.3.37-.42.5-.14.14-.28.29-.12.56.16.28.71 1.17 1.53 1.9 1.05.93 1.94 1.22 2.21 1.36.28.14.44.12.6-.07.17-.19.7-.81.89-1.09.19-.28.37-.23.64-.14.26.1 1.66.78 1.95.92.28.14.47.21.54.33.07.12.07.68-.17 1.36z",
        ).toNodes(),
        fill = androidx.compose.ui.graphics.SolidColor(Color.White),
    )
}.build()

@Composable
private fun ShortAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = Color.White)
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
    var compressing by remember { mutableStateOf(false) }
    var compressProgress by remember { mutableFloatStateOf(0f) }
    var uploadProgress by remember { mutableFloatStateOf(0f) }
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
                        "Upload a video from your gallery. Keep it under 100 MB.",
                        color = PreviewColor.Muted,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                    if (compressing) {
                        Text("Compressing video to 1080p…", color = PreviewColor.Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        LinearProgressIndicator(progress = { compressProgress.coerceIn(0.05f, 0.99f) }, modifier = Modifier.fillMaxWidth())
                    }
                    VideoPicker(
                        onVideoSelected = { bytes, mime ->
                            if (bytes.size > com.mylaptopmarket.util.SHORT_VIDEO_MAX_BYTES) {
                                picked = null
                                store.show(com.mylaptopmarket.util.SHORT_VIDEO_OVER_LIMIT)
                            } else {
                                compressing = true
                                compressProgress = 0.05f
                                scope.launch {
                                    val prepared = runCatching {
                                        com.mylaptopmarket.util.prepareShortVideo(bytes, mime) { compressProgress = it }
                                    }.getOrElse {
                                        store.show(it.message ?: "Could not prepare this video.")
                                        compressing = false
                                        return@launch
                                    }
                                    if (prepared.bytes.size > com.mylaptopmarket.util.SHORT_VIDEO_MAX_BYTES) {
                                        picked = null
                                        store.show(com.mylaptopmarket.util.SHORT_VIDEO_OVER_LIMIT)
                                    } else {
                                        picked = prepared.bytes to prepared.mime
                                    }
                                    compressing = false
                                }
                            }
                        },
                        onRejected = { reason ->
                            picked = null
                            store.show(reason)
                        },
                    ) { openGallery ->
                        OutlineButton(if (picked == null) "Choose from gallery" else "Change video") {
                            openGallery()
                        }
                    }
                    if (picked != null) {
                        Text("Video ready to upload · ${(picked?.first?.size ?: 0) / 1024} KB", color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    if (saving) {
                        Text("Uploading short…", color = PreviewColor.Muted, fontSize = 13.sp)
                        LinearProgressIndicator(progress = { uploadProgress.coerceIn(0.05f, 0.98f) }, modifier = Modifier.fillMaxWidth())
                    }
                    PrimaryButton(if (saving) "Uploading..." else "Upload short") {
                        if (saving || compressing) return@PrimaryButton
                        val vendor = session
                        val lot = mine.firstOrNull { it.id == selectedId }
                        val video = picked
                        when {
                            vendor == null -> store.show("Log in to add a short")
                            lot == null -> store.show("Choose one of your listings")
                            video == null -> store.show("Choose a video from your gallery")
                            else -> {
                                saving = true
                                uploadProgress = 0.1f
                                scope.launch {
                                    val saved = products.uploadShort(vendor.id, lot.id, video.first, video.second)
                                    uploadProgress = 1f
                                    saving = false
                                    saved.onSuccess { url ->
                                        store.mergeLots(listOf(lot.copy(videoUrl = url, linkedVideoUrl = url)))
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
    var zoomed by remember { mutableStateOf(false) }
    var galleryPage by remember(item.id) { mutableStateOf(0) }
    LaunchedEffect(store.photoViewerId, item.id) {
        if (store.photoViewerId == item.id) {
            zoomed = true
            store.photoViewerId = null
        }
    }
    val photos = item.photos()
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Stock details") { store.back() }
        Column(Modifier.weight(1f)) {
        Page {
            Box(Modifier.fillMaxWidth().height(220.dp).clickable { zoomed = true }) {
                LotGallery(
                    item,
                    Modifier.fillMaxSize(),
                    onPlay = { store.open(PreviewRoute.Videos(item.id)) },
                    onPageChange = { galleryPage = it },
                )
            }
            Text(item.category.ifBlank { "Live stock" }, color = PreviewColor.Muted, fontSize = 12.sp)
            Text(item.name, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            if (item.originalPrice > item.price && item.price > 0) {
                Text("Original ${rupee(item.originalPrice)}", color = PreviewColor.Muted)
            }
            Text(priceLabel(item.price, item.priceType), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(com.mylaptopmarket.util.unitCountLabel(item.units) + " in stock", color = PreviewColor.Blue, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val saved = item.id in store.saved
                OutlineButton(if (saved) "Saved" else "Save", compact = true) {
                    store.saved = if (saved) store.saved - item.id else store.saved + item.id
                    store.show(if (saved) "Removed from saved" else "Saved for later")
                }
                OutlineButton("Share", compact = true) {
                    com.mylaptopmarket.util.sharePlainText("${item.name} · ${priceLabel(item.price, item.priceType)} · ${seller.name}")
                }
            }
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
            Text("Specifications", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            if (item.cpu.isNotBlank()) Spec("Processor", item.cpu)
            if (item.generation.isNotBlank()) Spec("Generation", item.generation)
            if (item.ram.isNotBlank()) Spec("RAM", item.ram)
            val ssd = item.ssd.ifBlank { item.storage }
            if (ssd.isNotBlank()) Spec("SSD", ssd)
            if (item.condition.isNotBlank()) Spec("Condition", item.condition)
            if (item.units > 0) Spec("Available Quantity", com.mylaptopmarket.util.unitCountLabel(item.units))
            if (item.minOrder > 0) Spec("Minimum Order Quantity", "${item.minOrder} units")
            if (item.category.isNotBlank()) Spec("Product Category", item.category)
            if (item.city.isNotBlank()) Spec("Location", item.city)
            Text("About this stock", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Note(item.description.ifBlank { "The dealer has not added a written description for this lot." })
            if (item.hasStockSheet) {
                OutlineButton("View stock sheet", compact = true) { store.open(PreviewRoute.StockSheet(item.id)) }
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(seller.name, fontWeight = FontWeight.Bold)
                        if (seller.verified) {
                            Spacer(Modifier.width(6.dp))
                            GstBlueTick()
                        }
                    }
                    Text(seller.city, color = PreviewColor.Muted, fontSize = 13.sp)
                }
            }
            val session by SessionManager.currentSession.collectAsState()
            if (session?.id?.toString() == item.dealerId) {
                OutlineButton("Edit stock", compact = true) { store.open(PreviewRoute.EditLot(item.id)) }
            }
            PrimaryButton("Make Offer", compact = true) { store.open(PreviewRoute.MakeOffer(item.id)) }
            OutlineButton("View dealer profile", compact = true) { store.open(PreviewRoute.DealerProfile(seller.id)) }
        }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(PreviewColor.Blue)
                    .clickable {
                        if (seller.phone.isBlank()) store.show("This dealer has not added a phone number.")
                        else makeCall(seller.phone)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Call, contentDescription = null, tint = Color.White)
                    Text("Call Dealer", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
            Box(
                Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, PreviewColor.Blue, RoundedCornerShape(14.dp))
                    .clickable {
                        store.messageNames = store.messageNames + (seller.id to seller.name)
                        store.open(PreviewRoute.Messages(seller.id))
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("Message Dealer", color = PreviewColor.Blue, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
    if (zoomed) {
        ProductImageViewer(
            photos = photos,
            title = item.name,
            startIndex = galleryPage,
            onClose = { zoomed = false },
            onShare = {
                com.mylaptopmarket.util.sharePlainText("${item.name} · ${priceLabel(item.price, item.priceType)}")
            },
        )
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
            Text("State", fontWeight = FontWeight.SemiBold)
            store.stateOptions().forEach { state ->
                ChoiceChip(state, store.state == state) {
                    store.state = state
                    if (store.city != "All locations" && store.locationOptions().none { it == store.city }) {
                        store.city = "All locations"
                    }
                }
            }
            Text("City", fontWeight = FontWeight.SemiBold)
            store.locationOptions().forEach { city -> ChoiceChip(city, store.city == city) { store.city = city } }
            Text("Dealer name", fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                store.dealerQuery,
                { store.dealerQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search by business name") },
                singleLine = true,
                keyboardOptions = dealerKeyboardOptions(search = true),
                keyboardActions = dealerKeyboardActions(),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
            )
            ChoiceChip("Verified dealers", store.verifiedOnly) { store.verifiedOnly = !store.verifiedOnly }
            Text("Brand", fontWeight = FontWeight.SemiBold)
            store.brandOptions().forEach { brand -> ChoiceChip(brand, store.brand == brand) { store.brand = brand } }
            Text("Category", fontWeight = FontWeight.SemiBold)
            store.categoryOptions().forEach { category -> ChoiceChip(category, store.category == category) { store.category = category } }
            Text("Price range (₹)", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(store.minPrice, { store.minPrice = it.filter(Char::isDigit) }, modifier = Modifier.weight(1f), placeholder = { Text("Min") }, singleLine = true, keyboardOptions = dealerKeyboardOptions(number = true), keyboardActions = dealerKeyboardActions(), shape = RoundedCornerShape(12.dp), colors = fieldColors)
                OutlinedTextField(store.maxPrice, { store.maxPrice = it.filter(Char::isDigit) }, modifier = Modifier.weight(1f), placeholder = { Text("Max") }, singleLine = true, keyboardOptions = dealerKeyboardOptions(number = true), keyboardActions = dealerKeyboardActions(), shape = RoundedCornerShape(12.dp), colors = fieldColors)
            }
            Text("Sort by", fontWeight = FontWeight.SemiBold)
            sorts.forEach { sort -> ChoiceChip(sort, store.sort == sort) { store.sort = sort } }
            Text("Condition", fontWeight = FontWeight.SemiBold)
            conditionGrades.forEach { grade -> ChoiceChip(grade, store.condition == grade) { store.condition = if (store.condition == grade) "" else grade } }
            Text("RAM", fontWeight = FontWeight.SemiBold)
            listOf("4 GB", "8 GB", "16 GB", "32 GB", "64 GB").forEach { option ->
                ChoiceChip(option, store.ram == option) { store.ram = if (store.ram == option) "" else option }
            }
            Text("SSD", fontWeight = FontWeight.SemiBold)
            ssdOptions.filter { it != "Other / Custom" }.forEach { option ->
                ChoiceChip(option, store.ssd == option) { store.ssd = if (store.ssd == option) "" else option }
            }
            Text("Processor", fontWeight = FontWeight.SemiBold)
            listOf("i3", "i5", "i7", "i9", "Ryzen 5", "Ryzen 7").forEach { option ->
                ChoiceChip(option, store.processor == option) { store.processor = if (store.processor == option) "" else option }
            }
            Text("Generation", fontWeight = FontWeight.SemiBold)
            listOf("8th Gen", "10th Gen", "11th Gen", "12th Gen", "13th Gen").forEach { option ->
                ChoiceChip(option, store.generation == option) { store.generation = if (store.generation == option) "" else option }
            }
            Text("Minimum quantity", fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                store.minQuantity,
                { store.minQuantity = it.filter(Char::isDigit) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("e.g. 10") },
                singleLine = true,
                keyboardOptions = dealerKeyboardOptions(number = true),
                keyboardActions = dealerKeyboardActions(),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
            )
            PrimaryButton("Show matching stock") { store.back() }
            OutlineButton("Clear All") {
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
fun DealerScreen(store: PreviewStore, seller: Dealer, rooted: Boolean = false) {
    var tab by remember { mutableStateOf("Stock") }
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
        if (rooted) AppHeader(store) else SheetHeader(shopName) { store.back() }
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
                val officialProfile = live?.isOfficial == true || live?.officialVerified == true
                val logo = if (officialProfile) officialLogoUrl(live?.logoUrl) else live?.logoUrl?.takeIf { com.mylaptopmarket.ui.adaptive.isUploadedDealerLogo(it) }
                var logoFailed by remember(logo) { mutableStateOf(false) }
                Box(
                    Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(PreviewColor.BlueSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!logo.isNullOrBlank() && !logoFailed) {
                        AsyncImage(
                            model = logo,
                            contentDescription = shopName,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            onError = { logoFailed = true },
                        )
                    } else if (officialProfile) {
                        Image(
                            painter = painterResource(Res.drawable.mylaptoplogo),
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (officialProfile) "My Laptop Market" else shopName, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = PreviewColor.Ink, modifier = Modifier.weight(1f, fill = false))
                        if (officialProfile) {
                            Spacer(Modifier.width(6.dp))
                            OfficialBlueTick(size = 18.dp)
                        }
                    }
                    if (!live?.username.isNullOrBlank()) {
                        Text("@${live?.username}", color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold)
                    }
                    if (officialProfile) {
                        Text(live?.accountLabel?.ifBlank { "Official Account" } ?: "Official Account", color = PreviewColor.Blue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    } else if (live?.showsAsVerified() == true || seller.verified) {
                        Spacer(Modifier.height(6.dp))
                        GstBlueTick()
                    }
                }
            }
            if (banner.isNullOrBlank() && mine) {
                Note("Add a banner from My Profile. Other dealers see it here.")
                OutlineButton("Add banner") { store.open(PreviewRoute.EditProfile) }
            }
            Text(live?.location?.ifBlank { seller.city } ?: seller.city, color = PreviewColor.Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column { Text("${stock.size}", fontWeight = FontWeight.Bold, fontSize = 18.sp); Text("Active Lots", fontSize = 12.sp, color = PreviewColor.Muted) }
                Column { Text("${stock.count { isUploadedShort(it.videoUrl) }}", fontWeight = FontWeight.Bold, fontSize = 18.sp); Text("Shorts", fontSize = 12.sp, color = PreviewColor.Muted) }
                Column { Text("${store.requirements().count { it.dealerId == seller.id }}", fontWeight = FontWeight.Bold, fontSize = 18.sp); Text("Requirements", fontSize = 12.sp, color = PreviewColor.Muted) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!mine) {
                    ChoiceChip(if (following) "Saved dealer" else "Fav dealer", following) {
                        store.followed = if (following) store.followed - seller.id else store.followed + seller.id
                        store.show(if (following) "Removed from Fav dealer" else "Saved in Fav dealer")
                    }
                    ChoiceChip("Message", false) {
                        store.messageNames = store.messageNames + (seller.id to shopName)
                        store.open(PreviewRoute.Messages(seller.id))
                    }
                }
                ChoiceChip("Share profile", false) {
                    com.mylaptopmarket.util.sharePlainText("$shopName on My Laptop Market")
                }
            }
            if (!live?.state.isNullOrBlank()) Spec("State", live?.state.orEmpty())
            if (!live?.mobile.isNullOrBlank()) Spec("Phone", live?.mobile.orEmpty())
            else if (seller.phone.isNotBlank()) Spec("Phone", seller.phone)
            if (mine && !live?.email.isNullOrBlank()) Spec("Email", live?.email.orEmpty())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Stock", "Shorts", "Requirements").forEach { name ->
                    ChoiceChip(name, tab == name) { tab = name }
                }
            }
            if (mine) {
                OutlineButton("Edit profile") { store.open(PreviewRoute.EditProfile) }
            }
            when (tab) {
                "Stock" -> stock.forEach { item ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PreviewColor.White)
                            .border(1.dp, PreviewColor.Line, RoundedCornerShape(14.dp)).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box {
                            LotPhoto(item, Modifier.size(72.dp))
                            ConditionBadge(item.condition, Modifier.align(Alignment.TopStart).padding(4.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.name, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("${rupee(item.price)} · ${com.mylaptopmarket.util.unitCountLabel(item.units)}", fontSize = 13.sp)
                            Text("View Lot", color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable {
                                store.open(PreviewRoute.LotDetail(item.id))
                            })
                        }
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
                "Requirements" -> {
                    val asks = store.requirements().filter { it.dealerId == seller.id || it.dealerName.equals(shopName, ignoreCase = true) }
                    if (asks.isEmpty()) {
                        EmptyState("No requirements", "This dealer has no live buying requirements.", if (mine) "Post requirement" else "Back to stock") {
                            if (mine) store.open(PreviewRoute.PostRequirement) else tab = "Stock"
                        }
                    } else {
                        asks.forEach { item ->
                            RequirementCard(store, item)
                            if (!mine && item.dealerId.isNotBlank()) {
                                Text(
                                    "Message Dealer",
                                    color = PreviewColor.Blue,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clickable {
                                        store.messageNames = store.messageNames + (seller.id to shopName)
                                        store.open(PreviewRoute.Messages(seller.id))
                                    },
                                )
                            }
                        }
                    }
                }
                else -> {
                    val shorts = stock.filter { isUploadedShort(it.videoUrl) }
                    if (shorts.isEmpty()) {
                        EmptyState("No shorts yet", "This dealer has not published a short.", "Back to stock") { tab = "Stock" }
                    } else {
                        shorts.forEach { item ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PreviewColor.White)
                                    .border(1.dp, PreviewColor.Line, RoundedCornerShape(14.dp)).clickable {
                                        store.open(PreviewRoute.Videos(item.id))
                                    }.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                LotPhoto(item, Modifier.size(72.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(item.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 2)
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
    var draft by remember(dealerId) { mutableStateOf(store.messageDrafts[dealerId.orEmpty()].orEmpty()) }
    var conversationQuery by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var openConversation by remember { mutableStateOf<Conversation?>(null) }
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
                    store.officialSupportId = it.firstOrNull { row -> isOfficialConversation(row) }?.contact_id
                }
                .onFailure { error = dealerSafeError(it.message) }
        } else {
            repo.getChat(vendorId, contactId)
                .onSuccess { thread = it }
                .onFailure { error = dealerSafeError(it.message) }
            repo.getConversations(vendorId).onSuccess { rows ->
                conversations = rows
                openConversation = rows.firstOrNull { it.contact_id == contactId }
                store.officialSupportId = rows.firstOrNull { row -> isOfficialConversation(row) }?.contact_id ?: store.officialSupportId
            }
        }
        loading = false
    }
    val named = dealerId?.let { store.messageNames[it] }
    val officialOpen = isOfficialConversation(openConversation) || (contactId != null && store.officialSupportId == contactId)
    val header = if (officialOpen) "My Laptop Market" else named ?: title
    Column(Modifier.fillMaxSize().background(PreviewColor.White)) {
        if (store.stack.size == 1 && contactId == null) {
            AppHeader(store)
        } else if (officialOpen && contactId != null) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).clickable { store.back() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Go back", tint = PreviewColor.Ink)
                }
                DealerLogo(
                    Dealer(contactId.toString(), "My Laptop Market", "India", "Official", 0, "ML", "Official support", logoUrl = officialLogoUrl(openConversation?.contact_logo_url)),
                    36.dp,
                    bundledOfficial = true,
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("My Laptop Market", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = PreviewColor.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.width(4.dp))
                        OfficialBlueTick()
                    }
                    Text("Official Account", color = PreviewColor.Blue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SheetHeader(if (contactId == null) "Messages" else header) { store.back() }
                if (contactId != null && store.dealer(dealerId.orEmpty()).verified) GstBlueTick()
            }
        }
        val vendor = session
        val notices = remember { com.mylaptopmarket.repository.ApiNotificationRepository() }
        val scope = rememberCoroutineScope()
        if (contactId != null && vendor != null && !officialOpen) {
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
                ChoiceChip("Report", false) {
                    val subject = "Report dealer $contactId".encodeURLParameter()
                    val body = "Please review dealer $contactId (${header}) for objectionable content or behaviour.".encodeURLParameter()
                    com.mylaptopmarket.util.openUrl("mailto:support@mylaptopmarket.com?subject=$subject&body=$body")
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
                    Page { SkeletonCards() }
                } else if (conversations.isEmpty()) {
                    Page {
                        if (error.isNotBlank()) Note(error)
                        EmptyState("No messages yet", "Contact My Laptop Market support or chat with other dealers.", "Contact Support") {
                            store.openOfficialSupport()
                        }
                    }
                } else {
                    Box(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        SearchField(conversationQuery, store.t("Search conversations", "बातचीत खोजें")) { conversationQuery = it }
                    }
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                        ChoiceChip("Contact Support", false) { store.openOfficialSupport() }
                    }
                    val visible = conversations.filter {
                        conversationQuery.isBlank() ||
                            it.contact_name.contains(conversationQuery, ignoreCase = true) ||
                            it.last_message.contains(conversationQuery, ignoreCase = true)
                    }
                    LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                        items(visible, key = { it.contact_id }) { conversation ->
                            val dealer = store.dealer(conversation.contact_id.toString())
                            val official = isOfficialConversation(conversation)
                            val logoDealer = dealer.copy(
                                name = if (official) "My Laptop Market" else conversation.contact_name,
                                logoUrl = if (official) officialLogoUrl(conversation.contact_logo_url) else conversation.contact_logo_url?.ifBlank { null } ?: dealer.logoUrl,
                            )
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
                                DealerLogo(logoDealer, 44.dp, bundledOfficial = official)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(if (official) "My Laptop Market" else conversation.contact_name, fontWeight = FontWeight.Bold, color = PreviewColor.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                        if (official) {
                                            Spacer(Modifier.width(4.dp))
                                            OfficialBlueTick()
                                        } else if (dealer.verified) {
                                            Spacer(Modifier.width(4.dp))
                                            GstBlueTick()
                                        }
                                    }
                                    if (official) {
                                        Text(conversation.account_label?.ifBlank { "Official Account" } ?: "Official Account", color = PreviewColor.Blue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Text(
                                        conversationPreview(conversation),
                                        color = if (conversation.unread_count > 0) PreviewColor.Ink else PreviewColor.Muted,
                                        fontWeight = if (conversation.unread_count > 0) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        com.mylaptopmarket.util.relativeTimestamp(
                                            conversation.last_message_time,
                                            com.mylaptopmarket.util.currentTimeMillis(),
                                        ),
                                        color = PreviewColor.Muted,
                                        fontSize = 11.sp,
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
                val keyboardController = LocalSoftwareKeyboardController.current
                val focusManager = LocalFocusManager.current
                val dismissKeyboardOnDrag = remember(keyboardController, focusManager) {
                    object : NestedScrollConnection {
                        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                            // User drag only. Programmatic scroll-to-latest must not close the keyboard.
                            if (
                                com.mylaptopmarket.ui.adaptive.isIosPlatform() &&
                                source == NestedScrollSource.UserInput &&
                                available.y > 12f
                            ) {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                            }
                            return Offset.Zero
                        }
                    }
                }
                LaunchedEffect(thread.size) {
                    if (thread.isNotEmpty()) {
                        if (com.mylaptopmarket.ui.adaptive.prefersReducedMotion()) listState.scrollToItem(thread.lastIndex)
                        else listState.animateScrollToItem(thread.lastIndex)
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .then(
                            Modifier
                                .nestedScroll(dismissKeyboardOnDrag)
                                .pointerInput(keyboardController, focusManager) {
                                    detectTapGestures {
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                        com.mylaptopmarket.util.hideKeyboard()
                                    }
                                },
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp),
                ) {
                    items(thread, key = { it.id }) { message ->
                        Bubble(
                            message.message,
                            mine = message.sender_id == vendor.id,
                            time = message.created_at.replace('T', ' ').take(16),
                            imageUrl = message.image_url,
                            pdfUrl = message.pdf_url,
                            appLink = message.app_link,
                            productId = message.product_id,
                        )
                    }
                }
                if (error.isNotBlank()) Text(error, color = PreviewColor.Danger, modifier = Modifier.padding(horizontal = 16.dp))
                val repliesAllowed = openConversation?.replies_allowed != false
                if (!repliesAllowed) {
                    Text(
                        "This announcement is read-only.",
                        color = PreviewColor.Muted,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                } else Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        draft,
                        {
                            draft = it
                            store.messageDrafts = store.messageDrafts + ((dealerId ?: "") to it)
                        },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Type a message...") },
                        shape = RoundedCornerShape(24.dp),
                        colors = fieldColors,
                        maxLines = 4,
                        keyboardOptions = dealerKeyboardOptions(send = true, multiline = true),
                        keyboardActions = dealerKeyboardActions(onSend = {
                            if (!sending && draft.isNotBlank()) sending = true
                        }),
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
                        store.messageDrafts = store.messageDrafts - (dealerId ?: "")
                        thread = thread + sent
                    }.onFailure { failure ->
                        store.show(dealerSafeError(failure.message))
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
                    val officialNotice = item.kind == "message" && store.officialSupportId != null && item.target_id.toIntOrNull() == store.officialSupportId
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (officialNotice) {
                                DealerLogo(
                                    Dealer(item.target_id, "My Laptop Market", "India", "Official", 0, "ML", "Official support", logoUrl = officialLogoUrl(null)),
                                    28.dp,
                                    bundledOfficial = true,
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (officialNotice) "My Laptop Market" else item.title, fontWeight = if (item.read) FontWeight.SemiBold else FontWeight.Bold, color = PreviewColor.Ink, modifier = Modifier.weight(1f, fill = false))
                                    if (officialNotice) {
                                        Spacer(Modifier.width(4.dp))
                                        OfficialBlueTick(size = 14.dp)
                                    }
                                }
                                if (officialNotice) {
                                    Text("Official Account", color = PreviewColor.Blue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Text(item.body, color = PreviewColor.Muted, fontSize = 13.sp)
                            }
                        }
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
                PrefToggle("Daily engagement updates", prefs.daily_summary) { save(prefs.copy(daily_summary = it)) }
                PrefToggle("Message previews", prefs.message_previews) { save(prefs.copy(message_previews = it)) }
                PrefToggle("App update notifications", prefs.app_updates) { save(prefs.copy(app_updates = it)) }
                PrefToggle("Promotional campaigns", prefs.promotional) { save(prefs.copy(promotional = it)) }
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
        "campaign" -> store.tab(PreviewRoute.Market)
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
                .background(PreviewColor.Line)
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
private fun Bubble(
    text: String,
    mine: Boolean,
    time: String = "",
    imageUrl: String? = null,
    pdfUrl: String? = null,
    appLink: String? = null,
    productId: Int? = null,
) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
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
        if (!imageUrl.isNullOrBlank()) {
            coil3.compose.AsyncImage(
                model = imageUrl,
                contentDescription = "Message image",
                modifier = Modifier.widthIn(max = 220.dp).padding(top = 6.dp).clip(RoundedCornerShape(12.dp)),
            )
        }
        if (!pdfUrl.isNullOrBlank()) {
            Text("Open PDF", color = PreviewColor.Blue, modifier = Modifier.padding(top = 4.dp).clickable { com.mylaptopmarket.util.openUrl(pdfUrl) })
        }
        if (!appLink.isNullOrBlank()) {
            Text("Open", color = PreviewColor.Blue, modifier = Modifier.padding(top = 4.dp).clickable { com.mylaptopmarket.util.openUrl(appLink) })
        }
        if (productId != null && productId > 0) {
            Text("Listing #$productId", color = PreviewColor.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
        }
        if (time.isNotBlank()) {
            Text(time, color = PreviewColor.Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp))
        }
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

@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun EditLotScreen(store: PreviewStore, item: Lot) {
    val session by SessionManager.currentSession.collectAsState()
    var name by remember(item.id) { mutableStateOf(item.name) }
    var quantity by remember(item.id) { mutableStateOf(item.units.toString()) }
    var price by remember(item.id) { mutableStateOf(item.price.takeIf { it > 0 }?.toString().orEmpty()) }
    var description by remember(item.id) { mutableStateOf(item.description) }
    var category by remember(item.id) { mutableStateOf(item.category) }
    var processor by remember(item.id) { mutableStateOf(item.cpu) }
    var generation by remember(item.id) { mutableStateOf(item.generation) }
    var ram by remember(item.id) { mutableStateOf(item.ram) }
    var ssd by remember(item.id) { mutableStateOf(item.ssd.ifBlank { item.storage }) }
    var condition by remember(item.id) { mutableStateOf(item.condition) }
    var priceType by remember(item.id) { mutableStateOf(item.priceType) }
    var keptPhotos by remember(item.id) { mutableStateOf(item.photos()) }
    var newImages by remember(item.id) { mutableStateOf(listOf<ByteArray>()) }
    var imageError by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    val submitGuard = remember { com.mylaptopmarket.util.ListingSubmitGuard() }
    val scope = rememberCoroutineScope()
    val products = remember { ApiProductRepository() }
    val imageSection = remember { BringIntoViewRequester() }
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Edit stock") { store.back() }
        Page {
            SellField(name, { name = it }, "Product name")
            Text(
                com.mylaptopmarket.util.listingTitleCounter(name),
                color = if (com.mylaptopmarket.util.listingWordCount(name) > com.mylaptopmarket.util.LISTING_TITLE_MAX_WORDS &&
                    com.mylaptopmarket.util.listingWords(name) != com.mylaptopmarket.util.listingWords(item.name)
                ) PreviewColor.Danger else PreviewColor.Muted,
                fontSize = 12.sp,
            )
            com.mylaptopmarket.util.listingTitleProblem(name, store.hindi, previousTitle = item.name)?.takeIf { name.isNotBlank() }?.let {
                Text(it, color = PreviewColor.Danger, fontSize = 12.sp)
            }
            SellField(quantity, { quantity = it.filter(Char::isDigit) }, "Quantity", number = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Price per Unit", priceType.equals("unit", ignoreCase = true)) { priceType = "unit" }
                ChoiceChip("Total Lot Price", priceType.equals("lot", ignoreCase = true)) { priceType = "lot" }
            }
            if (priceType.isBlank()) {
                Text("This listing has no saved price type. Choose per unit or total lot so the stored amount is labelled correctly.", color = PreviewColor.Muted, fontSize = 13.sp)
            }
            SellField(price, { price = it.filter(Char::isDigit) }, "Price", number = true)
            SellField(processor, { processor = it }, "Processor")
            SellField(generation, { generation = it }, "Generation")
            SellField(ram, { ram = it }, "RAM")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ssdOptions.forEach { option -> ChoiceChip(option, ssd == option) { ssd = option } }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                conditionGrades.forEach { option -> ChoiceChip(option, condition == option) { condition = option } }
            }
            if (item.condition.isNotBlank() && item.condition !in conditionGrades) {
                Text("Current condition: ${item.condition}", color = PreviewColor.Muted, fontSize = 13.sp)
            }
            SellField(description, { description = it }, "Description", singleLine = false)
            Text(
                store.t("Product Images *", "प्रोडक्ट फोटो *"),
                fontWeight = FontWeight.SemiBold,
                color = PreviewColor.Ink,
                modifier = Modifier.bringIntoViewRequester(imageSection),
            )
            Text(
                store.t("At least one product image is required.", "कम से कम एक प्रोडक्ट फोटो ज़रूरी है।"),
                color = PreviewColor.Muted,
                fontSize = 12.sp,
            )
            if (keptPhotos.isNotEmpty() || newImages.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    keptPhotos.forEachIndexed { index, url ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AsyncImage(model = url, contentDescription = "Existing product image ${index + 1}", modifier = Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                            Text("Remove", color = PreviewColor.Danger, fontSize = 12.sp, modifier = Modifier.clickable {
                                keptPhotos = keptPhotos.filterIndexed { i, _ -> i != index }
                            })
                        }
                    }
                    newImages.forEachIndexed { index, bytes ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AsyncImage(model = bytes, contentDescription = "New product image ${index + 1}", modifier = Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                            Text("Remove", color = PreviewColor.Danger, fontSize = 12.sp, modifier = Modifier.clickable {
                                newImages = newImages.filterIndexed { i, _ -> i != index }
                            })
                        }
                    }
                }
            }
            com.mylaptopmarket.util.ImagePicker(selectionLimit = 6, onImagesSelected = { bytes ->
                newImages = (newImages + bytes.filter { it.isNotEmpty() }).take(6)
            }) { openPicker ->
                OutlineButton("Add product images", compact = true, onClick = openPicker)
            }
            if (imageError.isNotBlank()) {
                Text(imageError, color = PreviewColor.Danger, fontSize = 12.sp)
            }
            PrimaryButton("Save changes", enabled = !saving, loading = saving) {
                val vendor = session ?: return@PrimaryButton
                if (item.id.isBlank()) {
                    store.show("This listing could not be updated because its ID is missing.")
                    return@PrimaryButton
                }
                val titleProblem = com.mylaptopmarket.util.listingTitleProblem(name, store.hindi, previousTitle = item.name)
                if (titleProblem != null) {
                    store.show(titleProblem)
                    return@PrimaryButton
                }
                val imageProblem = stockImageProblem(keptPhotos.size + newImages.size, hasFrontPhoto = false, hindi = store.hindi)
                if (imageProblem != null) {
                    imageError = imageProblem
                    store.show(imageProblem)
                    scope.launch { imageSection.bringIntoView() }
                    return@PrimaryButton
                }
                if (!submitGuard.tryStart()) return@PrimaryButton
                imageError = ""
                saving = true
                scope.launch {
                    products.updateProduct(
                        vendorId = vendor.id,
                        productId = item.id,
                        productName = name.trim().ifBlank { item.name },
                        category = category.ifBlank { item.category.ifBlank { "Laptops" } },
                        description = description.trim().ifBlank { item.description.ifBlank { item.name } },
                        price = price.toDoubleOrNull() ?: item.price.toDouble(),
                        originalPrice = item.originalPrice.takeIf { it > 0 }?.toDouble(),
                        stock = quantity.toIntOrNull() ?: item.units,
                        youtubeVideo = item.videoForSave().ifBlank { null },
                        status = 1,
                        images = newImages,
                        keepImageNames = keptPhotos.map { it.substringBefore('?').substringAfterLast('/') },
                        ssd = ssd,
                        condition = condition,
                        priceType = priceType,
                        processor = processor,
                        generation = generation,
                        ram = ram,
                    ).onSuccess {
                        store.completeListing(item.id, updated = true)
                    }.onFailure { store.show(dealerSafeError(it.message).ifBlank { "Could not update this stock. Your details are still here." }) }
                    saving = false
                    submitGuard.finish()
                }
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
