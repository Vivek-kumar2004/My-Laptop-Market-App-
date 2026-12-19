package com.mylaptopmarket.ui.adaptive

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mylaptopmarket.designpreview.PreviewColor

/**
 * iOS tab bar.
 *
 * A standalone UITabBar hosted in Compose UIKitView laid out incorrectly on
 * iOS 26/27: item titles drew on top of the icons, and the dealer photo
 * overflowed the Profile slot. This bar keeps the required destinations,
 * icon-above-label order, badges, and home-indicator clearance.
 */
@Composable
actual fun IosAdaptiveTabBar(tabs: List<AdaptiveTab>, onSelect: (String) -> Unit) {
    val reduceTransparency = prefersReducedTransparency()
    val barColor = if (reduceTransparency) PreviewColor.White else PreviewColor.White.copy(alpha = 0.96f)
    Column(
        Modifier
            .fillMaxWidth()
            .background(barColor)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(PreviewColor.Line),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                val selected = tab.selected
                val tint = if (selected) PreviewColor.Blue else PreviewColor.Muted
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable {
                            hapticSelect()
                            onSelect(tab.key)
                        }
                        .semantics {
                            role = Role.Tab
                            contentDescription = tab.label
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    BadgedBox(
                        badge = {
                            if (tab.badge > 0) {
                                Badge { Text(if (tab.badge > 99) "99+" else tab.badge.toString()) }
                            }
                        },
                    ) {
                        TabGlyph(tab, selected, tint)
                    }
                    Text(
                        tab.label,
                        color = tint,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TabGlyph(tab: AdaptiveTab, selected: Boolean, tint: Color) {
    val logo = tab.avatarUrl?.takeIf { isUploadedDealerLogo(it) }
    if (tab.key == "Profile" && logo != null) {
        AsyncImage(
            model = logo,
            contentDescription = tab.label,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(25.dp)
                .clip(CircleShape)
                .then(
                    if (selected) Modifier.border(1.5.dp, PreviewColor.Blue, CircleShape)
                    else Modifier.border(1.dp, Color(0xFFD5DEE8), CircleShape),
                ),
        )
        return
    }
    Icon(
        imageVector = tab.icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(24.dp),
    )
}
