package com.nova.audio.ui.theme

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

val NovaCoral = Color(0xFFFF5A79)
val NovaAmberDeep = Color(0xFFFF8C00)
val NovaPurple = Color(0xFF9C6ADE)
val NovaCyan = Color(0xFF29B6F6)

/** User-selectable accent palettes for the app-wide theme. */
enum class NovaAccent(
    val key: String,
    val label: String,
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val container: Color,
    val onContainer: Color,
) {
    Orange("orange", "برتقالي", NovaOrange, OnNovaOrange, NovaOrangeBright, NovaOrangeDeep, NovaAmber),
    Blue(
        "blue",
        "أزرق",
        Color(0xFF4C9AFF),
        Color(0xFF04121F),
        Color(0xFF7FB6FF),
        Color(0xFF0B2A4A),
        Color(0xFFBBD9FF),
    ),
    Purple(
        "purple",
        "بنفسجي",
        Color(0xFF9C6ADE),
        Color(0xFF160B24),
        Color(0xFFB98FEC),
        Color(0xFF3A2354),
        Color(0xFFE0CDFA),
    ),
    Green(
        "green",
        "أخضر",
        Color(0xFF2ED573),
        Color(0xFF04150A),
        Color(0xFF66E39A),
        Color(0xFF0C3D22),
        Color(0xFFB6F2CE),
    ),
    Rose(
        "rose",
        "وردي",
        Color(0xFFFF5A79),
        Color(0xFF20040A),
        Color(0xFFFF8CA0),
        Color(0xFF4D1220),
        Color(0xFFFFC9D2),
    ),
    ;

    companion object {
        fun fromKey(key: String?): NovaAccent = entries.firstOrNull { it.key == key } ?: Orange
    }
}
