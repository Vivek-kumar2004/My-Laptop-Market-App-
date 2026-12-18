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
}
