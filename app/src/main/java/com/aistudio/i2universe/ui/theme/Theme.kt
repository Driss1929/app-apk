package com.aistudio.i2universe.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.aistudio.i2universe.domain.ThemePreset

/** iOS-like continuous radii: small controls 10, cards 16, sheets 22. */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

/** Spacing scale (4-pt grid). */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

/**
 * Apple-style neutrals: each theme preset keeps its accent (primary/secondary), while
 * backgrounds, cards, separators and secondary text follow the iOS grouped system palette.
 */
private fun ColorScheme.withAppleNeutrals(dark: Boolean): ColorScheme {
    return if (dark) {
        val card = Color(0xFF1C1C1E)
        copy(
            background = Color(0xFF000000),
            onBackground = Color(0xFFFFFFFF),
            surface = card,
            onSurface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFF2C2C2E),
            onSurfaceVariant = Color(0xFF98989F),
            surfaceContainerLowest = Color(0xFF000000),
            surfaceContainerLow = card,
            surfaceContainer = Color(0xFF161618),
            surfaceContainerHigh = Color(0xFF2C2C2E),
            surfaceContainerHighest = Color(0xFF3A3A3C),
            outline = Color(0xFF545458),
            outlineVariant = Color(0xFF38383A),
            primaryContainer = primary.copy(alpha = 0.18f).compositeOver(card),
            // Tonal buttons and selected chips: accent-tinted, like iOS tinted buttons.
            secondaryContainer = primary.copy(alpha = 0.18f).compositeOver(card),
            onSecondaryContainer = primary,
            tertiaryContainer = tertiary.copy(alpha = 0.22f).compositeOver(card),
        )
    } else {
        val card = Color(0xFFFFFFFF)
        copy(
            background = Color(0xFFF2F2F7),
            onBackground = Color(0xFF000000),
            surface = card,
            onSurface = Color(0xFF1C1C1E),
            surfaceVariant = Color(0xFFE9E9EE),
            onSurfaceVariant = Color(0xFF6C6C70),
            surfaceContainerLowest = card,
            surfaceContainerLow = card,
            surfaceContainer = Color(0xFFF9F9F9),
            surfaceContainerHigh = card,
            surfaceContainerHighest = Color(0xFFE5E5EA),
            outline = Color(0xFFC6C6C8),
            outlineVariant = Color(0xFFE0E0E5),
            primaryContainer = primary.copy(alpha = 0.10f).compositeOver(card),
            // Tonal buttons and selected chips: accent-tinted, like iOS tinted buttons.
            secondaryContainer = primary.copy(alpha = 0.10f).compositeOver(card),
            onSecondaryContainer = primary,
            tertiaryContainer = tertiary.copy(alpha = 0.16f).compositeOver(card),
        )
    }
}

@Composable
fun I2UniverseTheme(
    themePreset: ThemePreset = ThemePreset.ROMANTIC_CREAM,
    fontPreset: com.aistudio.i2universe.domain.FontPreset = com.aistudio.i2universe.domain.FontPreset.CLASSIC_FRAUNCES,
    darkTheme: Boolean = false,
    isRtl: Boolean = false,
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val isDark = darkTheme || themePreset == ThemePreset.MIDNIGHT
    val scheme = colorSchemeFor(themePreset, darkTheme).withAppleNeutrals(isDark)
    val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val baseDensity = LocalDensity.current
    val scaledDensity = Density(
        density = baseDensity.density,
        fontScale = (baseDensity.fontScale * fontScale.coerceIn(0.85f, 1.35f))
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typographyFor(fontPreset),
            shapes = AppShapes,
            content = content
        )
    }
}
