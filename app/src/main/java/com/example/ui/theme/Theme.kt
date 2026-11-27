package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SenoDarkColorScheme = darkColorScheme(
    primary = CommandGold,
    onPrimary = ObsidianNight,
    primaryContainer = ElevatedPanel,
    onPrimaryContainer = WarmAmber,
    secondary = CyberCyan,
    onSecondary = ObsidianNight,
    secondaryContainer = ArmoredSurface,
    onSecondaryContainer = TextPrimary,
    tertiary = SquadEmerald,
    onTertiary = ObsidianNight,
    background = ObsidianNight,
    onBackground = TextPrimary,
    surface = TacticalSlate,
    onSurface = TextPrimary,
    surfaceVariant = ArmoredSurface,
    onSurfaceVariant = TextSecondary,
    error = CrimsonAlert,
    onError = TextPrimary,
    outline = BorderSubtle
)

@Composable
fun SenoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SenoDarkColorScheme,
        typography = SenoTypography,
        content = content
    )
}
