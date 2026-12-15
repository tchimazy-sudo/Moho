package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ToonzityDarkColorScheme = darkColorScheme(
    primary = ProGold,
    onPrimary = StudioObsidian,
    primaryContainer = ProGoldDim,
    onPrimaryContainer = ProGoldBright,
    secondary = VectorCyan,
    onSecondary = StudioObsidian,
    secondaryContainer = StudioPanelElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = BoneRuby,
    onTertiary = TextPrimary,
    background = StudioObsidian,
    onBackground = TextPrimary,
    surface = StudioPanelDark,
    onSurface = TextPrimary,
    surfaceVariant = StudioPanelSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = StudioObsidian,
    surfaceContainerLow = StudioMenuBar,
    surfaceContainer = StudioPanelSurface,
    surfaceContainerHigh = StudioPanelElevated,
    outline = StudioBorderSubtle,
    outlineVariant = StudioBorderStrong,
    error = BoneRuby,
    onError = TextPrimary
)

private val ToonzityShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(12.dp)
)

@Composable
fun ToonzityTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ToonzityDarkColorScheme,
        typography = ToonzityTypography,
        shapes = ToonzityShapes,
        content = content
    )
}
