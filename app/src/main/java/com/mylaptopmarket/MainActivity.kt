package com.mylaptopmarket

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.messaging.FirebaseMessaging
import com.mylaptopmarket.designpreview.DesignPreviewApp
import com.mylaptopmarket.network.VendorPushEvents
import com.mylaptopmarket.service.globalSpeechService
import com.mylaptopmarket.util.MessageNotificationPermission
import com.mylaptopmarket.util.ensureAlertChannel
import com.mylaptopmarket.util.initPlatformContext
import com.mylaptopmarket.util.initializePlatformContext

class MainActivity : ComponentActivity() {

    private var deepLinkUri by mutableStateOf<Uri?>(null)
    private val playStoreUpdate = PlayStoreUpdate(this)

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashView ->
                splashView.remove()
            }
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        playStoreUpdate.start()

        Log.d("MainActivity", "onCreate started")
        deepLinkUri = intent?.data

        initPlatformContext(this)
        initializePlatformContext(this)
        PhoneAuthInstaller.install(this)
        com.mylaptopmarket.network.SessionManager.restore()
        ensureAlertChannel()
        MessageNotificationPermission.ask = { requestNotificationPermission() }
        requestNotificationPermission()
        registerPushToken()
        openFromPush(intent)

        try {
            globalSpeechService.initialize(this)
        } catch (e: Exception) {
            Log.e("MainActivity", "Failed to initialize speech service", e)
        }

        setContent {
            DesignPreviewApp(
                deepLinkUri = deepLinkUri?.toString(),
                onDeepLinkConsumed = { deepLinkUri = null }
            )
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < 33) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkUri = intent.data
        openFromPush(intent)
    }

    private fun registerPushToken() {
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            VendorPushEvents.onToken(token, "production", "android")
            com.mylaptopmarket.network.AdminPushEvents.onToken(token, "production")
        }
    }

    private fun openFromPush(intent: Intent?) {
        val type = intent?.getStringExtra("type").orEmpty()
        if (type.isBlank()) return
        val adminTypes = setOf("vendor_register", "gst_review", "support_message", "listing_report", "correction", "new_stock", "new_requirement", "new_short", "daily_summary", "security", "pending_reminder")
        if (type in adminTypes) {
            com.mylaptopmarket.network.AdminPushEvents.onOpen(type)
        } else {
            VendorPushEvents.onOpen(
                type,
                intent?.getStringExtra("target_id").orEmpty(),
                intent?.getStringExtra("target_name").orEmpty()
            )
        }
    }

    override fun onStart() {
        super.onStart()
        requestNotificationPermission()
    }

    override fun onResume() {
        super.onResume()
        playStoreUpdate.onResume()
        com.mylaptopmarket.update.AndroidPlayUpdateHost.resume()
    }

    override fun onDestroy() {
        MessageNotificationPermission.ask = null
        playStoreUpdate.stop()
        super.onDestroy()
        try {
            globalSpeechService.cleanup()
        } catch (e: Exception) {
            Log.e("MainActivity", "Error cleaning up speech service", e)
        }
    }
}
