package com.mylaptopmarket.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitViewController
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFoundation.AVPlayer
import platform.AVKit.AVPlayerViewController
import platform.Foundation.NSNumber
import platform.Foundation.NSSelectorFromString
import platform.Foundation.NSURL
import platform.Foundation.numberWithBool
import platform.Foundation.setValue

@OptIn(ExperimentalForeignApi::class)
private fun AVPlayer.send(selector: String) {
    performSelector(NSSelectorFromString(selector))
}

@Composable
actual fun GalleryShortPlayer(
    url: String,
    modifier: Modifier,
    playing: Boolean,
    muted: Boolean,
) {
    val player = remember(url) {
        NSURL.URLWithString(url)?.let { AVPlayer(uRL = it) }
    } ?: return
    LaunchedEffect(player, playing, muted) {
        player.setValue(NSNumber.numberWithBool(muted), forKey = "muted")
        player.send(if (playing) "play" else "pause")
    }
    DisposableEffect(player) {
        onDispose { player.send("pause") }
    }
    UIKitViewController(
        modifier = modifier,
        factory = {
            AVPlayerViewController().apply {
                this.player = player
                showsPlaybackControls = false
            }
        },
        update = { controller ->
            controller.player = player
        },
    )
}
