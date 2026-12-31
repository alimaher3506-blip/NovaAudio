package com.nova.audio.ui.theme

import androidx.compose.ui.graphics.Color

val NovaOrange = Color(0xFFFF8C00)
val NovaOrangeBright = Color(0xFFFFA240)
val NovaOrangeDeep = Color(0xFFB83D00)
val NovaAmber = Color(0xFFFFD8A8)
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

/** Opaque player chrome shared by the mini player and the player options sheet. */
val NovaPlayerChrome = Color(0xF51A1B20)

/** Frosted pills used by the library tab bar. */
val NovaPillSelected = Color(0xF2FFFFFF)
val NovaPillText = Color(0xFF181A1F)
val NovaPillUnselected = Color(0x26FFFFFF)
val NovaPillUnselectedText = Color(0xEBFFFFFF)

/** Smoked-glass pill that floats behind the slim library header. */
val NovaHeaderPill = Color(0x3D000000)

/** Uniform high-legibility typography for every list row across all gradients. */
val NovaTextPrimary = Color(0xFAFFFFFF)
val NovaTextSecondary = Color(0xD9FFFFFF)

/** Compact icon-only multi-select dock. */
val NovaMultiSelectBar = Color(0xF5121316)

/** Stage one of the launch splash: the original Nova orange gradient. */
val NovaSplashOrangeTop = Color(0xFFFF8C00)
val NovaSplashOrangeMid = Color(0xFFE65C00)
val NovaSplashOrangeBottom = Color(0xFFB83D00)
val NovaSplashIconBackground = Color(0xFFFF6B00)

/** Thin separators that keep borderless library rows readable on any gradient. */
val NovaRowDivider = Color(0x24FFFFFF)
val NovaRowHighlight = Color(0x1FFFFFFF)
val NovaRowSelection = Color(0x33FFFFFF)

/**
 * A full-screen vertical gradient theme. [gradient] holds the real multi-stop stops rendered on
 * the library screen, the settings screen and the theme picker cards.
 */
data class NovaTheme(
    val id: Int,
    val name: String,
    val gradient: List<Color>,
    val accent: Color,
    val featured: Boolean,
) {
    val topColor: Color get() = gradient.first()
    val bottomColor: Color get() = gradient.last()
}

const val DEFAULT_NOVA_THEME_ID = 1

/** Themes 0..3 feed the "الأساسية" row, 4..9 feed the "مميز" row. */
val NovaThemes: List<NovaTheme> = listOf(
    NovaTheme(
        id = 0,
        name = "أسود OLED",
        gradient = listOf(Color(0xFF000000), Color(0xFF050507)),
        accent = Color(0xFFFF8C00),
        featured = false,
    ),
    NovaTheme(
        id = 1,
        name = "برتقالي زاهي",
        gradient = listOf(Color(0xFFFF8C00), Color(0xFFE65C00), Color(0xFFB83D00)),
        accent = Color(0xFFFF8C00),
        featured = false,
    ),
    NovaTheme(
        id = 2,
        name = "داكن",
        gradient = listOf(Color(0xFF1C1D22), Color(0xFF121316)),
        accent = Color(0xFFFF8C00),
        featured = false,
    ),
    NovaTheme(
        id = 3,
        name = "أزرق ليلي",
        gradient = listOf(Color(0xFF0D1B3E), Color(0xFF081128)),
        accent = Color(0xFF6E9BFF),
        featured = false,
    ),
    NovaTheme(
        id = 4,
        name = "مرجاني دافئ",
        gradient = listOf(Color(0xFFE94068), Color(0xFFEB5E4B), Color(0xFFEE7B34)),
        accent = Color(0xFFFF7A6B),
        featured = true,
    ),
    NovaTheme(
        id = 5,
        name = "وردي متوهج",
        gradient = listOf(Color(0xFFF249C1), Color(0xFF9C418A), Color(0xFF3D243C)),
        accent = Color(0xFFF249C1),
        featured = true,
    ),
    NovaTheme(
        id = 6,
        name = "بنفسجي غروب",
        gradient = listOf(Color(0xFF933EE8), Color(0xFFC9378F), Color(0xFFE85B48)),
        accent = Color(0xFFB967F5),
        featured = true,
    ),
    NovaTheme(
        id = 7,
        name = "أزرق ليموني",
        gradient = listOf(Color(0xFF0088D1), Color(0xFF0E8A78), Color(0xFF8FB300)),
        accent = Color(0xFF3FD0A0),
        featured = true,
    ),
    NovaTheme(
        id = 8,
        name = "سماوي محيطي",
        gradient = listOf(Color(0xFF29C5FF), Color(0xFF1B6B8A), Color(0xFF0F2D3C)),
        accent = Color(0xFF29C5FF),
        featured = true,
    ),
    NovaTheme(
        id = 9,
        name = "أخضر زمردي",
        gradient = listOf(Color(0xFF29D629), Color(0xFF1A751A), Color(0xFF0D2B0D)),
        accent = Color(0xFF29D629),
        featured = true,
    ),
)

val NovaBasicThemes: List<NovaTheme> = NovaThemes.filterNot { it.featured }
val NovaFeaturedThemes: List<NovaTheme> = NovaThemes.filter { it.featured }

fun novaTheme(id: Int): NovaTheme =
    NovaThemes.firstOrNull { it.id == id }
        ?: NovaThemes.firstOrNull { it.id == DEFAULT_NOVA_THEME_ID }
        ?: NovaThemes.first()
