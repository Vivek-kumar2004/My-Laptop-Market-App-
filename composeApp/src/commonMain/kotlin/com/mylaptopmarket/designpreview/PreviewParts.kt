package com.mylaptopmarket.designpreview

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.List
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import com.mylaptopmarket.network.SessionManager
import com.mylaptopmarket.ui.components.ListingDate
import com.mylaptopmarket.util.unitCountLabel
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import com.mylaptopmarket.util.unreadBadgeLabel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import mylaptopmarket.composeapp.generated.resources.Res
import mylaptopmarket.composeapp.generated.resources.app_icon
import mylaptopmarket.composeapp.generated.resources.mylaptoplogo
import org.jetbrains.compose.resources.painterResource
import coil3.compose.AsyncImage
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object PreviewColor {
    var palette = com.mylaptopmarket.ui.theme.MlmLightPalette
    val Page get() = palette.page
    val Blue = com.mylaptopmarket.ui.theme.MlmTokens.Brand
    val BlueDeep = com.mylaptopmarket.ui.theme.MlmTokens.BrandDeep
    val BlueSoft = com.mylaptopmarket.ui.theme.MlmTokens.BrandSoft
    val Ink get() = palette.ink
    val Muted get() = palette.muted
    val Line get() = palette.line
    val AmberBg = com.mylaptopmarket.ui.theme.MlmTokens.WarningBg
    val Amber = com.mylaptopmarket.ui.theme.MlmTokens.Warning
    val Green = com.mylaptopmarket.ui.theme.MlmTokens.Success
    val White get() = palette.surface
    val Danger = com.mylaptopmarket.ui.theme.MlmTokens.Danger
    val DangerBg get() = palette.dangerBg
}

fun PreviewStore.t(english: String, hindi: String): String = if (this.hindi) hindi else english

@Composable
fun LogoMark() {
    Image(
        painter = painterResource(Res.drawable.app_icon),
        contentDescription = "My Laptop Market",
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(32.dp),
    )
}

@Composable
fun AppHeader(store: PreviewStore, savedAction: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            HeaderIcon(Icons.Outlined.Menu, "Menu") { store.menuOpen = true }
            if (store.unreadMessages > 0) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp, end = 8.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(PreviewColor.Danger),
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable { store.tab(PreviewRoute.Market) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LogoMark()
            Spacer(Modifier.width(8.dp))
            Text(
                "My Laptop Market",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = PreviewColor.Ink,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible,
                modifier = Modifier.weight(1f),
            )
        }
        HeaderIcon(Icons.Outlined.Search, "Search stock") { store.searchOpen = true }
        HeaderIcon(Icons.Outlined.FavoriteBorder, "Saved lots") { store.open(PreviewRoute.Saved) }
        Spacer(Modifier.width(2.dp))
        BadgedBox(
            badge = {
                val label = unreadBadgeLabel(store.unreadNotifications)
                if (label.isNotBlank()) {
                    Badge { Text(label) }
                }
            }
        ) {
            HeaderIcon(Icons.Outlined.Notifications, "Notifications") { store.open(PreviewRoute.Notifications) }
        }
    }
}

