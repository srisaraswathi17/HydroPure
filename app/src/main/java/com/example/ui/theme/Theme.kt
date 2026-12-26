package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = DeepMarine,
    onPrimary = Color.White,
    primaryContainer = AquaSoft,
    onPrimaryContainer = DeepMarineDark,
    secondary = AquaBright,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F7FA),
    onSecondaryContainer = DeepMarineDark,
    tertiary = SafeEmerald,
    onTertiary = Color.White,
    tertiaryContainer = SafeEmeraldSoft,
    onTertiaryContainer = Color(0xFF064E3B),
    background = IceBackground,
    onBackground = InkPrimary,
    surface = FrostSurface,
    onSurface = InkPrimary,
    surfaceVariant = MistSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = OutlineLight,
    outlineVariant = Color(0xFFDCEBF2),
    error = AlertCoral,
    onError = Color.White,
    errorContainer = AlertCoralSoft,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = AquaGlow,
    onPrimary = DeepMarineDark,
    primaryContainer = DeepMarine,
    onPrimaryContainer = Color(0xFFD6F2F8),
    secondary = AquaBright,
    onSecondary = DeepMarineDark,
    secondaryContainer = Color(0xFF103E50),
    onSecondaryContainer = Color(0xFFCFF6FD),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = Color(0xFFD1FAE5),
    background = NightBackground,
    onBackground = InkOnDark,
    surface = NightSurface,
    onSurface = InkOnDark,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = InkMutedDark,
    outline = OutlineDark,
    outlineVariant = Color(0xFF1D3848),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AquaPureTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
