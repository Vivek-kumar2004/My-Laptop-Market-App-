package com.mylaptopmarket.util

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.mylaptopmarket.network.VendorSession
import com.mylaptopmarket.repository.ApiAdminRepository
import com.mylaptopmarket.repository.ApiMessageRepository
import com.mylaptopmarket.repository.Conversation
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

private const val CHANNEL_ID = "mlm_alerts"
private const val PREFS = "mlm_notification_state"
private const val KEY_BASELINE = "has_baseline"
private const val KEY_UNREAD_PREFIX = "unread_"
private const val KEY_ANNOUNCEMENT = "announcement"
private const val WORK_NAME = "mlm_vendor_notifications"
private const val ANNOUNCEMENT_ID = 42

private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
private val pollMutex = Mutex()
private val alertMutex = Mutex()
private var pollJob: Job? = null
private var watchingVendorId: Int? = null
private var permissionAsked = false

private val json = Json { ignoreUnknownKeys = true }

object MessageNotificationPermission {
    var ask: (() -> Unit)? = null

    fun requestFromActivity() {
        if (permissionAsked) return
        val action = ask ?: return
        permissionAsked = true
        val main = Looper.getMainLooper()
        if (Looper.myLooper() == main) action() else Handler(main).post(action)
    }
}

fun ensureAlertChannel() {
    val context = applicationContextOrNull() ?: return
    ensureChannel(context)
}

actual fun ensureVendorNotifications(vendorId: Int?) {
    val context = applicationContextOrNull() ?: return
    if (vendorId == null) {
        pollJob?.cancel()
        pollJob = null
        watchingVendorId = null
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        return
    }
    ensureChannel(context)
    scheduleBackgroundChecks(context)
    if (pollJob?.isActive == true && watchingVendorId == vendorId) return
    pollJob?.cancel()
    watchingVendorId = vendorId
    pollJob = scope.launch {
        while (isActive) {
            runCatching { pollVendorNotifications() }
            delay(20_000)
        }
    }
}

actual suspend fun alertIncomingMessages(conversations: List<Conversation>) {
    val context = applicationContextOrNull() ?: return
    alertMutex.withLock {
        ensureChannel(context)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val hasBaseline = prefs.getBoolean(KEY_BASELINE, false)
        val editor = prefs.edit()
        conversations.forEach { conversation ->
            val key = KEY_UNREAD_PREFIX + conversation.contact_id
            val previous = prefs.getInt(key, 0)
            val incoming = conversation.unread_count
            val isNew = hasBaseline && incoming > previous
            if (conversation.is_official == 1 || conversation.official_verified == 1) {
                editor.putInt(key, incoming)
            } else if (isNew && incoming > 0) {
                val posted = showNotification(
                    context = context,
                    id = 1000 + conversation.contact_id,
                    title = conversation.contact_name.ifBlank { "New message" },
                    body = conversation.last_message.ifBlank { "You have a new message" },
                    type = "message",
                    targetId = conversation.contact_id.toString(),
                    targetName = conversation.contact_name
                )
                if (posted) editor.putInt(key, incoming)
            } else {
                editor.putInt(key, incoming)
            }
        }
        editor.putBoolean(KEY_BASELINE, true).apply()
    }
}

internal suspend fun pollVendorNotifications() {
    val context = applicationContextOrNull() ?: return
    pollMutex.withLock {
        val vendorId = currentVendorId() ?: return
        val conversations = ApiMessageRepository().getConversations(vendorId).getOrNull()
        if (conversations != null) alertIncomingMessages(conversations)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        val announcement = ApiAdminRepository().currentAnnouncement(forVendorApp = true).getOrNull().orEmpty().trim()
        val alreadySeen = seenAnnouncement()
        val alreadyNotified = prefs.getString(KEY_ANNOUNCEMENT, "").orEmpty()
        if (announcement.isNotEmpty() && announcement != alreadySeen && announcement != alreadyNotified) {
            showNotification(
                context = context,
                id = ANNOUNCEMENT_ID,
                title = "My Laptop Market",
                body = announcement
            )
            editor.putString(KEY_ANNOUNCEMENT, announcement)
        }
        editor.apply()
    }
}

private fun currentVendorId(): Int? {
    val raw = readSessionJson() ?: return null
    return runCatching { json.decodeFromString<VendorSession>(raw).id }.getOrNull()
}

private fun scheduleBackgroundChecks(context: Context) {
    val request = PeriodicWorkRequestBuilder<VendorNotificationWorker>(15, TimeUnit.MINUTES)
        .setConstraints(
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
        )
        .build()
    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        request
    )
}

private fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(NotificationManager::class.java) ?: return
    val existing = manager.getNotificationChannel(CHANNEL_ID)
    if (existing != null && existing.importance < NotificationManager.IMPORTANCE_HIGH) {
        manager.deleteNotificationChannel(CHANNEL_ID)
    }
    if (manager.getNotificationChannel(CHANNEL_ID) != null) return
    val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    val audio = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    val channel = NotificationChannel(
        CHANNEL_ID,
        "Messages and alerts",
        NotificationManager.IMPORTANCE_HIGH
    ).apply {
        description = "New messages and marketplace notices"
        enableVibration(true)
        vibrationPattern = longArrayOf(0, 250, 120, 250)
        setSound(sound, audio)
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
    }
    manager.createNotificationChannel(channel)
}

private fun canNotify(context: Context): Boolean {
    if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
    if (Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
        return false
    }
    return true
}

private fun showNotification(
    context: Context,
    id: Int,
    title: String,
    body: String,
    type: String = "",
    targetId: String = "",
    targetName: String = ""
): Boolean {
    if (!canNotify(context)) {
        MessageNotificationPermission.requestFromActivity()
        return false
    }
    val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        if (type.isNotBlank()) {
            putExtra("type", type)
            putExtra("target_id", targetId)
            putExtra("target_name", targetName)
        }
    }
    val pending = launch?.let {
        PendingIntent.getActivity(
            context,
            id,
            it,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
    val appIcon = context.resources.getIdentifier("ic_stat_notify", "drawable", context.packageName)
    val logo = context.resources.getIdentifier("logo", "drawable", context.packageName)
    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(if (appIcon != 0) appIcon else android.R.drawable.stat_notify_chat)
        .apply {
            if (logo != 0) setLargeIcon(BitmapFactory.decodeResource(context.resources, logo))
        }
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setAutoCancel(true)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_MESSAGE)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setOnlyAlertOnce(true)
        .apply { if (pending != null) setContentIntent(pending) }
        .build()
    return runCatching {
        NotificationManagerCompat.from(context).notify(id, notification)
    }.isSuccess
}
