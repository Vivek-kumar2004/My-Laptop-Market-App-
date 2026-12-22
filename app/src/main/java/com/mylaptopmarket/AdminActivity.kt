package com.mylaptopmarket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.google.firebase.messaging.FirebaseMessaging
import com.mylaptopmarket.network.AdminPushEvents
import com.mylaptopmarket.util.initPlatformContext
import com.mylaptopmarket.util.initializePlatformContext

class AdminActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        initPlatformContext(this)
        initializePlatformContext(this)
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            AdminPushEvents.onToken(token, "production")
        }
        intent?.getStringExtra("type")?.takeIf { it.isNotBlank() }?.let { type ->
            AdminPushEvents.onOpen(type, intent?.getStringExtra("target_id").orEmpty())
        }
        setContent {
            AdminApp()
        }
    }
}