@Composable
fun AppMenu(store: PreviewStore) {
    val dismiss = remember { MutableInteractionSource() }
    val panel = remember { MutableInteractionSource() }
    val scope = rememberCoroutineScope()
    val notices = remember { com.mylaptopmarket.repository.ApiNotificationRepository() }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x990F172A))
            .clickable(interactionSource = dismiss, indication = null) { store.menuOpen = false },
    ) {
        Column(
            Modifier
                .fillMaxHeight()
                .width(288.dp)
                .background(PreviewColor.White)
                .statusBarsPadding()
                .navigationBarsPadding()
                .clickable(interactionSource = panel, indication = null) {}
                .padding(horizontal = 16.dp, vertical = 20.dp),
        ) {
            val session by SessionManager.currentSession.collectAsState()
            Text("Menu", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = PreviewColor.Ink)
            Text(session?.shopName ?: "Log in from Profile", color = PreviewColor.Muted, fontSize = 13.sp)
            Spacer(Modifier.height(16.dp))
            MenuRow(Icons.Outlined.Language, "English / हिंदी") {
                store.hindi = !store.hindi
                store.menuOpen = false
            }
            MenuRow(Icons.Outlined.ShoppingBag, "My stock") { store.openFromMenu(PreviewRoute.MyStock) }
            MenuRow(Icons.Outlined.List, "Requirement") { store.openFromMenu(PreviewRoute.Requirements) }
            MenuRow(Icons.Outlined.CheckCircle, "Partner Verification") { store.openFromMenu(PreviewRoute.PartnerVerification) }
            MenuRow(Icons.Outlined.Favorite, "Fav dealer") { store.openFromMenu(PreviewRoute.FavDealers) }
            MenuRow(Icons.Outlined.Notifications, "Notification settings") { store.openFromMenu(PreviewRoute.NotificationSettings) }
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        store.menuOpen = false
                        store.openOfficialSupport()
                    }
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DealerLogo(
                    Dealer("official", "My Laptop Market", "India", "Official", 0, "ML", "Official support", logoUrl = com.mylaptopmarket.util.OFFICIAL_LOGO_URL),
                    28.dp,
                    bundledOfficial = true,
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("My Laptop Market", fontWeight = FontWeight.SemiBold, color = PreviewColor.Ink)
                        Spacer(Modifier.width(4.dp))
                        com.mylaptopmarket.ui.components.OfficialBlueTick(size = 14.dp)
                    }
                    Text("Official Account", color = PreviewColor.Blue, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.weight(1f))
            if (session != null) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(PreviewColor.Line))
                MenuRow(
                    Icons.AutoMirrored.Outlined.Logout,
                    "Log out",
                    tint = PreviewColor.Danger,
                    labelColor = PreviewColor.Danger,
                ) {
                    val vendorId = session?.id
                    scope.launch {
                        if (vendorId != null) notices.logoutCleanup(vendorId)
                        SessionManager.logout()
                        store.menuOpen = false
                        store.tab(PreviewRoute.Market)
                        store.show("Logged out")
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    label: String,
    tint: Color = PreviewColor.Blue,
    labelColor: Color = PreviewColor.Ink,
    badge: Int = 0,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = labelColor)
        if (badge > 0) {
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(PreviewColor.Danger),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    unreadBadgeLabel(badge),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun HeaderIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = PreviewColor.Ink, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun SheetHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Go back", tint = PreviewColor.Ink)
        }
        Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = PreviewColor.Ink)
    }
}

@Composable
fun SearchField(
    value: String,
    placeholder: String,
    focusRequester: androidx.compose.ui.focus.FocusRequester? = null,
    onChange: (String) -> Unit,
) {
    com.mylaptopmarket.ui.adaptive.AdaptiveSearchBar(value, placeholder, onChange, focusRequester)
}

@Composable
fun PrimaryButton(
    label: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    enabled: Boolean = true,
    loading: Boolean = false,
    onClick: () -> Unit,
) {
    val height = if (compact) 40.dp else 50.dp
    val active = enabled && !loading
    Box(
        modifier = modifier
            .fillMaxWidth()
            .requiredHeight(height)
            .clip(RoundedCornerShape(height / 2))
            .background(if (active) PreviewColor.Blue else PreviewColor.Muted)
            .clickable(enabled = active, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
        } else {
            Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = if (compact) 14.sp else 15.sp)
        }
    }
}

@Composable
fun WhatsAppButton(label: String, modifier: Modifier = Modifier, compact: Boolean = false, onClick: () -> Unit) {
    val height = if (compact) 40.dp else 50.dp
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(Color(0xFF25D366))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = if (compact) 14.sp else 15.sp)
    }
}

@Composable
fun OutlineButton(label: String, modifier: Modifier = Modifier, compact: Boolean = false, onClick: () -> Unit) {
    val height = if (compact) 40.dp else 50.dp
    Box(
        modifier = modifier
            .fillMaxWidth()
            .requiredHeight(height)
            .clip(RoundedCornerShape(height / 2))
            .background(PreviewColor.BlueSoft)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold, fontSize = if (compact) 13.sp else 14.sp)
    }
}

