package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.DealerStatus
import com.example.data.OrderRecord
import com.example.data.OrderStatus
import com.example.data.ServiceBooking
import com.example.data.ServiceStatus
import com.example.data.UserProfile
import com.example.data.formatInr
import com.example.ui.UiState
import com.example.ui.components.EmptyStateCard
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

private enum class AdminSection(val label: String) {
    ORDERS("Orders"),
    DEALERS("Dealers"),
    SERVICE("Service Desk")
}

@Composable
fun AdminPanelScreen(
    usersState: UiState<List<UserProfile>>,
    ordersState: UiState<List<OrderRecord>>,
    bookingsState: UiState<List<ServiceBooking>>,
    onApproveDealer: (String, Boolean) -> Unit,
    onUpdateOrderStatus: (String, OrderStatus) -> Unit,
    onUpdateBookingStatus: (String, ServiceStatus, String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var section by remember { mutableStateOf(AdminSection.ORDERS) }
    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()
    val pendingDealers = users.count { it.parsedDealerStatus == DealerStatus.PENDING }
    val revenueInr = orders.filter { it.parsedStatus != OrderStatus.CANCELLED }.sumOf { it.totalInr }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to profile")
                }
                Column {
                    Text("Admin Panel", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Live Firestore operations desk",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiCard("Orders", "${orders.size}", Modifier.weight(1f))
                KpiCard("Revenue", formatInr(revenueInr), Modifier.weight(1.3f))
                KpiCard("Dealers", "$pendingDealers pending", Modifier.weight(1f))
            }
        }

        // Section Chips
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminSection.entries.forEach { s ->
                    FilterChip(
                        selected = section == s,
                        onClick = { section = s },
                        label = { Text(s.label) }
                    )
                }
            }
        }

        when (section) {
            AdminSection.ORDERS -> {
                if (orders.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.ShoppingBag,
                            title = "No orders placed yet",
                            subtitle = "Customer and dealer bulk orders will appear here."
                        )
                    }
                } else {
                    items(orders, key = { it.id }) { order ->
                        AdminOrderCard(order = order, onUpdateStatus = { onUpdateOrderStatus(order.id, it) })
                    }
                }
            }
            AdminSection.DEALERS -> {
                if (users.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.People,
                            title = "No dealer requests",
                            subtitle = "Dealer applications submitted by users appear here."
                        )
                    }
                } else {
                    items(users, key = { it.id }) { u ->
                        AdminDealerCard(
                            user = u,
                            onApprove = { onApproveDealer(u.id, true) },
                            onReject = { onApproveDealer(u.id, false) }
                        )
                    }
                }
            }
            AdminSection.SERVICE -> {
                if (bookings.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Build,
                            title = "No service tickets",
                            subtitle = "Installation and repair bookings appear here."
                        )
                    }
                } else {
                    items(bookings, key = { it.id }) { b ->
                        AdminBookingCard(
                            booking = b,
                            onUpdate = { st, note -> onUpdateBookingStatus(b.id, st, note) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily))
        }
    }
}

@Composable
private fun AdminOrderCard(
    order: OrderRecord,
    onUpdateStatus: (OrderStatus) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val clipboard = LocalClipboardManager.current
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(order.customerName, style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "ID: ${order.id}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(onClick = { clipboard.setText(AnnotatedString(order.id)) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Order ID", modifier = Modifier.padding(2.dp))
                        }
                    }
                }
                StatusPill(
                    order.parsedStatus.label,
                    if (order.orderType == "DEALER_BULK") DealerIndigoSoft else MaterialTheme.colorScheme.primaryContainer,
                    if (order.orderType == "DEALER_BULK") DealerIndigo else MaterialTheme.colorScheme.primary
                )
            }
            Text(order.itemsSummary, style = MaterialTheme.typography.bodySmall)
            Text(
                "${formatInr(order.totalInr)}  •  ${order.parsedPayment.label}",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val next = when (order.parsedStatus) {
                    OrderStatus.PLACED -> OrderStatus.CONFIRMED
                    OrderStatus.CONFIRMED -> OrderStatus.SHIPPED
                    OrderStatus.SHIPPED -> OrderStatus.DELIVERED
                    else -> null
                }
                if (next != null) {
                    Button(onClick = { onUpdateStatus(next) }, modifier = Modifier.weight(1f)) {
                        Text("Mark ${next.label}")
                    }
                }
                if (order.parsedStatus != OrderStatus.CANCELLED && order.parsedStatus != OrderStatus.DELIVERED) {
                    OutlinedButton(onClick = { onUpdateStatus(OrderStatus.CANCELLED) }) {
                        Text("Cancel", color = AlertCoral)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminDealerCard(
    user: UserProfile,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val st = user.parsedDealerStatus
    val (bg, fg) = when (st) {
        DealerStatus.APPROVED -> SafeEmeraldSoft to SafeEmerald
        DealerStatus.PENDING -> WarningAmberSoft to WarningAmber
        DealerStatus.REJECTED -> AlertCoralSoft to AlertCoral
        DealerStatus.NONE -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(user.businessName.ifBlank { user.displayName }, style = MaterialTheme.typography.titleMedium)
                    Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StatusPill(st.label, bg, fg)
            }
            if (user.gstNumber.isNotBlank()) {
                Text("GST: ${user.gstNumber}  •  Phone: ${user.phone}", style = MaterialTheme.typography.bodySmall)
            }
            if (st == DealerStatus.PENDING || st == DealerStatus.REJECTED) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onApprove, modifier = Modifier.weight(1f)) { Text("Approve Dealer") }
                    OutlinedButton(onClick = onReject, modifier = Modifier.weight(1f)) { Text("Reject", color = AlertCoral) }
                }
            }
        }
    }
}

@Composable
private fun AdminBookingCard(
    booking: ServiceBooking,
    onUpdate: (ServiceStatus, String) -> Unit
) {
    var techNote by remember(booking.technicianNote) { mutableStateOf(booking.technicianNote) }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${booking.parsedType.label} • ${booking.customerName}", style = MaterialTheme.typography.titleMedium)
                StatusPill(
                    booking.parsedStatus.label,
                    if (booking.parsedStatus == ServiceStatus.COMPLETED) SafeEmeraldSoft else WarningAmberSoft,
                    if (booking.parsedStatus == ServiceStatus.COMPLETED) SafeEmerald else WarningAmber
                )
            }
            Text("${booking.purifierModel}  •  ${booking.preferredDate} (${booking.preferredSlot})", style = MaterialTheme.typography.bodySmall)
            Text("${booking.phone}  •  ${booking.address}", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(
                value = techNote,
                onValueChange = { techNote = it },
                label = { Text("Technician Note") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (booking.parsedStatus == ServiceStatus.REQUESTED) {
                    Button(
                        onClick = { onUpdate(ServiceStatus.ASSIGNED, techNote.ifBlank { "Technician assigned" }) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Assign") }
                }
                if (booking.parsedStatus != ServiceStatus.COMPLETED && booking.parsedStatus != ServiceStatus.CANCELLED) {
                    Button(
                        onClick = { onUpdate(ServiceStatus.COMPLETED, techNote.ifBlank { "Service completed" }) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Complete") }
                }
            }
        }
    }
}
