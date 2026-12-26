package com.mylaptopmarket.repository

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProductImageUploadGateTest {
    @Test
    fun missingEndpointIsNotRetried() {
        val gate = ProductImageUploadGate()
        assertTrue(gate.shouldAttempt())
        gate.markUnavailable()
        assertFalse(gate.shouldAttempt())
    }

    @Test
    fun availableEndpointStaysEnabled() {
        val gate = ProductImageUploadGate()
        gate.markAvailable()
        assertTrue(gate.shouldAttempt())
    }

    @Test
    fun timedOutProbeStopsFurtherDirectUploads() {
        val gate = ProductImageUploadGate()
        gate.markUnavailable()
        assertFalse(gate.shouldAttempt())
    }
}
