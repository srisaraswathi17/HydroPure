package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.LocalMall
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.alerts.NotificationHelper
import com.example.data.PurifierUnit
import com.example.data.UserProfile
import com.example.data.WaterLog
import com.example.ui.UiState
import com.example.ui.components.ConsumptionBarChart
import com.example.ui.components.FilterStageRow
import com.example.ui.components.LiveTdsWaveBanner
import com.example.ui.components.LiveWaterWaveCanvas
import com.example.ui.components.StatusPill
import com.example.ui.components.TdsQualityGauge
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.AlertCoralSoft
import com.example.ui.theme.AquaBright
import com.example.ui.theme.AquaGlow
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SafeEmeraldSoft
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberSoft

@Composable
fun HomeTrackerScreen(
    profileState: UiState<UserProfile?>,
    purifiersState: UiState<List<PurifierUnit>>,
    waterLogsState: UiState<List<WaterLog>>,
    todayKey: String,
    onLogWater: (Long, PurifierUnit?) -> Unit,
    onUpdateReading: (String, String, String, Long, Long, Double, Long, (Long) -> Unit) -> Unit,
    onResetFilter: (String, String, String) -> Unit,
    onNavigateToFilters: () -> Unit,
    onNavigateToService: () -> Unit
) {
    val context = LocalContext.current
    val profile = (profileState as? UiState.Success)?.data
    val purifiers = (purifiersState as? UiState.Success)?.data.orEmpty()
    val logs = (waterLogsState as? UiState.Success)?.data.orEmpty()
    val primaryUnit = purifiers.firstOrNull()
    val todayLog = logs.firstOrNull { it.dateKey == todayKey }
    val todayMl = todayLog?.consumedMl ?: 0L
    val goalMl = profile?.dailyGoalMl ?: 3000L
    val goalProgress = (todayMl.toFloat() / goalMl.coerceAtLeast(500L).toFloat()).coerceIn(0f, 1f)

    var showReadingDialog by remember { mutableStateOf(false) }

    val lowFilters = remember(primaryUnit) {
        if (primaryUnit == null) emptyList()
        else buildList {
            if (primaryUnit.sedimentPct < 30L) add("Sediment (${primaryUnit.sedimentPct}%)")
            if (primaryUnit.carbonPct < 30L) add("Carbon Block (${primaryUnit.carbonPct}%)")
            if (primaryUnit.roMembranePct < 30L) add("RO Membrane (${primaryUnit.roMembranePct}%)")
            if (primaryUnit.uvLampPct < 30L) add("UV Lamp (${primaryUnit.uvLampPct}%)")
            if (primaryUnit.mineralPct < 30L) add("Mineral Boost (${primaryUnit.mineralPct}%)")
        }
    }

    if (purifiersState is UiState.Loading && primaryUnit == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle living wavy water surface across the bottom of the home screen
        LiveWaterWaveCanvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .align(Alignment.BottomCenter),
            fillFraction = 0.62f,
            backWaveColor = AquaBright.copy(alpha = 0.12f),
            midWaveColor = AquaGlow.copy(alpha = 0.16f),
            frontWaveColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
            showBubbles = true,
            amplitudeDp = 12f
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Animated Wavy Water Hero Banner
            item {
                LiveTdsWaveBanner(
                    greetingName = profile?.displayName?.substringBefore(" ") ?: "there",
                    modelName = primaryUnit?.modelName ?: "HydroPure Crest RO+UV",
                    locationLabel = primaryUnit?.locationLabel ?: "Kitchen",
                    tankLevelPct = primaryUnit?.tankLevelPct ?: 84L,
                    tdsOut = primaryUnit?.tdsOut ?: 42L,
                    onLogReadingClick = { showReadingDialog = true },
                    onBookServiceClick = onNavigateToService
                )
            }

        // Alerts Banner (only if TDS high or filter low)
        if ((primaryUnit?.tdsOut ?: 0L) > 200L || lowFilters.isNotEmpty()) {
            item {
                val msg = buildString {
                    if ((primaryUnit?.tdsOut ?: 0L) > 200L) {
                        append("Output TDS is elevated (${primaryUnit?.tdsOut} ppm). ")
                    }
                    if (lowFilters.isNotEmpty()) {
                        append("Low filters: ${lowFilters.joinToString(", ")}.")
                    }
                }
                Surface(
                    color = if ((primaryUnit?.tdsOut ?: 0L) > 250L) AlertCoralSoft else WarningAmberSoft,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "Water quality alert",
                            tint = if ((primaryUnit?.tdsOut ?: 0L) > 250L) AlertCoral else WarningAmber
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Maintenance Recommended",
                                style = MaterialTheme.typography.titleMedium,
                                color = if ((primaryUnit?.tdsOut ?: 0L) > 250L) AlertCoral else WarningAmber
                            )
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Water Quality Gauge Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Science,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Water Quality Monitor", style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(Modifier.height(10.dp))
                    TdsQualityGauge(
                        tdsOut = primaryUnit?.tdsOut ?: 42L,
                        tdsIn = primaryUnit?.tdsIn ?: 460L,
                        phLevel = primaryUnit?.phLevel ?: 7.4
                    )
                }
            }
        }

        // Daily Consumption Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.LocalDrink,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Daily Consumption", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = "$todayMl / $goalMl mL today",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        StatusPill(
                            text = "${(goalProgress * 100).toInt()}%",
                            containerColor = if (goalProgress >= 1f) SafeEmeraldSoft else MaterialTheme.colorScheme.primaryContainer,
                            contentColor = if (goalProgress >= 1f) SafeEmerald else MaterialTheme.colorScheme.primary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        LiveWaterWaveCanvas(
                            modifier = Modifier.fillMaxSize(),
                            fillFraction = (0.14f + goalProgress * 0.80f).coerceIn(0.14f, 0.94f),
                            backWaveColor = if (goalProgress >= 1f) SafeEmerald.copy(alpha = 0.42f) else AquaBright.copy(alpha = 0.42f),
                            midWaveColor = if (goalProgress >= 1f) SafeEmerald.copy(alpha = 0.62f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.52f),
                            frontWaveColor = AquaGlow.copy(alpha = 0.35f),
                            showBubbles = true,
                            amplitudeDp = 4f
                        )
                        Text(
                            text = if (goalProgress >= 1f) "Daily Hydration Goal Reached!" else "${(goalMl - todayMl).coerceAtLeast(0L)} mL remaining today",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(250L to "+250 mL", 500L to "+500 mL", 1000L to "+1 L").forEach { (amount, label) ->
                            FilledTonalButton(
                                onClick = { onLogWater(amount, primaryUnit) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("log_water_${amount}_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(label, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "7-Day Hydration Trend (dashed = daily goal)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ConsumptionBarChart(logs = logs, dailyGoalMl = goalMl)
                }
            }
        }

        // Filter Life Health Card
        if (primaryUnit != null) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.WaterDrop,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Filter Cartridge Life", style = MaterialTheme.typography.titleLarge)
                            }
                            TextButton(
                                onClick = onNavigateToFilters,
                                modifier = Modifier.testTag("shop_filters_button")
                            ) {
                                Icon(Icons.Rounded.LocalMall, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Buy Spares")
                            }
                        }

                        FilterStageRow("Sediment PP Filter", "Replace every 6 months", primaryUnit.sedimentPct,
                            { onResetFilter(primaryUnit.id, "sedimentPct", "Sediment PP") })
                        FilterStageRow("Activated Carbon Block", "Chlorine & odor removal", primaryUnit.carbonPct,
                            { onResetFilter(primaryUnit.id, "carbonPct", "Carbon Block") })
                        FilterStageRow("RO Membrane 75 GPD", "Core dissolved solids barrier", primaryUnit.roMembranePct,
                            { onResetFilter(primaryUnit.id, "roMembranePct", "RO Membrane") })
                        FilterStageRow("UV Sterilizer Lamp", "11W microbial safeguard", primaryUnit.uvLampPct,
                            { onResetFilter(primaryUnit.id, "uvLampPct", "UV Lamp") })
                        FilterStageRow("Alkaline Mineral Boost", "Balanced pH & electrolytes", primaryUnit.mineralPct,
                            { onResetFilter(primaryUnit.id, "mineralPct", "Mineral Boost") })
                    }
                }
            }
        }
        }
    }

    if (showReadingDialog && primaryUnit != null) {
        UpdateReadingDialog(
            unit = primaryUnit,
            onDismiss = { showReadingDialog = false },
            onSave = { model, loc, tdsIn, tdsOut, ph, tank ->
                onUpdateReading(primaryUnit.id, model, loc, tdsIn, tdsOut, ph, tank) { updatedTds ->
                    if (updatedTds > 200L) {
                        NotificationHelper.sendLocalAlert(
                            context,
                            "High TDS Reading Detected",
                            "Output TDS is $updatedTds ppm. Check RO membrane or book a calibration service."
                        )
                    }
                }
                showReadingDialog = false
            }
        )
    }
}

