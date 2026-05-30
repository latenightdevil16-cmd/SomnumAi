package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

data class CustomThemeColors(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val border: Color,
    val borderMd: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val muted: Color,
    val accent: Color,
    val accent2: Color,
    val gold: Color,
    val isDark: Boolean
)

object SomnumThemeTokens {
    val Void = CustomThemeColors(
        bg = Color(0xFF06060F),
        surface = Color(0xFF0B0B1A),
        surface2 = Color(0xFF101020),
        border = Color(0x337C3AED),
        borderMd = Color(0x447C3AED),
        ink = Color(0xFFE8E0F8),
        ink2 = Color(0xFFC4B5FD),
        ink3 = Color(0xFF8888C0),
        muted = Color(0xFF5858A0),
        accent = Color(0xFF7C3AED),
        accent2 = Color(0xFFA78BFA),
        gold = Color(0xFFC9A84C),
        isDark = true
    )

    val Sakura = CustomThemeColors(
        bg = Color(0xFFFDF5F7),
        surface = Color(0xFFFFF8FA),
        surface2 = Color(0xFFF5E8EC),
        border = Color(0x22D4607A),
        borderMd = Color(0x33D4607A),
        ink = Color(0xFF2C1018),
        ink2 = Color(0xFF6B2030),
        ink3 = Color(0xFF9A5060),
        muted = Color(0xFFB87888),
        accent = Color(0xFFD4607A),
        accent2 = Color(0xFFE88A9A),
        gold = Color(0xFFC8803A),
        isDark = false
    )

    val Mountain = CustomThemeColors(
        bg = Color(0xFF0D1408),
        surface = Color(0xFF111A0C),
        surface2 = Color(0xFF172010),
        border = Color(0x335A9040),
        borderMd = Color(0x445A9040),
        ink = Color(0xFFDDEEDD),
        ink2 = Color(0xFFA8C890),
        ink3 = Color(0xFF789060),
        muted = Color(0xFF506040),
        accent = Color(0xFF5A9040),
        accent2 = Color(0xFF80B860),
        gold = Color(0xFFB8A040),
        isDark = true
    )

    val Paper = CustomThemeColors(
        bg = Color(0xFFF4EFE6),
        surface = Color(0xFFFAF6EE),
        surface2 = Color(0xFFEDE6D8),
        border = Color(0x228B4513),
        borderMd = Color(0x338B4513),
        ink = Color(0xFF1C1008),
        ink2 = Color(0xFF4A3020),
        ink3 = Color(0xFF7A5838),
        muted = Color(0xFF9A7858),
        accent = Color(0xFF8B4513),
        accent2 = Color(0xFFA05A28),
        gold = Color(0xFF9A7810),
        isDark = false
    )

    fun getColors(theme: String): CustomThemeColors {
        return when (theme.lowercase()) {
            "sakura" -> Sakura
            "mountain", "forest" -> Mountain
            "paper", "parchment" -> Paper
            else -> Void
        }
    }
}

val LocalThemeColors = staticCompositionLocalOf { SomnumThemeTokens.Void }

object SomnumTheme {
    val colors: CustomThemeColors
        @Composable
        @ReadOnlyComposable
        get() = LocalThemeColors.current

    @Composable
    fun getTextStyle(fontName: String, sizeSp: Int, isBold: Boolean = false): TextStyle {
        val family = when (fontName.lowercase()) {
            "plain" -> FontFamily.SansSerif
            "times" -> FontFamily.Serif
            else -> FontFamily.Serif // "italic" Garamond look, styled as italic/serif
        }
        val style = if (fontName.lowercase() == "italic" && !isBold) FontStyle.Italic else FontStyle.Normal
        val weight = if (isBold) FontWeight.Bold else FontWeight.Normal
        
        return TextStyle(
            fontFamily = family,
            fontStyle = style,
            fontWeight = weight,
            fontSize = sizeSp.sp
        )
    }
}
