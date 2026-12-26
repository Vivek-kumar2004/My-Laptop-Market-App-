package com.mylaptopmarket.designpreview

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylaptopmarket.network.SessionManager
import com.mylaptopmarket.repository.ApiProductRepository
import com.mylaptopmarket.util.GalleryShortPlayer
import com.mylaptopmarket.util.VideoCapture
import com.mylaptopmarket.util.VideoPicker
import com.mylaptopmarket.util.writeTempVideo
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private enum class ShortCreateMode { Choose, Independent, Linked }
private enum class ShortCreateStep { Select, Preview, Details }

@Composable
fun ShortsCreateFlow(store: PreviewStore, onClose: () -> Unit) {
    val session by SessionManager.currentSession.collectAsState()
    var mode by remember { mutableStateOf(ShortCreateMode.Choose) }
    var step by remember { mutableStateOf(ShortCreateStep.Select) }
    var video by remember { mutableStateOf<Pair<ByteArray, String>?>(null) }
    var caption by remember { mutableStateOf("") }
    var hashtags by remember { mutableStateOf("") }
    var productName by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var condition by remember { mutableStateOf("") }
    var linkedId by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var muted by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(true) }
    var trimStart by remember { mutableFloatStateOf(0f) }
    var trimEnd by remember { mutableFloatStateOf(1f) }
    var coverNote by remember { mutableStateOf("Cover uses the first playable frame.") }
    var previewUrl by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var compressing by remember { mutableStateOf(false) }
    var compressProgress by remember { mutableFloatStateOf(0f) }
    var progress by remember { mutableFloatStateOf(0f) }
    var failed by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var uploadJob by remember { mutableStateOf<Job?>(null) }
    val products = remember { ApiProductRepository() }
    val vendorId = session?.id?.toString()
    val mine = store.catalog.filter { it.dealerId == vendorId && !it.independentShort }
        .filter { search.isBlank() || it.name.contains(search, ignoreCase = true) }

    fun resetKeepVideo() {
        step = ShortCreateStep.Select
    }

    Box(
        Modifier.fillMaxSize().background(Color(0x990B1220)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            Modifier.fillMaxSize().clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !saving,
                onClick = onClose,
            ),
        )
        Column(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(PreviewColor.White)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.displayCutout))
                .padding(20.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when (mode) {
                        ShortCreateMode.Choose -> "Add a short"
                        ShortCreateMode.Independent -> "Create new short"
                        ShortCreateMode.Linked -> "Link existing stock"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = PreviewColor.Ink,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier.size(44.dp).clip(CircleShape).clickable(enabled = !saving, onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = PreviewColor.Ink)
                }
            }
            Spacer(Modifier.height(12.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    session == null -> {
                        Text("Log in to publish a short.", color = PreviewColor.Muted)
                        PrimaryButton("Log in") {
                            onClose()
                            store.open(PreviewRoute.Profile)
                        }
                    }
                    mode == ShortCreateMode.Choose -> {
                        ActionCard(
                            title = "Create New Short",
                            body = "Share a video directly from your camera or gallery.",
                        ) { mode = ShortCreateMode.Independent }
                        ActionCard(
                            title = "Link Existing Stock",
                            body = "Showcase a product from your existing stock.",
                        ) { mode = ShortCreateMode.Linked }
                    }
                    mode == ShortCreateMode.Linked && linkedId.isBlank() -> {
                        OutlinedTextField(search, { search = it }, label = { Text("Search your lots") }, modifier = Modifier.fillMaxWidth())
                        if (mine.isEmpty()) {
                            Text("No matching lots. You can still create an independent short.", color = PreviewColor.Muted)
                        }
                        mine.forEach { lot ->
                            Text(
                                lot.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, PreviewColor.Line, RoundedCornerShape(12.dp))
                                    .clickable {
                                        linkedId = lot.id
                                        productName = lot.name
                                        price = lot.price.takeIf { it > 0 }?.toString().orEmpty()
                                        quantity = lot.units.takeIf { it > 0 }?.toString().orEmpty()
                                        category = lot.category
                                        condition = lot.condition
                                    }
                                    .padding(12.dp),
                                color = PreviewColor.Ink,
                            )
                        }
                    }
                    step == ShortCreateStep.Select -> {
                        Text("Record a new video or choose one from your gallery.", color = PreviewColor.Muted, fontSize = 14.sp)
                        if (compressing) {
                            Text("Compressing video to 1080p…", color = PreviewColor.Ink, fontWeight = FontWeight.SemiBold)
                            LinearProgressIndicator(progress = { compressProgress.coerceIn(0.05f, 0.99f) }, modifier = Modifier.fillMaxWidth())
                        }
                        VideoCapture(
                            onVideoSelected = { bytes, mime ->
                                if (bytes.size > com.mylaptopmarket.util.SHORT_VIDEO_MAX_BYTES) {
                                    store.show(com.mylaptopmarket.util.SHORT_VIDEO_OVER_LIMIT)
                                } else {
                                    compressing = true
                                    compressProgress = 0.05f
                                    scope.launch {
                                        val prepared = runCatching {
                                            com.mylaptopmarket.util.prepareShortVideo(bytes, mime) { compressProgress = it }
                                        }.getOrElse {
                                            store.show(it.message ?: "Could not prepare this video.")
                                            compressing = false
                                            return@launch
                                        }
                                        if (prepared.bytes.size > com.mylaptopmarket.util.SHORT_VIDEO_MAX_BYTES) {
                                            store.show(com.mylaptopmarket.util.SHORT_VIDEO_OVER_LIMIT)
                                            compressing = false
                                            return@launch
                                        }
                                        video = prepared.bytes to prepared.mime
                                        previewUrl = writeTempVideo(prepared.bytes, prepared.mime)
                                        compressing = false
                                        step = ShortCreateStep.Preview
                                    }
                                }
                            },
                            onRejected = { reason -> store.show(reason) },
                        ) { openCamera ->
                            PrimaryButton("Record video", onClick = openCamera)
                        }
                        VideoPicker(
                            onVideoSelected = { bytes, mime ->
                                if (bytes.size > com.mylaptopmarket.util.SHORT_VIDEO_MAX_BYTES) {
                                    store.show(com.mylaptopmarket.util.SHORT_VIDEO_OVER_LIMIT)
                                } else {
                                    compressing = true
                                    compressProgress = 0.05f
                                    scope.launch {
                                        val prepared = runCatching {
                                            com.mylaptopmarket.util.prepareShortVideo(bytes, mime) { compressProgress = it }
                                        }.getOrElse {
                                            store.show(it.message ?: "Could not prepare this video.")
                                            compressing = false
                                            return@launch
                                        }
                                        if (prepared.bytes.size > com.mylaptopmarket.util.SHORT_VIDEO_MAX_BYTES) {
                                            store.show(com.mylaptopmarket.util.SHORT_VIDEO_OVER_LIMIT)
                                            compressing = false
                                            return@launch
                                        }
                                        video = prepared.bytes to prepared.mime
                                        previewUrl = writeTempVideo(prepared.bytes, prepared.mime)
                                        compressing = false
                                        step = ShortCreateStep.Preview
                                    }
                                }
                            },
                            onRejected = { reason -> store.show(reason) },
                        ) { openGallery ->
                            OutlineButton("Choose from gallery", onClick = openGallery)
                        }
                        OutlineButton("Cancel") {
                            if (mode == ShortCreateMode.Linked) linkedId = "" else mode = ShortCreateMode.Choose
                        }
                    }
                    step == ShortCreateStep.Preview -> {
                        Text("Preview", fontWeight = FontWeight.SemiBold, color = PreviewColor.Ink)
                        Box(Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(16.dp)).background(Color.Black)) {
                            if (previewUrl.isNotBlank()) {
                                GalleryShortPlayer(
                                    url = previewUrl,
                                    modifier = Modifier.fillMaxSize(),
                                    playing = playing,
                                    muted = muted,
                                )
                            }
                            Text(
                                "Video selected · ${(video?.first?.size ?: 0) / 1024} KB",
                                color = Color.White,
                                modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlineButton(if (playing) "Pause" else "Play", compact = true) { playing = !playing }
                            OutlineButton(if (muted) "Unmute" else "Mute", compact = true) { muted = !muted }
                        }
                        Text("Trim start ${(trimStart * 100).toInt()}%", color = PreviewColor.Muted, fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlineButton("Start later", compact = true) { trimStart = (trimStart + 0.05f).coerceAtMost(trimEnd - 0.1f) }
                            OutlineButton("End sooner", compact = true) { trimEnd = (trimEnd - 0.05f).coerceAtLeast(trimStart + 0.1f) }
                        }
                        Text(coverNote, color = PreviewColor.Muted, fontSize = 13.sp)
                        OutlineButton("Use current frame as cover", compact = true) {
                            coverNote = "Cover frame selected from the preview."
                        }
                        OutlineButton("Replace video") { resetKeepVideo() }
                        PrimaryButton("Continue") { step = ShortCreateStep.Details }
                    }
                    else -> {
                        OutlinedTextField(caption, { caption = it }, label = { Text("Caption") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(hashtags, { hashtags = it }, label = { Text("Hashtags") }, modifier = Modifier.fillMaxWidth())
                        if (mode == ShortCreateMode.Independent) {
                            OutlinedTextField(productName, { productName = it }, label = { Text("Product name (optional)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(price, { price = it.filter(Char::isDigit) }, label = { Text("Price (optional)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(quantity, { quantity = it.filter(Char::isDigit) }, label = { Text("Quantity (optional)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(category, { category = it }, label = { Text("Product category (optional)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(condition, { condition = it }, label = { Text("Condition (optional)") }, modifier = Modifier.fillMaxWidth())
                            if (store.catalog.any { it.dealerId == vendorId }) {
                                Text("Link existing stock (optional)", fontWeight = FontWeight.SemiBold)
                                store.catalog.filter { it.dealerId == vendorId }.take(8).forEach { lot ->
                                    ChoiceChip(lot.name, linkedId == lot.id) { linkedId = if (linkedId == lot.id) "" else lot.id }
                                }
                            }
                        } else {
                            Text("Linked lot details will be attached automatically.", color = PreviewColor.Muted, fontSize = 13.sp)
                        }
                        if (failed.isNotBlank()) Text(failed, color = PreviewColor.Danger, fontSize = 13.sp)
                        if (saving) {
                            LinearProgressIndicator(progress = { progress.coerceIn(0.05f, 0.95f) }, modifier = Modifier.fillMaxWidth())
                            OutlineButton("Cancel upload") {
                                uploadJob?.cancel()
                                uploadJob = null
                                saving = false
                                progress = 0f
                                failed = "Upload cancelled. Your details are still here."
                            }
                        }
                        PrimaryButton(if (saving) "Publishing..." else "Publish Short") {
                            val vendor = session ?: return@PrimaryButton
                            val picked = video
                            if (saving) return@PrimaryButton
                            if (picked == null) {
                                store.show("Choose a video first")
                                return@PrimaryButton
                            }
                            saving = true
                            failed = ""
                            progress = 0.2f
                            uploadJob = scope.launch {
                                val published = products.publishShort(
                                    vendorId = vendor.id,
                                    video = picked.first,
                                    mime = picked.second,
                                    productId = linkedId.takeIf { it.isNotBlank() && !it.startsWith("short-") },
                                    caption = caption.trim(),
                                    hashtags = hashtags.trim(),
                                    productName = productName.trim(),
                                    price = price.trim(),
                                    quantity = quantity.trim(),
                                    category = category.trim(),
                                    condition = condition.trim(),
                                )
                                progress = 0.9f
                                saving = false
                                uploadJob = null
                                published.onSuccess { item ->
                                    val lot = shortsToLots(listOf(item), store.catalog).firstOrNull()
                                    if (lot != null) {
                                        store.shorts = (listOf(lot) + store.shorts).distinctBy { it.videoUrl }
                                        if (!lot.independentShort) {
                                            store.mergeLots(listOf(store.lot(lot.linkedLotId.ifBlank { lot.id }).copy(videoUrl = item.url, linkedVideoUrl = item.url)))
                                        }
                                    }
                                    store.retry()
                                    store.show("Short published")
                                    onClose()
                                    store.tab(PreviewRoute.Videos(lot?.id))
                                }.onFailure { error ->
                                    failed = error.message ?: "Could not publish this short. Your details are still here."
                                    if (failed.contains("not found", ignoreCase = true) || failed.contains("404")) {
                                        failed = "Independent Shorts need the updated Shorts service. Your video and details are still here."
                                    }
                                }
                            }
                        }
                        OutlineButton("Back to preview") { step = ShortCreateStep.Preview }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionCard(title: String, body: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, PreviewColor.Line, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(title, fontWeight = FontWeight.Bold, color = PreviewColor.Ink, fontSize = 16.sp)
        Text(body, color = PreviewColor.Muted, fontSize = 13.sp)
    }
}