@Composable
private fun UpdateReadingDialog(
    unit: PurifierUnit,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, Long, Double, Long) -> Unit
) {
    var model by remember { mutableStateOf(unit.modelName) }
    var location by remember { mutableStateOf(unit.locationLabel) }
    var tdsIn by remember { mutableStateOf(unit.tdsIn.toString()) }
    var tdsOut by remember { mutableStateOf(unit.tdsOut.toString()) }
    var ph by remember { mutableStateOf(unit.phLevel.toString()) }
    var tank by remember { mutableStateOf(unit.tankLevelPct.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Purifier Reading") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Purifier Model") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tdsIn,
                        onValueChange = { tdsIn = it.filter(Char::isDigit) },
                        label = { Text("TDS In") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tdsOut,
                        onValueChange = { tdsOut = it.filter(Char::isDigit) },
                        label = { Text("TDS Out") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ph,
                        onValueChange = { ph = it },
                        label = { Text("pH Level") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tank,
                        onValueChange = { tank = it.filter(Char::isDigit) },
                        label = { Text("Tank %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        model,
                        location,
                        tdsIn.toLongOrNull() ?: unit.tdsIn,
                        tdsOut.toLongOrNull() ?: unit.tdsOut,
                        ph.toDoubleOrNull() ?: unit.phLevel,
                        tank.toLongOrNull() ?: unit.tankLevelPct
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
