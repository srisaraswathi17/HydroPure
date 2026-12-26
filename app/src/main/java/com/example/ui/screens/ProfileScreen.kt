package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.alerts.NotificationHelper
import com.example.data.DealerStatus
import com.example.data.UserProfile
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.AlertCoralSoft
import com.example.ui.theme.DealerIndigo
import com.example.ui.theme.DealerIndigoSoft
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SafeEmeraldSoft
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberSoft

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    isAdmin: Boolean,
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    isSubmitting: Boolean,
    onSaveProfile: (String, String, String, Long) -> Unit,
    onApplyDealer: (String, String, String) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var displayName by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
    var phone by remember(profile?.phone) { mutableStateOf(profile?.phone.orEmpty()) }
    var address by remember(profile?.address) { mutableStateOf(profile?.address.orEmpty()) }
    var goalMl by remember(profile?.dailyGoalMl) { mutableStateOf((profile?.dailyGoalMl ?: 3000L).toString()) }

    var bizName by remember(profile?.businessName) { mutableStateOf(profile?.businessName.orEmpty()) }
    var gstNo by remember(profile?.gstNumber) { mutableStateOf(profile?.gstNumber.orEmpty()) }
    var bizPhone by remember(profile?.phone) { mutableStateOf(profile?.phone.orEmpty()) }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            NotificationHelper.sendLocalAlert(
                context,
                "HydroPure Alerts Enabled",
                "You'll receive TDS spikes, filter replacement reminders, and order updates."
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Account Summary Header
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (profile?.displayName?.firstOrNull()?.uppercase() ?: "A"),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = profile?.displayName?.ifBlank { "HydroPure Member" } ?: "Loading...",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = profile?.email.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val roleLabel = when {
                                isAdmin -> "ADMIN"
                                profile?.approvedDealer == true -> "DEALER"
                                else -> "CUSTOMER"
                            }
                            StatusPill(
                                text = roleLabel,
                                containerColor = if (isAdmin || profile?.approvedDealer == true) DealerIndigoSoft else MaterialTheme.colorScheme.primaryContainer,
                                contentColor = if (isAdmin || profile?.approvedDealer == true) DealerIndigo else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Admin Desk Entry (visible for verified Admin email)
        if (isAdmin) {
            item {
                Surface(
                    onClick = onOpenAdminPanel,
                    color = DealerIndigoSoft,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_admin_panel_button")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = DealerIndigo,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Open Admin Panel", style = MaterialTheme.typography.titleLarge, color = DealerIndigo)
                            Text(
                                "Manage orders, approve dealers & run the service desk.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Editable Profile Form
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Account & Hydration Goal", style = MaterialTheme.typography.titleLarge)
                    }
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' } },
                            label = { Text("Phone") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = goalMl,
                            onValueChange = { goalMl = it.filter(Char::isDigit) },
                            label = { Text("Goal (mL/day)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Default Address") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSaveProfile(displayName, phone, address, goalMl.toLongOrNull() ?: 3000L)
                        },
                        enabled = !isSubmitting && displayName.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_profile_button")
                    ) {
                        Text("Save Profile")
                    }
                }
            }
        }

        // Dealer Wholesale Partner Portal
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Storefront, contentDescription = null, tint = DealerIndigo)
                            Spacer(Modifier.width(8.dp))
                            Text("Dealer Partner Portal", style = MaterialTheme.typography.titleLarge)
                        }
                        val status = profile?.parsedDealerStatus ?: DealerStatus.NONE
                        val (bg, fg) = when (status) {
                            DealerStatus.APPROVED -> SafeEmeraldSoft to SafeEmerald
                            DealerStatus.PENDING -> WarningAmberSoft to WarningAmber
                            DealerStatus.REJECTED -> AlertCoralSoft to AlertCoral
                            DealerStatus.NONE -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        StatusPill(status.label, bg, fg)
                    }

                    when (profile?.parsedDealerStatus ?: DealerStatus.NONE) {
                        DealerStatus.APPROVED -> {
                            Text(
                                text = "Wholesale pricing is unlocked for ${profile?.businessName?.ifBlank { "your account" }}. Toggle Dealer Wholesale Mode in the Store tab to place bulk MOQ orders.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SafeEmerald
                            )
                        }
                        DealerStatus.PENDING -> {
                            Text(
                                text = "Application submitted for ${profile?.businessName} (GST: ${profile?.gstNumber}). Waiting for Admin approval.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarningAmber
                            )
                        }
                        else -> {
                            Text(
                                text = if (profile?.parsedDealerStatus == DealerStatus.REJECTED)
                                    "Your previous application was rejected. Update your business details and re-apply."
                                else "Apply for a Dealer account to unlock lower wholesale prices and bulk order MOQ quantities.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = bizName,
                                onValueChange = { bizName = it },
                                label = { Text("Business / Shop Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = gstNo,
                                    onValueChange = { gstNo = it },
                                    label = { Text("GST / Tax ID") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = bizPhone,
                                    onValueChange = { bizPhone = it.filter { c -> c.isDigit() || c == '+' } },
                                    label = { Text("Business Phone") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            FilledTonalButton(
                                onClick = { onApplyDealer(bizName, gstNo, bizPhone) },
                                enabled = !isSubmitting && bizName.length >= 2 && gstNo.length >= 5 && bizPhone.length >= 6,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("apply_dealer_button")
                            ) {
                                Text("Submit Dealer Application")
                            }
                        }
                    }
                }
            }
        }

        // Alerts & Free Tools Readiness
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Dark Mode", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Switch light & deep-ocean night theme",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = isDarkMode,
                            onCheckedChange = onToggleDarkMode,
                            modifier = Modifier.testTag("profile_dark_mode_switch")
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Alerts & Zero-Cost Stack", style = MaterialTheme.typography.titleLarge)
                    }
                    FilledTonalButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                NotificationHelper.sendLocalAlert(
                                    context,
                                    "HydroPure Alerts Ready",
                                    "Local filter & TDS reminders are active on this device."
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Enable & Test Local Notifications")
                    }
                    FreeToolRow("Firebase Auth + Firestore", "Live & connected")
                    FreeToolRow("Razorpay Test Mode", "rzp_test_ checkout flow ready")
                    FreeToolRow("Local Push Alerts", "Active (add FCM in console for remote push)")
                    FreeToolRow("Product Media", "Clean bundled studio assets")
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = AlertCoral)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", color = AlertCoral, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun FreeToolRow(name: String, status: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.CloudDone,
            contentDescription = null,
            tint = SafeEmerald,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(name, style = MaterialTheme.typography.labelLarge)
            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.weight(1f))
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = SafeEmerald.copy(alpha = 0.7f),
            modifier = Modifier.size(16.dp)
        )
    }
}
