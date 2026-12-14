package com.mylaptopmarket.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitViewController
import platform.AVFoundation.AVPlayer
import platform.AVKit.AVPlayerViewController
import platform.Foundation.NSURL

@Composable
actual fun GalleryShortPlayer(url: String, modifier: Modifier) {
    val player = remember(url) {
        NSURL.URLWithString(url)?.let { AVPlayer.playerWithURL(it) }
    } ?: return
    DisposableEffect(player) {
        player.play()
        onDispose { player.pause() }
    }
    UIKitViewController(
        modifier = modifier,
        factory = {
            AVPlayerViewController().apply {
                this.player = player
                showsPlaybackControls = false
            }
        },
    )
}
