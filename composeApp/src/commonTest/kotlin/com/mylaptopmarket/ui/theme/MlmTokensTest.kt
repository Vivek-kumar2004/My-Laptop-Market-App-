package com.mylaptopmarket.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals

class MlmTokensTest {
    @Test
    fun brandAndSpacingMatchTheDesignSystem() {
        assertEquals(0xFF0767D8, MlmTokens.Brand.value.toLong() ushr 32)
        assertEquals(4f, MlmTokens.Space4.value)
        assertEquals(8f, MlmTokens.Space8.value)
        assertEquals(12f, MlmTokens.Space12.value)
        assertEquals(16f, MlmTokens.Space16.value)
        assertEquals(48f, MlmTokens.Target.value)
    }
}

class DealerSafeErrorTest {
    @Test
    fun hidesTechnicalFailuresFromDealers() {
        assertEquals(
            "Could not complete that. Check the connection and try again.",
            com.mylaptopmarket.designpreview.dealerSafeError("HttpRequestTimeoutException: timeout"),
        )
        assertEquals("Log in to continue", com.mylaptopmarket.designpreview.dealerSafeError("Log in to continue"))
    }
}
