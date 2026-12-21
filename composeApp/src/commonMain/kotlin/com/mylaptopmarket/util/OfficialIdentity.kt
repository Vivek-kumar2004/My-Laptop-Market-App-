package com.mylaptopmarket.util

import com.mylaptopmarket.repository.Conversation

const val OFFICIAL_LOGO_URL = "https://storage.googleapis.com/mylaptopmarket-app-web/images/mylaptoplogo.png"

fun isOfficialConversation(conversation: Conversation?): Boolean {
    if (conversation == null) return false
    return conversation.is_official == 1 || conversation.official_verified == 1
}

fun conversationPreview(conversation: Conversation): String {
    val text = conversation.last_message.trim()
    val generic = text.isBlank() || text.equals("Contact support", ignoreCase = true)
    return if (generic) "No message yet" else text
}

fun officialLogoUrl(remote: String?): String {
    val trimmed = remote?.trim().orEmpty()
    return trimmed.ifBlank { OFFICIAL_LOGO_URL }
}
