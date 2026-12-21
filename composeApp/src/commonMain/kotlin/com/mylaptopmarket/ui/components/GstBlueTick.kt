package com.mylaptopmarket.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val TickBlue = Color(0xFF0095F6)

@Composable
fun OfficialBlueTick(modifier: Modifier = Modifier, size: Dp = 16.dp) {
    GstBlueTick(
        modifier = modifier,
        size = size,
        description = "Official verified",
        dialogTitle = "Official Account",
        dialogBody = "This is the official My Laptop Market account.",
    )
}

@Composable
fun GstBlueTick(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    description: String = "GST verified",
    dialogTitle: String = "GST Verified",
    dialogBody: String = "This business has an active GST registration.",
) {
    var open by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(size)
            .clickable { open = true },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val spikes = 12
            val outer = this.size.minDimension / 2f
            val inner = outer * 0.84f
            val path = Path()
            for (index in 0 until spikes) {
                val angle = (PI * 2.0 * index / spikes) - PI / 2.0
                val x = center.x + (outer * cos(angle)).toFloat()
                val y = center.y + (outer * sin(angle)).toFloat()
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                val mid = angle + PI / spikes
                path.lineTo(center.x + (inner * cos(mid)).toFloat(), center.y + (inner * sin(mid)).toFloat())
            }
            path.close()
            drawPath(path, TickBlue)
        }
        Icon(
            Icons.Filled.Check,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.size(size * 0.62f),
        )
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(dialogTitle) },
            text = { Text(dialogBody) },
            confirmButton = { TextButton(onClick = { open = false }) { Text("OK") } },
        )
    }
}

private val months = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)

fun formatRegistryDate(raw: String): String {
    val day = raw.trim().take(10)
    val parts = day.split("-")
    if (parts.size != 3) return raw.trim()
    val year = parts[0]
    val month = parts[1].toIntOrNull() ?: return raw.trim()
    val date = parts[2].toIntOrNull() ?: return raw.trim()
    if (month !in 1..12 || year.length != 4) return raw.trim()
    return "$date ${months[month - 1]} $year"
}
