package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PartyDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = NightVoid,
    primaryContainer = NeonCyanContainer,
    onPrimaryContainer = TextPure,
    secondary = NeonMagenta,
    onSecondary = TextPure,
    secondaryContainer = NeonMagentaContainer,
    onSecondaryContainer = TextPure,
    tertiary = ArcadeGold,
    onTertiary = NightVoid,
    tertiaryContainer = ArcadeGoldContainer,
    onTertiaryContainer = ArcadeGold,
    background = NightVoid,
    onBackground = TextPure,
    surface = NightSurface,
    onSurface = TextPure,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = TextMuted,
    surfaceContainerHigh = NightSurfaceHigh,
    outline = NightOutline,
    outlineVariant = NightSurfaceHigh,
    error = AlertCoral,
    onError = TextPure
)

private val PartyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PartyVerseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PartyDarkColorScheme,
        typography = PartyTypography,
        shapes = PartyShapes,
        content = content
    )
}
