package com.mylaptopmarket.util

fun unreadBadgeLabel(count: Int): String = when {
    count <= 0 -> ""
    count > 99 -> "99+"
    else -> count.toString()
}

fun unitCountLabel(count: Int): String = if (count == 1) "1 unit" else "$count units"
