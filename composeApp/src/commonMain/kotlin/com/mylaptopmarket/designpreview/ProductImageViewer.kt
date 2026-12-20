package com.mylaptopmarket.designpreview

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import kotlin.math.abs

@Composable
fun ProductImageViewer(
    photos: List<String>,
    title: String,
    startIndex: Int = 0,
    onClose: () -> Unit,
    onShare: (() -> Unit)? = null,
) {
    val images = photos.filter { it.isNotBlank() }.distinct()
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true, dismissOnClickOutside = false),
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            if (images.isEmpty()) {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("This photo is unavailable", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    Text("Close", color = Color.White, modifier = Modifier.clickable(onClick = onClose).padding(12.dp))
                }
            } else {
                val pagerState = rememberPagerState(
                    initialPage = startIndex.coerceIn(0, images.lastIndex),
                    pageCount = { images.size },
                )
                var pageZoomed by remember { mutableStateOf(false) }
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    userScrollEnabled = !pageZoomed,
                ) { page ->
                    ZoomablePhoto(
                        url = images[page],
                        contentDescription = title,
                        active = page == pagerState.currentPage,
                        onZoomedChange = { zoomed ->
                            if (page == pagerState.currentPage) pageZoomed = zoomed
                        },
                        onDismiss = onClose,
                    )
                }
                LaunchedEffect(pagerState.currentPage) {
                    pageZoomed = false
                }
                ViewerChrome(
                    index = pagerState.currentPage,
                    total = images.size,
                    onClose = onClose,
                    onShare = onShare,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
                if (images.size > 1) {
                    Row(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.displayCutout))
                            .padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        repeat(images.size) { page ->
                            Box(
                                Modifier
                                    .padding(horizontal = 3.dp)
                                    .size(if (page == pagerState.currentPage) 8.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(if (page == pagerState.currentPage) Color.White else Color.White.copy(alpha = 0.45f)),
                            )
                        }
                    }
                }
            }
            if (images.isEmpty()) {
                ViewerChrome(
                    index = 0,
                    total = 0,
                    onClose = onClose,
                    onShare = onShare,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        }
    }
}

@Composable
private fun ViewerChrome(
    index: Int,
    total: Int,
    onClose: () -> Unit,
    onShare: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Close, contentDescription = "Close photo", tint = Color.White)
        }
        Spacer(Modifier.weight(1f))
        if (total > 0) {
            Text(
                "${index + 1} / $total",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        if (onShare != null) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(onClick = onShare),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Share, contentDescription = "Share photo", tint = Color.White)
            }
        } else {
            Spacer(Modifier.size(44.dp))
        }
    }
}

@Composable
private fun ZoomablePhoto(
    url: String,
    contentDescription: String,
    active: Boolean,
    onZoomedChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var scale by remember(url) { mutableFloatStateOf(1f) }
    var offset by remember(url) { mutableStateOf(Offset.Zero) }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    var loading by remember(url) { mutableStateOf(true) }
    var failed by remember(url) { mutableStateOf(false) }
    var attempt by remember(url) { mutableIntStateOf(0) }
    var dismissDrag by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(active) {
        if (!active) {
            scale = 1f
            offset = Offset.Zero
            dismissDrag = 0f
            onZoomedChange(false)
        }
    }
    LaunchedEffect(scale) {
        onZoomedChange(scale > 1.01f)
    }

    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { viewport = it }
            .pointerInput(url, scale) {
                detectTapGestures(
                    onDoubleTap = { tap ->
                        if (scale > 1.01f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                            offset = Offset(
                                (viewport.width / 2f - tap.x) * 1.5f,
                                (viewport.height / 2f - tap.y) * 1.5f,
                            ).bounded(scale, viewport)
                        }
                    },
                )
            }
            .pointerInput(url) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val next = (scale * zoom).coerceIn(1f, 5f)
                    val focus = Offset(centroid.x - viewport.width / 2f, centroid.y - viewport.height / 2f)
                    val zoomedOffset = if (next == scale) {
                        offset + pan
                    } else {
                        (offset + focus) * (next / scale) - focus + pan
                    }
                    scale = next
                    offset = if (next <= 1.01f) Offset.Zero else zoomedOffset.bounded(next, viewport)
                }
            }
            .pointerInput(scale) {
                if (scale > 1.01f) return@pointerInput
                detectVerticalDragGestures(
                    onVerticalDrag = { _, amount -> dismissDrag += amount },
                    onDragEnd = {
                        if (dismissDrag > 140f) onDismiss()
                        dismissDrag = 0f
                    },
                    onDragCancel = { dismissDrag = 0f },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        if (failed) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Photo could not be loaded", color = Color.White)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Retry",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .clickable {
                            failed = false
                            loading = true
                            attempt += 1
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        } else {
            androidx.compose.runtime.key(attempt) {
                AsyncImage(
                    model = url,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y + if (scale <= 1.01f) dismissDrag.coerceAtLeast(0f) else 0f
                            alpha = if (scale <= 1.01f) (1f - abs(dismissDrag) / 600f).coerceIn(0.4f, 1f) else 1f
                        },
                    onLoading = { loading = true },
                    onSuccess = { loading = false },
                    onError = {
                        loading = false
                        failed = true
                    },
                )
            }
            if (loading) {
                CircularProgressIndicator(color = Color.White)
            }
        }
    }
}

private fun Offset.bounded(scale: Float, viewport: IntSize): Offset {
    if (viewport.width == 0 || viewport.height == 0 || scale <= 1f) return Offset.Zero
    val maxX = viewport.width * (scale - 1f) / 2f
    val maxY = viewport.height * (scale - 1f) / 2f
    return Offset(x.coerceIn(-maxX, maxX), y.coerceIn(-maxY, maxY))
}
