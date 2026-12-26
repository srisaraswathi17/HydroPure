package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.CatalogProduct
import com.example.data.ProductCatalog
import com.example.data.ProductCategory
import com.example.data.UserProfile
import com.example.data.formatInr
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProductCard
import com.example.ui.components.StatusPill
import com.example.ui.components.ZoomableImageDialog
import com.example.ui.theme.DealerIndigo
import com.example.ui.theme.DealerIndigoSoft
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SafeEmerald

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreScreen(
    profile: UserProfile?,
    isAdmin: Boolean,
    initialCategory: ProductCategory,
    onCategoryConsumed: () -> Unit,
    dealerModeEnabled: Boolean,
    onDealerModeChanged: (Boolean) -> Unit,
    onAddToCart: (CatalogProduct, Long, Boolean) -> Unit,
    onNavigateToDealerApply: () -> Unit
) {
    val canUseDealerPricing = (profile?.approvedDealer == true) || isAdmin
    val effectiveDealerMode = canUseDealerPricing && dealerModeEnabled

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var inspectedProduct by remember { mutableStateOf<CatalogProduct?>(null) }

    LaunchedEffect(initialCategory) {
        if (initialCategory != ProductCategory.ALL) {
            selectedCategory = initialCategory
            onCategoryConsumed()
        }
    }

    val filteredProducts = remember(searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        ProductCatalog.items.filter { product ->
            val catMatch = selectedCategory == ProductCategory.ALL || product.category == selectedCategory
            val textMatch = q.isEmpty() ||
                product.name.lowercase().contains(q) ||
                product.specs.lowercase().contains(q) ||
                product.brand.lowercase().contains(q) ||
                product.category.label.lowercase().contains(q)
            catMatch && textMatch
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 166.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Dealer Mode Banner
        item(span = { GridItemSpan(maxLineSpan) }) {
            if (canUseDealerPricing) {
                Surface(
                    color = if (effectiveDealerMode) DealerIndigoSoft else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = DealerIndigo
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Dealer Wholesale Pricing",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DealerIndigo
                                )
                                Text(
                                    text = if (effectiveDealerMode) "Showing bulk dealer rates & MOQ" else "Switch on for wholesale rates",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = effectiveDealerMode,
                            onCheckedChange = onDealerModeChanged,
                            modifier = Modifier.testTag("dealer_pricing_switch")
                        )
                    }
                }
            } else {
                Surface(
                    onClick = onNavigateToDealerApply,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dealer_banner_cta")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Buying in bulk? Become a Dealer",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Tap to apply for wholesale prices up to 35% below retail.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }

        // Search Bar
        item(span = { GridItemSpan(maxLineSpan) }) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search ${ProductCatalog.items.size} purifiers, pumps, filters...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("store_search_input")
            )
        }

        // Category Filter Chips
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProductCategory.entries.forEach { category ->
                    val count = if (category == ProductCategory.ALL) ProductCatalog.items.size
                    else ProductCatalog.items.count { it.category == category }
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text("${category.label} ($count)") },
                        modifier = Modifier.testTag("category_chip_${category.name.lowercase()}")
                    )
                }
            }
        }

        // Product Count Header
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${filteredProducts.size} items available",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (effectiveDealerMode) {
                    StatusPill(
                        text = "WHOLESALE ACTIVE",
                        containerColor = DealerIndigoSoft,
                        contentColor = DealerIndigo
                    )
                }
            }
        }

        if (filteredProducts.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyStateCard(
                    icon = Icons.Rounded.Search,
                    title = "No matching items",
                    subtitle = "Try another keyword or reset your category filter.",
                    actionLabel = "Show all items",
                    onAction = {
                        searchQuery = ""
                        selectedCategory = ProductCategory.ALL
                    }
                )
            }
        } else {
            items(filteredProducts, key = { it.id }) { product ->
                ProductCard(
                    product = product,
                    useDealerPricing = effectiveDealerMode,
                    onCardClick = { inspectedProduct = product },
                    onQuickAdd = {
                        val qty = if (effectiveDealerMode) product.moqUnits.toLong() else 1L
                        onAddToCart(product, qty, effectiveDealerMode)
                    }
                )
            }
        }
    }

    val product = inspectedProduct
    if (product != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var quantity by remember(product.id, effectiveDealerMode) {
            mutableLongStateOf(if (effectiveDealerMode) product.moqUnits.toLong() else 1L)
        }
        val activePrice = if (effectiveDealerMode) product.wholesalePriceInr else product.retailPriceInr
        val resId = ProductCatalog.drawableFor(product.category)
        val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null

        var showZoomViewer by remember(product.id) { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { inspectedProduct = null },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showZoomViewer = true }
                        .testTag("product_zoom_trigger")
                ) {
                    AsyncImage(
                        model = resId,
                        contentDescription = product.name,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.62f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.ZoomIn,
                                contentDescription = "Tap to zoom photo",
                                tint = androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Zoom",
                                style = MaterialTheme.typography.labelSmall,
                                color = androidx.compose.ui.graphics.Color.White
                            )
                        }
                    }
                }
                if (showZoomViewer) {
                    ZoomableImageDialog(
                        imageRes = resId,
                        title = product.name,
                        onDismiss = { showZoomViewer = false }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = "${product.brand} · ${product.category.label}",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                    StatusPill(
                        text = "${product.stockQty} in stock",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = SafeEmerald
                    )
                }
                Text(text = product.name, style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "${product.specs}  •  ${product.warranty}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (effectiveDealerMode) "Dealer Bulk Price" else "Customer Price",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formatInr(activePrice),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = if (effectiveDealerMode) DealerIndigo else MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = formatInr(product.mrpInr),
                                    style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.LineThrough),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (!effectiveDealerMode) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Dealer Rate",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatInr(product.wholesalePriceInr),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = DealerIndigo
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Quantity", style = MaterialTheme.typography.titleMedium)
                        if (effectiveDealerMode) {
                            Text(
                                text = "Minimum ${product.moqUnits} units",
                                style = MaterialTheme.typography.bodySmall,
                                color = DealerIndigo
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val minQty = if (effectiveDealerMode) product.moqUnits.toLong() else 1L
                                if (quantity > minQty) quantity--
                            }
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                        }
                        Text(
                            text = "$quantity",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        IconButton(onClick = { if (quantity < 500L) quantity++ }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                        }
                    }
                }

                Button(
                    onClick = {
                        onAddToCart(product, quantity, effectiveDealerMode)
                        inspectedProduct = null
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sheet_add_to_cart_button")
                ) {
                    Text(
                        text = "Add to Cart  •  ${formatInr(activePrice * quantity)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
