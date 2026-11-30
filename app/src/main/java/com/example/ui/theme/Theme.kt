package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HighContrastNavyColorScheme = darkColorScheme(
    primary = SafetyYellow,
    onPrimary = OnSafetyYellow,
    primaryContainer = SafetyYellowBright,
    onPrimaryContainer = OnSafetyYellow,
    secondary = PureWhite,
    onSecondary = NavyDeepBackground,
    secondaryContainer = NavySurfaceElevated,
    onSecondaryContainer = PureWhite,
    tertiary = GpsEmerald,
    onTertiary = OnSafetyYellow,
    background = NavyDeepBackground,
    onBackground = PureWhite,
    surface = NavySurface,
    onSurface = PureWhite,
    surfaceVariant = NavySurfaceElevated,
    onSurfaceVariant = MutedSky,
    outline = NavyBorder,
    outlineVariant = NavyBorder,
    error = AlertCoral,
    onError = OnSafetyYellow
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyCarSpotTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HighContrastNavyColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
