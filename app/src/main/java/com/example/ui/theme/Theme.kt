package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VrDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianBg,
    primaryContainer = ObsidianSurfaceElevated,
    onPrimaryContainer = ElectricCyan,
    secondary = RoyalGold,
    onSecondary = ObsidianBg,
    secondaryContainer = ColorTokens.GoldContainer,
    onSecondaryContainer = RoyalGold,
    tertiary = EmeraldVip,
    onTertiary = ObsidianBg,
    tertiaryContainer = EmeraldDark,
    onTertiaryContainer = EmeraldVip,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    outline = ObsidianBorder,
    error = CrimsonAlert,
    onError = TextPrimary
)

private object ColorTokens {
    val GoldContainer = androidx.compose.ui.graphics.Color(0xFF332608)
}

val VrShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VrArenaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VrDarkColorScheme,
        typography = VrTypography,
        shapes = VrShapes,
        content = content
    )
}
