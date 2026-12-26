package com.mylaptopmarket.designpreview

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.disk.DiskCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import com.mylaptopmarket.network.SessionManager
import com.mylaptopmarket.network.VendorPushEvents
import com.mylaptopmarket.repository.ApiAuthRepository
import com.mylaptopmarket.repository.ApiMessageRepository
import com.mylaptopmarket.repository.ApiRequirementRepository
import com.mylaptopmarket.repository.AuthNeedsProfileException
import com.mylaptopmarket.repository.AuthPendingException
import com.mylaptopmarket.repository.ApiProductRepository
import com.mylaptopmarket.ui.screens.RegisterScreen
import com.mylaptopmarket.ui.screens.StockSheetScreen
import com.mylaptopmarket.viewmodel.AuthViewModel
import com.mylaptopmarket.util.alertIncomingMessages
import com.mylaptopmarket.util.appCacheDir
import com.mylaptopmarket.util.ensureVendorNotifications
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okio.Path.Companion.toPath

@Composable
fun DesignPreviewApp(
    deepLinkUri: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
) {
    val dark = com.mylaptopmarket.ui.theme.useDarkPalette(
        systemDark = isSystemInDarkTheme(),
        ios = com.mylaptopmarket.ui.adaptive.isIosPlatform(),
    )
    val palette = if (dark) com.mylaptopmarket.ui.theme.MlmDarkPalette else com.mylaptopmarket.ui.theme.MlmLightPalette
    PreviewColor.palette = palette
    SideEffect {
        PreviewColor.palette = palette
    }
    val store = remember {
        PreviewStore().also { created ->
            created.hindi = com.mylaptopmarket.util.savedAppLanguage().startsWith("hi")
            val savedRaw = com.mylaptopmarket.util.readSavedLotsJson().orEmpty()
            val savedParts = savedRaw.split("||")
            created.saved = savedParts.firstOrNull()
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?.toSet()
                .orEmpty()
            created.followed = savedParts.getOrNull(1)
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?.toSet()
                .orEmpty()
        }
    }
    val scope = rememberCoroutineScope()
    val products = remember { ApiProductRepository() }
    val requirements = remember { ApiRequirementRepository() }
    LaunchedEffect(Unit) {
        SessionManager.restore()
        com.mylaptopmarket.util.NetworkStatus.start()
    }
    setSingletonImageLoaderFactory { context ->
        val cacheDir = appCacheDir()
        ImageLoader.Builder(context)
            .components { add(KtorNetworkFetcherFactory()) }
            .apply {
                if (cacheDir.isNotBlank()) {
                    diskCache {
                        DiskCache.Builder()
                            .directory("$cacheDir/image_cache".toPath())
                            .maxSizeBytes(200L * 1024 * 1024)
                            .build()
                    }
                }
            }
            .build()
    }
    com.mylaptopmarket.ui.theme.MyLaptopMarketTheme(darkTheme = false) {
    DesignPreviewContent(deepLinkUri, onDeepLinkConsumed, store, scope, products, requirements, palette)
    }
}

