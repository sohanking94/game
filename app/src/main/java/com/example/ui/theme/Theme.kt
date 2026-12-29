package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SohanDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = ObsidianBg,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldPrimary,
    secondary = AmberGold,
    onSecondary = ObsidianBg,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberLight,
    tertiary = RiverCyan,
    onTertiary = ObsidianBg,
    tertiaryContainer = RiverContainer,
    onTertiaryContainer = RiverCyanLight,
    error = CoralHealth,
    onError = TextPrimary,
    errorContainer = CoralContainer,
    onErrorContainer = CoralHealth,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = ObsidianBorder,
)

private val SohanShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SohanWorldTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SohanDarkColorScheme,
        typography = Typography,
        shapes = SohanShapes,
        content = content,
    )
}