@Composable
fun StatusChip(label: String, filled: Boolean = false, amber: Boolean = false) {
    val bg = when {
        amber -> PreviewColor.AmberBg
        filled -> PreviewColor.BlueSoft
        else -> Color.White
    }
    val fg = when {
        amber -> PreviewColor.Amber
        else -> PreviewColor.BlueDeep
    }
    Text(
        label,
        color = fg,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, if (amber) Color.Transparent else PreviewColor.BlueSoft, RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
fun GradeChip(label: String, amber: Boolean) {
    Text(
        label,
        color = if (amber) PreviewColor.Amber else PreviewColor.Blue,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (amber) PreviewColor.AmberBg else PreviewColor.BlueSoft)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (selected) Color.White else PreviewColor.Ink,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Visible,
        softWrap = false,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) PreviewColor.Blue else PreviewColor.White)
            .border(1.dp, if (selected) PreviewColor.Blue else PreviewColor.Line, RoundedCornerShape(999.dp))
            .clickable {
                com.mylaptopmarket.ui.adaptive.hapticSelect()
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

@Composable
fun LaptopArt(brand: String, modifier: Modifier = Modifier, onPlay: (() -> Unit)? = null) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFE7EEF6)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .height(46.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF1E3A5F)),
                contentAlignment = Alignment.Center,
            ) {
                Text(brand.uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier
                    .width(84.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFFB7C3D1))
            )
        }
        if (onPlay != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onPlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = "Play", tint = PreviewColor.Blue, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun ConditionBadge(condition: String, modifier: Modifier = Modifier) {
    val label = conditionBadgeLabel(condition)
    if (label.isBlank()) return
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 22.dp, minHeight = 20.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(conditionColor(condition))
            .padding(horizontal = 6.dp, vertical = 3.dp)
            .semantics { contentDescription = "Condition $condition" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
fun LotGallery(
    lot: Lot,
    modifier: Modifier = Modifier,
    onPlay: (() -> Unit)? = null,
    onPageChange: (Int) -> Unit = {},
) {
    val photos = lot.imageUrls.ifEmpty { listOfNotNull(lot.imageUrl.takeIf { it.isNotBlank() }) }
    if (photos.isEmpty()) {
        Box(modifier) {
            LotPhoto(lot, Modifier.fillMaxSize(), onPlay)
            ConditionBadge(lot.condition, Modifier.align(Alignment.TopStart).padding(8.dp))
        }
        return
    }
    val pagerState = rememberPagerState(pageCount = { photos.size })
    androidx.compose.runtime.LaunchedEffect(pagerState.currentPage) {
        onPageChange(pagerState.currentPage)
    }
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFE7EEF6))) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            AsyncImage(
                model = photos[page],
                contentDescription = lot.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        ConditionBadge(lot.condition, Modifier.align(Alignment.TopStart).padding(8.dp))
        if (photos.size > 1) {
            Text(
                "${pagerState.currentPage + 1} / ${photos.size}",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                photos.forEachIndexed { index, _ ->
                    Box(
                        Modifier
                            .size(if (pagerState.currentPage == index) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (pagerState.currentPage == index) Color.White else Color.White.copy(alpha = 0.55f)),
                    )
                }
            }
        }
        if (onPlay != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onPlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = "Play", tint = PreviewColor.Blue, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun LotPhoto(lot: Lot, modifier: Modifier = Modifier, onPlay: (() -> Unit)? = null) {
    if (lot.imageUrl.isBlank()) {
        LaptopArt(lot.brand, modifier, onPlay)
        return
    }
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFE7EEF6))) {
        var failed by remember(lot.imageUrl) { mutableStateOf(false) }
        var loading by remember(lot.imageUrl) { mutableStateOf(true) }
        var attempt by remember(lot.imageUrl) { mutableStateOf(0) }
        if (failed) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                LaptopArt(lot.brand, Modifier.weight(1f).fillMaxWidth(), onPlay)
                Text(
                    "Retry photo",
                    color = PreviewColor.Blue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        failed = false
                        loading = true
                        attempt += 1
                    }.padding(bottom = 6.dp),
                )
            }
        } else {
            androidx.compose.runtime.key(attempt) {
            AsyncImage(
                model = lot.imageUrl,
                contentDescription = lot.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onLoading = { loading = true },
                onSuccess = { loading = false },
                onError = {
                    loading = false
                    failed = true
                },
            )
            }
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center).size(22.dp),
                    strokeWidth = 2.dp,
                    color = PreviewColor.Blue,
                )
            }
        }
        if (onPlay != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onPlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = "Play", tint = PreviewColor.Blue, modifier = Modifier.size(18.dp))
            }
        }
    }
}

