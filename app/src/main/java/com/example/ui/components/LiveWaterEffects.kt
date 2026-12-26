package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AquaBright
import com.example.ui.theme.AquaGlow
import com.example.ui.theme.DeepMarine
import com.example.ui.theme.DeepMarineDark
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SafeEmerald
import kotlin.math.PI
import kotlin.math.sin

private data class BubbleSpec(
    val xFraction: Float,
    val radiusDp: Float,
    val speedFactor: Float,
    val phaseOffset: Float,
    val alpha: Float
)

private val AmbientBubbles = listOf(
    BubbleSpec(0.10f, 3.5f, 1.0f, 0.05f, 0.28f),
    BubbleSpec(0.24f, 5.0f, 0.72f, 0.35f, 0.22f),
    BubbleSpec(0.41f, 2.8f, 1.18f, 0.62f, 0.30f),
    BubbleSpec(0.58f, 4.2f, 0.85f, 0.18f, 0.20f),
    BubbleSpec(0.73f, 6.0f, 0.64f, 0.78f, 0.18f),
    BubbleSpec(0.86f, 3.2f, 1.10f, 0.44f, 0.26f),
    BubbleSpec(0.93f, 2.5f, 0.92f, 0.88f, 0.24f)
)

@Composable
fun LiveWaterWaveCanvas(
    modifier: Modifier = Modifier,
    fillFraction: Float = 0.48f,
    backWaveColor: Color = AquaBright.copy(alpha = 0.28f),
    midWaveColor: Color = AquaGlow.copy(alpha = 0.24f),
    frontWaveColor: Color = Color.White.copy(alpha = 0.16f),
    showBubbles: Boolean = true,
    amplitudeDp: Float = 10f
) {
    val transition = rememberInfiniteTransition(label = "liveWater")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )
    val bubbleProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bubbleProgress"
    )

    val animatedFill by animateFloatAsState(
        targetValue = fillFraction.coerceIn(0.08f, 0.96f),
        animationSpec = spring(),
        label = "waterFill"
    )

    Canvas(modifier = modifier) {
        val baseAmp = amplitudeDp.dp.toPx()
        val waterTopY = size.height * (1f - animatedFill)

        drawWaveLayer(
            baseY = waterTopY - baseAmp * 0.35f,
            amplitude = baseAmp * 1.1f,
            frequency = 1.15f,
            phase = -phase * 0.9f + 1.4f,
            color = backWaveColor
        )
        drawWaveLayer(
            baseY = waterTopY + baseAmp * 0.1f,
            amplitude = baseAmp * 0.95f,
            frequency = 1.45f,
            phase = phase + 0.6f,
            color = midWaveColor
        )
        drawWaveLayer(
            baseY = waterTopY + baseAmp * 0.55f,
            amplitude = baseAmp * 0.72f,
            frequency = 1.8f,
            phase = phase * 1.35f,
            color = frontWaveColor
        )

        if (showBubbles) {
            AmbientBubbles.forEach { b ->
                val t = (bubbleProgress * b.speedFactor + b.phaseOffset) % 1f
                val riseStart = size.height + 12f
                val riseEnd = (waterTopY - baseAmp).coerceAtLeast(0f)
                val y = riseStart - (riseStart - riseEnd) * t
                val wobble = sin((t * 2f * PI + b.phaseOffset * 8f).toDouble()).toFloat() * 7.dp.toPx()
                val x = (size.width * b.xFraction + wobble).coerceIn(0f, size.width)
                val r = b.radiusDp.dp.toPx()
                val fadeAlpha = b.alpha * sin((t * PI).toDouble()).toFloat().coerceIn(0f, 1f)
                drawCircle(
                    color = Color.White.copy(alpha = fadeAlpha),
                    radius = r,
                    center = Offset(x, y)
                )
            }
        }
    }
}

private fun DrawScope.drawWaveLayer(
    baseY: Float,
    amplitude: Float,
    frequency: Float,
    phase: Float,
    color: Color
) {
    val path = Path()
    val width = size.width
    val height = size.height
    val step = (width / 28f).coerceAtLeast(8f)

    path.moveTo(0f, height)
    path.lineTo(0f, baseY)
    var x = 0f
    while (x <= width + step) {
        val ratio = (x / width).coerceIn(0f, 1f)
        val y = baseY + sin((ratio * 2f * PI * frequency) + phase).toFloat() * amplitude
        path.lineTo(x.coerceAtMost(width), y)
        x += step
    }
    path.lineTo(width, height)
    path.close()
    drawPath(path = path, color = color)
}

@Composable
fun LiveTankOrb(
    tankLevelPct: Long,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp
) {
    val fill = (tankLevelPct.toFloat() / 100f).coerceIn(0.12f, 0.96f)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .border(width = 2.dp, color = AquaGlow.copy(alpha = 0.65f), shape = CircleShape),
        contentAlignment = Alignment.Center
    ) {
        LiveWaterWaveCanvas(
            modifier = Modifier.fillMaxSize(),
            fillFraction = fill,
            backWaveColor = AquaBright.copy(alpha = 0.55f),
            midWaveColor = AquaGlow.copy(alpha = 0.62f),
            frontWaveColor = Color(0xFFB3F3FF).copy(alpha = 0.42f),
            showBubbles = true,
            amplitudeDp = 4.5f
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$tankLevelPct%",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White
            )
            Text(
                text = "TANK",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.88f)
            )
        }
    }
}

@Composable
fun LiveTdsWaveBanner(
    greetingName: String,
    modelName: String,
    locationLabel: String,
    tankLevelPct: Long,
    tdsOut: Long,
    onLogReadingClick: () -> Unit,
    onBookServiceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "livePulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotPulse"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        DeepMarineDark,
                        DeepMarine,
                        Color(0xFF0A7D9E)
                    )
                )
            )
    ) {
        // Animated living water waves & rising micro-bubbles inside hero banner
        LiveWaterWaveCanvas(
            modifier = Modifier.matchParentSize(),
            fillFraction = 0.46f,
            backWaveColor = Color(0xFF00A8C6).copy(alpha = 0.30f),
            midWaveColor = Color(0xFF4CD6EE).copy(alpha = 0.24f),
            frontWaveColor = Color.White.copy(alpha = 0.14f),
            showBubbles = true,
            amplitudeDp = 9f
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF34D399).copy(alpha = pulseAlpha))
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "LIVE • $tdsOut ppm TDS",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }

                    Text(
                        text = "Hi, $greetingName",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "${modelName.replace("AquaPure", "HydroPure")} · $locationLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.84f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(12.dp))
                LiveTankOrb(tankLevelPct = tankLevelPct, size = 84.dp)
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilledTonalButton(
                    onClick = onLogReadingClick,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color.White,
                        contentColor = DeepMarineDark
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("update_reading_button")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Log TDS / pH",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onBookServiceClick,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, Color.White.copy(alpha = 0.65f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("quick_book_service_button")
                ) {
                    Icon(
                        Icons.Rounded.Build,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Book Service",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
