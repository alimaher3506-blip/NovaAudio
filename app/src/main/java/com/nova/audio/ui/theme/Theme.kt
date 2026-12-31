package com.nova.audio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.nova.audio.data.DEFAULT_THEME_INDEX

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
fun NovaAudioTheme(themeIndex: Int = DEFAULT_THEME_INDEX, content: @Composable () -> Unit) {
    val theme = gradientThemeAt(themeIndex)
    CompositionLocalProvider(LocalNovaGradientTheme provides theme) {
        MaterialTheme(
            colorScheme = NovaDarkColorScheme,
            content = content,
        )
    }
}

/** Active gradient theme; every screen reads it to paint its own full-screen backdrop. */
val LocalNovaGradientTheme = staticCompositionLocalOf { gradientThemeAt(DEFAULT_THEME_INDEX) }
