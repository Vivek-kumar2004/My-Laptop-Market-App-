package com.mylaptopmarket.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylaptopmarket.ui.theme.PrimaryBlue
import com.mylaptopmarket.ui.theme.SuccessGreen
import com.mylaptopmarket.ui.theme.TextMuted

private val SuccessSoft = Color(0xFFECFDF3)

fun formatRupee(raw: String?): String {
    val amount = raw?.toDoubleOrNull()
    if (amount == null || amount <= 0.0) return "Call for Price"
    val whole = amount.toLong()
    if (amount != whole.toDouble()) return "₹$raw"
    return "₹${indianDigits(whole)}"
}

fun showsCutPrice(selling: String?, original: String?): Boolean {
    val now = selling?.toDoubleOrNull() ?: return false
    val was = original?.toDoubleOrNull() ?: return false
    return was > now && now > 0.0
}

fun formatStockDate(iso: String): String {
    val parts = iso.take(10).split("-")
    if (parts.size != 3) return ""
    val year = parts[0]
    val month = parts[1].toIntOrNull() ?: return ""
    val day = parts[2].toIntOrNull() ?: return ""
    val names = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val label = names.getOrNull(month - 1) ?: return ""
    return "$day $label $year"
}

private fun indianDigits(value: Long): String {
    val text = value.toString()
    if (text.length <= 3) return text
    val head = text.dropLast(3)
    val tail = text.takeLast(3)
    val grouped = head.reversed().chunked(2).joinToString(",").reversed()
    return "$grouped,$tail"
}

@Composable
fun ListingPrice(
    selling: String?,
    original: String?,
    fontSize: TextUnit = 14.sp,
    color: Color = PrimaryBlue,
    stacked: Boolean = false,
    reserveCutLine: Boolean = false,
    modifier: Modifier = Modifier
) {
    val sellingText = formatRupee(selling)
    if (!showsCutPrice(selling, original) && !(stacked && reserveCutLine)) {
        Text(
            sellingText,
            fontWeight = FontWeight.ExtraBold,
            color = color,
            fontSize = fontSize,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
        )
        return
    }
    val was = @Composable {
        Text(
            formatRupee(original),
            color = TextMuted,
            fontSize = (fontSize.value - 2).sp,
            fontWeight = FontWeight.Medium,
            textDecoration = TextDecoration.LineThrough,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
    val now = @Composable {
        Text(
            sellingText,
            fontWeight = FontWeight.ExtraBold,
            color = color,
            fontSize = fontSize,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
    if (stacked) {
        Column(modifier = modifier) {
            if (showsCutPrice(selling, original)) was() else {
                Text(
                    " ",
                    color = Color.Transparent,
                    fontSize = (fontSize.value - 2).sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
            now()
        }
        return
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        was()
        now()
    }
}

@Composable
fun ListingDate(
    stockDate: String,
    isNew: Boolean,
    modifier: Modifier = Modifier
) {
    val label = formatStockDate(stockDate)
    if (label.isBlank() && !isNew) return
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (isNew) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 36.dp, minHeight = 20.dp)
                    .background(Color(0xFF0B7A32), RoundedCornerShape(99.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "NEW",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
        if (label.isNotBlank()) {
            Text(
                label,
                color = TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}
