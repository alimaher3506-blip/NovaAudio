package com.nova.audio.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** The gradient theme currently driving every screen. */
val LocalNovaTheme = staticCompositionLocalOf { novaTheme(DEFAULT_NOVA_THEME_ID) }

@Composable
fun NovaAudioTheme(
    themeId: Int = DEFAULT_NOVA_THEME_ID,
    content: @Composable () -> Unit,
) {
    val theme = remember(themeId) { novaTheme(themeId) }
    val colorScheme = remember(theme) { theme.toColorScheme() }
    CompositionLocalProvider(LocalNovaTheme provides theme) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}

/** Full-screen vertical gradient for [theme], reused by the library, settings and previews. */
@Composable
fun novaThemeBrush(theme: NovaTheme = LocalNovaTheme.current): Brush =
    remember(theme) { Brush.verticalGradient(colors = theme.gradient) }

private fun NovaTheme.toColorScheme(): ColorScheme {
    val onAccent = if (accent.luminance() > 0.55f) Color(0xFF181A1F) else Color.White
    return darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = Color(0x2EFFFFFF),
        onPrimaryContainer = Color.White,
        secondary = accent,
        onSecondary = onAccent,
        secondaryContainer = Color(0x24FFFFFF),
        onSecondaryContainer = Color.White,
        tertiary = accent,
        onTertiary = onAccent,
        background = bottomColor,
        onBackground = Color.White,
        surface = bottomColor,
        onSurface = Color.White,
        surfaceVariant = Color(0x2EFFFFFF),
        onSurfaceVariant = Color(0xCCFFFFFF),
        surfaceContainerLowest = bottomColor,
        surfaceContainerLow = bottomColor,
        surfaceContainer = bottomColor,
        surfaceContainerHigh = NovaPlayerChrome,
        surfaceContainerHighest = NovaPlayerChrome,
        outline = NovaOutline,
        outlineVariant = Color(0x40FFFFFF),
        error = NovaError,
        onError = OnNovaError,
    )
}
