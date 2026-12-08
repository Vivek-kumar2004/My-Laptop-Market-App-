package com.mylaptopmarket.designpreview

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Monitor
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val fieldColors
    @Composable get() = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = PreviewColor.Blue,
        unfocusedBorderColor = Color(0xFFCBD5E1),
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White,
        cursorColor = PreviewColor.Blue,
    )

@Composable
private fun Page(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        content()
    }
}

@Composable
fun HomeScreen(store: PreviewStore) {
    Column(Modifier.fillMaxSize()) {
        AppHeader(store)
        if (!store.ready) {
            Page { SkeletonCards() }
            return
        }
        if (store.failed) {
            Page { ErrorState(store.loadError) { store.retry() } }
            return
        }
        Page {
            Text("Good morning, Shaizan", color = PreviewColor.Muted, fontSize = 14.sp)
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    "Your daily business edge.",
                    modifier = Modifier.weight(1f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 27.sp,
                    lineHeight = 32.sp,
                    color = PreviewColor.Ink,
                )
                StatusChip("B2B ONLY", filled = true)
            }
            SearchField(
                store.query,
                store.t("Search laptops, brand, CPU, city", "लैपटॉप, ब्रांड, CPU, शहर"),
            ) {
                store.query = it
                store.failed = it.equals("error", ignoreCase = true)
            }
            ArrowRow(store.t("Stock Videos", "स्टॉक वीडियो")) { store.tab(PreviewRoute.Videos()) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    store.t("New Lots Near You", "नए लॉट, आपके पास"),
                    modifier = Modifier.weight(1f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                )
                Text(
                    store.t("All lots →", "सभी लॉट →"),
                    color = PreviewColor.Blue,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { store.tab(PreviewRoute.Market) },
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Icon(Icons.Outlined.Place, contentDescription = null, tint = PreviewColor.Blue, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Selected stock across India", modifier = Modifier.weight(1f), color = PreviewColor.Blue, fontSize = 13.sp)
                Text("LIVE", color = PreviewColor.Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                store.lots().forEach { lot ->
                    LotCard(store, lot, Modifier.width(210.dp))
                }
            }
            Text("Hot Requirements", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Row {
                Text("Post yours →", color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable {
                    store.open(PreviewRoute.PostRequirement)
                })
            }
            store.requirements().forEach { item ->
                RequirementCard(store, item)
            }
            Text("Live stock from My Laptop Market", color = PreviewColor.Muted, fontSize = 12.sp)
        }
    }
}

@Composable
fun MarketScreen(store: PreviewStore, savedOnly: Boolean) {
    val lots = store.lots()
    Column(Modifier.fillMaxSize()) {
        AppHeader(store, savedAction = true)
        Page {
            Text("Your marketplace", color = PreviewColor.Muted, fontSize = 14.sp)
            Text(if (savedOnly) "Saved lots" else "Market", fontWeight = FontWeight.Bold, fontSize = 27.sp)
            Text(if (savedOnly) "Saved for later" else "Available stock", color = PreviewColor.Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Filters", selected = false) { store.open(PreviewRoute.Filters) }
            }
            SearchField(store.query, "Search stock") { store.query = it }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                store.brandOptions().forEach { brand ->
                    ChoiceChip(brand, store.brand == brand) { store.brand = brand }
                }
            }
            if (!store.ready) {
                SkeletonCards()
            } else if (store.failed) {
                ErrorState(store.loadError) { store.retry() }
            } else if (lots.isEmpty()) {
                EmptyState(
                    title = if (savedOnly) "Your shortlist starts here" else "No matching stock",
                    body = if (savedOnly) "Tap the heart on any product to save it." else "Try another brand, city, or search.",
                    action = "Explore all stock",
                ) {
                    store.brand = "All stock"
                    store.city = "All locations"
                    store.query = ""
                    store.tab(PreviewRoute.Market)
                }
            } else {
                lots.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { lot -> LotCard(store, lot, Modifier.weight(1f)) }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            Text("Live stock from My Laptop Market", color = PreviewColor.Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun RequirementCard(store: PreviewStore, item: Requirement) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, PreviewColor.Line, RoundedCornerShape(16.dp))
            .clickable { store.open(PreviewRoute.RequirementDetail(item.id)) }
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("BUY REQUIREMENT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PreviewColor.Muted, modifier = Modifier.weight(1f))
            StatusChip(if (item.urgent) "Urgent" else "Open", amber = item.urgent, filled = !item.urgent)
        }
        Spacer(Modifier.height(6.dp))
        Text(item.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(item.spec, color = PreviewColor.Muted, fontSize = 13.sp)
        Text(item.budget, color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Text("${item.place} · ${item.whenLabel}", color = PreviewColor.Muted, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        Text("Send quote →", color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold)
    }
}

private val SellBlue = Color(0xFF0B57D0)
private val SellInk = Color(0xFF191B23)
private val SellMuted = Color(0xFF5C5E67)
private val SellLine = Color(0xFFE2E8F0)
private val SellTrack = Color(0xFFE7E7F2)
private val SellPill = Color(0xFFEEF0FF)
private val SellSoft = Color(0xFFF3F3FD)

@Composable
fun SellScreen(store: PreviewStore) {
    val form = store.sell
    val step = form.step
    Column(Modifier.fillMaxSize().background(Color(0xFFF4F7FB))) {
        SellHeader(step) { store.back() }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            SellCard(
                title = sellStepTitle(step),
                required = step !in setOf(5, 7, 9),
                hint = sellStepHint(step),
            ) {
                when (step) {
                    1 -> SellInput(
                        value = form.name,
                        onValue = { form.name = it },
                        placeholder = "e.g. HP EliteBook 840 G7",
                    )
                    2 -> SellInput(
                        value = form.quantity,
                        onValue = { form.quantity = it.filter(Char::isDigit) },
                        placeholder = "e.g. 50",
                        number = true,
                        suffix = "units",
                    )
                    3 -> SellCategoryMenu(form.category) { form.category = it }
                    4 -> SellInput(
                        value = form.description,
                        onValue = { form.description = it },
                        placeholder = "e.g. Core i5 10th Gen, 16 GB RAM, 512 GB NVMe SSD, 80%+ battery health, original adapters included.",
                        singleLine = false,
                    )
                    5 -> SellConditionPicker(form.condition) { form.condition = it }
                    6 -> {
                        Text("Original price (₹)", color = SellInk, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        SellInput(
                            value = form.originalPrice,
                            onValue = { form.originalPrice = it.filter(Char::isDigit) },
                            placeholder = "e.g. 28500",
                            number = true,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text("Selling price (₹)", color = SellInk, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        SellInput(
                            value = form.sellingPrice,
                            onValue = { form.sellingPrice = it.filter(Char::isDigit) },
                            placeholder = "e.g. 24500",
                            number = true,
                        )
                    }
                    7 -> SellUploadTile(
                        icon = if (form.frontPhoto) Icons.Outlined.Check else Icons.Outlined.AddAPhoto,
                        title = if (form.frontPhoto) "Front photo added" else "Tap to upload front photo",
                        subtitle = if (form.frontPhoto) "Tap to remove" else "JPG or PNG, up to 10 MB",
                        added = form.frontPhoto,
                    ) { form.frontPhoto = !form.frontPhoto }
                    8 -> SellImageGrid(form.images, { if (form.images < sellImageSlots.size) form.images += 1 }) {
                        if (form.images > 0) form.images -= 1
                    }
                    else -> SellUploadTile(
                        icon = if (form.video) Icons.Outlined.Check else Icons.Outlined.Videocam,
                        title = if (form.video) "Stock video added" else "Tap to upload stock video",
                        subtitle = if (form.video) "Tap to remove · demo clip" else "MP4 or MOV, up to 60 seconds",
                        added = form.video,
                    ) { form.video = !form.video }
                }
            }
        }
        Column(
            Modifier
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (step == 9) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SellPrevious { store.back() }
                    SellContinue("Create stock draft", Modifier.weight(1f)) { publishSell(store, keepVideo = true) }
                }
                SellSkip("Skip video & publish") { publishSell(store, keepVideo = false) }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (step > 1) SellPrevious { store.back() }
                    SellContinue("Continue", Modifier.weight(1f)) { advanceSell(store) }
                }
                if (step == 5 || step == 7) {
                    SellSkip("Skip this optional step") { skipSellOptional(store) }
                }
            }
        }
    }
}

private fun sellDraftSummary(draft: SellDraft): String {
    val grade = draft.condition.ifBlank { "Condition skipped" }
    val media = buildList {
        if (draft.frontPhoto) add("front photo")
        if (draft.imageCount > 0) add("${draft.imageCount} photos")
        if (draft.video) add("video")
    }.joinToString(", ").ifBlank { "no media" }
    val category = draft.category.ifBlank { "Uncategorised" }
    return "$category · ${draft.quantity} units\n${rupee(draft.price)} selling · $grade\n$media · Draft only"
}

private fun sellStepTitle(step: Int): String = when (step) {
    1 -> "Product"
    2 -> "Stock quantity"
    3 -> "Category"
    4 -> "Description"
    5 -> "Condition"
    6 -> "Price"
    7 -> "Front photo"
    8 -> "Product images"
    else -> "Video"
}

private fun sellStepHint(step: Int): String = when (step) {
    1 -> "Name the lot buyers will see on the market."
    2 -> "Enter total available units in this lot manually."
    3 -> "Choose the hardware category from the dropdown menu."
    4 -> "Add CPU, RAM, SSD, battery health, and adapter details manually."
    5 -> "Select the cosmetic and hardware grade of the stock."
    6 -> "Set both original reference price and your B2B selling price per unit."
    7 -> "Upload a clean cover photo of the laptop lid or front view."
    8 -> "Add photos of keyboard, ports, screen, and bulk lot stack."
    else -> "Upload a 15–30s inspection clip to feature in Stock Shorts."
}

private fun advanceSell(store: PreviewStore) {
    val form = store.sell
    val problem = when (form.step) {
        1 -> if (form.name.isBlank()) "Add the product name" else null
        2 -> if ((form.quantity.toIntOrNull() ?: 0) < 1) "Enter the number of units" else null
        3 -> if (form.category.isBlank()) "Choose a category" else null
        4 -> if (form.description.isBlank()) "Add a description" else null
        6 -> when {
            form.originalPrice.isBlank() -> "Enter the original price"
            form.sellingPrice.isBlank() -> "Enter the selling price"
            else -> null
        }
        8 -> if (form.images < 1) "Add at least one product photo" else null
        else -> null
    }
    if (problem != null) store.show(problem) else if (form.step < 9) form.step += 1
}

private fun skipSellOptional(store: PreviewStore) {
    val form = store.sell
    when (form.step) {
        5 -> {
            form.condition = ""
            form.step = 6
        }
        7 -> {
            form.frontPhoto = false
            form.step = 8
        }
    }
}

private fun publishSell(store: PreviewStore, keepVideo: Boolean) {
    val form = store.sell
    val quantity = form.quantity.toIntOrNull()
    val price = form.sellingPrice.toIntOrNull()
    if (form.name.isBlank() || quantity == null || price == null || form.category.isBlank() || form.images < 1) {
        store.show("Finish the required steps before publishing")
        return
    }
    store.drafts = store.drafts + SellDraft(
        name = form.name.trim(),
        quantity = quantity,
        price = price,
        condition = form.condition,
        category = form.category,
        description = form.description.trim(),
        originalPrice = form.originalPrice.toIntOrNull() ?: 0,
        frontPhoto = form.frontPhoto,
        imageCount = form.images,
        video = keepVideo && form.video,
    )
    form.reset()
    store.show("Draft saved on this phone only")
    store.back()
}

@Composable
private fun SellHeader(step: Int, onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color.White)
            .border(width = 1.dp, color = SellLine)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = SellInk)
            }
            Spacer(Modifier.width(8.dp))
            Text("Sell stock", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 22.sp, color = SellInk)
            Text(
                "Step $step of 9",
                color = Color(0xFF0041A2),
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(SellPill)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(SellTrack),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(step / 9f)
                    .background(SellBlue),
            )
        }
    }
}

@Composable
private fun SellCard(
    title: String,
    required: Boolean,
    hint: String,
    content: @Composable () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, SellLine, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 20.sp, color = SellInk)
            if (required) {
                Text("Required", color = Color(0xFF0041A2), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            } else {
                Text(
                    "Optional",
                    color = SellMuted,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(SellSoft)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        Text(hint, color = SellMuted, fontSize = 14.sp, lineHeight = 20.sp)
        content()
    }
}

@Composable
private fun SellInput(
    value: String,
    onValue: (String) -> Unit,
    placeholder: String,
    number: Boolean = false,
    singleLine: Boolean = true,
    suffix: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, color = SellMuted) },
        suffix = suffix?.let { label -> { Text(label, color = SellMuted, fontWeight = FontWeight.SemiBold) } },
        shape = RoundedCornerShape(12.dp),
        colors = fieldColors,
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 5,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
    )
}

