package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.alerts.NotificationHelper
import com.example.data.PurifierUnit
import com.example.data.ServiceBooking
import com.example.data.ServiceStatus
import com.example.data.ServiceType
import com.example.data.UserProfile
import com.example.data.formatInr
import com.example.ui.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OsmMapAddressPickerDialog
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.AlertCoralSoft
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SafeEmeraldSoft
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberSoft
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun ServiceScreen(
    profile: UserProfile?,
    primaryUnit: PurifierUnit?,
    bookingsState: UiState<List<ServiceBooking>>,
    isSubmitting: Boolean,
    onBookService: (String, String, String, ServiceType, String, String, String, String, () -> Unit) -> Unit,
    onCancelBooking: (String) -> Unit
) {
    val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()
    val upcomingDates = remember {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        List(4) { idx ->
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_MONTH, idx + 1)
            fmt.format(c.time)
        }
    }
    val slots = remember { listOf("9:00 AM - 11:00 AM", "11:00 AM - 1:00 PM", "2:00 PM - 4:00 PM", "4:00 PM - 6:00 PM") }

    var selectedType by remember { mutableStateOf(ServiceType.FILTER_REPLACEMENT) }
    var name by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
    var phone by remember(profile?.phone) { mutableStateOf(profile?.phone.orEmpty()) }
    var address by remember(profile?.address) { mutableStateOf(profile?.address.orEmpty()) }
    var model by remember(primaryUnit?.modelName) { mutableStateOf(primaryUnit?.modelName ?: "HydroPure Crest RO+UV") }
    var selectedDate by remember { mutableStateOf(upcomingDates.first()) }
    var selectedSlot by remember { mutableStateOf(slots.first()) }
    val context = LocalContext.current
    var showMapPicker by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Service Desk", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Book certified doorstep technicians for installation, repair, or filter swaps.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Service type cards
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ServiceType.entries.forEach { type ->
                    val selected = selectedType == type
                    Surface(
                        onClick = { selectedType = type },
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        tonalElevation = if (selected) 3.dp else 1.dp,
                        border = if (selected) androidx.compose.foundation.BorderStroke(
                            1.5.dp, MaterialTheme.colorScheme.primary
                        ) else null,
                        modifier = Modifier
                            .width(154.dp)
                            .testTag("service_type_${type.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Build,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(type.label, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = formatInr(type.priceInr),
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = type.estDuration,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Booking form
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
                    Text("Schedule ${selectedType.label}", style = MaterialTheme.typography.titleLarge)

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Customer Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' } },
                            label = { Text("Phone Number") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = model,
                            onValueChange = { model = it },
                            label = { Text("Purifier Model") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Service Address") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { showMapPicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Pick Service Location on Map")
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Preferred Date", style = MaterialTheme.typography.labelLarge)
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        upcomingDates.forEach { d ->
                            FilterChip(
                                selected = selectedDate == d,
                                onClick = { selectedDate = d },
                                label = { Text(d.takeLast(5)) }
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Time Slot", style = MaterialTheme.typography.labelLarge)
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        slots.forEach { s ->
                            FilterChip(
                                selected = selectedSlot == s,
                                onClick = { selectedSlot = s },
                                label = { Text(s) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Issue Notes (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            onBookService(
                                name, phone, address, selectedType, model, selectedDate, selectedSlot, notes
                            ) {
                                NotificationHelper.sendLocalAlert(
                                    context,
                                    "Service Visit Booked: ${selectedType.label}",
                                    "$model scheduled for $selectedDate ($selectedSlot)."
                                )
                                notes = ""
                            }
                        },
                        enabled = !isSubmitting && name.trim().isNotEmpty() && phone.trim().length >= 6 && address.trim().length >= 6,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("submit_service_booking_button")
                    ) {
                        Text(
                            text = if (isSubmitting) "Booking..." else "Confirm Visit • ${formatInr(selectedType.priceInr)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Ticket History
        item {
            Text("My Service Tickets", style = MaterialTheme.typography.headlineSmall)
        }

        if (bookings.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Build,
                    title = "No service visits booked",
                    subtitle = "Book an installation, filter replacement, or TDS checkup above."
                )
            }
        } else {
            items(bookings, key = { it.id }) { booking ->
                val (bg, fg) = when (booking.parsedStatus) {
                    ServiceStatus.COMPLETED -> SafeEmeraldSoft to SafeEmerald
                    ServiceStatus.CANCELLED -> AlertCoralSoft to AlertCoral
                    ServiceStatus.REQUESTED -> WarningAmberSoft to WarningAmber
                    ServiceStatus.ASSIGNED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(booking.parsedType.label, style = MaterialTheme.typography.titleMedium)
                            StatusPill(booking.parsedStatus.label, bg, fg)
                        }
                        Text(
                            text = "${booking.purifierModel}  •  ${booking.preferredDate} (${booking.preferredSlot})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = booking.address,
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (booking.technicianNote.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "Technician: ${booking.technicianNote}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                        if (booking.parsedStatus == ServiceStatus.REQUESTED || booking.parsedStatus == ServiceStatus.ASSIGNED) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { onCancelBooking(booking.id) }) {
                                    Text("Cancel Ticket", color = AlertCoral)
                                }
                            }
                        }
                    }
                }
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
}
