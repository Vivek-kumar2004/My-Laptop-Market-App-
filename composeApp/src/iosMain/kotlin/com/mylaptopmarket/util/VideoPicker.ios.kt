package com.mylaptopmarket.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.interop.LocalUIViewController
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.posix.memcpy

private var retainedVideoDelegate: NSObject? = null

@Composable
actual fun VideoPicker(
    onVideoSelected: (bytes: ByteArray, mime: String) -> Unit,
    content: @Composable (openGallery: () -> Unit) -> Unit
) {
    val host = LocalUIViewController.current
    val callback = rememberUpdatedState(onVideoSelected)
    content {
        presentVideoLibrary(host) { bytes, mime ->
            if (bytes.isNotEmpty()) callback.value(bytes, mime)
        }
    }
}

private fun presentVideoLibrary(
    preferredHost: UIViewController,
    onPicked: (ByteArray, String) -> Unit
) {
    dispatch_async(dispatch_get_main_queue()) {
        val host = topVideoController() ?: preferredHost
        val configuration = PHPickerConfiguration()
        configuration.selectionLimit = 1
        configuration.filter = PHPickerFilter.videosFilter()
        val picker = PHPickerViewController(configuration = configuration)
        val delegate = VideoPickerDelegate(onPicked)
        retainedVideoDelegate = delegate
        picker.delegate = delegate
        host.presentViewController(picker, animated = true, completion = null)
    }
}

@OptIn(ExperimentalForeignApi::class)
private class VideoPickerDelegate(
    private val onPicked: (ByteArray, String) -> Unit
) : NSObject(), PHPickerViewControllerDelegateProtocol {

    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val result = didFinishPicking.firstOrNull() as? PHPickerResult
        if (result == null) {
            retainedVideoDelegate = null
            return
        }
        val provider = result.itemProvider
        val mime = if (provider.hasItemConformingToTypeIdentifier("com.apple.quicktime-movie")) {
            "video/quicktime"
        } else {
            "video/mp4"
        }
        provider.loadDataRepresentationForTypeIdentifier("public.movie") { data, _ ->
            val bytes = (data as? NSData)?.toVideoBytes() ?: ByteArray(0)
            dispatch_async(dispatch_get_main_queue()) {
                if (bytes.isNotEmpty()) onPicked(bytes, mime)
                retainedVideoDelegate = null
            }
        }
    }
}

private fun topVideoController(): UIViewController? {
    val app = UIApplication.sharedApplication
    val windows = mutableListOf<UIWindow>()
    app.connectedScenes.forEach { scene ->
        val windowScene = scene as? UIWindowScene ?: return@forEach
        windowScene.windows.forEach { window ->
            (window as? UIWindow)?.let { windows.add(it) }
        }
    }
    if (windows.isEmpty()) {
        app.keyWindow?.let { windows.add(it) }
    }
    val window = windows.firstOrNull { it.isKeyWindow() } ?: windows.firstOrNull()
    var controller = window?.rootViewController
    while (controller?.presentedViewController != null) {
        controller = controller?.presentedViewController
    }
    return controller
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toVideoBytes(): ByteArray {
    val count = this.length
    val size = count.toInt()
    if (size <= 0) return ByteArray(0)
    val source = this.bytes ?: return ByteArray(0)
    val out = ByteArray(size)
    out.usePinned { pinned ->
        memcpy(pinned.addressOf(0), source, count.convert())
    }
    return out
}
