package com.aistudio.i2universe.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.aistudio.i2universe.R

val FrauncesFontFamily = FontFamily(
    Font(R.font.fraunces, FontWeight.Normal),
    Font(R.font.fraunces, FontWeight.SemiBold),
    Font(R.font.fraunces, FontWeight.Bold)
)

val PlayfairDisplayFamily = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.SemiBold),
    Font(R.font.playfair_display, FontWeight.Bold)
)

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val CairoFontFamily = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo, FontWeight.SemiBold),
    Font(R.font.cairo, FontWeight.Bold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold)
)

fun typographyFor(preset: com.aistudio.i2universe.domain.FontPreset): Typography {
    val display = when (preset) {
        com.aistudio.i2universe.domain.FontPreset.PLAYFAIR_ROMANTIC -> PlayfairDisplayFamily
        com.aistudio.i2universe.domain.FontPreset.MODERN_SANS -> PlusJakartaSansFamily
        com.aistudio.i2universe.domain.FontPreset.CAIRO_ARABIC -> CairoFontFamily
        com.aistudio.i2universe.domain.FontPreset.MONO_TYPE -> JetBrainsMonoFamily
        com.aistudio.i2universe.domain.FontPreset.CLASSIC_FRAUNCES -> FrauncesFontFamily
    }
    val body = when (preset) {
        com.aistudio.i2universe.domain.FontPreset.CAIRO_ARABIC -> CairoFontFamily
        com.aistudio.i2universe.domain.FontPreset.MONO_TYPE -> JetBrainsMonoFamily
        else -> PlusJakartaSansFamily
    }
    // Apple's text-style scale mapped onto Material roles. One sans family carries the UI;
    // the chosen display font is kept only for the largest hero titles.
    // Large Title 34 · Title1 28 · Title2 22 · Title3 20 · Headline 17 · Body 17 ·
    // Callout 16 · Subheadline 15 · Footnote 13 · Caption 12/11
    val tight = (-0.2).sp
    return Typography(
        displayLarge = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 46.sp, letterSpacing = (-0.5).sp),
        displayMedium = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 41.sp, letterSpacing = (-0.4).sp),
        displaySmall = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.3).sp),
        headlineLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.3).sp),
        headlineMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = tight),
        headlineSmall = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 25.sp, letterSpacing = tight),
        titleLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 25.sp, letterSpacing = tight),
        titleMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = tight),
        titleSmall = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
        bodyLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = tight),
        bodyMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
        labelLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
        labelMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
        labelSmall = TextStyle(
            fontFamily = if (preset == com.aistudio.i2universe.domain.FontPreset.MONO_TYPE) JetBrainsMonoFamily else body,
            fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp
        )
    )
}

val AppTypography = typographyFor(com.aistudio.i2universe.domain.FontPreset.CLASSIC_FRAUNCES)
