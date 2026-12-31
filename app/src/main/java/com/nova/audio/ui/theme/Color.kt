package com.nova.audio.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.nova.audio.data.DEFAULT_THEME_INDEX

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

/** Opaque near-black used by every floating surface (sheets, action bars, mini player). */
val NovaOpaqueSurface = Color(0xF51A1B20)

/** Dark ink drawn on top of pure white controls so they never inherit the theme tint. */
val NovaOnWhiteControl = Color(0xFF15161B)

/** One of the ten full-screen vertical gradient themes. */
data class NovaGradientTheme(
    val index: Int,
    val name: String,
    val colors: List<Color>,
    val featured: Boolean = false,
)

val NovaGradientThemes: List<NovaGradientTheme> = listOf(
    NovaGradientTheme(0, "أسود OLED", listOf(Color(0xFF000000), Color(0xFF050507))),
    NovaGradientTheme(
        index = 1,
        name = "برتقالي زاهي",
        colors = listOf(Color(0xFFFF8C00), Color(0xFFE65C00), Color(0xFFB83D00)),
    ),
    NovaGradientTheme(2, "داكن", listOf(Color(0xFF1C1D22), Color(0xFF121316))),
    NovaGradientTheme(3, "أزرق ليلي", listOf(Color(0xFF0D1B3E), Color(0xFF081128))),
    NovaGradientTheme(
        index = 4,
        name = "مرجاني دافئ",
        colors = listOf(Color(0xFFE94068), Color(0xFFEB5E4B), Color(0xFFEE7B34)),
        featured = true,
    ),
    NovaGradientTheme(
        index = 5,
        name = "وردي متوهج",
        colors = listOf(Color(0xFFF249C1), Color(0xFF9C418A), Color(0xFF3D243C)),
        featured = true,
    ),
    NovaGradientTheme(
        index = 6,
        name = "بنفسجي غروب",
        colors = listOf(Color(0xFF933EE8), Color(0xFFC9378F), Color(0xFFE85B48)),
        featured = true,
    ),
    NovaGradientTheme(
        index = 7,
        name = "أزرق ليموني",
        colors = listOf(Color(0xFF0088D1), Color(0xFF0E8A78), Color(0xFF8FB300)),
        featured = true,
    ),
    NovaGradientTheme(
        index = 8,
        name = "سماوي محيطي",
        colors = listOf(Color(0xFF29C5FF), Color(0xFF1B6B8A), Color(0xFF0F2D3C)),
        featured = true,
    ),
    NovaGradientTheme(
        index = 9,
        name = "أخضر زمردي",
        colors = listOf(Color(0xFF29D629), Color(0xFF1A751A), Color(0xFF0D2B0D)),
        featured = true,
    ),
)

/** Full vertical gradient for a theme, painted edge to edge behind every screen. */
fun NovaGradientTheme.verticalBrush(): Brush = Brush.verticalGradient(colors)

fun gradientThemeAt(index: Int): NovaGradientTheme =
    NovaGradientThemes.getOrElse(index) { NovaGradientThemes[DEFAULT_THEME_INDEX] }

val NovaSplashOrange = listOf(Color(0xFFFF8C00), Color(0xFFE65C00), Color(0xFFB83D00))
val NovaSplashMidnight = listOf(Color(0xFF0D1B3E), Color(0xFF081128))
