package com.mylaptopmarket.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.interop.LocalUIViewController
import platform.Foundation.NSURL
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
import platform.darwin.dispatch_get_global_queue
import platform.darwin.dispatch_get_main_queue
import platform.posix.QOS_CLASS_USER_INITIATED

private var retainedVideoDelegate: NSObject? = null

@Composable
actual fun VideoPicker(
    onVideoSelected: (bytes: ByteArray, mime: String) -> Unit,
    onRejected: (String) -> Unit,
    content: @Composable (openGallery: () -> Unit) -> Unit
) {
    val host = LocalUIViewController.current
    val selected = rememberUpdatedState(onVideoSelected)
    val rejected = rememberUpdatedState(onRejected)
    content {
        presentVideoLibrary(
            host,
            onPicked = { bytes, mime -> selected.value(bytes, mime) },
            onRejected = { reason -> rejected.value(reason) },
        )
    }
}

private fun presentVideoLibrary(
    preferredHost: UIViewController,
    onPicked: (ByteArray, String) -> Unit,
    onRejected: (String) -> Unit,
) {
    dispatch_async(dispatch_get_main_queue()) {
        val host = topVideoController() ?: preferredHost
        val configuration = PHPickerConfiguration()
        configuration.selectionLimit = 1
        configuration.filter = PHPickerFilter.videosFilter()
        val picker = PHPickerViewController(configuration = configuration)
        val delegate = VideoPickerDelegate(onPicked, onRejected)
        retainedVideoDelegate = delegate
        picker.delegate = delegate
        host.presentViewController(picker, animated = true, completion = null)
    }
}

private class VideoPickerDelegate(
    private val onPicked: (ByteArray, String) -> Unit,
    private val onRejected: (String) -> Unit,
) : NSObject(), PHPickerViewControllerDelegateProtocol {

    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val result = didFinishPicking.firstOrNull() as? PHPickerResult
        if (result == null) {
            retainedVideoDelegate = null
            return
        }
        val provider = result.itemProvider
        val typeId = when {
            provider.hasItemConformingToTypeIdentifier("com.apple.quicktime-movie") -> "com.apple.quicktime-movie"
            provider.hasItemConformingToTypeIdentifier("public.mpeg-4") -> "public.mpeg-4"
            else -> "public.movie"
        }
        provider.loadFileRepresentationForTypeIdentifier(typeId) { url, _ ->
            dispatch_async(dispatch_get_global_queue(QOS_CLASS_USER_INITIATED.toLong(), 0u)) {
                val outcome = runCatching {
                    val fileUrl = url as? NSURL
                    if (fileUrl == null) null else readVideoUrl(fileUrl)
                }
                dispatch_async(dispatch_get_main_queue()) {
                    val error = outcome.exceptionOrNull()
                    val picked = outcome.getOrNull()
                    when {
                        error is VideoTooLargeException -> onRejected(SHORT_VIDEO_OVER_LIMIT)
                        error != null -> onRejected("Could not read this video. Choose another file.")
                        picked == null -> onRejected("Could not read this video. Choose another file.")
                        else -> onPicked(picked.first, picked.second)
                    }
                    retainedVideoDelegate = null
                }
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
