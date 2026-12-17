package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VaultScanDarkColorScheme = darkColorScheme(
    primary = ForensicTeal,
    onPrimary = ObsidianBg,
    primaryContainer = ForensicTealContainer,
    onPrimaryContainer = ForensicTealOnContainer,
    secondary = AmberTrace,
    onSecondary = ObsidianBg,
    secondaryContainer = AmberTraceContainer,
    onSecondaryContainer = AmberTraceOnContainer,
    tertiary = SkyVideo,
    onTertiary = ObsidianBg,
    tertiaryContainer = SkyVideoContainer,
    onTertiaryContainer = TextPrimary,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = CoralAlert,
    onError = ObsidianBg,
    errorContainer = CoralAlertContainer,
    onErrorContainer = TextPrimary,
)

private val VaultScanShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VaultScanTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = VaultScanDarkColorScheme,
        typography = VaultScanTypography,
        shapes = VaultScanShapes,
        content = content,
    )
}
