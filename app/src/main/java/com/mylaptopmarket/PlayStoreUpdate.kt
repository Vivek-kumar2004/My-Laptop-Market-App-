package com.mylaptopmarket

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.ktx.isFlexibleUpdateAllowed
import com.google.android.play.core.ktx.isImmediateUpdateAllowed
import com.mylaptopmarket.update.AndroidPlayUpdateHost
import com.mylaptopmarket.update.PlatformUpdateProgress

class PlayStoreUpdate(
    private val activity: ComponentActivity
) {
    private val launcher: ActivityResultLauncher<IntentSenderRequest> =
        activity.registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            if (result.resultCode != Activity.RESULT_OK) {
                AndroidPlayUpdateHost.publish(
                    PlatformUpdateProgress(
                        cancelled = true,
                        failed = pendingMandatory,
                        message = "Update cancelled",
                    )
                )
            }
        }

    private var manager: AppUpdateManager? = null
    private var pendingMandatory = false
    private var fallbackUrl = "https://play.google.com/store/apps/details?id=com.mylaptopmarket"

    private val listener = InstallStateUpdatedListener { state ->
        val total = state.totalBytesToDownload().coerceAtLeast(0L)
        val downloaded = state.bytesDownloaded().coerceAtLeast(0L)
        val percent = if (total > 0L) ((downloaded * 100L) / total).toInt() else 0
        when (state.installStatus()) {
            InstallStatus.DOWNLOADING, InstallStatus.PENDING -> AndroidPlayUpdateHost.publish(
                PlatformUpdateProgress(downloading = true, percent = percent)
            )
            InstallStatus.DOWNLOADED -> {
                AndroidPlayUpdateHost.publish(PlatformUpdateProgress(downloaded = true, percent = 100))
                if (pendingMandatory) manager?.completeUpdate()
            }
            InstallStatus.INSTALLING -> AndroidPlayUpdateHost.publish(
                PlatformUpdateProgress(downloaded = true, percent = 100, message = "Installing")
            )
            InstallStatus.CANCELED -> AndroidPlayUpdateHost.publish(
                PlatformUpdateProgress(cancelled = true, failed = pendingMandatory)
            )
            InstallStatus.FAILED -> AndroidPlayUpdateHost.publish(
                PlatformUpdateProgress(failed = true, message = "Update failed")
            )
            else -> Unit
        }
    }

    fun start() {
        if (manager != null) return
        val created = AppUpdateManagerFactory.create(activity)
        manager = created
        created.registerListener(listener)
        AndroidPlayUpdateHost.checkAvailable = { callback -> checkAvailable(callback) }
        AndroidPlayUpdateHost.startUpdate = { mandatory, storeUrl, onStoreFailed ->
            startUpdate(mandatory, storeUrl, onStoreFailed)
        }
        AndroidPlayUpdateHost.completeFlexible = { completeFlexible() }
        AndroidPlayUpdateHost.resume = { onResume() }
    }

    fun stop() {
        manager?.unregisterListener(listener)
        AndroidPlayUpdateHost.checkAvailable = { callback -> callback(null) }
        AndroidPlayUpdateHost.startUpdate = { _, _, onStoreFailed -> onStoreFailed() }
        AndroidPlayUpdateHost.completeFlexible = {}
        AndroidPlayUpdateHost.resume = {}
    }

    fun onResume() {
        val manager = manager ?: return
        manager.appUpdateInfo.addOnSuccessListener { info ->
            if (info.installStatus() == InstallStatus.DOWNLOADED) {
                AndroidPlayUpdateHost.publish(PlatformUpdateProgress(downloaded = true, percent = 100))
                if (pendingMandatory) manager.completeUpdate()
                return@addOnSuccessListener
            }
            if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS &&
                info.isImmediateUpdateAllowed
            ) {
                manager.startUpdateFlowForResult(
                    info,
                    launcher,
                    AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build()
                )
            }
        }
    }

    private fun checkAvailable(callback: (Boolean?) -> Unit) {
        val manager = manager
        if (manager == null) {
            callback(null)
            return
        }
        manager.appUpdateInfo
            .addOnSuccessListener { info ->
                val available = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE ||
                    info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS ||
                    info.installStatus() == InstallStatus.DOWNLOADED
                callback(available)
            }
            .addOnFailureListener { callback(null) }
    }

    private fun startUpdate(mandatory: Boolean, storeUrl: String, onStoreFailed: () -> Unit) {
        pendingMandatory = mandatory
        fallbackUrl = storeUrl.ifBlank { fallbackUrl }
        val manager = manager
        if (manager == null) {
            openStore(onStoreFailed)
            return
        }
        manager.appUpdateInfo
            .addOnSuccessListener { info ->
                if (info.installStatus() == InstallStatus.DOWNLOADED) {
                    manager.completeUpdate()
                    return@addOnSuccessListener
                }
                val type = when {
                    mandatory && info.isImmediateUpdateAllowed -> AppUpdateType.IMMEDIATE
                    !mandatory && info.isFlexibleUpdateAllowed -> AppUpdateType.FLEXIBLE
                    info.isImmediateUpdateAllowed -> AppUpdateType.IMMEDIATE
                    info.isFlexibleUpdateAllowed -> AppUpdateType.FLEXIBLE
                    else -> null
                }
                val availability = info.updateAvailability()
                if (type == null || (
                        availability != UpdateAvailability.UPDATE_AVAILABLE &&
                            availability != UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
                        )
                ) {
                    openStore(onStoreFailed)
                    return@addOnSuccessListener
                }
                try {
                    manager.startUpdateFlowForResult(
                        info,
                        launcher,
                        AppUpdateOptions.newBuilder(type).build()
                    )
                } catch (_: Exception) {
                    openStore(onStoreFailed)
                }
            }
            .addOnFailureListener { openStore(onStoreFailed) }
    }

    private fun completeFlexible() {
        manager?.completeUpdate()
    }

    private fun openStore(onStoreFailed: () -> Unit) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            activity.startActivity(intent)
        } catch (_: Exception) {
            onStoreFailed()
            AndroidPlayUpdateHost.publish(PlatformUpdateProgress(failed = true))
        }
    }
}
