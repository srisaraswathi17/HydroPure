package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

private const val OSM_USER_AGENT = "HydroPureAndroidApp/1.0 (https://hydropure.example)"

private val sharedHttpClient by lazy {
    OkHttpClient.Builder().build()
}

private data class CityPreset(val name: String, val lat: Double, val lon: Double)

private val IndianCityPresets = listOf(
    CityPreset("Bengaluru", 12.9716, 77.5946),
    CityPreset("Mumbai", 19.0760, 72.8777),
    CityPreset("Delhi", 28.6139, 77.2090),
    CityPreset("Hyderabad", 17.3850, 78.4867),
    CityPreset("Chennai", 13.0827, 80.2707)
)

private fun lonToTileX(lon: Double, zoom: Int): Double =
    ((lon + 180.0) / 360.0) * (1 shl zoom)

private fun latToTileY(lat: Double, zoom: Int): Double {
    val rad = Math.toRadians(lat.coerceIn(-85.0, 85.0))
    return ((1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0) * (1 shl zoom)
}

private fun tileXToLon(x: Double, zoom: Int): Double =
    (x / (1 shl zoom)) * 360.0 - 180.0

private fun tileYToLat(y: Double, zoom: Int): Double {
    val n = PI - 2.0 * PI * y / (1 shl zoom)
    return Math.toDegrees(atan(sinh(n)))
}

private suspend fun reverseGeocode(lat: Double, lon: Double): String = withContext(Dispatchers.IO) {
    val url = String.format(
        Locale.US,
        "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=%.6f&lon=%.6f&zoom=17",
        lat,
        lon
    )
    val req = Request.Builder()
        .url(url)
        .header("User-Agent", OSM_USER_AGENT)
        .build()
    try {
        sharedHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@withContext formatCoordFallback(lat, lon)
            val body = resp.body?.string().orEmpty()
            val json = JSONObject(body)
            json.optString("display_name").ifBlank { formatCoordFallback(lat, lon) }
        }
    } catch (_: Exception) {
        formatCoordFallback(lat, lon)
    }
}

private suspend fun searchPlace(query: String): Pair<Double, Double>? = withContext(Dispatchers.IO) {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return@withContext null
    val encoded = URLEncoder.encode(trimmed, "UTF-8")
    val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&q=$encoded"
    val req = Request.Builder()
        .url(url)
        .header("User-Agent", OSM_USER_AGENT)
        .build()
    try {
        sharedHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@withContext null
            val body = resp.body?.string().orEmpty()
            val arr = JSONArray(body)
            if (arr.length() == 0) return@withContext null
            val obj = arr.getJSONObject(0)
            val lat = obj.optString("lat").toDoubleOrNull() ?: return@withContext null
            val lon = obj.optString("lon").toDoubleOrNull() ?: return@withContext null
            lat to lon
        }
    } catch (_: Exception) {
        null
    }
}

private fun formatCoordFallback(lat: Double, lon: Double): String =
    String.format(Locale.US, "Selected Map Pin (%.5f, %.5f)", lat, lon)

