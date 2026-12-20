package com.mylaptopmarket.util

class ListingSubmitGuard {
    private var busy = false

    fun tryStart(): Boolean {
        if (busy) return false
        busy = true
        return true
    }

    fun finish() {
        busy = false
    }
}

fun newListingRequestId(): String =
    "${currentTimeMillis()}-${(100000..999999).random()}"

fun keyboardInsetPasses(
    composeImePadding: Boolean,
    nativeFocusPan: Boolean,
    extraSafeArea: Boolean,
): Int {
    var passes = 0
    if (composeImePadding) passes += 1
    if (nativeFocusPan) passes += 1
    if (extraSafeArea) passes += 1
    return passes
}
