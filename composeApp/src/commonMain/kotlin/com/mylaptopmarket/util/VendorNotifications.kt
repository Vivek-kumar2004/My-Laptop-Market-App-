package com.mylaptopmarket.util

import com.mylaptopmarket.repository.Conversation

expect fun ensureVendorNotifications(vendorId: Int?)

expect suspend fun alertIncomingMessages(conversations: List<Conversation>)
