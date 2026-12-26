package com.mylaptopmarket.repository

class ProductImageUploadGate {
    private var available: Boolean? = null

    fun shouldAttempt(): Boolean = available != false

    fun markAvailable() {
        available = true
    }

    fun markUnavailable() {
        available = false
    }
}

internal val sharedProductImageUploadGate = ProductImageUploadGate()
