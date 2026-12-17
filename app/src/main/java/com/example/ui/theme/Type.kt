package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val CairoFont = FontFamily(Font(R.font.cairo, FontWeight.Normal))
val SpaceGroteskFont = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))
val PlusJakartaFont = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
val JetBrainsMonoFont = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))
val PlayfairDisplayFont = FontFamily(Font(R.font.playfair_display, FontWeight.Normal))
val BebasNeueFont = FontFamily(Font(R.font.bebas_neue, FontWeight.Normal))

enum class StudioFontOption(
    val id: String,
    val displayName: String,
    val composeFamily: FontFamily,
    val resId: Int,
    val cssName: String
) {
    CAIRO("cairo", "Cairo (AR/EN)", CairoFont, R.font.cairo, "Cairo, sans-serif"),
    SPACE_GROTESK("space_grotesk", "Space Grotesk", SpaceGroteskFont, R.font.space_grotesk, "Space Grotesk, sans-serif"),
    PLUS_JAKARTA("plus_jakarta", "Plus Jakarta Sans", PlusJakartaFont, R.font.plus_jakarta_sans, "Plus Jakarta Sans, sans-serif"),
    PLAYFAIR("playfair", "Playfair Display", PlayfairDisplayFont, R.font.playfair_display, "Playfair Display, serif"),
    BEBAS("bebas", "Bebas Neue", BebasNeueFont, R.font.bebas_neue, "Bebas Neue, sans-serif"),
    JETBRAINS_MONO("jetbrains_mono", "JetBrains Mono", JetBrainsMonoFont, R.font.jetbrains_mono, "JetBrains Mono, monospace");

    companion object {
        fun fromId(id: String): StudioFontOption =
            entries.find { it.id == id } ?: SPACE_GROTESK
    }
}

fun buildStudioTypography(isArabic: Boolean): Typography {
    val displayFont = if (isArabic) CairoFont else SpaceGroteskFont
    val bodyFont = if (isArabic) CairoFont else PlusJakartaFont
    return Typography(
        displaySmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = 38.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 32.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 28.sp
        ),
        titleLarge = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = 25.sp
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 22.sp
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 19.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 20.sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 17.sp
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        labelMedium = TextStyle(
            fontFamily = if (isArabic) CairoFont else JetBrainsMonoFont,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 15.sp
        ),
        labelSmall = TextStyle(
            fontFamily = if (isArabic) CairoFont else JetBrainsMonoFont,
            fontWeight = FontWeight.Normal,
            fontSize = 10.sp,
            lineHeight = 13.sp
        )
    )
}
