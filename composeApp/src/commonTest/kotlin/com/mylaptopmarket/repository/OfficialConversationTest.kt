package com.mylaptopmarket.repository

import com.mylaptopmarket.util.conversationPreview
import com.mylaptopmarket.util.isOfficialConversation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

class OfficialConversationTest {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    @Test
    fun numericOfficialFlagsDeserializeAndMarkOfficial() {
        val conversation = json.decodeFromString<Conversation>(
            """
            {
              "contact_id": 680,
              "contact_name": "My Laptop Market",
              "last_message": "Please update your product images.",
              "last_message_time": "2026-12-21T17:15:00+00:00",
              "unread_count": 1,
              "contact_logo_url": "https://storage.googleapis.com/mylaptopmarket-app-web/images/mylaptoplogo.png",
              "is_official": 1,
              "official_verified": 1,
              "account_label": "Official Account"
            }
            """.trimIndent()
        )
        assertEquals(1, conversation.is_official)
        assertEquals(1, conversation.official_verified)
        assertTrue(isOfficialConversation(conversation))
        assertEquals("Please update your product images.", conversationPreview(conversation))
    }

    @Test
    fun booleanAndStringOfficialFlagsStillDeserialize() {
        val conversation = json.decodeFromString<Conversation>(
            """
            {
              "contact_id": 680,
              "contact_name": "My Laptop Market",
              "last_message": "Hello",
              "last_message_time": "",
              "unread_count": 0,
              "is_official": true,
              "official_verified": "1"
            }
            """.trimIndent()
        )
        assertEquals(1, conversation.is_official)
        assertEquals(1, conversation.official_verified)
        assertTrue(isOfficialConversation(conversation))
    }

    @Test
    fun displayNameAloneDoesNotMarkOfficial() {
        val conversation = Conversation(
            contact_id = 22,
            contact_name = "My Laptop Market",
            last_message = "Need stock",
            last_message_time = "",
            unread_count = 0,
            is_official = 0,
            official_verified = 0
        )
        assertFalse(isOfficialConversation(conversation))
    }

    @Test
    fun officialPreviewUsesLatestMessageInsteadOfGenericSupportText() {
        val conversation = Conversation(
            contact_id = 680,
            contact_name = "My Laptop Market",
            last_message = "Contact support",
            last_message_time = "",
            unread_count = 0,
            is_official = 1,
            official_verified = 1
        )
        assertEquals("No message yet", conversationPreview(conversation))
        assertEquals(
            "Your new listing has been approved.",
            conversationPreview(conversation.copy(last_message = "Your new listing has been approved."))
        )
    }
}
