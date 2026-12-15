package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SonoraDarkColorScheme = darkColorScheme(
    primary = SonoraEmerald,
    onPrimary = Color(0xFF04140A),
    primaryContainer = SonoraEmeraldDark,
    onPrimaryContainer = Color(0xFFE7FFF0),
    secondary = SonoraMint,
    onSecondary = Color(0xFF041A16),
    secondaryContainer = Color(0xFF153630),
    onSecondaryContainer = SonoraMint,
    tertiary = SonoraGold,
    background = SonoraBlack,
    onBackground = SonoraTextPrimary,
    surface = SonoraSurface,
    onSurface = SonoraTextPrimary,
    surfaceVariant = SonoraSurfaceElevated,
    onSurfaceVariant = SonoraTextSecondary,
    surfaceContainerLowest = SonoraBlack,
    surfaceContainerLow = SonoraSurface,
    surfaceContainer = SonoraSurfaceElevated,
    surfaceContainerHigh = SonoraSurfaceCard,
    outline = SonoraOutline,
    error = SonoraCoral,
    onError = Color.White,
)

private val SonoraShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SonoraTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SonoraDarkColorScheme,
        typography = SonoraTypography,
        shapes = SonoraShapes,
        content = content,
    )
}