@Composable
fun OsmMapAddressPickerDialog(
    initialAddress: String = "",
    onDismiss: () -> Unit,
    onAddressSelected: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var lat by remember { mutableDoubleStateOf(12.9716) }
    var lon by remember { mutableDoubleStateOf(77.5946) }
    var zoom by remember { mutableIntStateOf(15) }
    var searchQuery by remember { mutableStateOf("") }
    var resolvedAddress by remember {
        mutableStateOf(initialAddress.ifBlank { "Resolving address on OpenStreetMap..." })
    }
    var isSearching by remember { mutableStateOf(false) }
    var isResolving by remember { mutableStateOf(false) }

    // Debounced reverse geocode whenever user moves or zooms pin
    LaunchedEffect(lat, lon) {
        isResolving = true
        delay(450)
        resolvedAddress = reverseGeocode(lat, lon)
        isResolving = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 24.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pick Delivery Address", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Powered by OpenStreetMap (Free • No API key)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close map picker")
                    }
                }

                // Search bar + Go
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search area, street, or city...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("map_search_input")
                    )
                    FilledTonalIconButton(
                        onClick = {
                            if (searchQuery.isNotBlank() && !isSearching) {
                                scope.launch {
                                    isSearching = true
                                    val match = searchPlace(searchQuery)
                                    if (match != null) {
                                        lat = match.first
                                        lon = match.second
                                        zoom = 16
                                    }
                                    isSearching = false
                                }
                            }
                        },
                        modifier = Modifier.testTag("map_search_button")
                    ) {
                        if (isSearching) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.MyLocation, contentDescription = "Search place on map")
                        }
                    }
                }

                // Quick city chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IndianCityPresets.forEach { preset ->
                        AssistChip(
                            onClick = {
                                lat = preset.lat
                                lon = preset.lon
                                zoom = 14
                            },
                            label = { Text(preset.name) }
                        )
                    }
                }

                // Interactive OpenStreetMap Tile Viewport
                val centerTileX = lonToTileX(lon, zoom)
                val centerTileY = latToTileY(lat, zoom)
                val baseX = floor(centerTileX).toInt()
                val baseY = floor(centerTileY).toInt()
                val fracX = centerTileX - baseX
                val fracY = centerTileY - baseY
                val maxIndex = (1 shl zoom) - 1

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .pointerInput(zoom) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val tilePixels = 256.0
                                val nextTileX = lonToTileX(lon, zoom) - (dragAmount.x / tilePixels)
                                val nextTileY = latToTileY(lat, zoom) - (dragAmount.y / tilePixels)
                                val n = (1 shl zoom).toDouble()
                                lon = tileXToLon(nextTileX.coerceIn(0.0, n - 0.001), zoom)
                                lat = tileYToLat(nextTileY.coerceIn(0.0, n - 0.001), zoom)
                            }
                        }
                ) {
                    // 3x3 grid of real OpenStreetMap tiles centered around current pin
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        val tileSizeDp = 256
                        val offsetX = (-fracX * tileSizeDp + tileSizeDp / 2.0).roundToInt()
                        val offsetY = (-fracY * tileSizeDp + tileSizeDp / 2.0).roundToInt()
                        for (dy in -1..1) {
                            for (dx in -1..1) {
                                val tx = (baseX + dx).coerceIn(0, maxIndex)
                                val ty = (baseY + dy).coerceIn(0, maxIndex)
                                val tileUrl = "https://tile.openstreetmap.org/$zoom/$tx/$ty.png"
                                val req = remember(tileUrl) {
                                    ImageRequest.Builder(context)
                                        .data(tileUrl)
                                        .addHeader("User-Agent", OSM_USER_AGENT)
                                        .crossfade(true)
                                        .build()
                                }
                                AsyncImage(
                                    model = req,
                                    contentDescription = "OpenStreetMap tile $tx $ty",
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier
                                        .size(tileSizeDp.dp)
                                        .offset {
                                            IntOffset(
                                                x = ((dx * tileSizeDp + offsetX).dp.toPx()).roundToInt(),
                                                y = ((dy * tileSizeDp + offsetY).dp.toPx()).roundToInt()
                                            )
                                        }
                                )
                            }
                        }
                    }

                    // Center drop pin marker
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = "Selected delivery location",
                            tint = AlertCoral,
                            modifier = Modifier
                                .size(44.dp)
                                .offset(y = (-18).dp)
                        )
                    }

                    // Drag hint badge
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Drag map to move pin",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    // Zoom controls
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            shape = CircleShape,
                            shadowElevation = 2.dp
                        ) {
                            IconButton(onClick = { if (zoom < 18) zoom++ }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Zoom in")
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            shape = CircleShape,
                            shadowElevation = 2.dp
                        ) {
                            IconButton(onClick = { if (zoom > 4) zoom-- }) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Zoom out")
                            }
                        }
                    }
                }

                // Attribution + Selected Address + Confirm Button
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "© OpenStreetMap contributors",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isResolving) "Updating address..." else resolvedAddress,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = String.format(Locale.US, "%.5f, %.5f", lat, lon),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onAddressSelected(resolvedAddress.take(240))
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("confirm_map_address_button")
                    ) {
                        Text(
                            "Confirm This Address",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
