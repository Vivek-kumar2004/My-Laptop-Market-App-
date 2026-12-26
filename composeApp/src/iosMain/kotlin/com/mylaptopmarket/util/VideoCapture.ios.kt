package com.mylaptopmarket.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.interop.LocalUIViewController
import platform.Foundation.NSURL
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerCameraCaptureMode
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerMediaURL
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_global_queue
import platform.darwin.dispatch_get_main_queue
import platform.posix.QOS_CLASS_USER_INITIATED

private var retainedCaptureDelegate: NSObject? = null

@Composable
actual fun VideoCapture(
    onVideoSelected: (bytes: ByteArray, mime: String) -> Unit,
    onRejected: (String) -> Unit,
    content: @Composable (openCamera: () -> Unit) -> Unit,
) {
    val host = LocalUIViewController.current
    val selected = rememberUpdatedState(onVideoSelected)
    val rejected = rememberUpdatedState(onRejected)
    content {
        presentVideoCamera(
            host,
            onPicked = { bytes, mime -> selected.value(bytes, mime) },
            onRejected = { reason -> rejected.value(reason) },
        )
    }
}

private fun presentVideoCamera(
    host: UIViewController,
    onPicked: (ByteArray, String) -> Unit,
    onRejected: (String) -> Unit,
) {
    dispatch_async(dispatch_get_main_queue()) {
        if (!UIImagePickerController.isSourceTypeAvailable(UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera)) {
            onRejected("Camera is not available on this device.")
            return@dispatch_async
        }
        val picker = UIImagePickerController()
        picker.sourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
        picker.mediaTypes = listOf("public.movie")
        picker.cameraCaptureMode = UIImagePickerControllerCameraCaptureMode.UIImagePickerControllerCameraCaptureModeVideo
        picker.videoMaximumDuration = 60.0
        val delegate = VideoCaptureDelegate(onPicked, onRejected)
        retainedCaptureDelegate = delegate
        picker.delegate = delegate
        host.presentViewController(picker, animated = true, completion = null)
    }
}

private class VideoCaptureDelegate(
    private val onPicked: (ByteArray, String) -> Unit,
    private val onRejected: (String) -> Unit,
) : NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {
    override fun imagePickerController(picker: UIImagePickerController, didFinishPickingMediaWithInfo: Map<Any?, *>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val url = didFinishPickingMediaWithInfo[UIImagePickerControllerMediaURL] as? NSURL
        dispatch_async(dispatch_get_global_queue(QOS_CLASS_USER_INITIATED.toLong(), 0u)) {
            val outcome = runCatching { url?.let { readVideoUrl(it) } }
            dispatch_async(dispatch_get_main_queue()) {
                val error = outcome.exceptionOrNull()
                val picked = outcome.getOrNull()
                when {
                    error is VideoTooLargeException -> onRejected(SHORT_VIDEO_OVER_LIMIT)
                    error != null -> onRejected("Could not read this video. Record it again.")
                    picked == null -> onRejected("Could not read this video. Record it again.")
                    else -> onPicked(picked.first, picked.second)
                }
                retainedCaptureDelegate = null
            }
        }
    }

    override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
        picker.dismissViewControllerAnimated(true, completion = null)
        retainedCaptureDelegate = null
    }
}
