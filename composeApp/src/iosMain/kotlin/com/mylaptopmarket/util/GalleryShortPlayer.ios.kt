package com.mylaptopmarket.util

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.interop.UIKitView
import androidx.compose.ui.unit.sp
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import platform.AVFoundation.AVLayerVideoGravityResizeAspect
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.AVPlayerItemDidPlayToEndTimeNotification
import platform.AVFoundation.AVPlayerItemFailedToPlayToEndTimeNotification
import platform.AVFoundation.AVPlayerItemStatusFailed
import platform.AVFoundation.AVPlayerItemStatusReadyToPlay
import platform.AVFoundation.AVPlayerLayer
import platform.AVFoundation.currentItem
import platform.AVFoundation.pause
import platform.AVFoundation.play
import platform.AVFoundation.replaceCurrentItemWithPlayerItem
import platform.CoreGraphics.CGRectZero
import platform.Foundation.NSData
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfURL
import platform.Foundation.numberWithBool
import platform.Foundation.setValue
import platform.Foundation.writeToURL
import platform.QuartzCore.CATransaction
import platform.QuartzCore.kCATransactionDisableActions
import platform.UIKit.UIColor
import platform.UIKit.UIView
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/**
 * iOS Shorts player.
 *
 * The previous implementation embedded [platform.AVKit.AVPlayerViewController]
 * through Compose [androidx.compose.ui.viewinterop.UIKitViewController]. Opening
 * Shorts created several child view controllers inside a VerticalPager, used
 * untyped performSelector/KVC calls, and never released the player. That
 * combination crashed the process on a physical iPhone.
 *
 * Playback now uses a plain UIView + AVPlayerLayer, one player per visible
 * page, typed AVFoundation APIs, main-thread control, and full teardown.
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun GalleryShortPlayer(
    url: String,
    modifier: Modifier,
    playing: Boolean,
    muted: Boolean,
) {
    val trimmed = url.trim()
    var playable by remember(trimmed) { mutableStateOf<String?>(null) }
    var failed by remember(trimmed) { mutableStateOf(trimmed.isBlank()) }
    var ready by remember(trimmed) { mutableStateOf(false) }
    LaunchedEffect(trimmed) {
        if (trimmed.isBlank()) {
            failed = true
            return@LaunchedEffect
        }
        val resolved = runCatching {
            withContext(Dispatchers.Default) { resolvePlayableShort(trimmed) }
        }
        resolved.onSuccess { playable = it }.onFailure {
            failed = true
            playable = null
        }
    }
    val source = playable
    val holder = remember(source) { source?.let { ShortPlayerHolder(it) } }

    DisposableEffect(holder) {
        holder?.start(
            onReady = { ready = true },
            onFailed = {
                failed = true
                ready = false
            },
        )
        onDispose { holder?.release() }
    }
    LaunchedEffect(holder, playing, muted, failed) {
        val player = holder ?: return@LaunchedEffect
        if (failed) {
            player.pause()
            return@LaunchedEffect
        }
        player.setMuted(muted)
        if (playing) player.play() else player.pause()
    }
    LaunchedEffect(holder, failed) {
        val player = holder ?: return@LaunchedEffect
        if (failed) return@LaunchedEffect
        repeat(40) {
            if (player.isReady()) {
                ready = true
                return@LaunchedEffect
            }
            if (player.hasFailed()) {
                failed = true
                return@LaunchedEffect
            }
            delay(150)
        }
    }

    Box(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        if (!failed && holder != null) {
            UIKitView(
                modifier = Modifier.fillMaxSize(),
                factory = { holder.attachView() },
                update = { view -> holder.layout(view) },
                onResize = { view, _ -> holder.layout(view) },
                onRelease = { holder.detachView() },
            )
        }
        if (!ready && !failed) {
            CircularProgressIndicator(color = Color.White)
        }
        if (failed) {
            Text("This video could not be played", color = Color.White, fontSize = 14.sp)
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private class ShortPlayerHostView : UIView(frame = CGRectZero.readValue()) {
    var playerLayer: AVPlayerLayer? = null

    override fun layoutSubviews() {
        super.layoutSubviews()
        val playerLayer = playerLayer ?: return
        CATransaction.begin()
        CATransaction.setValue(true, kCATransactionDisableActions)
        playerLayer.frame = bounds
        CATransaction.commit()
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun resolvePlayableShort(url: String): String {
    val local = url.removePrefix("file://")
    if (local.startsWith("/")) return local
    val remote = NSURL.URLWithString(url) ?: error("This video could not be played")
    val data = NSData.dataWithContentsOfURL(remote) ?: error("This video could not be played")
    if (data.length < 32uL) error("This video could not be played")
    val ext = url.substringAfterLast('.', "mp4").substringBefore('?').lowercase()
        .takeIf { it in setOf("mp4", "mov", "webm", "3gp", "m4v") } ?: "mp4"
    val path = NSTemporaryDirectory() + "short-${url.hashCode()}.$ext"
    val file = NSURL.fileURLWithPath(path)
    if (!data.writeToURL(file, true)) error("This video could not be played")
    return path
}

@OptIn(ExperimentalForeignApi::class)
private class ShortPlayerHolder(private val url: String) {
    private var player: AVPlayer? = null
    private var mediaUrl: NSURL? = null
    private var layer: AVPlayerLayer? = null
    private var host: UIView? = null
    private var endObserver: Any? = null
    private var failObserver: Any? = null
    private var released = false

    fun start(onReady: () -> Unit, onFailed: () -> Unit) {
        if (released) return
        val nsUrl = when {
            url.startsWith("/") -> NSURL.fileURLWithPath(url)
            else -> NSURL.URLWithString(url)
        } ?: run {
            onFailed()
            return
        }
        mediaUrl = nsUrl
        dispatch_async(dispatch_get_main_queue()) {
            if (released) return@dispatch_async
            val item = AVPlayerItem(uRL = nsUrl)
            val created = AVPlayer(playerItem = item)
            created.setValue(NSNumber.numberWithBool(true), forKey = "muted")
            player = created
            layer?.player = created
            observeItem(created, item, onFailed)
            if (item.status == AVPlayerItemStatusReadyToPlay) onReady()
            if (item.status == AVPlayerItemStatusFailed) onFailed()
        }
    }

    fun attachView(): UIView {
        val view = ShortPlayerHostView().apply {
            backgroundColor = UIColor.blackColor
            clipsToBounds = true
        }
        host = view
        val playerLayer = AVPlayerLayer().apply {
            videoGravity = AVLayerVideoGravityResizeAspect
            player = player
        }
        layer = playerLayer
        view.playerLayer = playerLayer
        view.layer.addSublayer(playerLayer)
        layout(view)
        return view
    }

    fun layout(view: UIView) {
        val playerLayer = layer ?: return
        CATransaction.begin()
        CATransaction.setValue(true, kCATransactionDisableActions)
        playerLayer.frame = view.bounds
        CATransaction.commit()
        view.setNeedsLayout()
        view.layoutIfNeeded()
    }

    fun detachView() {
        layer?.player = null
        layer?.removeFromSuperlayer()
        layer = null
        host = null
    }

    private fun observeItem(created: AVPlayer, item: AVPlayerItem, onFailed: () -> Unit) {
        val center = NSNotificationCenter.defaultCenter
        endObserver?.let { center.removeObserver(it) }
        failObserver?.let { center.removeObserver(it) }
        endObserver = center.addObserverForName(
            AVPlayerItemDidPlayToEndTimeNotification,
            item,
            null,
        ) {
            dispatch_async(dispatch_get_main_queue()) {
                if (released) return@dispatch_async
                val replayUrl = mediaUrl ?: return@dispatch_async
                val next = AVPlayerItem(uRL = replayUrl)
                created.replaceCurrentItemWithPlayerItem(next)
                observeItem(created, next, onFailed)
                created.play()
            }
        }
        failObserver = center.addObserverForName(
            AVPlayerItemFailedToPlayToEndTimeNotification,
            item,
            null,
        ) {
            dispatch_async(dispatch_get_main_queue()) { onFailed() }
        }
    }

    fun play() {
        dispatch_async(dispatch_get_main_queue()) {
            if (!released) player?.play()
        }
    }

    fun pause() {
        dispatch_async(dispatch_get_main_queue()) {
            player?.pause()
        }
    }

    fun setMuted(muted: Boolean) {
        dispatch_async(dispatch_get_main_queue()) {
            player?.setValue(NSNumber.numberWithBool(muted), forKey = "muted")
        }
    }

    fun isReady(): Boolean = player?.currentItem?.status == AVPlayerItemStatusReadyToPlay

    fun hasFailed(): Boolean = player?.currentItem?.status == AVPlayerItemStatusFailed

    fun release() {
        released = true
        dispatch_async(dispatch_get_main_queue()) {
            val center = NSNotificationCenter.defaultCenter
            endObserver?.let { center.removeObserver(it) }
            failObserver?.let { center.removeObserver(it) }
            endObserver = null
            failObserver = null
            player?.pause()
            player?.replaceCurrentItemWithPlayerItem(null)
            layer?.player = null
            layer?.removeFromSuperlayer()
            layer = null
            player = null
            host = null
        }
    }
}
