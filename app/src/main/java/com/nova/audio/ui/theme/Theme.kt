package com.nova.audio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val NovaDarkColorScheme = darkColorScheme(
    primary = NovaOrange,
    onPrimary = OnNovaOrange,
    primaryContainer = NovaOrangeDeep,
    onPrimaryContainer = NovaAmber,
    secondary = NovaOrangeBright,
    onSecondary = OnNovaOrange,
    secondaryContainer = NovaOrangeDeep,
    onSecondaryContainer = NovaAmber,
    tertiary = NovaAmber,
    onTertiary = OnNovaOrange,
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
fun NovaAudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NovaDarkColorScheme,
        content = content,
    )
}
