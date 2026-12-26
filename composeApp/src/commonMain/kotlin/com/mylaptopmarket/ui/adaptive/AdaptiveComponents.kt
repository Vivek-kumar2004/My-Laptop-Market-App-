package com.mylaptopmarket.ui.adaptive

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylaptopmarket.designpreview.PreviewColor
import com.mylaptopmarket.ui.theme.MlmTokens
import com.mylaptopmarket.util.unreadBadgeLabel

@Composable
fun AdaptiveScaffold(
    bottomBar: @Composable () -> Unit,
    content: @Composable (androidx.compose.foundation.layout.PaddingValues) -> Unit,
) {
    Scaffold(
        containerColor = PreviewColor.Page,
        bottomBar = bottomBar,
        content = content,
    )
}

@Composable
fun AdaptiveAppBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MlmTokens.Space4, vertical = MlmTokens.Space4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .size(MlmTokens.Target)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Go back", tint = PreviewColor.Ink)
            }
        }
        Text(
            title,
            modifier = Modifier.weight(1f),
            fontWeight = FontWeight.Bold,
            fontSize = MlmTokens.Title,
            color = PreviewColor.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        actions()
    }
}

data class AdaptiveTab(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val selected: Boolean,
    val badge: Int = 0,
    val avatarUrl: String? = null,
)

@Composable
fun AdaptiveBottomNavigation(
    tabs: List<AdaptiveTab>,
    onSelect: (String) -> Unit,
) {
    if (isIosPlatform()) {
        IosAdaptiveTabBar(tabs, onSelect)
    } else {
        NavigationBar(containerColor = PreviewColor.White) {
            tabs.forEach { tab ->
                NavigationBarItem(
                    selected = tab.selected,
                    onClick = {
                        hapticSelect()
                        onSelect(tab.key)
                    },
                    icon = {
                        AdaptiveNotificationBadge(tab.badge) {
                            ProfileTabIcon(tab)
                        }
                    },
                    label = {
                        Text(
                            tab.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 10.sp,
                            fontWeight = if (tab.selected) FontWeight.Bold else FontWeight.Medium,
                            softWrap = false,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PreviewColor.Blue,
                        selectedTextColor = PreviewColor.Blue,
                        indicatorColor = PreviewColor.Blue.copy(alpha = 0.12f),
                        unselectedIconColor = if (tab.key == "Sell") PreviewColor.Blue else PreviewColor.Muted,
                        unselectedTextColor = if (tab.key == "Sell") PreviewColor.Blue else PreviewColor.Muted,
                    ),
                )
            }
        }
    }
}

@Composable
fun AdaptiveNavigationRail(
    tabs: List<AdaptiveTab>,
    onSelect: (String) -> Unit,
) {
    NavigationRail(containerColor = PreviewColor.White) {
        tabs.forEach { tab ->
            NavigationRailItem(
                selected = tab.selected,
                onClick = {
                    hapticSelect()
                    onSelect(tab.key)
                },
                icon = {
                    AdaptiveNotificationBadge(tab.badge) {
                        ProfileTabIcon(tab, size = 24.dp)
                    }
                },
                label = {
                    Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = PreviewColor.Blue,
                    selectedTextColor = PreviewColor.Blue,
                    indicatorColor = PreviewColor.Blue.copy(alpha = 0.12f),
                ),
            )
        }
    }
}

@Composable
expect fun IosAdaptiveTabBar(tabs: List<AdaptiveTab>, onSelect: (String) -> Unit)

@Composable
private fun ProfileTabIcon(tab: AdaptiveTab, size: androidx.compose.ui.unit.Dp = 22.dp) {
    val logo = tab.avatarUrl?.takeIf { isUploadedDealerLogo(it) }
    var failed by remember(logo) { mutableStateOf(false) }
    if (logo == null || failed) {
        Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(size))
        return
    }
    AsyncImage(
        model = logo,
        contentDescription = tab.label,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .then(
                if (tab.selected) {
                    Modifier.border(1.5.dp, PreviewColor.Blue, CircleShape)
                } else {
                    Modifier
                },
            ),
        onError = { failed = true },
    )
}

fun isUploadedDealerLogo(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val lower = url.lowercase()
    return !lower.contains("mylaptoplogo") && !lower.contains("refurbit-logo") && !lower.contains("no-image")
}

@Composable
fun AdaptiveButton(label: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(MlmTokens.Target)
            .clip(RoundedCornerShape(if (isIosPlatform()) MlmTokens.Radius12 else 999.dp))
            .background(if (enabled) PreviewColor.Blue else PreviewColor.Muted)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun AdaptiveSearchBar(
    value: String,
    placeholder: String,
    onChange: (String) -> Unit,
    focusRequester: androidx.compose.ui.focus.FocusRequester? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(MlmTokens.Target)
            .clip(RoundedCornerShape(if (isIosPlatform()) MlmTokens.Radius12 else 24.dp))
            .background(if (isIosPlatform()) PreviewColor.White else Color(0xFFE8EDF2))
            .then(if (isIosPlatform()) Modifier.border(1.dp, PreviewColor.Line, RoundedCornerShape(MlmTokens.Radius12)) else Modifier)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, contentDescription = null, tint = PreviewColor.Muted, modifier = Modifier.size(MlmTokens.IconSm))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                imeAction = androidx.compose.ui.text.input.ImeAction.Search,
            ),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                onSearch = {
                    com.mylaptopmarket.util.hideKeyboard()
                },
            ),
            textStyle = TextStyle(fontSize = MlmTokens.Body, color = PreviewColor.Ink),
            modifier = Modifier
                .weight(1f)
                .padding(start = MlmTokens.Space8)
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
            decorationBox = { inner ->
                if (value.isEmpty()) Text(placeholder, color = PreviewColor.Muted, fontSize = MlmTokens.Body)
                inner()
            },
        )
    }
}

@Composable
fun AdaptiveDialog(title: String, body: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveBottomSheet(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(MlmTokens.Space16), verticalArrangement = Arrangement.spacedBy(MlmTokens.Space12)) {
            content()
        }
    }
}

@Composable
fun AdaptiveTextField(value: String, onChange: (String) -> Unit, placeholder: String) {
    AdaptiveSearchBar(value, placeholder, onChange)
}

@Composable
fun AdaptiveSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Switch(checked = checked, onCheckedChange = onCheckedChange)
}

@Composable
fun AdaptiveLoadingIndicator() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = PreviewColor.Blue)
    }
}

@Composable
fun AdaptiveDatePicker(label: String, onClick: () -> Unit) {
    AdaptiveButton(label, onClick = onClick)
}

@Composable
fun AdaptiveContextMenu(label: String, onClick: () -> Unit) {
    Text(label, color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onClick))
}

@Composable
fun AdaptiveNotificationBadge(count: Int, content: @Composable () -> Unit) {
    val label = unreadBadgeLabel(count)
    if (label.isBlank()) {
        content()
    } else {
        BadgedBox(badge = { Badge(containerColor = PreviewColor.Danger) { Text(label, color = Color.White) } }) {
            content()
        }
    }
}

@Composable
fun AdaptiveProductCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(MlmTokens.Radius16))
            .background(PreviewColor.White)
            .border(1.dp, PreviewColor.Line, RoundedCornerShape(MlmTokens.Radius16))
            .padding(MlmTokens.Space12),
    ) {
        content()
    }
}

fun adaptivePageDuration(): Int = if (prefersReducedMotion()) 0 else MlmTokens.MotionTab
