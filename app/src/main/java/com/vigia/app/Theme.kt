package com.vigia.app

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LaranjaVigia = Color(0xFFFF7A1A)
val LaranjaClaro = Color(0xFFFFA04D)

data class VigiaColors(
    val background: Color,
    val surface: Color,
    val card: Color,
    val cardBorder: Color,
    val text: Color,
    val textSoft: Color,
    val orange: Color,
    val orangeSoft: Color,
    val danger: Color,
    val ok: Color,
    val face: Color,
    val isDark: Boolean
)

fun vigiaColors(dark: Boolean): VigiaColors = if (dark) {
    VigiaColors(
        background = Color(0xFF0B0B0E),
        surface = Color(0xEB141419),
        card = Color(0x991A1A21),
        cardBorder = Color(0x33FFFFFF),
        text = Color(0xFFF4F4F6),
        textSoft = Color(0xFFA9A9B3),
        orange = LaranjaVigia,
        orangeSoft = LaranjaClaro,
        danger = Color(0xFFFF4D4D),
        ok = Color(0xFF3DDC84),
        face = Color(0xFF4DD0E1),
        isDark = true
    )
} else {
    VigiaColors(
        background = Color(0xFFF6F6F8),
        surface = Color(0xF2FFFFFF),
        card = Color(0xDDFFFFFF),
        cardBorder = Color(0x22000000),
        text = Color(0xFF17171C),
        textSoft = Color(0xFF5C5C66),
        orange = Color(0xFFF26A00),
        orangeSoft = Color(0xFFFF8A2A),
        danger = Color(0xFFD93636),
        ok = Color(0xFF0F9D58),
        face = Color(0xFF0097A7),
        isDark = false
    )
}

fun vigiaColorScheme(dark: Boolean): ColorScheme {
    val c = vigiaColors(dark)
    return if (dark) {
        darkColorScheme(
            primary = c.orange,
            secondary = c.orangeSoft,
            background = c.background,
            surface = c.surface,
            onPrimary = Color.Black,
            onBackground = c.text,
            onSurface = c.text
        )
    } else {
        lightColorScheme(
            primary = c.orange,
            secondary = c.orangeSoft,
            background = c.background,
            surface = c.surface,
            onPrimary = Color.White,
            onBackground = c.text,
            onSurface = c.text
        )
    }
}

val LocalVigiaColors = staticCompositionLocalOf { vigiaColors(true) }
