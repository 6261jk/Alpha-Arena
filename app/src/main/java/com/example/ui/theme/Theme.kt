package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AlphaDarkColorScheme = darkColorScheme(
    primary = CrimsonCore,
    onPrimary = TextPrimary,
    primaryContainer = CrimsonDeep,
    onPrimaryContainer = TextPrimary,
    secondary = GoldCore,
    onSecondary = ObsidianVoid,
    secondaryContainer = GoldSoft,
    onSecondaryContainer = GoldBright,
    tertiary = VerifiedEmerald,
    onTertiary = ObsidianVoid,
    tertiaryContainer = VerifiedEmeraldSoft,
    onTertiaryContainer = VerifiedEmerald,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardElevated,
    surfaceContainerHighest = ObsidianCardElevated,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorder,
    error = CrimsonBright,
    onError = TextPrimary,
    errorContainer = CrimsonSoft,
    onErrorContainer = CrimsonBright
)

val AlphaShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun AlphaArenaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AlphaDarkColorScheme,
        typography = AlphaTypography,
        shapes = AlphaShapes,
        content = content
    )
}
