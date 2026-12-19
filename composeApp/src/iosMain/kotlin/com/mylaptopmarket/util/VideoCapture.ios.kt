package com.mylaptopmarket.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.interop.LocalUIViewController
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfURL
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerCameraCaptureMode
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerMediaURL
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.posix.memcpy

private var retainedCaptureDelegate: NSObject? = null

@Composable
actual fun VideoCapture(
    onVideoSelected: (bytes: ByteArray, mime: String) -> Unit,
    content: @Composable (openCamera: () -> Unit) -> Unit,
) {
    val host = LocalUIViewController.current
    val callback = rememberUpdatedState(onVideoSelected)
    content {
        presentVideoCamera(host) { bytes, mime ->
            if (bytes.isNotEmpty()) callback.value(bytes, mime)
        }
    }
}

private fun presentVideoCamera(
    host: UIViewController,
    onPicked: (ByteArray, String) -> Unit,
) {
    dispatch_async(dispatch_get_main_queue()) {
        if (!UIImagePickerController.isSourceTypeAvailable(UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera)) {
            return@dispatch_async
        }
        val picker = UIImagePickerController()
        picker.sourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
        picker.mediaTypes = listOf("public.movie")
        picker.cameraCaptureMode = UIImagePickerControllerCameraCaptureMode.UIImagePickerControllerCameraCaptureModeVideo
        picker.videoMaximumDuration = 60.0
        val delegate = VideoCaptureDelegate(onPicked)
        retainedCaptureDelegate = delegate
        picker.delegate = delegate
        host.presentViewController(picker, animated = true, completion = null)
    }
}

@OptIn(ExperimentalForeignApi::class)
private class VideoCaptureDelegate(
    private val onPicked: (ByteArray, String) -> Unit,
) : NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {
    override fun imagePickerController(picker: UIImagePickerController, didFinishPickingMediaWithInfo: Map<Any?, *>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val url = didFinishPickingMediaWithInfo[UIImagePickerControllerMediaURL] as? NSURL
        val data = url?.let { NSData.dataWithContentsOfURL(it) }
        val bytes = data?.toCaptureBytes() ?: ByteArray(0)
        dispatch_async(dispatch_get_main_queue()) {
            if (bytes.isNotEmpty()) onPicked(bytes, "video/quicktime")
            retainedCaptureDelegate = null
        }
    }

    override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
        picker.dismissViewControllerAnimated(true, completion = null)
        retainedCaptureDelegate = null
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toCaptureBytes(): ByteArray {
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
