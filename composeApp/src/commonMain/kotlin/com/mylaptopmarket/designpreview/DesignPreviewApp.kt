package com.mylaptopmarket.designpreview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.disk.DiskCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import com.mylaptopmarket.network.SessionManager
import com.mylaptopmarket.repository.ApiProductRepository
import com.mylaptopmarket.repository.ApiRequirementRepository
import com.mylaptopmarket.util.appCacheDir
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import okio.Path.Companion.toPath

@Composable
fun DesignPreviewApp() {
    val store = remember { PreviewStore() }
    val products = remember { ApiProductRepository() }
    val requirements = remember { ApiRequirementRepository() }
    LaunchedEffect(Unit) { SessionManager.restore() }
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
    LaunchedEffect(store.reload) {
        store.ready = false
        store.failed = false
        try {
            val (lots, shops) = productsToCatalog(products.getAllProducts())
            store.applyCatalog(lots, shops)
            store.liveRequirements = runCatching {
                requirementGroupsToPreview(requirements.getFeed(SessionManager.currentSession.value?.id))
            }.getOrDefault(emptyList())
            store.ready = true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            store.loadError = error.message?.takeIf { it.isNotBlank() }
                ?: "Could not reach the live stock server."
            store.failed = true
            store.ready = true
        }
    }
    LaunchedEffect(store.toast) {
        if (store.toast != null) {
            delay(2200)
            store.toast = null
        }
    }
    PreviewBackHandler(enabled = store.menuOpen || store.stack.size > 1) {
        if (store.menuOpen) store.menuOpen = false else store.back()
    }
    val showTabs = store.route is PreviewRoute.Home ||
        store.route is PreviewRoute.Market ||
        store.route is PreviewRoute.Saved ||
        store.route is PreviewRoute.Profile ||
        (store.route is PreviewRoute.Videos && store.stack.size == 1)
    Box(Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = PreviewColor.Page,
        bottomBar = { if (showTabs) BottomNav(store) },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .background(PreviewColor.Page)
        ) {
            when (val route = store.route) {
                PreviewRoute.Home -> HomeScreen(store)
                PreviewRoute.Market -> MarketScreen(store, savedOnly = false)
                PreviewRoute.Saved -> MarketScreen(store, savedOnly = true)
                PreviewRoute.Sell -> SellScreen(store)
                PreviewRoute.Orders -> OrdersScreen(store)
                PreviewRoute.Profile -> ProfileScreen(store)
                is PreviewRoute.Videos -> VideosScreen(store)
                is PreviewRoute.LotDetail -> LotDetailScreen(store, store.lot(route.id))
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
                is PreviewRoute.Checkout -> CheckoutScreen(store, store.lot(route.lotId))
                is PreviewRoute.Tracking -> {
                    val order = store.orders.firstOrNull { it.id == route.orderId }
                    if (order == null) MissingScreen(store) else TrackingScreen(store, order)
                }
                is PreviewRoute.RaiseIssue -> {
                    val order = store.orders.firstOrNull { it.id == route.orderId }
                    if (order == null) MissingScreen(store) else RaiseIssueScreen(store, order)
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
                        .padding(16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF172033))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
    }
        if (store.menuOpen) AppMenu(store)
    }
}
