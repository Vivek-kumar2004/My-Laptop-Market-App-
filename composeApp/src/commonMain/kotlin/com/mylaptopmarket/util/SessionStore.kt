package com.mylaptopmarket.util

internal expect fun readSessionJson(): String?

internal expect fun writeSessionJson(json: String?)

internal expect fun readAdminSessionJson(): String?

internal expect fun writeAdminSessionJson(json: String?)

internal expect fun readWishlistJson(): String?

internal expect fun writeWishlistJson(json: String?)

internal expect fun readSeenAnnouncement(): String?

internal expect fun writeSeenAnnouncement(message: String?)

internal expect fun readVendorTutorialSeen(): Boolean

internal expect fun writeVendorTutorialSeen(seen: Boolean)

internal expect fun readAppLanguage(): String?

internal expect fun writeAppLanguage(language: String)

internal expect fun readSavedLotsJson(): String?

internal expect fun writeSavedLotsJson(json: String?)

internal expect fun readAppUpdateReminder(): String?

internal expect fun writeAppUpdateReminder(value: String?)

fun savedAppLanguage(): String = readAppLanguage().orEmpty().ifBlank { "en" }

fun persistAppLanguage(language: String) = writeAppLanguage(if (language.startsWith("hi")) "hi" else "en")

fun seenAnnouncement(): String = readSeenAnnouncement().orEmpty()

fun markAnnouncementSeen(message: String) = writeSeenAnnouncement(message)

fun vendorTutorialSeen(): Boolean = readVendorTutorialSeen()

fun markVendorTutorialSeen() = writeVendorTutorialSeen(true)
