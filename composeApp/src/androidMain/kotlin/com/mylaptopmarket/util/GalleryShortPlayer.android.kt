package com.mylaptopmarket.util

import android.widget.VideoView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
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
import java.io.File
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
actual fun GalleryShortPlayer(url: String, modifier: Modifier) {
    val context = LocalContext.current
    var path by remember(url) { mutableStateOf<String?>(null) }
    var failed by remember(url) { mutableStateOf(false) }
    LaunchedEffect(url) {
        path = runCatching {
            withContext(Dispatchers.IO) {
                val file = File(context.cacheDir, "short-${url.hashCode()}.mp4")
                if (!file.exists() || file.length() < 32L) {
                    URL(url).openStream().use { input ->
                        file.outputStream().use { output -> input.copyTo(output) }
                    }
                }
                file.absolutePath
            }
        }.getOrElse {
            failed = true
            null
        }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        val videoPath = path
        when {
            videoPath != null -> AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { VideoView(it) },
                update = { view ->
                    if (view.tag != videoPath) {
                        view.tag = videoPath
                        view.setVideoPath(videoPath)
                        view.setOnPreparedListener { player ->
                            player.isLooping = true
                            view.start()
                        }
                    }
                },
                onRelease = { it.stopPlayback() },
            )
            !failed -> CircularProgressIndicator(color = Color.White)
        }
    }
}
