package com.mylaptopmarket.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.mylaptopmarket.repository.AdminProductData
import com.mylaptopmarket.repository.AdminProductUpdateRequest
import com.mylaptopmarket.ui.components.formatRupee
import com.mylaptopmarket.ui.components.formatStockDate
import com.mylaptopmarket.ui.components.showsCutPrice
import com.mylaptopmarket.ui.theme.ErrorRed
import com.mylaptopmarket.ui.theme.PrimaryBlue
import com.mylaptopmarket.ui.theme.SuccessGreen
import com.mylaptopmarket.ui.theme.SuccessGreenLight
import com.mylaptopmarket.ui.theme.SurfaceWhite
import com.mylaptopmarket.ui.theme.TextMuted
import com.mylaptopmarket.viewmodel.AdminProductsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminProductsScreen(
    viewModel: AdminProductsViewModel,
    onBackClick: () -> Unit,
    bottomBar: @Composable () -> Unit
) {
    val products by viewModel.products.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    var pendingDelete by remember { mutableStateOf<AdminProductData?>(null) }
    var pendingHide by remember { mutableStateOf<AdminProductData?>(null) }
    var editingDate by remember { mutableStateOf<AdminProductData?>(null) }
    var editingListing by remember { mutableStateOf<AdminProductData?>(null) }
    var dateText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.refresh() }

    statusMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { viewModel.clearStatus() },
            confirmButton = { TextButton(onClick = { viewModel.clearStatus() }) { Text("OK") } },
            title = { Text("Done") },
            text = { Text(message) }
        )
    }

    editingDate?.let { product ->
        AlertDialog(
            onDismissRequest = { editingDate = null },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setStockDate(product.id, dateText.trim())
                    editingDate = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingDate = null }) { Text("Cancel") } },
            title = { Text("Stock upload date") },
            text = {
                Column {
                    Text(
                        "A lot dated today shows a New tag. Use YYYY-MM-DD.",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = dateText,
                        onValueChange = { dateText = it.filter { ch -> ch.isDigit() || ch == '-' }.take(10) },
                        label = { Text("Date") },
                        placeholder = { Text("2026-12-01") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        )
    }

    editingListing?.let { product ->
        var name by remember(product.id) { mutableStateOf(product.productName) }
        var description by remember(product.id) { mutableStateOf("") }
        var category by remember(product.id) { mutableStateOf(product.category.orEmpty()) }
        var brand by remember(product.id) { mutableStateOf("") }
        var processor by remember(product.id) { mutableStateOf("") }
        var generation by remember(product.id) { mutableStateOf("") }
        var ram by remember(product.id) { mutableStateOf("") }
        var ssd by remember(product.id) { mutableStateOf("") }
        var condition by remember(product.id) { mutableStateOf("") }
        var stock by remember(product.id) { mutableStateOf(product.stock.toString()) }
        var minOrder by remember(product.id) { mutableStateOf("0") }
        var originalPrice by remember(product.id) { mutableStateOf(product.originalPrice.toString()) }
        var price by remember(product.id) { mutableStateOf(product.price.toString()) }
        var priceType by remember(product.id) { mutableStateOf("unit") }
        var status by remember(product.id) { mutableStateOf(product.status.toString()) }
        var notify by remember(product.id) { mutableStateOf(true) }
        var loadError by remember(product.id) { mutableStateOf<String?>(null) }
        LaunchedEffect(product.id) {
            viewModel.detail(product.id)
                .onSuccess { detail ->
                    name = detail.productName
                    description = detail.description.orEmpty()
                    category = detail.category.orEmpty()
                    brand = detail.brand.orEmpty()
                    processor = detail.processor.orEmpty()
                    generation = detail.generation.orEmpty()
                    ram = detail.ram.orEmpty()
                    ssd = detail.ssd.orEmpty()
                    condition = detail.condition.orEmpty()
                    stock = detail.stock.toString()
                    minOrder = detail.minOrder.toString()
                    originalPrice = detail.originalPrice.orEmpty()
                    price = detail.price.orEmpty()
                    priceType = detail.priceType ?: "unit"
                    status = detail.status.toString()
                }
                .onFailure { loadError = it.message }
        }
        AlertDialog(
            onDismissRequest = { editingListing = null },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.update(
                        product.id,
                        AdminProductUpdateRequest(
                            productName = name.trim(),
                            description = description.trim(),
                            category = category.trim(),
                            brand = brand.trim(),
                            processor = processor.trim(),
                            generation = generation.trim(),
                            ram = ram.trim(),
                            ssd = ssd.trim(),
                            condition = condition.trim(),
                            stock = stock.trim(),
                            minOrder = minOrder.trim(),
                            originalPrice = originalPrice.trim(),
                            price = price.trim(),
                            priceType = priceType,
                            status = status,
                            notify = notify
                        )
                    )
                    editingListing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingListing = null }) { Text("Cancel") } },
            title = { Text("Edit listing #${product.id}") },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    Text("Dealer: ${product.vendorName ?: "Vendor"} · ID stays ${product.id}")
                    loadError?.let { Text(it, color = ErrorRed) }
                    OutlinedTextField(name, { name = it }, label = { Text("Product name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(description, { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(category, { category = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(brand, { brand = it }, label = { Text("Brand") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(processor, { processor = it }, label = { Text("Processor") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(generation, { generation = it }, label = { Text("Generation") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(ram, { ram = it }, label = { Text("RAM") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(ssd, { ssd = it }, label = { Text("SSD") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(condition, { condition = it }, label = { Text("Condition grade") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(stock, { stock = it.filter(Char::isDigit) }, label = { Text("Quantity") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(minOrder, { minOrder = it.filter(Char::isDigit) }, label = { Text("Minimum order quantity") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(originalPrice, { originalPrice = it }, label = { Text("Original price") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(price, { price = it }, label = { Text("Selling price") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(priceType, { priceType = it }, label = { Text("Price type") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(status, { status = it.filter(Char::isDigit).take(1) }, label = { Text("Listing status 1 or 0") }, modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = { notify = !notify }) {
                        Text(if (notify) "Notify dealer about this action" else "Do not notify dealer")
                    }
                    Text("Images and stock sheets stay unless changed on the web admin.", color = TextMuted)
                }
            }
        )
    }

    pendingHide?.let { product ->
        var reason by remember { mutableStateOf("Incorrect product information") }
        var notify by remember { mutableStateOf(true) }
        val reasons = listOf(
            "Incorrect product information",
            "Duplicate listing",
            "Invalid product images",
            "Misleading pricing",
            "Spam",
            "Prohibited content",
            "Sold or unavailable stock",
            "Other"
        )
        AlertDialog(
            onDismissRequest = { pendingHide = null },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.hide(product.id, reason, notify)
                    pendingHide = null
                }) { Text("Hide listing") }
            },
            dismissButton = { TextButton(onClick = { pendingHide = null }) { Text("Cancel") } },
            title = { Text("Hide listing?") },
            text = {
                Column {
                    Text("\"${product.productName.ifBlank { "This listing" }}\"")
                    Text("Dealer: ${product.vendorName ?: "this vendor"}")
                    Text("Content ID: ${product.id}")
                    Spacer(Modifier.height(8.dp))
                    reasons.forEach { option ->
                        TextButton(onClick = { reason = option }) {
                            Text(if (reason == option) "✓ $option" else option)
                        }
                    }
                    TextButton(onClick = { notify = !notify }) {
                        Text(if (notify) "Send official correction message" else "Do not notify dealer")
                    }
                }
            },
        )
    }

    pendingDelete?.let { product ->
        var reason by remember { mutableStateOf("Incorrect product information") }
        var notify by remember { mutableStateOf(true) }
        val reasons = listOf(
            "Incorrect product information",
            "Duplicate listing",
            "Invalid product images",
            "Misleading pricing",
            "Spam",
            "Prohibited content",
            "Sold or unavailable stock",
            "Other"
        )
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(product.id, reason, notify)
                    pendingDelete = null
                }) { Text("Delete", color = ErrorRed) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } },
            title = { Text("Delete listing?") },
            text = {
                Column {
                    Text("\"${product.productName.ifBlank { "This listing" }}\"")
                    Text("Dealer: ${product.vendorName ?: "this vendor"}")
                    Text("Content ID: ${product.id}")
                    Spacer(Modifier.height(8.dp))
                    reasons.forEach { option ->
                        TextButton(onClick = { reason = option }) {
                            Text(if (reason == option) "✓ $option" else option)
                        }
                    }
                    TextButton(onClick = { notify = !notify }) {
                        Text(if (notify) "Notify dealer about this action" else "Do not notify dealer")
                    }
                }
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("Products", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        },
        bottomBar = bottomBar
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = isLoading,
            onRefresh = { viewModel.refresh() },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (products.isEmpty() && !isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(errorMessage ?: "No products yet", color = TextMuted)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!errorMessage.isNullOrBlank()) {
                        item { Text(errorMessage!!, color = MaterialTheme.colorScheme.error) }
                    }
                    items(products, key = { it.id }) { product ->
                        AdminProductCard(
                            product,
                            onDelete = { pendingDelete = product },
                            onHide = { pendingHide = product },
                            onRestore = { viewModel.restore(product.id, true) },
                            onEditDate = {
                                dateText = product.stockDate
                                editingDate = product
                            },
                            onEdit = { editingListing = product }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminProductCard(
    product: AdminProductData,
    onDelete: () -> Unit,
    onHide: () -> Unit,
    onRestore: () -> Unit,
    onEditDate: () -> Unit,
    onEdit: () -> Unit
) {
    val active = product.status == 1
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PrimaryBlue.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                if (!product.mainImage.isNullOrBlank()) {
                    AsyncImage(
                        model = product.mainImage,
                        contentDescription = product.productName,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(Icons.Default.Inventory2, contentDescription = null, tint = PrimaryBlue)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    product.productName.ifBlank { "Product #${product.id}" },
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(product.vendorName ?: "Vendor", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                if (!product.category.isNullOrBlank()) {
                    Text(product.category, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
                Spacer(Modifier.height(4.dp))
                if (showsCutPrice(product.price.toString(), product.originalPrice.toString())) {
                    Text(
                        formatRupee(product.originalPrice.toString()),
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                        textDecoration = TextDecoration.LineThrough
                    )
                }
                Text(formatRupee(product.price.toString()), fontWeight = FontWeight.Bold, color = PrimaryBlue)
                val added = formatStockDate(product.stockDate)
                Text(
                    when {
                        product.isNew && added.isNotBlank() -> "NEW · Added $added"
                        added.isNotBlank() -> "Added $added"
                        else -> "No upload date"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                TextButton(onClick = onEdit) { Text("Edit listing") }
                TextButton(onClick = onEditDate) { Text("Change date") }
            }
            Column(horizontalAlignment = Alignment.End) {
                AssistChip(
                    onClick = {},
                    label = { Text(if (active) "Active" else "Inactive") },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (active) SuccessGreenLight else ErrorRed.copy(alpha = 0.12f),
                        labelColor = if (active) SuccessGreen else ErrorRed
                    )
                )
                TextButton(onClick = onHide) { Text("Hide") }
                TextButton(onClick = onRestore) { Text("Restore") }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = ErrorRed)
                }
            }
        }
    }
}
