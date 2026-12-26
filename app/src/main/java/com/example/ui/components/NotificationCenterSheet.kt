package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DealerStatus
import com.example.data.OrderRecord
import com.example.data.PurifierUnit
import com.example.data.ServiceBooking
import com.example.data.UserProfile
import com.example.data.formatInr
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.DealerIndigo
import com.example.ui.theme.DealerIndigoSoft
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SafeEmeraldSoft
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberSoft

data class AppNotificationItem(
    val id: String,
    val channel: String,
    val title: String,
    val body: String,
    val icon: ImageVector,
    val accent: Color,
    val bg: Color
)

fun buildLiveNotifications(
    profile: UserProfile?,
    primaryUnit: PurifierUnit?,
    orders: List<OrderRecord>,
    bookings: List<ServiceBooking>
): List<AppNotificationItem> = buildList {
    orders.take(4).forEach { o ->
        add(
            AppNotificationItem(
                id = "ord_push_${o.id}",
                channel = "PUSH • EMAIL • SMS",
                title = "Order ${o.parsedStatus.label} (${formatInr(o.totalInr)})",
                body = "ID: ${o.id}\n${o.itemsSummary}\nConfirmation sent to ${o.customerEmail.ifBlank { "your account" }}",
                icon = Icons.Rounded.ShoppingBag,
                accent = SafeEmerald,
                bg = SafeEmeraldSoft
            )
        )
    }

    if (profile != null && profile.parsedDealerStatus != DealerStatus.NONE) {
        val status = profile.parsedDealerStatus
        val (accent, bg) = when (status) {
            DealerStatus.APPROVED -> SafeEmerald to SafeEmeraldSoft
            DealerStatus.PENDING -> WarningAmber to WarningAmberSoft
            else -> AlertCoral to Color(0xFFFDE2E2)
        }
        add(
            AppNotificationItem(
                id = "dealer_${status.name}",
                channel = "PUSH • EMAIL",
                title = "Dealer Account: ${status.label}",
                body = if (status == DealerStatus.APPROVED)
                    "Wholesale prices and MOQ bulk ordering are now active for ${profile.businessName.ifBlank { profile.displayName }}."
                else "Application for ${profile.businessName.ifBlank { profile.displayName }} is currently ${status.label.lowercase()}.",
                icon = Icons.Rounded.Storefront,
                accent = accent,
                bg = bg
            )
        )
    }

    bookings.take(3).forEach { b ->
        add(
            AppNotificationItem(
                id = "svc_${b.id}",
                channel = "SMS • PUSH",
                title = "${b.parsedType.label}: ${b.parsedStatus.label}",
                body = "${b.purifierModel} scheduled for ${b.preferredDate} (${b.preferredSlot}). ${b.technicianNote}",
                icon = Icons.Rounded.Build,
                accent = DealerIndigo,
                bg = DealerIndigoSoft
            )
        )
    }

    if (primaryUnit != null && primaryUnit.tdsOut > 150L) {
        add(
            AppNotificationItem(
                id = "tds_alert",
                channel = "PUSH ALERT",
                title = "Elevated TDS Detected (${primaryUnit.tdsOut} ppm)",
                body = "Check your ${primaryUnit.modelName} membrane or book a TDS calibration.",
                icon = Icons.Rounded.WaterDrop,
                accent = WarningAmber,
                bg = WarningAmberSoft
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationCenterSheet(
    items: List<AppNotificationItem>,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Notifications", style = MaterialTheme.typography.headlineSmall)
                }
                StatusPill(
                    text = "${items.size} LIVE",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                )
            }

            // Channel legend
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChannelBadge(Icons.Rounded.NotificationsActive, "Device Push")
                ChannelBadge(Icons.Rounded.Email, "Email Log")
                ChannelBadge(Icons.Rounded.Sms, "SMS Log")
            }

            if (items.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "You're all caught up",
                    subtitle = "Order confirmations, dealer approvals, service updates, and TDS alerts will appear here immediately."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items, key = { it.id }) { n ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Surface(
                                    color = n.bg,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = n.icon,
                                        contentDescription = null,
                                        tint = n.accent,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = n.channel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = n.accent
                                    )
                                    Text(
                                        text = n.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = n.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelBadge(icon: ImageVector, label: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}
