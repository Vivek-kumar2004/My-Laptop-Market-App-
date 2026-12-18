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
import androidx.compose.foundation.layout.height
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
import mylaptopmarket.composeapp.generated.resources.Res
import mylaptopmarket.composeapp.generated.resources.app_icon
import org.jetbrains.compose.resources.painterResource
import coil3.compose.AsyncImage
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object PreviewColor {
    val Page = Color(0xFFF5F8FC)
    val Blue = Color(0xFF0767D8)
    val BlueDeep = Color(0xFF17499C)
    val BlueSoft = Color(0xFFEDF3FF)
    val Ink = Color(0xFF172033)
    val Muted = Color(0xFF687786)
    val Line = Color(0xFFE0E6E9)
    val AmberBg = Color(0xFFFFF4E5)
    val Amber = Color(0xFF9A5B00)
    val Green = Color(0xFF0F8A4B)
    val White = Color.White
    val Danger = Color(0xFFB42318)
    val DangerBg = Color(0xFFFFF1F0)
}

fun PreviewStore.t(english: String, hindi: String): String = if (this.hindi) hindi else english

@Composable
fun LogoMark() {
    Image(
        painter = painterResource(Res.drawable.app_icon),
        contentDescription = "My Laptop Market",
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(36.dp),
    )
}

@Composable
fun AppHeader(store: PreviewStore, savedAction: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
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
                fontSize = 15.sp,
                color = PreviewColor.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        HeaderIcon(Icons.Outlined.FavoriteBorder, "Saved lots") { store.tab(PreviewRoute.Saved) }
        Spacer(Modifier.width(4.dp))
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
                .background(Color.White)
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
        Icon(icon, contentDescription = label, tint = PreviewColor.Ink)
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
                .size(44.dp)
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
fun SearchField(value: String, placeholder: String, onChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFFE8EDF2))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, contentDescription = null, tint = PreviewColor.Muted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        androidx.compose.foundation.text.BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = PreviewColor.Ink),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(placeholder, color = PreviewColor.Muted, fontSize = 14.sp)
                }
                inner()
            },
        )
    }
}

