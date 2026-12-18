package com.mylaptopmarket.util

fun unreadBadgeLabel(count: Int): String = when {
    count <= 0 -> ""
    count > 99 -> "99+"
    else -> count.toString()
}

fun unitCountLabel(count: Int): String = if (count == 1) "1 unit" else "$count units"

fun relativeTimestamp(raw: String, nowMillis: Long): String {
    val parsed = parseUtcMillis(raw) ?: return raw.trim().replace('T', ' ').take(16)
    val delta = (nowMillis - parsed).coerceAtLeast(0L)
    val minutes = delta / 60_000L
    val hours = minutes / 60L
    val days = hours / 24L
    return when {
        minutes < 1L -> "Just now"
        minutes < 60L -> "${minutes}m ago"
        hours < 24L -> "${hours}h ago"
        days < 7L -> "${days}d ago"
        else -> raw.trim().replace('T', ' ').take(16)
    }
}

private fun parseUtcMillis(raw: String): Long? {
    val text = raw.trim().replace('T', ' ').removeSuffix("Z").substringBefore('+').substringBefore('.')
    if (text.length < 16) return null
    val date = text.take(10)
    val time = text.drop(11).take(8).padEnd(8, '0')
    val year = date.take(4).toIntOrNull() ?: return null
    val month = date.drop(5).take(2).toIntOrNull() ?: return null
    val day = date.drop(8).take(2).toIntOrNull() ?: return null
    val hour = time.take(2).toIntOrNull() ?: return null
    val minute = time.drop(3).take(2).toIntOrNull() ?: return null
    val second = time.drop(6).take(2).toIntOrNull() ?: 0
    if (month !in 1..12 || day !in 1..31) return null
    return utcMillis(year, month, day, hour, minute, second)
}

private fun utcMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int): Long {
    val days = daysBeforeYear(year) + daysBeforeMonth(year, month) + (day - 1)
    return (((days * 24L + hour) * 60L + minute) * 60L + second) * 1000L
}

private fun daysBeforeYear(year: Int): Long {
    val y = year - 1
    return y * 365L + y / 4 - y / 100 + y / 400 - 719162L
}

private fun daysBeforeMonth(year: Int, month: Int): Int {
    val lengths = intArrayOf(0, 31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    var days = 0
    for (index in 1 until month) days += lengths[index]
    if (month > 2 && isLeap(year)) days += 1
    return days
}

private fun isLeap(year: Int): Boolean = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)