@Composable
private fun DesignPreviewContent(
    deepLinkUri: String?,
    onDeepLinkConsumed: () -> Unit,
    store: PreviewStore,
    scope: kotlinx.coroutines.CoroutineScope,
    products: ApiProductRepository,
    requirements: ApiRequirementRepository,
    palette: com.mylaptopmarket.ui.theme.MlmPalette,
) {
    val online by com.mylaptopmarket.util.NetworkStatus.online.collectAsState()
    val session by SessionManager.currentSession.collectAsState()
    val pushToken by VendorPushEvents.token.collectAsState()
    val pushOpen by VendorPushEvents.open.collectAsState()
    val authRepository = remember { ApiAuthRepository() }
    val noticeRepository = remember { com.mylaptopmarket.repository.ApiNotificationRepository() }
    LaunchedEffect(store.hindi) {
        com.mylaptopmarket.util.persistAppLanguage(if (store.hindi) "hi" else "en")
        session?.id?.let { noticeRepository.saveLanguage(it, if (store.hindi) "hi" else "en") }
    }
    LaunchedEffect(store.saved, store.followed) {
        com.mylaptopmarket.util.writeSavedLotsJson(
            store.saved.joinToString(",") + "||" + store.followed.joinToString(","),
        )
    }
    LaunchedEffect(session?.id) {
        ensureVendorNotifications(session?.id)
    }
    LaunchedEffect(session?.id, pushToken?.token, pushToken?.environment, pushToken?.platform) {
        val token = pushToken ?: return@LaunchedEffect
        val current = session
        if (current == null) {
            authRepository.clearPushToken(token.token)
        } else {
            authRepository.savePushToken(current.id, token.token, token.environment, token.platform)
        }
    }
    var lastVendorId by remember { androidx.compose.runtime.mutableStateOf(session?.id) }
    LaunchedEffect(session?.id) {
        val vendorId = session?.id
        val previous = lastVendorId
        if (previous != null && vendorId == null) {
            noticeRepository.logoutCleanup(previous)
        }
        lastVendorId = vendorId
        if (vendorId == null) return@LaunchedEffect
        noticeRepository.inbox(vendorId).onSuccess { store.unreadNotifications = it.unread }
    }
    LaunchedEffect(pushOpen, session?.id) {
        val event = pushOpen ?: return@LaunchedEffect
        if (event.type == "app_update") {
            val storeUrl = event.targetName.ifBlank {
                if (com.mylaptopmarket.ui.adaptive.isIosPlatform()) {
                    "https://apps.apple.com/in/app/my-laptop-market/id6811815946"
                } else {
                    "https://play.google.com/store/apps/details?id=com.mylaptopmarket"
                }
            }
            com.mylaptopmarket.util.openUrl(storeUrl)
            VendorPushEvents.consumeOpen()
            return@LaunchedEffect
        }
        if (session == null) return@LaunchedEffect
        when (event.type) {
            "requirement", "new_requirement", "match_buyer", "post_requirement" -> {
                if (event.type == "post_requirement") store.open(PreviewRoute.PostRequirement)
                else if (event.targetId.isNotBlank() && event.targetId != "requirement") store.open(PreviewRoute.RequirementDetail(event.targetId))
                else store.open(PreviewRoute.Requirements)
            }
            "product", "new_lot", "match_stock" -> if (event.targetId.isNotBlank()) {
                store.open(PreviewRoute.LotDetail(event.targetId))
            }
            "message", "chat" -> {
                val id = event.targetId.takeIf { it.isNotBlank() }
                if (id != null && event.targetName.isNotBlank()) {
                    store.messageNames = store.messageNames + (id to event.targetName)
                }
                if (id != null) store.open(PreviewRoute.Messages(id))
                else store.tab(PreviewRoute.Messages(null))
            }
            "messages", "unread_reminder" -> store.tab(PreviewRoute.Messages(null))
            "upload_lot", "first_lot" -> store.open(PreviewRoute.Sell)
            "market", "daily_summary" -> store.tab(PreviewRoute.Market)
            "campaign" -> {
                val link = event.targetId
                when {
                    link.contains("sell") -> store.open(PreviewRoute.Sell)
                    link.contains("requirement") -> store.open(PreviewRoute.PostRequirement)
                    link.contains("shorts") -> store.tab(PreviewRoute.Videos())
                    link.contains("profile") -> store.tab(PreviewRoute.Profile)
                    link.contains("gst") -> store.open(PreviewRoute.PartnerVerification)
                    link.contains("support") -> store.openOfficialSupport()
                    link.contains("update") -> {
                        val storeUrl = if (com.mylaptopmarket.ui.adaptive.isIosPlatform()) {
                            "https://apps.apple.com/in/app/my-laptop-market/id6811815946"
                        } else {
                            "https://play.google.com/store/apps/details?id=com.mylaptopmarket"
                        }
                        com.mylaptopmarket.util.openUrl(storeUrl)
                    }
                    else -> store.tab(PreviewRoute.Market)
                }
            }
            "warning" -> store.open(PreviewRoute.Profile)
        }
        VendorPushEvents.consumeOpen()
    }
    LaunchedEffect(session?.id) {
        val vendorId = session?.id
        if (vendorId == null) {
            store.unreadMessages = 0
            store.unreadNotifications = 0
            return@LaunchedEffect
        }
        ApiAuthRepository().getVendorStatus(vendorId).onSuccess { fresh ->
            if (SessionManager.currentSession.value?.id == vendorId) SessionManager.login(fresh)
        }
        val messages = ApiMessageRepository()
        while (true) {
            messages.getConversations(vendorId).getOrNull()?.let { rows ->
                store.unreadMessages = rows.sumOf { it.unread_count.coerceAtLeast(0) }
                store.officialSupportId = rows.firstOrNull { it.is_official == 1 || it.official_verified == 1 }?.contact_id
                    ?: messages.officialAccountId().getOrNull()
                alertIncomingMessages(rows)
            }
            delay(15_000)
            if (SessionManager.currentSession.value?.id != vendorId) break
        }
    }
    LaunchedEffect(store.reload) {
        if (store.catalog.isEmpty()) store.ready = false
        store.failed = false
        try {
            val (lots, shops) = productsToCatalog(products.getAllProducts())
            store.applyCatalog(lots, shops)
            val remoteShorts = runCatching { products.listShorts() }.getOrDefault(emptyList())
            store.shorts = shortsToLots(remoteShorts, lots).ifEmpty { catalogShorts(lots) }
            store.liveRequirements = runCatching {
                requirementGroupsToPreview(requirements.getFeed(SessionManager.currentSession.value?.id))
            }.getOrDefault(emptyList())
            store.ready = true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            store.loadError = dealerSafeError(error.message).ifBlank { "Could not reach the live stock server." }
            store.failed = true
            store.ready = true
        }
    }
    LaunchedEffect(deepLinkUri, store.ready) {
        val uri = deepLinkUri ?: return@LaunchedEffect
        if (uri.startsWith("mylaptopmarket://") && !uri.startsWith("mylaptopmarket://auth")) {
            when {
                uri.startsWith("mylaptopmarket://market") -> store.tab(PreviewRoute.Market)
                uri.startsWith("mylaptopmarket://sell") -> store.open(PreviewRoute.Sell)
                uri.startsWith("mylaptopmarket://requirement") -> store.open(PreviewRoute.PostRequirement)
                uri.startsWith("mylaptopmarket://profile") -> store.tab(PreviewRoute.Profile)
                uri.startsWith("mylaptopmarket://gst") -> store.open(PreviewRoute.PartnerVerification)
                uri.startsWith("mylaptopmarket://support") -> store.openOfficialSupport()
                uri.startsWith("mylaptopmarket://update") -> {
                    val storeUrl = if (com.mylaptopmarket.ui.adaptive.isIosPlatform()) {
                        "https://apps.apple.com/in/app/my-laptop-market/id6811815946"
                    } else {
                        "https://play.google.com/store/apps/details?id=com.mylaptopmarket"
                    }
                    com.mylaptopmarket.util.openUrl(storeUrl)
                }
                uri.startsWith("mylaptopmarket://shorts") || uri.startsWith("mylaptopmarket://product") -> { }
                else -> store.tab(PreviewRoute.Market)
            }
            if (!(uri.startsWith("mylaptopmarket://shorts") || uri.startsWith("mylaptopmarket://product"))) {
                onDeepLinkConsumed()
                return@LaunchedEffect
            }
        }
        if (uri.startsWith("mylaptopmarket://shorts") || uri.startsWith("mylaptopmarket://product")) {
            if (!store.ready) return@LaunchedEffect
            if (uri.startsWith("mylaptopmarket://shorts")) {
                val id = uri.substringAfter("id=", "").substringBefore("&").ifBlank { null }
                store.tab(PreviewRoute.Videos(id))
            } else {
                val id = uri.substringAfter("id=", "").substringBefore("&")
                if (id.isNotBlank()) {
                    store.open(PreviewRoute.LotDetail(id))
                    if (uri.contains("viewer=1")) store.photoViewerId = id
                }
            }
            onDeepLinkConsumed()
            return@LaunchedEffect
        }
        if (uri.startsWith("mylaptopmarket://auth")) {
            val code = uri.substringAfter("code=", "").substringBefore("&")
            if (code.isBlank()) {
                store.show("Google sign-in could not be finished.")
            } else {
                ApiAuthRepository().loginWithFirebaseCode(code)
                    .onSuccess { session ->
                        SessionManager.login(session, promptShopTrust = true)
                        store.finishProfile = null
                        store.tab(PreviewRoute.Profile)
                        store.show("Signed in")
                    }
                    .onFailure { error ->
                        when {
                            error is AuthNeedsProfileException &&
                                (error.vendorId > 0 || error.signupToken.isNotBlank()) -> {
                                store.finishProfile = FinishProfile(
                                    vendorId = error.vendorId,
                                    email = error.email,
                                    signupToken = error.signupToken,
                                )
                            }
                            error is AuthPendingException && error.pending.vendorId > 0 -> {
                                store.show(error.message ?: "Seller verification is still pending")
                                store.open(PreviewRoute.PartnerVerification)
                            }
                            else -> store.show(error.message ?: "Google sign-in could not be finished.")
                        }
                    }
            }
        }
        onDeepLinkConsumed()
    }
    LaunchedEffect(store.toast) {
        if (store.toast != null) {
            delay(2200)
            store.toast = null
        }
    }
    LaunchedEffect(store.successBanner) {
        if (store.successBanner != null) {
            delay(3000)
            store.successBanner = null
        }
    }
    PreviewBackHandler(enabled = store.menuOpen || store.finishProfile != null || store.stack.size > 1) {
        when {
            store.menuOpen -> store.menuOpen = false
            store.finishProfile != null -> store.finishProfile = null
            else -> store.back()
        }
    }
    val showTabs = store.route is PreviewRoute.Market ||
        store.route is PreviewRoute.Saved ||
        store.route is PreviewRoute.Profile ||
        store.route is PreviewRoute.Sell ||
        (store.route is PreviewRoute.Messages && store.stack.size == 1) ||
        (store.route is PreviewRoute.Videos && store.stack.size == 1)
    val tab = tabSlot(store.route)
    var previousTab by remember { mutableIntStateOf(tab) }
    val slide = remember { Animatable(1f) }
    val direction = if (tab >= previousTab) 1 else -1
    LaunchedEffect(tab) {
        if (tab >= 0 && previousTab >= 0 && tab != previousTab) {
            slide.snapTo(0f)
            slide.animateTo(1f, tween(com.mylaptopmarket.ui.adaptive.adaptivePageDuration()))
        } else {
            slide.snapTo(1f)
        }
        if (tab >= 0) previousTab = tab
    }
    Box(Modifier.fillMaxSize()) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val wide = maxWidth >= 840.dp
    Row(Modifier.fillMaxSize()) {
    if (showTabs && store.finishProfile == null && wide) BottomNav(store, rail = true)
    val immersiveShorts = store.route is PreviewRoute.Videos
    Scaffold(
        modifier = Modifier.weight(1f),
        containerColor = PreviewColor.Page,
        contentWindowInsets = if (immersiveShorts) {
            WindowInsets(0, 0, 0, 0)
        } else {
            WindowInsets.systemBars.union(WindowInsets.displayCutout)
        },
        bottomBar = {
            if (showTabs && store.finishProfile == null && !wide) BottomNav(store)
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .dismissKeyboardOnTap()
                .then(
                    if (com.mylaptopmarket.ui.adaptive.isIosPlatform() && store.stack.size > 1) {
                        Modifier.pointerInput(store.stack.size) {
                            var dragged = 0f
                            var fromEdge = false
                            detectHorizontalDragGestures(
                                onDragStart = { start ->
                                    fromEdge = start.x <= 28.dp.toPx()
                                    dragged = 0f
                                },
                                onDragEnd = {
                                    if (fromEdge && dragged > 72f) store.back()
                                    dragged = 0f
                                    fromEdge = false
                                },
                                onDragCancel = {
                                    dragged = 0f
                                    fromEdge = false
                                },
                                onHorizontalDrag = { _, amount ->
                                    if (fromEdge) dragged += amount
                                },
                            )
                        }
                    } else {
                        Modifier
                    },
                )
                .then(
                    if (store.route is PreviewRoute.Videos) {
                        Modifier
                    } else {
                        Modifier.graphicsLayer {
                            val progress = slide.value
                            alpha = 0.35f + 0.65f * progress
                            translationX = (1f - progress) * 56f * direction
                        }
                    },
                )
                .background(PreviewColor.Page)
        ) {
            when (val route = store.route) {
                PreviewRoute.Home -> MarketScreen(store, savedOnly = false)
                PreviewRoute.Market -> MarketScreen(store, savedOnly = false)
                PreviewRoute.Saved -> SavedItemsScreen(store)
                PreviewRoute.Sell -> SellScreen(store)
                PreviewRoute.Orders -> OrdersScreen(store)
                PreviewRoute.Profile -> ProfileScreen(store)
                PreviewRoute.EditProfile -> EditProfileScreen(store)
                PreviewRoute.Settings -> SettingsScreen(store)
                is PreviewRoute.Videos -> VideosScreen(store)
                is PreviewRoute.LotDetail -> LotDetailScreen(store, store.lot(route.id))
                is PreviewRoute.EditLot -> EditLotScreen(store, store.lot(route.id))
                is PreviewRoute.MakeOffer -> OfferScreen(store, store.lot(route.id))
                PreviewRoute.MyOffers -> MyOffersScreen(store)
                PreviewRoute.Filters -> FilterScreen(store)
                is PreviewRoute.RequirementDetail -> {
                    val item = store.requirements().firstOrNull { it.id == route.id }
                    if (item == null) MissingScreen(store) else RequirementDetailScreen(store, item)
                }
                PreviewRoute.PostRequirement -> PostRequirementScreen(store)
                is PreviewRoute.DealerProfile -> DealerScreen(store, store.dealer(route.id))
                PreviewRoute.DealerNetwork -> NetworkScreen(store)
                PreviewRoute.MyStock -> MyStockScreen(store)
                PreviewRoute.Requirements -> RequirementsScreen(store)
                PreviewRoute.PartnerVerification -> PartnerVerificationScreen(store)
                PreviewRoute.FavDealers -> FavDealersScreen(store)
                is PreviewRoute.Messages -> MessagesScreen(store, route.dealerId)
                PreviewRoute.Notifications -> NotificationsScreen(store)
                PreviewRoute.NotificationSettings -> NotificationSettingsScreen(store)
                is PreviewRoute.Checkout -> CheckoutScreen(store, store.lot(route.lotId))
                is PreviewRoute.Tracking -> {
                    val order = store.orders.firstOrNull { it.id == route.orderId }
                    if (order == null) MissingScreen(store) else TrackingScreen(store, order)
                }
                is PreviewRoute.StockSheet -> StockSheetScreen(
                    productId = route.productId,
                    repository = remember { ApiProductRepository() },
                    onBackClick = { store.back() },
                    onLoginClick = { store.open(PreviewRoute.Profile) },
                )
                is PreviewRoute.RaiseIssue -> {
                    val order = store.orders.firstOrNull { it.id == route.orderId }
                    if (order == null) MissingScreen(store) else RaiseIssueScreen(store, order)
                }
            }
            if (!online) {
                Text(
                    "You are offline. Saved screens stay available.",
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(PreviewColor.Danger)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            com.mylaptopmarket.update.AppUpdateHost(store.hindi)
            androidx.compose.animation.AnimatedVisibility(
                visible = store.successBanner != null,
                enter = androidx.compose.animation.slideInVertically { -it } + androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.slideOutVertically { -it } + androidx.compose.animation.fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                val banner = store.successBanner
                if (banner != null) {
                    Row(
                        Modifier
                            .padding(start = 16.dp, end = 16.dp, top = 10.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0B7A32))
                            .clickable { store.successBanner = null }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("✓", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Column(Modifier.padding(start = 10.dp).weight(1f)) {
                            Text(banner.first, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(banner.second, color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
            }
            store.toast?.let { message ->
                Text(
                    message,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF172033))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
    }
    }
    }
        if (store.menuOpen) AppMenu(store)
        store.finishProfile?.let { draft ->
            val auth = remember(draft.vendorId, draft.signupToken) { AuthViewModel(ApiAuthRepository()) }
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            RegisterScreen(
                viewModel = auth,
                onRegistered = { id ->
                    scope.launch {
                        ApiAuthRepository().getVendorStatus(id).onSuccess { SessionManager.login(it) }
                        store.finishProfile = null
                        store.tab(PreviewRoute.Profile)
                        store.show("Shop details saved")
                    }
                },
                onLoginClick = { store.finishProfile = null },
                onBackClick = { store.finishProfile = null },
                googleEmail = draft.email,
                googleVendorId = draft.vendorId,
                googleSignupToken = draft.signupToken,
            )
            }
        }
    }
}

private fun tabSlot(route: PreviewRoute): Int = when (route) {
    PreviewRoute.Market, PreviewRoute.Saved -> 0
    is PreviewRoute.Messages -> 1
    PreviewRoute.Sell -> 2
    is PreviewRoute.Videos -> 3
    PreviewRoute.Profile -> 4
    else -> -1
}
