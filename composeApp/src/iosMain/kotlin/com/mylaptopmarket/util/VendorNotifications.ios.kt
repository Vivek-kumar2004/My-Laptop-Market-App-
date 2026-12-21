package com.mylaptopmarket.util

import com.mylaptopmarket.repository.Conversation
import platform.Foundation.NSUserDefaults
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter

private const val KEY_BASELINE = "mlm_msg_baseline"
private const val KEY_UNREAD_PREFIX = "mlm_unread_"

actual fun ensureVendorNotifications(vendorId: Int?) = Unit

actual suspend fun alertIncomingMessages(conversations: List<Conversation>) {
    val defaults = NSUserDefaults.standardUserDefaults
    val hasBaseline = defaults.stringForKey(KEY_BASELINE) == "1"
    conversations.forEach { conversation ->
        val key = KEY_UNREAD_PREFIX + conversation.contact_id
        val previous = defaults.stringForKey(key)?.toIntOrNull() ?: 0
        val incoming = conversation.unread_count
        val isNew = hasBaseline && incoming > previous
        if (conversation.is_official == 1 || conversation.official_verified == 1) {
            defaults.setObject(incoming.toString(), forKey = key)
        } else if (isNew && incoming > 0) {
            val content = UNMutableNotificationContent()
            content.setTitle(conversation.contact_name.ifBlank { "New message" })
            content.setBody(conversation.last_message.ifBlank { "You have a new message" })
            content.setSound(UNNotificationSound.defaultSound)
            val request = UNNotificationRequest.requestWithIdentifier(
                "msg-${conversation.contact_id}",
                content,
                null
            )
            UNUserNotificationCenter.currentNotificationCenter().addNotificationRequest(request, null)
            defaults.setObject(incoming.toString(), forKey = key)
        } else {
            defaults.setObject(incoming.toString(), forKey = key)
        }
    }
    defaults.setObject("1", forKey = KEY_BASELINE)
}
