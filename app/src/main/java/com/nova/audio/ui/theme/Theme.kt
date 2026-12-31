package com.nova.audio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

private fun novaColorScheme(accent: NovaAccent) = darkColorScheme(
    primary = accent.primary,
    onPrimary = accent.onPrimary,
    primaryContainer = accent.container,
    onPrimaryContainer = accent.onContainer,
    secondary = accent.secondary,
    onSecondary = accent.onPrimary,
    secondaryContainer = accent.container,
    onSecondaryContainer = accent.onContainer,
    tertiary = accent.onContainer,
    onTertiary = accent.onPrimary,
    background = NovaBackground,
    onBackground = NovaOnSurface,
    surface = NovaSurface,
    onSurface = NovaOnSurface,
    surfaceVariant = NovaSurfaceVariant,
    onSurfaceVariant = NovaOnSurfaceVariant,
    surfaceContainer = NovaSurfaceElevated,
    surfaceContainerHigh = NovaSurfaceVariant,
    surfaceContainerHighest = NovaSurfaceVariant,
    surfaceContainerLow = NovaSurface,
    surfaceContainerLowest = NovaBackground,
    outline = NovaOutline,
    outlineVariant = NovaOutline,
    error = NovaError,
    onError = OnNovaError,
)

@Composable
fun NovaAudioTheme(
    accent: NovaAccent = NovaAccent.Orange,
    content: @Composable () -> Unit,
) {
    val colorScheme = remember(accent) { novaColorScheme(accent) }
    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}
