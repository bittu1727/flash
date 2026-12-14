package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TacticalDarkColorScheme = darkColorScheme(
    primary = RescueCrimson,
    onPrimary = TorchPureWhite,
    primaryContainer = RescueCrimsonContainer,
    onPrimaryContainer = RescueCrimsonBright,
    secondary = SafetyOrange,
    onSecondary = ObsidianCanvas,
    secondaryContainer = SafetyOrangeContainer,
    onSecondaryContainer = SafetyOrange,
    tertiary = BeaconAmber,
    onTertiary = ObsidianCanvas,
    tertiaryContainer = BeaconAmberContainer,
    onTertiaryContainer = BeaconAmber,
    background = ObsidianCanvas,
    onBackground = InkPrimary,
    surface = ObsidianElevated,
    onSurface = InkPrimary,
    surfaceVariant = GraphiteSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = ObsidianElevated,
    surfaceContainer = GraphiteSurface,
    surfaceContainerHigh = GraphiteContainer,
    surfaceContainerHighest = GraphiteHighlight,
    outline = TacticalBorder,
    outlineVariant = GraphiteHighlight,
    error = RescueCrimsonBright,
    onError = TorchPureWhite
)

private val SosShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SosBeaconTheme(
    content: @Composable () -> Unit
) {
    // High-contrast tactical dark theme preserves night vision and OLED battery life in emergencies.
    MaterialTheme(
        colorScheme = TacticalDarkColorScheme,
        typography = SosTypography,
        shapes = SosShapes,
        content = content
    )
}