@Composable
private fun SellCategoryMenu(selected: String, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .border(1.dp, if (open) SellBlue else SellLine, RoundedCornerShape(12.dp))
                .clickable { open = !open }
                .padding(horizontal = 14.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (selected.isBlank()) "Choose category" else selected,
                modifier = Modifier.weight(1f),
                color = if (selected.isBlank()) SellMuted else SellInk,
                fontSize = 16.sp,
            )
            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = SellMuted)
        }
        if (open) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, SellLine, RoundedCornerShape(12.dp))
                    .background(Color.White),
            ) {
                sellCategories.forEach { option ->
                    Text(
                        option,
                        color = if (option == selected) SellBlue else SellInk,
                        fontWeight = if (option == selected) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelect(option)
                                open = false
                            }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SellConditionPicker(selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        sellConditions.forEach { option ->
            val on = option == selected
            Text(
                option,
                color = if (on) Color.White else SellInk,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (on) SellBlue else Color.White)
                    .border(1.dp, if (on) SellBlue else SellLine, RoundedCornerShape(999.dp))
                    .clickable { onSelect(option) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun SellUploadTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    added: Boolean,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (added) Color(0xFFE8F0FE) else SellSoft)
            .dashedBorder(if (added) SellBlue else SellLine, 16.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 28.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(SellPill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = SellBlue)
        }
        Text(title, color = SellInk, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        Text(subtitle, color = SellMuted, fontSize = 13.sp)
    }
}

@Composable
private fun SellImageGrid(count: Int, onAdd: () -> Unit, onRemove: () -> Unit) {
    val cells = listOf("add") + sellImageSlots
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        cells.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { cell ->
                    if (cell == "add") {
                        SellImageCell(
                            icon = Icons.Outlined.AddPhotoAlternate,
                            label = "Add photos",
                            filled = false,
                            modifier = Modifier.weight(1f),
                            onClick = onAdd,
                        )
                    } else {
                        val index = sellImageSlots.indexOf(cell)
                        val filled = index < count
                        SellImageCell(
                            icon = sellSlotIcon(cell),
                            label = cell,
                            filled = filled,
                            modifier = Modifier.weight(1f),
                            onClick = { if (filled) onRemove() },
                        )
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Text(
            if (count == 0) "Tap Add photos for each view." else "$count of ${sellImageSlots.size} added. Tap a filled photo to remove the last one.",
            color = SellMuted,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun SellImageCell(
    icon: ImageVector,
    label: String,
    filled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .height(96.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (filled) Color(0xFFE8F0FE) else SellSoft)
            .then(if (filled) Modifier.border(1.dp, SellBlue, RoundedCornerShape(12.dp)) else Modifier.dashedBorder(SellLine, 12.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (label == "Add photos" || filled) SellBlue else SellMuted)
        Spacer(Modifier.height(4.dp))
        Text(label, color = if (label == "Add photos") SellBlue else SellMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

private fun sellSlotIcon(slot: String): ImageVector = when (slot) {
    "Keyboard" -> Icons.Outlined.LaptopMac
    "Ports" -> Icons.Outlined.Usb
    "Screen" -> Icons.Outlined.Monitor
    else -> Icons.Outlined.Inventory2
}

@Composable
private fun SellPrevious(onClick: () -> Unit) {
    Text(
        "Previous",
        color = SellInk,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White)
            .border(1.dp, SellLine, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
    )
}

@Composable
private fun SellContinue(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(48.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(SellBlue)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

@Composable
private fun SellSkip(label: String, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(
            label,
            color = SellMuted,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(vertical = 8.dp, horizontal = 12.dp),
        )
    }
}

private fun Modifier.dashedBorder(color: Color, radius: androidx.compose.ui.unit.Dp): Modifier = drawBehind {
    val stroke = 2.dp.toPx()
    drawRoundRect(
        color = color,
        style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)),
        cornerRadius = CornerRadius(radius.toPx(), radius.toPx()),
    )
}

@Composable
fun OrdersScreen(store: PreviewStore) {
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Orders") { store.back() }
        Page {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Buying", store.orderSide == "Buying") { store.orderSide = "Buying" }
                ChoiceChip("Selling", store.orderSide == "Selling") { store.orderSide = "Selling" }
            }
            if (store.orderSide == "Buying") {
                if (store.orders.isEmpty()) {
                    EmptyState(
                        "No buying orders yet",
                        "This preview does not process purchases, payments or escrow.",
                        "Browse market",
                    ) { store.tab(PreviewRoute.Market) }
                } else {
                    store.orders.forEach { order ->
                        val item = store.lot(order.lotId)
                        InfoCard(
                            title = item.name,
                            body = "${order.quantity} units · ${rupee(order.price)} / unit\n${shipmentSteps[order.step]}",
                            action = "Track order",
                        ) { store.open(PreviewRoute.Tracking(order.id)) }
                    }
                }
            } else if (store.drafts.isEmpty()) {
                EmptyState(
                    "No selling orders yet",
                    "This preview does not process purchases, payments or escrow.",
                    "Create a draft",
                ) { store.open(PreviewRoute.Sell) }
            } else {
                store.drafts.forEach { draft ->
                    InfoCard(
                        title = draft.name,
                        body = sellDraftSummary(draft),
                        action = "Edit is session-only",
                    ) { store.show("Drafts stay on this phone until you close the preview") }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(store: PreviewStore) {
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Your account") { store.back() }
        Page {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(PreviewColor.BlueSoft),
                contentAlignment = Alignment.Center,
            ) {
                Text("SS", fontWeight = FontWeight.Bold, color = PreviewColor.BlueDeep, fontSize = 20.sp)
            }
            Text("Shaizan Siddiqui", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("Dealer account · Preview profile", color = PreviewColor.Muted)
            ArrowRow("Explore dealer profiles") { store.open(PreviewRoute.DealerNetwork) }
            Note("This is a design prototype. Account settings and verification are not connected to a live service.")
        }
    }
}

@Composable
fun VideosScreen(store: PreviewStore) {
    val lots = store.catalog
    if (lots.isEmpty()) {
        Column(Modifier.fillMaxSize()) {
            if (!store.ready) {
                Page { SkeletonCards() }
            } else if (store.failed) {
                Page { ErrorState(store.loadError) { store.retry() } }
            } else {
                Page {
                    EmptyState("No live stock yet", "The server returned an empty catalogue.", "Reload") { store.retry() }
                }
            }
        }
        return
    }
    VideoFeed(store, lots)
}

@Composable
private fun VideoFeed(store: PreviewStore, lots: List<Lot>) {
    val startId = (store.route as? PreviewRoute.Videos)?.startId
    val initial = lots.indexOfFirst { it.id == startId }.let { if (it < 0) 0 else it }
    val pagerState = rememberPagerState(initialPage = initial, pageCount = { lots.size })
    val progress = remember { Animatable(0f) }
    var paused by remember { mutableStateOf(false) }
    val rooted = store.stack.size == 1
    // Do not restart this when currentPage changes. That used to cancel the
    // scroll halfway, at the moment the next short became the current page.
    LaunchedEffect(paused) {
        if (paused) return@LaunchedEffect
        while (true) {
            val pageAtStart = pagerState.currentPage
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 7000, easing = LinearEasing))
            if (lots.size <= 1) continue
            if (pagerState.isScrollInProgress || pagerState.currentPage != pageAtStart) continue
            val next = (pageAtStart + 1) % lots.size
            pagerState.animateScrollToPage(next)
        }
    }
    Box(Modifier.fillMaxSize().background(Color(0xFF0B1220))) {
        VerticalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            ShortPage(
                store = store,
                item = lots[page],
                page = page,
                pageCount = lots.size,
                progress = if (page == pagerState.currentPage) progress.value else if (page < pagerState.currentPage) 1f else 0f,
                paused = paused,
                rooted = rooted,
                onTogglePause = { paused = !paused },
            )
        }
    }
}

@Composable
private fun ShortPage(
    store: PreviewStore,
    item: Lot,
    page: Int,
    pageCount: Int,
    progress: Float,
    paused: Boolean,
    rooted: Boolean,
    onTogglePause: () -> Unit,
) {
    val seller = store.dealer(item.dealerId)
    val saved = item.id in store.saved
    val backdrop = when (item.brand) {
        "HP" -> Color(0xFF102848)
        "Dell" -> Color(0xFF0E2E38)
        "Lenovo" -> Color(0xFF1C2436)
        else -> Color(0xFF0B1220)
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(backdrop),
    ) {
        Box(
            Modifier
                .align(Alignment.Center)
                .clickable(onClick = onTogglePause),
            contentAlignment = Alignment.Center,
        ) {
            LotPhoto(item, Modifier.width(260.dp).height(180.dp))
            if (paused) {
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.Icon(
                        Icons.Outlined.PlayArrow,
                        contentDescription = "Paused",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .height(220.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xE60B1220)),
                    ),
                ),
        )
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(pageCount) { index ->
                    val fraction = when {
                        index < page -> 1f
                        index > page -> 0f
                        else -> progress.coerceIn(0f, 1f)
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.28f)),
                    ) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .background(Color.White),
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (rooted) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { store.menuOpen = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.material3.Icon(Icons.Outlined.Menu, contentDescription = "Menu", tint = Color.White)
                    }
                } else {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { store.back() },
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.material3.Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Go back",
                            tint = Color.White,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text("Shorts", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 72.dp, bottom = 20.dp),
        ) {
            Text(seller.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(item.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 24.sp)
            Text("${rupee(item.price)} / unit · ${item.units} units", color = Color.White.copy(alpha = 0.86f), fontSize = 14.sp)
            Text(item.category.ifBlank { "Live stock" }, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
            if (page == 0) {
                Spacer(Modifier.height(8.dp))
                Text("Swipe up for the next short", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
            }
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .clickable { store.open(PreviewRoute.LotDetail(item.id)) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text("View lot", color = PreviewColor.Ink, fontWeight = FontWeight.SemiBold)
            }
        }
        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .clickable {
                        store.saved = if (saved) store.saved - item.id else store.saved + item.id
                    },
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.material3.Icon(
                    if (saved) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Save",
                    tint = if (saved) Color(0xFFFF8A80) else Color.White,
                )
            }
        }
    }
}

@Composable
fun LotDetailScreen(store: PreviewStore, item: Lot) {
    val seller = store.dealer(item.dealerId)
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Stock details") { store.back() }
        Page {
            LotPhoto(item, Modifier.fillMaxWidth().height(220.dp)) { store.open(PreviewRoute.Videos(item.id)) }
            Text(item.category.ifBlank { "Live stock" }, color = PreviewColor.Muted, fontSize = 12.sp)
            Text("${item.units} units in stock", color = PreviewColor.Blue, fontWeight = FontWeight.Bold)
            Text(item.name, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            val specLine = listOf(item.cpu, item.generation, item.ram, item.storage).filter { it.isNotBlank() }
            if (specLine.isNotEmpty()) {
                Text(specLine.joinToString(" · "), color = PreviewColor.Muted)
            }
            if (item.originalPrice > item.price && item.price > 0) {
                Text("Original ${rupee(item.originalPrice)}", color = PreviewColor.Muted)
            }
            Text(
                if (item.price > 0) "${rupee(item.price)} / unit" else "Ask for price",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
            Text("About this stock", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Note(item.description.ifBlank { "The dealer has not added a written description for this lot." })
            if (seller.phone.isNotBlank()) {
                Text("Dealer phone ${seller.phone}", fontWeight = FontWeight.SemiBold, color = PreviewColor.Ink)
            }
            Text("Meet the dealer", fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .clickable { store.open(PreviewRoute.DealerProfile(seller.id)) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Initials(seller.initials)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(seller.name, fontWeight = FontWeight.Bold)
                    Text(seller.city, color = PreviewColor.Muted, fontSize = 13.sp)
                }
            }
            PrimaryButton("Make Offer") { store.open(PreviewRoute.MakeOffer(item.id)) }
            OutlineButton("View dealer profile") { store.open(PreviewRoute.DealerProfile(seller.id)) }
            OutlineButton("Contact dealer") { store.open(PreviewRoute.Messages(seller.id)) }
        }
    }
}

@Composable
fun OfferScreen(store: PreviewStore, item: Lot) {
    var qty by remember { mutableStateOf("10") }
    var price by remember { mutableStateOf(item.price.toString()) }
    val quantity = qty.toIntOrNull() ?: 0
    val unit = price.toIntOrNull() ?: 0
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Make Offer") { store.back() }
        Page {
            Text(item.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Note("Demo offer, not sent to seller")
            FieldLabel("Quantity")
            OutlinedTextField(qty, { qty = it.filter(Char::isDigit) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = fieldColors, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            FieldLabel("Price per unit (₹)")
            OutlinedTextField(price, { price = it.filter(Char::isDigit) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = fieldColors, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Text("Offer total", color = PreviewColor.Muted, fontSize = 13.sp)
            Text(rupee(quantity * unit), fontWeight = FontWeight.Bold, fontSize = 24.sp)
            PrimaryButton("Save demo offer") {
                if (quantity < 1 || unit < 1) {
                    store.show("Enter a quantity and a price")
                } else {
                    store.offers = store.offers + OfferDraft(item.id, quantity, unit)
                    store.show("Saved on this phone only")
                    store.replace(PreviewRoute.MyOffers)
                }
            }
        }
    }
}

@Composable
fun MyOffersScreen(store: PreviewStore) {
    Column(Modifier.fillMaxSize()) {
        SheetHeader("My Offers") { store.back() }
        Page {
            Note("Session-only offers. Nothing is sent to real dealers.")
            if (store.offers.isEmpty()) {
                EmptyState("No offers yet", "Make an offer from a lot to see it here.", "Back to market") {
                    store.tab(PreviewRoute.Market)
                }
            } else {
                store.offers.forEach { offer ->
                    val item = store.lot(offer.lotId)
                    InfoCard(
                        title = item.name,
                        body = "${offer.quantity} units · ${rupee(offer.price)} / unit\nTotal ${rupee(offer.quantity * offer.price)}",
                        action = "Review checkout",
                    ) { store.open(PreviewRoute.Checkout(item.id)) }
                }
            }
        }
    }
}

@Composable
fun FilterScreen(store: PreviewStore) {
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Filter stock") { store.back() }
        Page {
            Text("Dealer location", fontWeight = FontWeight.SemiBold)
            store.locationOptions().forEach { city -> ChoiceChip(city, store.city == city) { store.city = city } }
            Text("Sort by", fontWeight = FontWeight.SemiBold)
            sorts.forEach { sort -> ChoiceChip(sort, store.sort == sort) { store.sort = sort } }
            PrimaryButton("Show matching stock") { store.back() }
        }
    }
}

@Composable
fun RequirementDetailScreen(store: PreviewStore, item: Requirement) {
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Requirement details") { store.back() }
        Page {
            Text("SAMPLE BUY REQUIREMENT", color = PreviewColor.Amber, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text("Connect with a bulk buyer", fontWeight = FontWeight.Bold, fontSize = 24.sp)
            Text(item.title, fontWeight = FontWeight.SemiBold)
            Text(item.spec, color = PreviewColor.Muted)
            Text(item.budget, color = PreviewColor.Blue, fontWeight = FontWeight.Bold)
            Text("${item.place} · ${item.whenLabel}", color = PreviewColor.Muted)
            Note("Requirements on Home are illustrative. Live quotes and buyer conversations are not connected in this preview.")
            PrimaryButton("Post your requirement") { store.open(PreviewRoute.PostRequirement) }
        }
    }
}

@Composable
fun PostRequirementScreen(store: PreviewStore) {
    var name by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("") }
    var budget by remember { mutableStateOf("") }
    var condition by remember { mutableStateOf(conditions.first()) }
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Requirements") { store.back() }
        Page {
            Note("Tell dealers exactly what your business needs. This is a session-only demo.")
            FieldLabel("Product name")
            OutlinedTextField(name, { name = it }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = fieldColors, singleLine = true)
            FieldLabel("Quantity")
            OutlinedTextField(qty, { qty = it.filter(Char::isDigit) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = fieldColors, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            FieldLabel("Target budget per unit (₹)")
            OutlinedTextField(budget, { budget = it.filter(Char::isDigit) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = fieldColors, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            FieldLabel("Condition")
            conditions.forEach { option -> ChoiceChip(option, condition == option) { condition = option } }
            PrimaryButton("Post requirement") {
                val quantity = qty.toIntOrNull()
                val money = budget.toIntOrNull()
                if (name.isBlank() || quantity == null || money == null) {
                    store.show("Add a product, quantity, and budget")
                } else {
                    store.posted = listOf(
                        Requirement(
                            id = "local-${store.posted.size}",
                            title = "$quantity × $name",
                            spec = condition,
                            budget = "${rupee(money)} / unit",
                            place = "Your city",
                            whenLabel = "Just now",
                            urgent = false,
                        ),
                    ) + store.posted
                    store.show("Requirement saved on this phone only")
                    store.tab(PreviewRoute.Home)
                }
            }
        }
    }
}

@Composable
fun DealerScreen(store: PreviewStore, seller: Dealer) {
    var tab by remember { mutableStateOf("Stock") }
    var composing by remember { mutableStateOf(false) }
    var post by remember { mutableStateOf("") }
    var posts by remember { mutableStateOf(listOf("Fresh stock available. ${seller.name} has sample units ready to discuss.")) }
    val stock = store.catalog.filter { it.dealerId == seller.id }
    val following = seller.id in store.followed
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Dealer profile") { store.back() }
        Page {
            Text("THE PEOPLE BEHIND THE STOCK", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PreviewColor.Muted)
            Initials(seller.initials)
            Text("Demo dealer", color = PreviewColor.Muted, fontSize = 12.sp)
            Text(seller.name, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            Text("${seller.city}, India", color = PreviewColor.Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column { Text("${stock.size}", fontWeight = FontWeight.Bold, fontSize = 18.sp); Text("Active listing", fontSize = 12.sp, color = PreviewColor.Muted) }
                Column { Text("${stock.sumOf { it.units }}", fontWeight = FontWeight.Bold, fontSize = 18.sp); Text("Units available", fontSize = 12.sp, color = PreviewColor.Muted) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip(if (following) "Following" else "Follow dealer", following) {
                    store.followed = if (following) store.followed - seller.id else store.followed + seller.id
                }
                ChoiceChip("Message", false) { store.open(PreviewRoute.Messages(seller.id)) }
            }
            Text("About the business", fontWeight = FontWeight.Bold)
            Note(seller.about)
            Note("This is a sample profile. Business identity and verification have not been checked in this preview.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Stock", "Posts", "Videos").forEach { name ->
                    ChoiceChip(name, tab == name) { tab = name }
                }
            }
            when (tab) {
                "Stock" -> stock.forEach { item ->
                    InfoCard(item.name, "${item.units} units · ${rupee(item.price)}", "View lot") {
                        store.open(PreviewRoute.LotDetail(item.id))
                    }
                }
                "Posts" -> {
                    Text("Dealer posts", fontWeight = FontWeight.Bold)
                    ChoiceChip(if (composing) "Cancel" else "Create post", composing) { composing = !composing }
                    Note("Sample business updates. Demo posts are local previews only and reset when you leave this profile.")
                    if (composing) {
                        OutlinedTextField(post, { post = it }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = fieldColors)
                        PrimaryButton("Publish preview") {
                            if (post.isBlank()) store.show("Write a short update")
                            else {
                                posts = listOf(post) + posts
                                post = ""
                                composing = false
                            }
                        }
                    }
                    posts.forEach { text ->
                        InfoCard(seller.name, text, "Sample update") { store.show("Posts are not published") }
                    }
                }
                else -> {
                    Text("Dealer videos", fontWeight = FontWeight.Bold)
                    Note("Stock walkthroughs from ${seller.name}. No published videos are attached yet.")
                    EmptyState("No dealer videos yet", "Nothing will be uploaded or published.", "Back to stock") { tab = "Stock" }
                }
            }
        }
    }
}

@Composable
fun NetworkScreen(store: PreviewStore) {
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Dealer network") { store.back() }
        Page {
            Note("Explore the sample dealer network.")
            store.dealers.forEach { seller ->
                InfoCard(seller.name, "${seller.city} · ${seller.badge} ${seller.score}/100", "View dealer profile") {
                    store.open(PreviewRoute.DealerProfile(seller.id))
                }
            }
        }
    }
}

@Composable
fun MyStockScreen(store: PreviewStore) {
    Column(Modifier.fillMaxSize()) {
        SheetHeader("My stock") { store.back() }
        Page {
            Note("Stock you add stays on this phone for the preview.")
            if (store.drafts.isEmpty()) {
                EmptyState(
                    "No stock yet",
                    "Add a lot so other dealers can see what you have.",
                    "Add stock",
                ) { store.open(PreviewRoute.Sell) }
            } else {
                store.drafts.forEach { draft ->
                    InfoCard(
                        title = draft.name,
                        body = sellDraftSummary(draft),
                        action = "Draft only",
                    ) { store.show("This draft is not listed on the live market") }
                }
                PrimaryButton("Add stock") { store.open(PreviewRoute.Sell) }
            }
        }
    }
}

@Composable
fun RequirementsScreen(store: PreviewStore) {
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Requirement") { store.back() }
        Page {
            PrimaryButton("Post a requirement") { store.open(PreviewRoute.PostRequirement) }
            store.requirements().forEach { item -> RequirementCard(store, item) }
        }
    }
}

@Composable
fun PartnerVerificationScreen(store: PreviewStore) {
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Partner Verification") { store.back() }
        Page {
            StatusChip("Pending", amber = true)
            Text("Partner verification", fontWeight = FontWeight.Bold, fontSize = 24.sp, color = PreviewColor.Ink)
            Text("Shaizan Siddiqui · Dealer account", color = PreviewColor.Muted)
            Note("These steps are the preview of partner verification. Nothing is submitted to a live check.")
            InfoCard("Business details", "Name, city, and trade category are on this profile.", "On file") {
                store.show("Business details stay on this preview profile")
            }
            InfoCard("GSTIN", "Tax registration for the business.", "Add GSTIN") {
                store.show("GSTIN entry is not connected in this preview")
            }
            InfoCard("Address proof", "Shop or warehouse address.", "Upload") {
                store.show("Document upload is not connected in this preview")
            }
        }
    }
}

@Composable
fun FavDealersScreen(store: PreviewStore) {
    val favourites = store.dealers.filter { it.id in store.followed }
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Fav dealer") { store.back() }
        Page {
            if (favourites.isEmpty()) {
                EmptyState(
                    "No favourite dealers",
                    "Follow a dealer from their profile and they will show up here.",
                    "Browse dealers",
                ) { store.open(PreviewRoute.DealerNetwork) }
            } else {
                favourites.forEach { seller ->
                    InfoCard(
                        title = seller.name,
                        body = "${seller.city} · ${seller.badge} ${seller.score}/100",
                        action = "View profile",
                    ) { store.open(PreviewRoute.DealerProfile(seller.id)) }
                }
                OutlineButton("Browse more dealers") { store.open(PreviewRoute.DealerNetwork) }
            }
        }
    }
}

@Composable
fun MessagesScreen(store: PreviewStore, dealerId: String?) {
    val threads = listOf(
        "gts" to "What quantity are you looking for?",
        "lw" to "Our new stock is ready to explore.",
        "ish" to "Happy to share the specifications.",
    )
    Column(Modifier.fillMaxSize()) {
        SheetHeader(if (dealerId == null) "Message" else store.dealer(dealerId).name) { store.back() }
        Page {
            if (dealerId == null) {
                Note("Demo inbox · Messages are not sent to real dealers.")
                threads.forEach { (id, preview) ->
                    val seller = store.dealer(id)
                    InfoCard(seller.name, preview, "Open") { store.open(PreviewRoute.Messages(id)) }
                }
            } else {
                val seller = store.dealer(dealerId)
                Note("Demo chat with ${seller.name}. Nothing is sent.")
                threads.find { it.first == dealerId }?.let { (_, preview) ->
                    Bubble(preview, mine = false)
                }
                store.notes.filter { it.first == dealerId }.forEach { (_, text) ->
                    Bubble(text, mine = true)
                }
                var draft by remember { mutableStateOf("") }
                OutlinedTextField(draft, { draft = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Write a demo reply") }, shape = RoundedCornerShape(12.dp), colors = fieldColors)
                PrimaryButton("Send demo reply") {
                    if (draft.isBlank()) store.show("Write a message first")
                    else {
                        store.notes = store.notes + (dealerId to draft)
                        draft = ""
                        store.show("Not sent to the dealer")
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(store: PreviewStore) {
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Notifications") { store.back() }
        Page {
            InfoCard(
                "Welcome",
                "Welcome to your redesigned workspace. Explore stock, save your favourites, or try creating a listing.",
                "These are sample notifications",
            ) { store.show("Sample notification") }
        }
    }
}

@Composable
fun CheckoutScreen(store: PreviewStore, item: Lot) {
    val offer = store.offers.lastOrNull { it.lotId == item.id }
    val quantity = offer?.quantity ?: 10
    val price = offer?.price ?: item.price
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Checkout") { store.back() }
        Page {
            PreviewBanner("This checkout screen is not in the Figma file. No payment is taken.")
            Text(item.name, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text(store.dealer(item.dealerId).name, color = PreviewColor.Muted)
            Spec("Quantity", quantity.toString())
            Spec("Price / unit", rupee(price))
            Spec("Order total", rupee(quantity * price))
            Spec("Protection", "Escrow preview")
            Note("In the live app this step would hold payment until inspection. Here the button only creates a sample order on this phone.")
            PrimaryButton("Place demo order") {
                val order = PreviewOrder(
                    id = "MLM-${2400 + store.orders.size + 1}",
                    lotId = item.id,
                    quantity = quantity,
                    price = price,
                    step = 0,
                )
                store.orders = listOf(order) + store.orders
                store.show("Demo order ${order.id} created")
                store.replace(PreviewRoute.Tracking(order.id))
            }
        }
    }
}

@Composable
fun TrackingScreen(store: PreviewStore, order: PreviewOrder) {
    val item = store.lot(order.lotId)
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Order ${order.id}") { store.back() }
        Page {
            PreviewBanner("Tracking and the inspection timer are not in the Figma file yet.")
            Text(item.name, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text("${order.quantity} units · ${rupee(order.price)} / unit", color = PreviewColor.Muted)
            shipmentSteps.forEachIndexed { index, label ->
                val done = index <= order.step
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (done) PreviewColor.Blue else PreviewColor.Line),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(if (done) "✓" else "${index + 1}", color = if (done) Color.White else PreviewColor.Muted, fontSize = 11.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(label, fontWeight = if (index == order.step) FontWeight.Bold else FontWeight.Normal)
                }
            }
            if (order.step >= shipmentSteps.lastIndex) {
                InfoCard("Inspection window", "48 hours after delivery. 47h 12m left in this demo.", "Timer is sample data") {}
            }
            PrimaryButton("Demo: move shipment forward") {
                store.orders = store.orders.map {
                    if (it.id == order.id) it.copy(step = (it.step + 1).coerceAtMost(shipmentSteps.lastIndex)) else it
                }
            }
            OutlineButton("Raise issue") { store.open(PreviewRoute.RaiseIssue(order.id)) }
        }
    }
}

@Composable
fun RaiseIssueScreen(store: PreviewStore, order: PreviewOrder) {
    var reason by remember { mutableStateOf("Item not as described") }
    var note by remember { mutableStateOf("") }
    var video by remember { mutableStateOf(false) }
    val reasons = listOf("Item not as described", "Grade mismatch", "Damaged in transit", "Short quantity")
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Raise issue") { store.back() }
        Page {
            PreviewBanner("The dispute screen is not in the Figma file. No video is uploaded.")
            Text("Order ${order.id}", fontWeight = FontWeight.Bold)
            reasons.forEach { option -> ChoiceChip(option, reason == option) { reason = option } }
            FieldLabel("What happened")
            OutlinedTextField(note, { note = it }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = fieldColors, minLines = 3)
            OutlineButton(if (video) "Sample video attached" else "Attach unboxing video") { video = !video }
            Note("The button only marks a sample clip. Nothing leaves this phone.")
            PrimaryButton("Submit demo issue") {
                if (note.isBlank()) {
                    store.show("Add a short note")
                } else {
                    store.disputes = store.disputes + order.id
                    store.show(if (video) "Issue saved with a sample video" else "Issue saved without a video")
                    store.back()
                }
            }
            if (order.id in store.disputes) {
                Note("This order already has a demo issue.")
            }
        }
    }
}

@Composable
private fun SkeletonCards() {
    repeat(2) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFE6EDF5))
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = PreviewColor.Ink)
}

@Composable
private fun Spec(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = PreviewColor.Muted, fontSize = 14.sp)
        Text(value, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
private fun InfoCard(title: String, body: String, action: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, PreviewColor.Line, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Text(title, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(body, color = PreviewColor.Muted, fontSize = 13.sp, lineHeight = 18.sp)
        Spacer(Modifier.height(6.dp))
        Text(action, color = PreviewColor.Blue, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

@Composable
private fun Initials(text: String) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(PreviewColor.BlueSoft),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontWeight = FontWeight.Bold, color = PreviewColor.BlueDeep, fontSize = 12.sp)
    }
}

@Composable
private fun Bubble(text: String, mine: Boolean) {
    Box(Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
        Text(
            text,
            color = if (mine) Color.White else PreviewColor.Ink,
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(if (mine) PreviewColor.Blue else Color.White)
                .padding(12.dp),
        )
    }
}

@Composable
fun MissingScreen(store: PreviewStore) {
    Column(Modifier.fillMaxSize()) {
        SheetHeader("Not found") { store.back() }
        Page {
            EmptyState("That screen is no longer available", "It was only kept for this preview session.", "Back to home") {
                store.tab(PreviewRoute.Home)
            }
        }
    }
}

@Composable
private fun PreviewBanner(text: String) {
    Text(
        text,
        color = PreviewColor.Amber,
        fontSize = 13.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(PreviewColor.AmberBg)
            .padding(12.dp),
    )
}
