package com.nova.audio.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val NovaOrange = Color(0xFFFF6B00)
val NovaOrangeBright = Color(0xFFFF8A3D)
val NovaOrangeDeep = Color(0xFF7A3300)
val NovaAmber = Color(0xFFFFC298)
val OnNovaOrange = Color(0xFF1C0E00)
val OnNovaError = Color(0xFF2A0000)

val NovaBackground = Color(0xFF0B0B0D)
val NovaSurface = Color(0xFF141417)
val NovaSurfaceElevated = Color(0xFF1B1B20)
val NovaSurfaceVariant = Color(0xFF232329)
val NovaOnSurface = Color(0xFFF2F2F5)
val NovaOnSurfaceVariant = Color(0xFF9E9EA8)
val NovaOutline = Color(0xFF2E2E36)
val NovaError = Color(0xFFFF5252)

/** Brand gradient used by splash stage one and by the launcher icon. */
val NovaSplashOrangeGradient = listOf(
    Color(0xFFFF8C00),
    Color(0xFFE65C00),
    Color(0xFFB83D00),
)

/** Opacity of the themed gradient when it is used behind scrolling content. */
private const val CONTENT_GRADIENT_ALPHA = 0.42f

const val DEFAULT_THEME_GRADIENT_ID = "ember"

/** A user-selectable app gradient; the [id] is persisted in UserPreferencesRepository. */
data class NovaThemeGradient(
    val id: String,
    val label: String,
    val colors: List<Color>,
)

val NovaThemeGradients: List<NovaThemeGradient> = listOf(
    NovaThemeGradient(
        id = "ember",
        label = "برتقالي",
        colors = listOf(Color(0xFFFF8C00), Color(0xFFE65C00), Color(0xFFB83D00)),
    ),
    NovaThemeGradient(
        id = "jade",
        label = "أخضر",
        colors = listOf(Color(0xFF4ADE80), Color(0xFF0F9D6E), Color(0xFF064E3B)),
    ),
    NovaThemeGradient(
        id = "azure",
        label = "أزرق",
        colors = listOf(Color(0xFF60A5FA), Color(0xFF2563EB), Color(0xFF131A45)),
    ),
    NovaThemeGradient(
        id = "midnight",
        label = "داكن",
        colors = listOf(Color(0xFF4B4B63), Color(0xFF1E1E2A), Color(0xFF0B0B0D)),
    ),
)

fun novaThemeGradient(id: String?): NovaThemeGradient =
    NovaThemeGradients.firstOrNull { it.id == id } ?: NovaThemeGradients.first()

/** Full-strength gradient for the splash stage two backdrop. */
fun novaThemeGradientBrush(id: String?): Brush =
    Brush.verticalGradient(novaThemeGradient(id).colors)

/** Dimmed gradient laid over [NovaBackground] so bright white type keeps its contrast. */
fun novaContentGradientBrush(id: String?): Brush =
    Brush.verticalGradient(novaThemeGradient(id).colors.map { it.copy(alpha = CONTENT_GRADIENT_ALPHA) })
