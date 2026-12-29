package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MotoGuatemalaColorScheme = darkColorScheme(
    primary = QuetzalCyan,
    onPrimary = OnPrimaryDark,
    primaryContainer = QuetzalCyanDeep,
    onPrimaryContainer = TextPrimary,
    secondary = LavaAmber,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SlateCardElevated,
    onSecondaryContainer = LavaGlow,
    tertiary = MayaJade,
    onTertiary = OnPrimaryDark,
    background = ObsidianNight,
    onBackground = TextPrimary,
    surface = BasaltSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianNight,
    surfaceContainerLow = BasaltSurface,
    surfaceContainer = SlateCard,
    surfaceContainerHigh = SlateCardElevated,
    surfaceContainerHighest = MistBorder,
    outline = MistBorder,
    outlineVariant = SlateCardElevated,
    error = FuegoCrimson,
    onError = TextPrimary,
)

private val MotoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MotoSimuladorTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MotoGuatemalaColorScheme,
        typography = AppTypography,
        shapes = MotoShapes,
        content = content
    )
}
