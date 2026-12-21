package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorMixCyanContainer = androidx.compose.ui.graphics.Color(0xFF0A2A3A)

private val CipherVaultDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = ColorMixCyanContainer,
    onPrimaryContainer = ElectricCyanBright,
    secondary = CyberViolet,
    onSecondary = TextPrimary,
    secondaryContainer = CyberVioletContainer,
    onSecondaryContainer = CyberVioletBright,
    tertiary = VaultEmerald,
    onTertiary = ObsidianVoid,
    tertiaryContainer = VaultEmeraldContainer,
    onTertiaryContainer = VaultEmerald,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = CyberSlateCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = CyberSlateCard,
    surfaceContainerHigh = CyberSlateElevated,
    surfaceContainerHighest = CyberSlateHighest,
    outline = ElectricCyanBorderStrong,
    outlineVariant = ElectricCyanBorder,
    error = VaultCrimson,
    onError = TextPrimary,
    errorContainer = VaultCrimsonContainer,
    onErrorContainer = VaultCrimson,
)

private val CipherVaultShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CipherVaultTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CipherVaultDarkColorScheme,
        typography = CipherVaultTypography,
        shapes = CipherVaultShapes,
        content = content,
    )
}
