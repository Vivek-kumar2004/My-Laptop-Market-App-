package com.mylaptopmarket.util

import android.net.Uri
import android.view.TextureView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import java.io.File
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
actual fun GalleryShortPlayer(
    url: String,
    modifier: Modifier,
    playing: Boolean,
    muted: Boolean,
) {
    val context = LocalContext.current
    var path by remember(url) { mutableStateOf<String?>(null) }
    var failed by remember(url) { mutableStateOf(false) }
    LaunchedEffect(url) {
        val local = url.removePrefix("file://")
        if (local.startsWith("/") && File(local).isFile) {
            path = local
            return@LaunchedEffect
        }
        val downloaded = runCatching {
            withContext(Dispatchers.IO) { cacheShort(context.cacheDir, url) }
        }
        downloaded.onSuccess { path = it }.onFailure { failed = true }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        val videoPath = path
        if (videoPath != null && !failed) {
            ShortVideo(videoPath, Modifier.fillMaxSize(), playing, muted) { failed = true }
        } else if (!failed) {
            CircularProgressIndicator(color = Color.White)
        }
    }
}

@Composable
private fun ShortVideo(
    path: String,
    modifier: Modifier,
    playing: Boolean,
    muted: Boolean,
    onFailed: () -> Unit,
) {
    val context = LocalContext.current
    val player = remember(path) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.fromFile(File(path))))
            repeatMode = Player.REPEAT_MODE_ONE
            playWhenReady = playing
            volume = if (muted) 0f else 1f
            prepare()
        }
    }
    LaunchedEffect(player, playing, muted) {
        player.playWhenReady = playing
        player.volume = if (muted) 0f else 1f
        if (playing) player.play() else player.pause()
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                onFailed()
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            runCatching { player.release() }
        }
    }
    AndroidView(
        modifier = modifier,
        factory = { TextureView(it) },
        update = { view ->
            if (view.tag == path) return@AndroidView
            view.tag = path
            runCatching { player.setVideoTextureView(view) }
                .onFailure { view.post { onFailed() } }
        },
        onRelease = { view -> runCatching { player.clearVideoTextureView(view) } },
    )
}

private fun cacheShort(dir: File, url: String): String {
    val ext = url.substringAfterLast('.', "mp4")
        .substringBefore('?')
        .lowercase()
        .takeIf { it in setOf("mp4", "mov", "webm", "3gp", "mkv") }
        ?: "mp4"
    val file = File(dir, "short-${url.hashCode()}.$ext")
    if (file.isFile && file.length() > 32L && !file.startsLikeText()) return file.absolutePath
    if (file.exists()) file.delete()
    URL(url).openStream().use { input ->
        file.outputStream().use { output -> input.copyTo(output) }
    }
    if (file.length() < 32L || file.startsLikeText()) {
        file.delete()
        error("Video file is empty")
    }
    return file.absolutePath
}

private fun File.startsLikeText(): Boolean {
    if (!isFile || length() < 1L) return true
    val first = inputStream().use { it.read() }
    return first == '{'.code || first == '<'.code
}
