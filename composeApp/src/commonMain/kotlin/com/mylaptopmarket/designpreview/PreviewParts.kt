package com.mylaptopmarket.designpreview

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.mylaptopmarket.network.SessionManager
import com.mylaptopmarket.ui.components.ListingDate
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
        HeaderIcon(Icons.Outlined.Menu, "Menu") { store.menuOpen = true }
        Spacer(Modifier.width(4.dp))
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable { store.tab(PreviewRoute.Home) },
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
        if (savedAction) {
            HeaderIcon(Icons.Outlined.FavoriteBorder, "Saved lots") { store.tab(PreviewRoute.Saved) }
            Spacer(Modifier.width(8.dp))
        } else {
            Box(
                modifier = Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { store.hindi = !store.hindi }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("EN / हिंदी", fontSize = 10.sp, color = PreviewColor.Muted)
                    Text(if (store.hindi) "हिंदी" else "English", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = PreviewColor.BlueDeep)
                }
            }
            Spacer(Modifier.width(8.dp))
        }
        HeaderIcon(Icons.Outlined.Notifications, "Notifications") { store.open(PreviewRoute.Notifications) }
    }
}

@Composable
fun AppMenu(store: PreviewStore) {
    val dismiss = remember { MutableInteractionSource() }
    val panel = remember { MutableInteractionSource() }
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
            MenuRow(Icons.Outlined.Email, "Message") { store.openFromMenu(PreviewRoute.Messages(null)) }
            MenuRow(Icons.Outlined.ShoppingBag, "My stock") { store.openFromMenu(PreviewRoute.MyStock) }
            MenuRow(Icons.Outlined.List, "Requirement") { store.openFromMenu(PreviewRoute.Requirements) }
            MenuRow(Icons.Outlined.CheckCircle, "Partner Verification") { store.openFromMenu(PreviewRoute.PartnerVerification) }
            MenuRow(Icons.Outlined.Favorite, "Fav dealer") { store.openFromMenu(PreviewRoute.FavDealers) }
            Spacer(Modifier.weight(1f))
            if (session != null) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(PreviewColor.Line))
                MenuRow(
                    Icons.AutoMirrored.Outlined.Logout,
                    "Log out",
                    tint = PreviewColor.Danger,
                    labelColor = PreviewColor.Danger,
                ) {
                    SessionManager.logout()
                    store.menuOpen = false
                    store.tab(PreviewRoute.Home)
                    store.show("Logged out")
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
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = labelColor)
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
fun PrimaryButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .requiredHeight(50.dp)
            .clip(RoundedCornerShape(25.dp))
            .background(PreviewColor.Blue)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

@Composable
fun WhatsAppButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(25.dp))
            .background(Color(0xFF25D366))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

@Composable
fun OutlineButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .requiredHeight(50.dp)
            .clip(RoundedCornerShape(25.dp))
            .background(PreviewColor.BlueSoft)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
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
fun LotPhoto(lot: Lot, modifier: Modifier = Modifier, onPlay: (() -> Unit)? = null) {
    if (lot.imageUrl.isBlank()) {
        LaptopArt(lot.brand, modifier, onPlay)
        return
    }
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFE7EEF6))) {
        AsyncImage(
            model = lot.imageUrl,
            contentDescription = lot.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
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
fun LotCard(store: PreviewStore, lot: Lot, modifier: Modifier = Modifier) {
    val dealer = store.dealer(lot.dealerId)
    val saved = lot.id in store.saved
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE6ECF0), RoundedCornerShape(16.dp))
            .clickable { store.open(PreviewRoute.LotDetail(lot.id)) }
            .padding(10.dp),
    ) {
        Box {
            LotPhoto(lot, Modifier.fillMaxWidth().height(96.dp))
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
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(20.dp), contentAlignment = Alignment.CenterStart) {
            if (lot.stockDate.isNotBlank() || lot.isNewLot) {
                ListingDate(lot.stockDate, lot.isNewLot)
            }
        }
        Text(
            lot.name.ifBlank { " " },
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = PreviewColor.Ink,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            listOf(lot.cpu, lot.generation).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { lot.category.ifBlank { " " } },
            fontSize = 12.sp,
            color = PreviewColor.Muted,
            minLines = 1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val memory = listOf(lot.ram, lot.storage).filter { it.isNotBlank() }.joinToString(" · ")
        Text(
            memory.ifBlank { " " },
            fontSize = 12.sp,
            color = if (memory.isBlank()) Color.Transparent else PreviewColor.Muted,
            minLines = 1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(24.dp), contentAlignment = Alignment.CenterStart) {
            if (lot.gradeA > 0 || lot.gradeB > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GradeChip("A: ${lot.gradeA}", amber = false)
                    GradeChip("B: ${lot.gradeB}", amber = true)
                }
            } else if (lot.category.isNotBlank()) {
                GradeChip(lot.category, amber = false)
            }
        }
        Text("${lot.units} units", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = PreviewColor.Blue, maxLines = 1)
        Text(rupee(lot.price), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = PreviewColor.Ink, maxLines = 1)
        Text("/unit", fontSize = 11.sp, color = PreviewColor.Muted, maxLines = 1)
        Text("${rupee(lot.price * lot.units)} total", fontSize = 11.sp, color = PreviewColor.Muted, maxLines = 1)
        Text(
            lot.city.ifBlank { " " },
            fontSize = 12.sp,
            color = PreviewColor.Muted,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            dealer.name.ifBlank { " " },
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = PreviewColor.Ink,
            minLines = 1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clickable { store.open(PreviewRoute.DealerProfile(dealer.id)) },
        )
        Text(
            "Verified",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (dealer.verified) PreviewColor.Blue else Color.Transparent,
            maxLines = 1,
        )
        Spacer(Modifier.height(8.dp))
        PrimaryButton("Make Offer") { store.open(PreviewRoute.MakeOffer(lot.id)) }
        Spacer(Modifier.height(6.dp))
        OutlineButton("View Lot") { store.open(PreviewRoute.LotDetail(lot.id)) }
    }
}

