package com.mylaptopmarket.util

import platform.Foundation.NSUserDefaults

private const val KEY_SESSION = "vendor_session"
private const val KEY_ADMIN_SESSION = "admin_session"
private const val KEY_WISHLIST = "wishlist"
private const val KEY_SEEN_ANNOUNCEMENT = "seen_announcement"
private const val KEY_VENDOR_TUTORIAL = "vendor_flow_tour_seen"
private const val KEY_APP_LANGUAGE = "app_language"
private const val KEY_SAVED_LOTS = "saved_lots"
private const val KEY_APP_UPDATE_REMINDER = "app_update_reminder"

internal actual fun readSessionJson(): String? =
    NSUserDefaults.standardUserDefaults.stringForKey(KEY_SESSION)

internal actual fun writeSessionJson(json: String?) {
    val defaults = NSUserDefaults.standardUserDefaults
    if (json.isNullOrBlank()) {
        defaults.removeObjectForKey(KEY_SESSION)
    } else {
        defaults.setObject(json, forKey = KEY_SESSION)
    }
}

internal actual fun readAdminSessionJson(): String? =
    NSUserDefaults.standardUserDefaults.stringForKey(KEY_ADMIN_SESSION)

internal actual fun writeAdminSessionJson(json: String?) {
    val defaults = NSUserDefaults.standardUserDefaults
    if (json.isNullOrBlank()) {
        defaults.removeObjectForKey(KEY_ADMIN_SESSION)
    } else {
        defaults.setObject(json, forKey = KEY_ADMIN_SESSION)
    }
}

internal actual fun readWishlistJson(): String? =
    NSUserDefaults.standardUserDefaults.stringForKey(KEY_WISHLIST)

internal actual fun writeWishlistJson(json: String?) {
    val defaults = NSUserDefaults.standardUserDefaults
    if (json.isNullOrBlank()) {
        defaults.removeObjectForKey(KEY_WISHLIST)
    } else {
        defaults.setObject(json, forKey = KEY_WISHLIST)
    }
}

internal actual fun readVendorTutorialSeen(): Boolean =
    NSUserDefaults.standardUserDefaults.boolForKey(KEY_VENDOR_TUTORIAL)

internal actual fun writeVendorTutorialSeen(seen: Boolean) {
    NSUserDefaults.standardUserDefaults.setBool(seen, forKey = KEY_VENDOR_TUTORIAL)
}

internal actual fun readSeenAnnouncement(): String? =
    NSUserDefaults.standardUserDefaults.stringForKey(KEY_SEEN_ANNOUNCEMENT)

internal actual fun readAppLanguage(): String? =
    NSUserDefaults.standardUserDefaults.stringForKey(KEY_APP_LANGUAGE)

internal actual fun writeAppLanguage(language: String) {
    NSUserDefaults.standardUserDefaults.setObject(language, forKey = KEY_APP_LANGUAGE)
}

internal actual fun readSavedLotsJson(): String? =
    NSUserDefaults.standardUserDefaults.stringForKey(KEY_SAVED_LOTS)

internal actual fun writeSavedLotsJson(json: String?) {
    val defaults = NSUserDefaults.standardUserDefaults
    if (json.isNullOrBlank()) {
        defaults.removeObjectForKey(KEY_SAVED_LOTS)
    } else {
        defaults.setObject(json, forKey = KEY_SAVED_LOTS)
    }
}

internal actual fun readAppUpdateReminder(): String? =
    NSUserDefaults.standardUserDefaults.stringForKey(KEY_APP_UPDATE_REMINDER)

internal actual fun writeAppUpdateReminder(value: String?) {
    val defaults = NSUserDefaults.standardUserDefaults
    if (value.isNullOrBlank()) {
        defaults.removeObjectForKey(KEY_APP_UPDATE_REMINDER)
    } else {
        defaults.setObject(value, forKey = KEY_APP_UPDATE_REMINDER)
    }
}

internal actual fun writeSeenAnnouncement(message: String?) {
    val defaults = NSUserDefaults.standardUserDefaults
    if (message.isNullOrBlank()) {
        defaults.removeObjectForKey(KEY_SEEN_ANNOUNCEMENT)
    } else {
        defaults.setObject(message, forKey = KEY_SEEN_ANNOUNCEMENT)
    }
}
