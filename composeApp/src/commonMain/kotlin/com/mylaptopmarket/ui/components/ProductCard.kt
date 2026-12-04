package com.mylaptopmarket.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mylaptopmarket.model.Product
import com.mylaptopmarket.model.StockStatus
import com.mylaptopmarket.model.coverImageUrl
import com.mylaptopmarket.network.SessionManager
import com.mylaptopmarket.ui.theme.CardBorder
import com.mylaptopmarket.ui.theme.PrimaryBlue
import com.mylaptopmarket.ui.theme.PrimaryLight
import com.mylaptopmarket.ui.theme.SuccessGreen
import com.mylaptopmarket.ui.theme.SuccessGreenLight
import com.mylaptopmarket.ui.theme.SurfaceHover
import com.mylaptopmarket.ui.theme.SurfaceWhite
import com.mylaptopmarket.ui.theme.TextMuted
import com.mylaptopmarket.ui.theme.TextPrimary
import com.mylaptopmarket.ui.theme.TextSecondary

@Composable
fun ProductCard(
    product: Product,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val session by SessionManager.currentSession.collectAsState()
    val showVendorDetails = session != null

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 2.dp
    ) {
        Column {
            ProductImage(product)
            Column(modifier = Modifier.padding(12.dp)) {
                val category = product.category
                if (!category.isNullOrBlank()) {
                    Text(
                        text = category,
                        color = PrimaryBlue,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(PrimaryLight)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                }
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = ProductCardMetrics.TitleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )
                Spacer(Modifier.height(6.dp))
                PriceAndStock(product)
                if (product.stockDate.isNotBlank() || product.isNewLot) {
                    Spacer(Modifier.height(6.dp))
                    ListingDate(product.stockDate, product.isNewLot)
                }
                if (showVendorDetails) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Storefront,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = product.providerName,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        if (product.shopTrusted) {
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.Default.Verified,
                                contentDescription = "Verified",
                                tint = PrimaryBlue,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductImage(product: Product) {
    val imageUrl = product.coverImageUrl()
    var failed by remember(imageUrl) { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ProductCardMetrics.ImageAspectRatio)
            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            .background(SurfaceHover),
        contentAlignment = Alignment.Center
    ) {
        if (imageUrl != null && !failed) {
            AsyncImage(
                model = imageUrl,
                contentDescription = product.name,
                contentScale = ContentScale.Fit,
                alignment = Alignment.Center,
                modifier = Modifier.fillMaxSize(),
                onError = { failed = true }
            )
        } else {
            Icon(
                Icons.Default.Laptop,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

@Composable
private fun PriceAndStock(product: Product) {
    val gap = 6.dp
    Layout(
        modifier = Modifier.fillMaxWidth(),
        content = {
            ListingPrice(
                selling = product.price,
                original = product.originalPrice,
                stacked = true
            )
            StockBadge(status = product.stockStatus)
        }
    ) { measurables, constraints ->
        val gapPx = gap.roundToPx()
        val priceMeasurable = measurables[0]
        val badgeMeasurable = measurables[1]
        if (constraints.maxWidth == Constraints.Infinity) {
            val loose = Constraints(maxHeight = constraints.maxHeight)
            val price = priceMeasurable.measure(loose)
            val badge = badgeMeasurable.measure(loose)
            val height = maxOf(price.height, badge.height)
            return@Layout layout(price.width + gapPx + badge.width, height) {
                price.placeRelative(0, (height - price.height) / 2)
                badge.placeRelative(price.width + gapPx, (height - badge.height) / 2)
            }
        }
        val rowWidth = constraints.maxWidth
        val priceNatural = priceMeasurable.maxIntrinsicWidth(constraints.maxHeight)
        val badgeNatural = badgeMeasurable.maxIntrinsicWidth(constraints.maxHeight)
        val stacked = priceAndStockStacked(rowWidth, priceNatural, badgeNatural, gapPx)
        val price = priceMeasurable.measure(
            Constraints(
                maxWidth = priceMaxWidth(rowWidth, priceNatural, badgeNatural, gapPx),
                maxHeight = constraints.maxHeight
            )
        )
        val badge = badgeMeasurable.measure(
            Constraints(
                maxWidth = stockBadgeMaxWidth(rowWidth, priceNatural, badgeNatural, gapPx),
                maxHeight = constraints.maxHeight
            )
        )
        if (stacked) {
            val height = price.height + gapPx + badge.height
            layout(rowWidth, height) {
                price.placeRelative(0, 0)
                badge.placeRelative(0, price.height + gapPx)
            }
        } else {
            val height = maxOf(price.height, badge.height)
            layout(rowWidth, height) {
                price.placeRelative(0, (height - price.height) / 2)
                badge.placeRelative(
                    (rowWidth - badge.width).coerceAtLeast(0),
                    (height - badge.height) / 2
                )
            }
        }
    }
}

@Composable
private fun StockBadge(status: StockStatus) {
    val inStock = status == StockStatus.AVAILABLE
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (inStock) SuccessGreenLight else SurfaceHover)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (inStock) SuccessGreen else TextMuted)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = stockStatusLabel(status),
            fontSize = 10.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (inStock) SuccessGreen else TextMuted,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