@Composable
fun PrimaryButton(label: String, modifier: Modifier = Modifier, compact: Boolean = false, onClick: () -> Unit) {
    val height = if (compact) 40.dp else 50.dp
    Box(
        modifier = modifier
            .fillMaxWidth()
            .requiredHeight(height)
            .clip(RoundedCornerShape(height / 2))
            .background(PreviewColor.Blue)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = if (compact) 14.sp else 15.sp)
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
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) PreviewColor.Blue else Color.White)
            .border(1.dp, if (selected) PreviewColor.Blue else PreviewColor.Line, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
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
fun LotGallery(lot: Lot, modifier: Modifier = Modifier, onPlay: (() -> Unit)? = null) {
    val photos = lot.imageUrls.ifEmpty { listOfNotNull(lot.imageUrl.takeIf { it.isNotBlank() }) }
    if (photos.isEmpty()) {
        LotPhoto(lot, modifier, onPlay)
        return
    }
    val pagerState = rememberPagerState(pageCount = { photos.size })
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFE7EEF6))) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            AsyncImage(
                model = photos[page],
                contentDescription = lot.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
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
        var failed by remember { mutableStateOf(false) }
        var loading by remember { mutableStateOf(true) }
        if (failed) {
            LaptopArt(lot.brand, Modifier.fillMaxSize(), onPlay)
        } else {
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

val LotCardHeight = 288.dp

@Composable
fun LotCard(store: PreviewStore, lot: Lot, modifier: Modifier = Modifier) {
    val dealer = store.dealer(lot.dealerId)
    val saved = lot.id in store.saved
    Column(
        modifier = modifier
            .height(LotCardHeight)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE6ECF0), RoundedCornerShape(16.dp))
            .clickable { store.open(PreviewRoute.LotDetail(lot.id)) }
            .padding(12.dp),
    ) {
        Box {
            LotPhoto(lot, Modifier.fillMaxWidth().height(108.dp))
            Icon(
                if (saved) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = "Save",
                tint = if (saved) PreviewColor.Danger else PreviewColor.Muted,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clickable {
                        store.saved = if (saved) store.saved - lot.id else store.saved + lot.id
                        store.show(if (saved) "Removed from saved" else "Saved for later")
                    },
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(18.dp), contentAlignment = Alignment.CenterStart) {
            if (lot.stockDate.isNotBlank() || lot.isNewLot) {
                ListingDate(lot.stockDate, lot.isNewLot)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            lot.name,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            color = PreviewColor.Ink,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(rupee(lot.price), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PreviewColor.Ink, maxLines = 1)
            if (lot.units > 0) {
                Text(unitCountLabel(lot.units), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = PreviewColor.Blue, maxLines = 1)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { store.open(PreviewRoute.DealerProfile(dealer.id)) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DealerLogo(dealer)
            Spacer(Modifier.width(6.dp))
            Text(
                dealer.name,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = PreviewColor.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (dealer.verified) {
                Spacer(Modifier.width(4.dp))
                VerifiedBadge()
            }
        }
    }
}

@Composable
private fun VerifiedBadge() {
    Box(
        modifier = Modifier
            .size(15.dp)
            .clip(CircleShape)
            .background(Color(0xFF0095F6)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Filled.Check,
            contentDescription = "Verified",
            tint = Color.White,
            modifier = Modifier.size(10.dp),
        )
    }
}

@Composable
fun DealerLogo(dealer: Dealer, size: Dp = 22.dp) {
    var failed by remember(dealer.logoUrl) { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(PreviewColor.BlueSoft),
        contentAlignment = Alignment.Center,
    ) {
        if (dealer.logoUrl.isNotBlank() && !failed) {
            AsyncImage(
                model = dealer.logoUrl,
                contentDescription = "${dealer.name} logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onError = { failed = true },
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
fun BottomNav(store: PreviewStore) {
    val items = listOf(
        Triple("Market", store.t("Market", "मार्केट"), Icons.Filled.ShoppingBag),
        Triple("Messages", store.t("Messages", "संदेश"), Icons.Outlined.ChatBubbleOutline),
        Triple("Sell", "Sell", Icons.Filled.Add),
        Triple("Shorts", store.t("Shorts", "शॉर्ट्स"), Icons.Filled.PlayArrow),
        Triple("Profile", "Profile", Icons.Filled.Person),
    )
    NavigationBar(containerColor = Color.White) {
        items.forEach { (key, label, icon) ->
            val selected = when (key) {
                "Market" -> store.route is PreviewRoute.Market || store.route is PreviewRoute.Saved
                "Messages" -> store.route is PreviewRoute.Messages && store.stack.size == 1
                "Shorts" -> store.route is PreviewRoute.Videos
                "Profile" -> store.route is PreviewRoute.Profile
                else -> false
            }
            NavigationBarItem(
                selected = selected,
                onClick = {
                    when (key) {
                        "Market" -> store.tab(PreviewRoute.Market)
                        "Messages" -> store.tab(PreviewRoute.Messages(null))
                        "Sell" -> store.open(PreviewRoute.Sell)
                        "Shorts" -> store.tab(PreviewRoute.Videos())
                        "Profile" -> store.tab(PreviewRoute.Profile)
                    }
                },
                icon = {
                    val badge = unreadBadgeLabel(store.unreadMessages)
                    if (key == "Messages" && badge.isNotBlank()) {
                        BadgedBox(badge = { Badge(containerColor = PreviewColor.Danger) { Text(badge, color = Color.White) } }) {
                            Icon(icon, contentDescription = label)
                        }
                    } else {
                        Icon(icon, contentDescription = label)
                    }
                },
                label = {
                    Text(
                        label,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PreviewColor.Blue,
                    selectedTextColor = PreviewColor.Blue,
                    indicatorColor = PreviewColor.Blue.copy(alpha = 0.12f),
                    unselectedIconColor = if (key == "Sell") PreviewColor.Blue else PreviewColor.Muted,
                    unselectedTextColor = if (key == "Sell") PreviewColor.Blue else PreviewColor.Muted,
                ),
            )
        }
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
            .background(Color.White)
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
