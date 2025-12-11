package com.example.stackeandotfg.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = BluePrimary,
    onPrimary = White,
    primaryContainer = BlueLight,
    onPrimaryContainer = BlueDark,

    secondary = GreenAccent,
    onSecondary = White,
    secondaryContainer = GreenSoft,
    onSecondaryContainer = GreenDark,

    background = BackgroundLight,
    onBackground = TextPrimary,

    surface = SurfaceSoft,
    onSurface = TextPrimary,

    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextSecondary,

    error = ErrorRed,
    onError = White,

    outline = OutlineLight
)

private val DarkColors = darkColorScheme(
    primary = BlueLight,
    onPrimary = BlueDark,
    primaryContainer = BlueDark,
    onPrimaryContainer = White,

    secondary = GreenAccent,
    onSecondary = BlueDark,
    secondaryContainer = GreenDark,
    onSecondaryContainer = White,

    background = Color(0xFF020617),
    onBackground = Color(0xFFE5E7EB),

    surface = Color(0xFF050B1A),
    onSurface = Color(0xFFE5E7EB),

    surfaceVariant = Color(0xFF0F172A),
    onSurfaceVariant = Color(0xFF9CA3AF),

    error = ErrorRed,
    onError = White,

    outline = Color(0xFF334155)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun StackeandoTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