@Composable
fun BottomNav(modifier: Modifier = Modifier, store: PreviewStore) {
    val items = listOf(
        Triple("Home", store.t("Home", "होम"), Icons.Outlined.GridView),
        Triple("Market", store.t("Market", "मार्केट"), Icons.Outlined.ShoppingBag),
        Triple("Sell", "Sell", Icons.Outlined.Add),
        Triple("Videos", store.t("Videos", "वीडियो"), Icons.Outlined.PlayArrow),
        Triple("Profile", "Profile", Icons.Outlined.Person),
    )
    val glass = RoundedCornerShape(32.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .shadow(18.dp, glass, ambientColor = Color(0x24101828), spotColor = Color(0x33101828))
            .clip(glass)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.62f),
                        Color.White.copy(alpha = 0.32f),
                    ),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.98f),
                        Color.White.copy(alpha = 0.28f),
                    ),
                ),
                shape = glass,
            ),
    ) {
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.55f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { (key, label, icon) ->
            val selected = when (key) {
                "Home" -> store.route is PreviewRoute.Home
                "Market" -> store.route is PreviewRoute.Market || store.route is PreviewRoute.Saved
                "Videos" -> store.route is PreviewRoute.Videos
                "Profile" -> store.route is PreviewRoute.Profile
                else -> false
            }
            val press = remember(key) { MutableInteractionSource() }
            val pressed by press.collectIsPressedAsState()
            val pill by animateColorAsState(
                targetValue = if (selected && key != "Sell") Color.White.copy(alpha = 0.72f) else Color.Transparent,
                label = "tabPill",
            )
            val scale by animateFloatAsState(
                targetValue = when {
                    pressed -> 0.86f
                    selected || key == "Sell" -> 1.08f
                    else -> 1f
                },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
                label = "tabScale",
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(RoundedCornerShape(22.dp))
                    .background(pill)
                    .clickable(interactionSource = press, indication = null) {
                        when (key) {
                            "Home" -> store.tab(PreviewRoute.Home)
                            "Market" -> store.tab(PreviewRoute.Market)
                            "Sell" -> store.open(PreviewRoute.Sell)
                            "Videos" -> store.tab(PreviewRoute.Videos())
                            "Profile" -> store.open(PreviewRoute.Profile)
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (key == "Sell") {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .shadow(8.dp, CircleShape, ambientColor = PreviewColor.Blue.copy(alpha = 0.35f), spotColor = PreviewColor.Blue.copy(alpha = 0.45f))
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF4C8DFF), PreviewColor.Blue),
                                ),
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                } else {
                    Icon(
                        icon,
                        contentDescription = label,
                        tint = if (selected) PreviewColor.Blue else PreviewColor.Muted,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    label,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected || key == "Sell") PreviewColor.Blue else PreviewColor.Muted,
                )
            }
        }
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