val LotCardHeight = 328.dp

@Composable
fun LotCard(store: PreviewStore, lot: Lot, modifier: Modifier = Modifier) {
    val dealer = store.dealer(lot.dealerId)
    val saved = lot.id in store.saved
    val highlighted = store.highlightLotId == lot.id
    Column(
        modifier = modifier
            .heightIn(min = LotCardHeight)
            .clip(RoundedCornerShape(16.dp))
            .background(PreviewColor.White)
            .border(
                if (highlighted) 2.dp else 1.dp,
                if (highlighted) PreviewColor.Blue else PreviewColor.Line,
                RoundedCornerShape(16.dp),
            )
            .clickable { store.open(PreviewRoute.LotDetail(lot.id)) }
            .padding(8.dp),
    ) {
        Box {
            LotPhoto(lot, Modifier.fillMaxWidth().height(118.dp))
            ConditionBadge(lot.condition, Modifier.align(Alignment.TopStart).padding(6.dp))
            Icon(
                if (saved) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = "Save",
                tint = if (saved) PreviewColor.Danger else PreviewColor.Muted,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(28.dp)
                    .clickable {
                        com.mylaptopmarket.ui.adaptive.hapticSelect()
                        store.saved = if (saved) store.saved - lot.id else store.saved + lot.id
                        store.show(if (saved) "Removed from saved" else "Saved for later")
                    },
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().heightIn(min = 22.dp), contentAlignment = Alignment.CenterStart) {
            if (lot.stockDate.isNotBlank() || lot.isNewLot) {
                ListingDate(lot.stockDate, lot.isNewLot)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            lot.name,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            lineHeight = 19.sp,
            color = PreviewColor.Ink,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            priceLabel(lot.price, lot.priceType),
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = PreviewColor.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (lot.units > 0) {
            Text(
                com.mylaptopmarket.util.unitCountLabel(lot.units),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = PreviewColor.Blue,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { store.open(PreviewRoute.DealerProfile(dealer.id)) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DealerLogo(dealer, 24.dp)
            Spacer(Modifier.width(6.dp))
            Text(
                dealer.name,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = PreviewColor.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (dealer.verified) {
                Spacer(Modifier.width(4.dp))
                com.mylaptopmarket.ui.components.GstBlueTick()
            }
        }
        val city = lot.city.substringBefore(',').trim()
        if (city.isNotBlank() && city != "India") {
            Text(city, fontSize = 12.sp, color = PreviewColor.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun DealerLogo(dealer: Dealer, size: Dp = 22.dp, bundledOfficial: Boolean = false) {
    var failed by remember(dealer.logoUrl) { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(PreviewColor.BlueSoft),
        contentAlignment = Alignment.Center,
    ) {
        if (com.mylaptopmarket.ui.adaptive.isUploadedDealerLogo(dealer.logoUrl) && !failed) {
            AsyncImage(
                model = dealer.logoUrl,
                contentDescription = "${dealer.name} logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onError = { failed = true },
            )
        } else if (bundledOfficial) {
            Image(
                painter = painterResource(Res.drawable.mylaptoplogo),
                contentDescription = "${dealer.name} logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                dealer.initials.ifBlank { dealer.name.take(1) }.take(if (size < 36.dp) 1 else 2).uppercase(),
                fontSize = if (size < 36.dp) 10.sp else 14.sp,
                fontWeight = FontWeight.Bold,
                color = PreviewColor.Blue,
            )
        }
    }
}

@Composable
fun BottomNav(store: PreviewStore, rail: Boolean = false) {
    val session by SessionManager.currentSession.collectAsState()
    val profileLogo = session?.logoUrl
    val tabs = listOf(
        com.mylaptopmarket.ui.adaptive.AdaptiveTab("Market", store.t("Market", "मार्केट"), Icons.Filled.ShoppingBag, store.route is PreviewRoute.Market || store.route is PreviewRoute.Saved),
        com.mylaptopmarket.ui.adaptive.AdaptiveTab("Messages", store.t("Messages", "संदेश"), Icons.Outlined.ChatBubbleOutline, store.route is PreviewRoute.Messages && store.stack.size == 1, store.unreadMessages),
        com.mylaptopmarket.ui.adaptive.AdaptiveTab("Sell", "Sell", Icons.Filled.Add, store.route is PreviewRoute.Sell),
        com.mylaptopmarket.ui.adaptive.AdaptiveTab("Shorts", store.t("Shorts", "शॉर्ट्स"), Icons.Filled.PlayArrow, store.route is PreviewRoute.Videos),
        com.mylaptopmarket.ui.adaptive.AdaptiveTab("Profile", "Profile", Icons.Filled.Person, store.route is PreviewRoute.Profile, avatarUrl = profileLogo),
    )
    val select: (String) -> Unit = { key ->
        when (key) {
            "Market" -> store.tab(PreviewRoute.Market)
            "Messages" -> store.tab(PreviewRoute.Messages(null))
            "Sell" -> store.tab(PreviewRoute.Sell)
            "Shorts" -> store.tab(PreviewRoute.Videos())
            "Profile" -> store.tab(PreviewRoute.Profile)
        }
    }
    if (rail) com.mylaptopmarket.ui.adaptive.AdaptiveNavigationRail(tabs, select)
    else com.mylaptopmarket.ui.adaptive.AdaptiveBottomNavigation(tabs, select)
}

fun dealerSafeError(raw: String?): String {
    val text = raw?.trim().orEmpty()
    if (text.isBlank()) return "Could not complete that. Check the connection and try again."
    val lower = text.lowercase()
    val technical = listOf("exception", "http", "json", "ktor", "timeout", "failed to", "stack", "null pointer")
    return if (technical.any { it in lower } || text.length > 90) {
        "Could not complete that. Check the connection and try again."
    } else {
        text
    }
}

@Composable
fun EmptyState(title: String, body: String, action: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = PreviewColor.Ink)
        Spacer(Modifier.height(8.dp))
        Text(body, fontSize = 14.sp, color = PreviewColor.Muted)
        Spacer(Modifier.height(16.dp))
        PrimaryButton(action, onClick = onClick)
    }
}

@Composable
fun ErrorState(detail: String = "", onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(PreviewColor.DangerBg)
            .padding(16.dp),
    ) {
        Text("Could not load live stock", fontWeight = FontWeight.Bold, color = PreviewColor.Danger)
        Spacer(Modifier.height(6.dp))
        Text(
            detail.ifBlank { "Check the internet connection and try again." },
            fontSize = 13.sp,
            color = PreviewColor.Ink,
        )
        Spacer(Modifier.height(12.dp))
        PrimaryButton("Try again", onClick = onRetry)
    }
}

@Composable
fun Note(text: String) {
    Text(text, fontSize = 13.sp, color = PreviewColor.Muted, lineHeight = 18.sp)
}

@Composable
fun ArrowRow(title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(PreviewColor.White)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(PreviewColor.BlueSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = PreviewColor.Blue)
        }
        Spacer(Modifier.width(10.dp))
        Text(title, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = PreviewColor.Ink)
        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = PreviewColor.Blue)
    }
}
