package com.mylaptopmarket.util

import kotlin.test.Test
import kotlin.test.assertEquals

class NotificationFormatTest {
    @Test
    fun unreadBadgeHidesZeroAndCapsAt99() {
        assertEquals("", unreadBadgeLabel(0))
        assertEquals("4", unreadBadgeLabel(4))
        assertEquals("99+", unreadBadgeLabel(100))
    }

    @Test
    fun unitLabelUsesSingularAndPlural() {
        assertEquals("1 unit", unitCountLabel(1))
        assertEquals("2 units", unitCountLabel(2))
    }

    @Test
    fun relativeTimestampUsesMinutesAndHours() {
        val now = 1_735_689_600_000L // 2025-01-01 00:00:00 UTC
        assertEquals("Just now", relativeTimestamp("2025-01-01T00:00:20Z", now + 20_000L))
        assertEquals("5m ago", relativeTimestamp("2025-01-01T00:00:00Z", now + 5 * 60_000L))
        assertEquals("2h ago", relativeTimestamp("2025-01-01T00:00:00Z", now + 2 * 60 * 60_000L))
    }
}
