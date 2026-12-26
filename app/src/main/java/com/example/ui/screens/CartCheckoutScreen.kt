package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.alerts.NotificationHelper
import com.example.data.CartItem
import com.example.data.OrderRecord
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.ProductCatalog
import com.example.data.UserProfile
import com.example.data.formatInr
import com.example.ui.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OrderSuccessDialog
import com.example.ui.components.OsmMapAddressPickerDialog
import com.example.ui.components.RazorpayTestCheckoutDialog
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.AlertCoralSoft
import com.example.ui.theme.DealerIndigo
import com.example.ui.theme.DealerIndigoSoft
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SafeEmeraldSoft
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberSoft

@Composable
fun CartCheckoutScreen(
    profile: UserProfile?,
    cartState: UiState<List<CartItem>>,
    ordersState: UiState<List<OrderRecord>>,
    isSubmitting: Boolean,
    onUpdateQty: (String, Long) -> Unit,
    onRemoveItem: (String) -> Unit,
    onPlaceOrder: (UserProfile, List<CartItem>, String, PaymentMethod, Boolean, (String) -> Unit) -> Unit,
    onCancelOrder: (String) -> Unit,
    onBrowseStore: () -> Unit
) {
    val cartItems = (cartState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()

    val context = LocalContext.current
    var address by remember(profile?.address) { mutableStateOf(profile?.address.orEmpty()) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.RAZORPAY_TEST) }
    var showMapPicker by remember { mutableStateOf(false) }
    var showRazorpaySheet by remember { mutableStateOf(false) }
    var confirmedOrderId by remember { mutableStateOf<String?>(null) }
    var confirmedOrderAmount by remember { mutableStateOf(0L) }
    var confirmedOrderAddress by remember { mutableStateOf("") }

    val hasDealerBulk = cartItems.any { it.bulkOrder } && (profile?.approvedDealer == true)
    val subtotal = cartItems.sumOf { item ->
        val unitPrice = if (hasDealerBulk) item.wholesalePriceInr else item.unitPriceInr
        unitPrice * item.quantity
    }
    val mrpTotal = cartItems.sumOf { it.mrpInr * it.quantity }
    val savings = (mrpTotal - subtotal).coerceAtLeast(0L)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Shopping Cart", style = MaterialTheme.typography.headlineMedium)
        }

        if (cartItems.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.ShoppingCart,
                    title = "Your cart is empty",
                    subtitle = "Browse 54+ RO purifiers, dispensers, pumps, filters, and genuine spares.",
                    actionLabel = "Browse Store",
                    onAction = onBrowseStore
                )
            }
        } else {
            items(cartItems, key = { it.id }) { item ->
                val unitPrice = if (hasDealerBulk) item.wholesalePriceInr else item.unitPriceInr
                val resId = ProductCatalog.drawableFor(item.category)
                val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = resId,
                            contentDescription = item.productName,
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.productName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = formatInr(unitPrice),
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                    color = if (item.bulkOrder) DealerIndigo else MaterialTheme.colorScheme.primary
                                )
                                if (item.bulkOrder) {
                                    StatusPill(
                                        text = "BULK",
                                        containerColor = DealerIndigoSoft,
                                        contentColor = DealerIndigo
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onUpdateQty(item.id, item.quantity - 1L) }) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                                }
                                Text(
                                    text = "${item.quantity}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily)
                                )
                                IconButton(onClick = { onUpdateQty(item.id, item.quantity + 1L) }) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                                }
                            }
                        }
                        IconButton(onClick = { onRemoveItem(item.id) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove ${item.productName}",
                                tint = AlertCoral
                            )
                        }
                    }
                }
            }

            // Checkout Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Delivery & Payment", style = MaterialTheme.typography.titleLarge)
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("Delivery Address") },
                            placeholder = { Text("House/Shop no, Street, City, PIN") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_address_input")
                        )
                        OutlinedButton(
                            onClick = { showMapPicker = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_address_map_button")
                        ) {
                            Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Pick Delivery Address on OpenStreetMap")
                        }

                        Text("Payment Method", style = MaterialTheme.typography.titleMedium)
                        PaymentMethod.entries.forEach { method ->
                            Surface(
                                onClick = { paymentMethod = method },
                                color = if (paymentMethod == method) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = paymentMethod == method,
                                        onClick = { paymentMethod = method }
                                    )
                                    Column {
                                        Text(method.label, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            method.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Items (${cartItems.sumOf { it.quantity }})", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                formatInr(mrpTotal),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Discount Savings", style = MaterialTheme.typography.bodyMedium, color = SafeEmerald)
                            Text(
                                "-${formatInr(savings)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = SafeEmerald
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Payable", style = MaterialTheme.typography.titleLarge)
                            Text(
                                formatInr(subtotal),
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Button(
                            onClick = {
                                if (profile != null) {
                                    if (paymentMethod == PaymentMethod.COD) {
                                        val amt = subtotal
                                        val addr = address
                                        onPlaceOrder(
                                            profile, cartItems, addr, paymentMethod, hasDealerBulk
                                        ) { newId ->
                                            confirmedOrderId = newId
                                            confirmedOrderAmount = amt
                                            confirmedOrderAddress = addr
                                            NotificationHelper.sendLocalAlert(
                                                context,
                                                "Order Confirmed! (${formatInr(amt)})",
                                                "Order ID: $newId • Push, Email & SMS sent.",
                                                newId.hashCode()
                                            )
                                        }
                                    } else {
                                        showRazorpaySheet = true
                                    }
                                }
                            },
                            enabled = !isSubmitting && profile != null && address.trim().length >= 6,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("place_order_button")
                        ) {
                            Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isSubmitting) "Placing Order..." else "Place Order • ${formatInr(subtotal)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Order History Section
        item {
            Spacer(Modifier.height(6.dp))
            Text("Order History", style = MaterialTheme.typography.headlineSmall)
        }

        if (orders.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.LocalShipping,
                    title = "No orders yet",
                    subtitle = "Your placed retail and dealer bulk orders will appear here in real time."
                )
            }
        } else {
            items(orders, key = { it.id }) { order ->
                OrderHistoryCard(
                    order = order,
                    onCancel = if (order.parsedStatus == OrderStatus.PLACED) {
                        { onCancelOrder(order.id) }
                    } else null
                )
            }
        }
    }

    if (showMapPicker) {
        OsmMapAddressPickerDialog(
            initialAddress = address,
            onDismiss = { showMapPicker = false },
            onAddressSelected = { picked -> address = picked }
        )
    }

    if (showRazorpaySheet && profile != null) {
        val amt = subtotal
        val addr = address
        RazorpayTestCheckoutDialog(
            amountInr = amt,
            customerName = profile.displayName.ifBlank { "HydroPure Customer" },
            customerEmail = profile.email,
            paymentMethod = paymentMethod,
            onDismiss = { showRazorpaySheet = false },
            onPaymentAuthorized = {
                showRazorpaySheet = false
                onPlaceOrder(profile, cartItems, addr, paymentMethod, hasDealerBulk) { newId ->
                    confirmedOrderId = newId
                    confirmedOrderAmount = amt
                    confirmedOrderAddress = addr
                    NotificationHelper.sendLocalAlert(
                        context,
                        "Payment Successful (${formatInr(amt)})",
                        "Order ID: $newId synced live to Admin & Firestore.",
                        newId.hashCode()
                    )
                }
            }
        )
    }

    if (confirmedOrderId != null) {
        OrderSuccessDialog(
            orderId = confirmedOrderId!!,
            amountInr = confirmedOrderAmount,
            shippingAddress = confirmedOrderAddress,
            onDone = { confirmedOrderId = null }
        )
    }
}

@Composable
private fun OrderHistoryCard(
    order: OrderRecord,
    onCancel: (() -> Unit)?
) {
    val (bg, fg) = when (order.parsedStatus) {
        OrderStatus.DELIVERED -> SafeEmeraldSoft to SafeEmerald
        OrderStatus.CANCELLED -> AlertCoralSoft to AlertCoral
        OrderStatus.PLACED -> WarningAmberSoft to WarningAmber
        else -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val clipboard = LocalClipboardManager.current
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = order.id,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1
                    )
                    IconButton(
                        onClick = { clipboard.setText(AnnotatedString(order.id)) }
                    ) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "Copy Order ID",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (order.orderType == "DEALER_BULK") {
                        StatusPill("DEALER", DealerIndigoSoft, DealerIndigo)
                    }
                }
                StatusPill(order.parsedStatus.label, bg, fg)
            }
            Text(
                text = order.itemsSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${order.parsedPayment.label}  •  ${order.shippingAddress}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatInr(order.totalInr),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.primary
                )
                if (onCancel != null) {
                    TextButton(onClick = onCancel) {
                        Text("Cancel Order", color = AlertCoral)
                    }
                }
            }
        }
    }
}
